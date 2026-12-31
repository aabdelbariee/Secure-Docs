import http from 'node:http';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.dirname(path.dirname(fileURLToPath(import.meta.url)));
const dataDir = path.resolve(process.env.DATA_DIR || path.join(root, 'data'));
const dataFile = path.join(dataDir, 'store.json');
const port = Number(process.env.PORT || 3000);
const host = process.env.HOST || '127.0.0.1';
const jwtSecret = process.env.JWT_SECRET;
if (!jwtSecret || Buffer.byteLength(jwtSecret, 'utf8') < 32) {
  throw new Error('JWT_SECRET must be configured with at least 32 bytes');
}
const jwtTtl = Number(process.env.JWT_TTL_SECONDS || 900);
const allowedOrigin = process.env.ALLOWED_ORIGIN || 'http://localhost:3000';
const attempts = new Map();
const publicDir = path.join(root, 'public');

fs.mkdirSync(dataDir, { recursive: true });
if (!fs.existsSync(dataFile)) fs.writeFileSync(dataFile, JSON.stringify({ users: [], documents: [] }, null, 2));
const readStore = () => JSON.parse(fs.readFileSync(dataFile, 'utf8'));
const writeStore = (value) => fs.writeFileSync(dataFile, JSON.stringify(value, null, 2));
const id = () => crypto.randomUUID();
const now = () => new Date().toISOString();
const hashPassword = (password, salt = crypto.randomBytes(16).toString('hex')) =>
  `${salt}:${crypto.scryptSync(password, salt, 64).toString('hex')}`;
const verifyPassword = (password, stored) => {
  const [salt, hash] = stored.split(':');
  const actual = crypto.scryptSync(password, salt, 64).toString('hex');
  return hash && crypto.timingSafeEqual(Buffer.from(actual, 'hex'), Buffer.from(hash, 'hex'));
};
const b64 = (v) => Buffer.from(JSON.stringify(v)).toString('base64url');
const sign = (header, payload) => {
  const input = `${b64(header)}.${b64(payload)}`;
  const signature = crypto.createHmac('sha256', jwtSecret).update(input).digest('base64url');
  return `${input}.${signature}`;
};
const issueToken = (user) => {
  const iat = Math.floor(Date.now() / 1000);
  return sign({ alg: 'HS256', typ: 'JWT' }, { sub: user.id, role: user.role, iat, exp: iat + jwtTtl });
};
const verifyToken = (token) => {
  const parts = token?.split('.');
  if (!parts || parts.length !== 3) throw new Error('invalid token');
  const [encodedHeader, encodedPayload, signature] = parts;
  if (!/^[A-Za-z0-9_-]+$/.test(signature)) throw new Error('invalid token');
  let header;
  try { header = JSON.parse(Buffer.from(encodedHeader, 'base64url').toString('utf8')); }
  catch { throw new Error('invalid token'); }
  if (!header || header.alg !== 'HS256' || (header.typ && header.typ !== 'JWT')) throw new Error('invalid token');
  const expected = crypto.createHmac('sha256', jwtSecret).update(`${encodedHeader}.${encodedPayload}`).digest('base64url');
  if (signature.length !== expected.length || !crypto.timingSafeEqual(Buffer.from(signature), Buffer.from(expected))) throw new Error('invalid token');
  let payload;
  try { payload = JSON.parse(Buffer.from(encodedPayload, 'base64url').toString('utf8')); }
  catch { throw new Error('invalid token'); }
  const nowSeconds = Math.floor(Date.now() / 1000);
  if (!payload || Array.isArray(payload) || !Number.isSafeInteger(payload.exp) || payload.exp <= nowSeconds) throw new Error('expired or invalid token');
  if (payload.iat !== undefined && (!Number.isSafeInteger(payload.iat) || payload.iat > nowSeconds + 60)) throw new Error('invalid claims');
  if (typeof payload.sub !== 'string' || payload.sub.length < 10 || !['USER', 'ADMIN'].includes(payload.role)) throw new Error('invalid claims');
  return payload;
};
const json = (res, status, body, extra = {}) => {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', ...extra });
  res.end(JSON.stringify(body));
};
const error = (res, status, code, message) => json(res, status, { error: { code, message } });
const parseBody = (req) => new Promise((resolve, reject) => {
  let raw = '';
  let settled = false;
  req.on('data', (chunk) => {
    if (settled) return;
    raw += chunk;
    if (Buffer.byteLength(raw, 'utf8') > 100_000) {
      settled = true;
      raw = '';
      reject(new Error('payload too large'));
    }
  });
  req.on('end', () => {
    if (settled) return;
    try { settled = true; resolve(raw ? JSON.parse(raw) : {}); }
    catch { settled = true; reject(new Error('invalid json')); }
  });
  req.on('error', (cause) => { if (!settled) { settled = true; reject(cause); } });
});
const validText = (value, max = 200) => typeof value === 'string' && value.trim().length > 0 && Array.from(value).length <= max && !/[<>]/.test(value);
const publicUser = ({ passwordHash, ...user }) => user;
const auth = (req, res) => {
  try {
    const token = req.headers.authorization?.replace(/^Bearer\s+/i, '');
    const claims = verifyToken(token);
    const user = readStore().users.find((u) => u.id === claims.sub);
    if (!user) throw new Error('unknown user');
    return user;
  } catch { error(res, 401, 'UNAUTHORIZED', 'Authentification requise'); return null; }
};
const adminOnly = (user, res) => { if (user?.role !== 'ADMIN') { error(res, 403, 'FORBIDDEN', 'Rôle ADMIN requis'); return false; } return true; };
const rateLimit = (req, res) => {
  const key = req.socket.remoteAddress || 'unknown'; const time = Date.now();
  const recent = (attempts.get(key) || []).filter((t) => time - t < 60_000); recent.push(time); attempts.set(key, recent);
  if (recent.length > 30) { error(res, 429, 'RATE_LIMITED', 'Trop de requêtes'); return false; } return true;
};
const route = async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  const allowedMethods = url.pathname === '/health' || url.pathname === '/openapi.yaml' ? ['GET']
    : url.pathname === '/api/auth/register' || url.pathname === '/api/auth/login' ? ['POST']
      : url.pathname === '/api/resources' ? ['GET', 'POST']
        : /^\/api\/resources\/[^/]+$/.test(url.pathname) ? ['GET', 'PUT', 'DELETE']
          : url.pathname === '/api/admin/users' ? ['GET'] : null;
  if (allowedMethods && !allowedMethods.includes(req.method)) {
    res.setHeader('Allow', allowedMethods.join(', '));
    return error(res, 405, 'METHOD_NOT_ALLOWED', 'Méthode non autorisée');
  }
  if (url.pathname === '/health' && req.method === 'GET') return json(res, 200, { status: 'ok' });
  if (url.pathname === '/openapi.yaml' && req.method === 'GET') {
    const spec = fs.readFileSync(path.join(root, 'openapi.yaml'));
    res.writeHead(200, { 'Content-Type': 'text/yaml; charset=utf-8' }); return res.end(spec);
  }
  if (req.method === 'GET' && (url.pathname === '/' || url.pathname.startsWith('/assets/'))) {
    const requested = url.pathname === '/' ? 'index.html' : url.pathname.replace(/^\//, '');
    const safePath = path.resolve(publicDir, requested);
    if (!safePath.startsWith(`${publicDir}${path.sep}`) || !fs.existsSync(safePath)) return error(res, 404, 'NOT_FOUND', 'Fichier introuvable');
    const types = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8' };
    res.writeHead(200, { 'Content-Type': types[path.extname(safePath)] || 'application/octet-stream', 'Cache-Control': 'no-store' });
    return res.end(fs.readFileSync(safePath));
  }
  if (!rateLimit(req, res)) return;
  if (url.pathname === '/api/auth/register' && req.method === 'POST') {
    const body = await parseBody(req); const email = String(body.email || '').toLowerCase();
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email) || typeof body.password !== 'string' || body.password.length < 12 || body.password.length > 128) return error(res, 400, 'VALIDATION_ERROR', 'Email ou mot de passe invalide');
    const store = readStore(); if (store.users.some((u) => u.email === email)) return error(res, 409, 'CONFLICT', 'Email déjà enregistré');
    const user = { id: id(), email, role: 'USER', passwordHash: hashPassword(body.password), createdAt: now() }; store.users.push(user); writeStore(store);
    return json(res, 201, { user: publicUser(user), token: issueToken(user) });
  }
  if (url.pathname === '/api/auth/login' && req.method === 'POST') {
    const body = await parseBody(req); const store = readStore(); const user = store.users.find((u) => u.email === String(body.email || '').toLowerCase());
    if (!user || typeof body.password !== 'string' || !verifyPassword(body.password, user.passwordHash)) return error(res, 401, 'INVALID_CREDENTIALS', 'Identifiants invalides');
    return json(res, 200, { user: publicUser(user), token: issueToken(user) });
  }
  if (url.pathname === '/api/admin/users' && req.method === 'GET') { const user = auth(req, res); if (!user || !adminOnly(user, res)) return; return json(res, 200, { users: readStore().users.map(publicUser) }); }
  const match = url.pathname.match(/^\/api\/resources(?:\/([^/]+))?$/);
  if (match) {
    const user = auth(req, res); if (!user) return; const resourceId = match[1]; const store = readStore();
    if (req.method === 'GET') { const docs = store.documents.filter((d) => d.ownerId === user.id || user.role === 'ADMIN'); if (resourceId) { const doc = docs.find((d) => d.id === resourceId); return doc ? json(res, 200, doc) : error(res, 404, 'NOT_FOUND', 'Ressource introuvable'); } return json(res, 200, { resources: docs }); }
    if (req.method === 'POST') { const body = await parseBody(req); if (!validText(body.title, 120) || !validText(body.content, 10_000)) return error(res, 400, 'VALIDATION_ERROR', 'title/content invalides'); const doc = { id: id(), ownerId: user.id, title: body.title.trim(), content: body.content, createdAt: now(), updatedAt: now() }; store.documents.push(doc); writeStore(store); return json(res, 201, doc); }
    const doc = store.documents.find((d) => d.id === resourceId); if (!doc) return error(res, 404, 'NOT_FOUND', 'Ressource introuvable'); if (doc.ownerId !== user.id && user.role !== 'ADMIN') return error(res, 403, 'FORBIDDEN', 'Accès refusé');
    if (req.method === 'PUT') { const body = await parseBody(req); if (!validText(body.title, 120) || !validText(body.content, 10_000)) return error(res, 400, 'VALIDATION_ERROR', 'title/content invalides'); Object.assign(doc, { title: body.title.trim(), content: body.content, updatedAt: now() }); writeStore(store); return json(res, 200, doc); }
    if (req.method === 'DELETE') { store.documents = store.documents.filter((d) => d.id !== resourceId); writeStore(store); return json(res, 204, {}); }
  }
  return error(res, 404, 'NOT_FOUND', 'Route introuvable');
};
const server = http.createServer((req, res) => {
  res.setHeader('Access-Control-Allow-Origin', allowedOrigin); res.setHeader('Access-Control-Allow-Methods', 'GET,POST,PUT,DELETE,OPTIONS'); res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
  res.setHeader('X-Content-Type-Options', 'nosniff'); res.setHeader('X-Frame-Options', 'DENY'); res.setHeader('Referrer-Policy', 'no-referrer'); res.setHeader('Content-Security-Policy', "default-src 'self'; base-uri 'self'; form-action 'self'; object-src 'none'; script-src 'self'; style-src 'self' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'");
  res.setHeader('Cross-Origin-Opener-Policy', 'same-origin');
  res.setHeader('Permissions-Policy', 'camera=(), microphone=(), geolocation=()');
  if (req.method === 'OPTIONS') return res.writeHead(204).end();
  route(req, res).catch((e) => {
    if (res.headersSent || res.writableEnded) return;
    error(res, e.message === 'payload too large' ? 413 : 400, 'BAD_REQUEST', 'Requête invalide');
  });
});
if (process.argv[1] === fileURLToPath(import.meta.url)) server.listen(port, host, () => console.log(`Secure Docs API listening on http://${host}:${port}`));
export { server, dataFile, route, verifyToken, hashPassword };

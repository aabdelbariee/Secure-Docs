import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.dirname(path.dirname(fileURLToPath(import.meta.url)));
const checks = [];
for (const route of ['/health', '/', '/openapi.yaml']) {
  const response = await fetch(`http://127.0.0.1:3000${route}`);
  const body = await response.text();
  checks.push({ path: route, status: response.status, contentType: response.headers.get('content-type'), bodyBytes: Buffer.byteLength(body), passed: response.status === 200 && body.length > 0 });
}
const email = `compose-smoke-${Date.now()}@example.test`;
const password = (await import('node:crypto')).randomBytes(24).toString('hex');
const registerResponse = await fetch('http://127.0.0.1:3000/api/auth/register', {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email, password }),
});
const registration = await registerResponse.json();
checks.push({ path: '/api/auth/register', status: registerResponse.status, passed: registerResponse.status === 201 && Boolean(registration.token) });
const loginResponse = await fetch('http://127.0.0.1:3000/api/auth/login', {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email, password }),
});
const login = await loginResponse.json();
checks.push({ path: '/api/auth/login', status: loginResponse.status, passed: loginResponse.status === 200 && Boolean(login.token) });
const documentResponse = await fetch('http://127.0.0.1:3000/api/resources', {
  method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${login.token}` },
  body: JSON.stringify({ title: 'Compose smoke test', content: 'x' }),
});
const document = await documentResponse.json();
checks.push({ path: '/api/resources POST', status: documentResponse.status, passed: documentResponse.status === 201 && Boolean(document.id) });
const listResponse = await fetch('http://127.0.0.1:3000/api/resources', { headers: { Authorization: `Bearer ${login.token}` } });
const listed = await listResponse.json();
checks.push({ path: '/api/resources GET list', status: listResponse.status, passed: listResponse.status === 200 && listed.resources.some((item) => item.id === document.id) });
const readResponse = await fetch(`http://127.0.0.1:3000/api/resources/${encodeURIComponent(document.id)}`, { headers: { Authorization: `Bearer ${login.token}` } });
checks.push({ path: '/api/resources/{id} GET own', status: readResponse.status, passed: readResponse.status === 200 });
const updateResponse = await fetch(`http://127.0.0.1:3000/api/resources/${encodeURIComponent(document.id)}`, {
  method: 'PUT', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${login.token}` },
  body: JSON.stringify({ title: 'Compose smoke updated', content: 'updated' }),
});
checks.push({ path: '/api/resources/{id} PUT own', status: updateResponse.status, passed: updateResponse.status === 200 });
const deleteResponse = await fetch(`http://127.0.0.1:3000/api/resources/${encodeURIComponent(document.id)}`, {
  method: 'DELETE', headers: { Authorization: `Bearer ${login.token}` },
});
checks.push({ path: '/api/resources/{id} DELETE own', status: deleteResponse.status, passed: deleteResponse.status === 204 });
const actuatorResponse = await fetch('http://127.0.0.1:3000/actuator/health');
checks.push({ path: '/actuator/health unauthenticated', status: actuatorResponse.status, passed: actuatorResponse.status === 401 });
const corsResponse = await fetch('http://127.0.0.1:3000/health', { headers: { Origin: 'https://attacker.example' } });
checks.push({ path: '/health unexpected CORS origin', status: corsResponse.status, allowOrigin: corsResponse.headers.get('access-control-allow-origin'), passed: corsResponse.status === 403 && corsResponse.headers.get('access-control-allow-origin') === null });
const traceResponse = await new Promise((resolve, reject) => {
  const request = http.request({ hostname: '127.0.0.1', port: 3000, path: '/api/auth/login', method: 'TRACE' }, (response) => {
    response.resume();
    resolve({ status: response.statusCode, allow: response.headers.allow });
  });
  request.on('error', reject);
  request.end();
});
checks.push({ path: 'TRACE /api/auth/login', status: traceResponse.status, allow: traceResponse.allow, passed: traceResponse.status === 405 && Boolean(traceResponse.allow) });
const report = { generatedAt: new Date().toISOString(), target: 'http://127.0.0.1:3000', checks, passed: checks.every((check) => check.passed) };
const output = path.join(root, 'reports/security/compose-smoke.json');
fs.mkdirSync(path.dirname(output), {recursive:true});
fs.writeFileSync(output, `${JSON.stringify(report, null, 2)}\n`);
console.log(JSON.stringify(report, null, 2));
if (!report.passed) process.exitCode = 1;

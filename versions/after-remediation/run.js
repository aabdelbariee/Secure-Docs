import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.dirname(path.dirname(path.dirname(fileURLToPath(import.meta.url))));
process.env.PORT = process.env.PORT || '3200';
process.env.DATA_DIR = process.env.DATA_DIR || path.join(root, 'versions/after-remediation/data');
if (!process.env.JWT_SECRET) throw new Error('Set JWT_SECRET before starting the after-remediation version.');
const { server } = await import('../../src/server.js');
server.listen(Number(process.env.PORT), '127.0.0.1', () => console.log(`AFTER remediation on http://127.0.0.1:${process.env.PORT}`));

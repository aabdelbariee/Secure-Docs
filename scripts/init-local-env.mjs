import {randomBytes} from 'node:crypto';
import {readFileSync, writeFileSync} from 'node:fs';

const root = new URL('../', import.meta.url);
const model = readFileSync(new URL('.env.example', root), 'utf8');
const local = model.replace(/^([A-Z_]+(?:SECRET|PASSWORD))=$/gm,
  (_, key) => key + '=' + randomBytes(32).toString('hex'));
try {
  writeFileSync(new URL('.env', root), local, {flag:'wx', mode:0o600});
  console.log('Configuration locale créée.');
} catch (error) {
  if (error.code !== 'EEXIST') throw error;
  console.log('La configuration existante est conservée.');
}

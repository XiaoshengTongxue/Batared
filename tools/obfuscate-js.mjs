#!/usr/bin/env node
// Regenerates app/src/main/assets/p.bin from tools/official-data.source.js.
// Pipeline: javascript-obfuscator -> gzip -> native mix (salt 41) -> AES-256-GCM (salt 41).
// Format: iv[12] || ciphertext || tag[16], key = SHA-256("Batared" || saltLE16 || 0x7f).
// Armor.unpack reverses AES-GCM, then calls Vault.mix before gunzip.
// Usage:
//   npm install --prefix tools        (first time, needs javascript-obfuscator)
//   node tools/obfuscate-js.mjs
// Or point OBFUSCATOR_DIR to a directory that contains node_modules/javascript-obfuscator.
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';
import { mix } from './seal-text.mjs';
import transpileLegacy from './transpile-legacy.cjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '..');
const sourceFile = path.join(here, 'official-data.source.js');
const outputFile = path.join(root, 'app', 'src', 'main', 'assets', 'p.bin');
const PEPPER = Buffer.from([0x42, 0x61, 0x74, 0x61, 0x72, 0x65, 0x64]);
const ASSET_SALT = 41;

function key(salt) {
  return crypto.createHash('sha256').update(Buffer.concat([
    PEPPER, Buffer.from([salt & 0xff, (salt >>> 8) & 0xff, 0x7f]),
  ])).digest();
}

function seal(plain, salt) {
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', key(salt), iv);
  const ct = Buffer.concat([cipher.update(plain), cipher.final()]);
  return Buffer.concat([iv, ct, cipher.getAuthTag()]);
}

const require = createRequire(import.meta.url);
let JavaScriptObfuscator = null;
const candidates = [
  process.env.OBFUSCATOR_DIR,
  path.join(here, 'node_modules'),
].filter(Boolean);
for (const dir of candidates) {
  try {
    const mod = dir.endsWith('javascript-obfuscator')
      ? dir
      : path.join(dir, 'javascript-obfuscator');
    JavaScriptObfuscator = require(mod);
    break;
  } catch (err) {
    // try next location
  }
}
if (!JavaScriptObfuscator) {
  try {
    JavaScriptObfuscator = require('javascript-obfuscator');
  } catch (err) {
    console.error('javascript-obfuscator not found. Run: npm install --prefix tools');
    process.exit(1);
  }
}

const source = fs.readFileSync(sourceFile, 'utf8');
let acorn;
try { acorn = require('acorn'); } catch (e) {
  const dir = process.env.OBFUSCATOR_DIR;
  if (!dir) throw e;
  const depDir = path.basename(dir)==='javascript-obfuscator' ? path.dirname(dir) : dir;
  acorn = require(path.join(depDir, 'acorn'));
}
const lowered = transpileLegacy(source);
acorn.parse(lowered,{ecmaVersion:2017});
const result = JavaScriptObfuscator.obfuscate(lowered, {
  compact: true,
  target: 'browser',
  seed: 20261217,
  identifierNamesGenerator: 'hexadecimal',
  renameGlobals: false,
  selfDefending: true,
  simplify: true,
  controlFlowFlattening: true,
  controlFlowFlatteningThreshold: 0.35,
  deadCodeInjection: false,
  stringArray: true,
  stringArrayThreshold: 0.65,
  stringArrayEncoding: ['base64'],
  stringArrayRotate: true,
  stringArrayShuffle: true,
  stringArrayIndexShift: true,
  stringArrayWrappersCount: 1,
  stringArrayWrappersType: 'function',
  stringArrayWrappersChainedCalls: true,
  stringArrayCallsTransform: false,
  stringArrayWrappersParametersMaxCount: 4,
  splitStrings: true,
  splitStringsChunkLength: 8,
  transformObjectKeys: true,
  disableConsoleOutput: true,
  unicodeEscapeSequence: false,
  sourceMap: false,
  debugProtection: false,
});

// WebView can inject twice into one document. Scope generated top-level helpers
// to one run so an early retry cannot redeclare a global const.
const js = Buffer.from('(()=>{if (!document.documentElement || window.__brData) return;\n'+result.getObfuscatedCode()+'\n})();', 'utf8');
acorn.parse(js.toString('utf8'),{ecmaVersion:2017});
console.log('ES2017 parse passed before and after existing obfuscation');
const packed = seal(mix(zlib.gzipSync(js, { level: 9 }), ASSET_SALT), ASSET_SALT);
fs.writeFileSync(outputFile, packed);
console.log(`source ${source.length} chars -> obfuscated ${js.length} bytes -> packed ${packed.length} bytes -> ${outputFile}`);

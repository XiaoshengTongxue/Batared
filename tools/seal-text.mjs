#!/usr/bin/env node
// Seals/unseals runtime strings for Armor.recover(text, salt).
// Pipeline: plaintext UTF-8 -> native mix(salt) -> AES-256-GCM -> base64.
// Usage: node tools/seal-text.mjs "text" [salt]   (prints packed base64)
//        node tools/seal-text.mjs --open "<base64>" [salt]
import crypto from 'node:crypto';
import { pathToFileURL } from 'node:url';

const PEPPER = Buffer.from([0x42, 0x61, 0x74, 0x61, 0x72, 0x65, 0x64]);

function key(salt) {
  return crypto.createHash('sha256').update(Buffer.concat([
    PEPPER, Buffer.from([salt & 0xff, (salt >>> 8) & 0xff, 0x7f]),
  ])).digest();
}

export function mix(data, salt) {
  const out = Buffer.from(data);
  let s = (0x9E3779B9 ^ Math.imul(salt, 0x85EBCA6B) ^ 0xA3C59AC3) >>> 0;
  for (let i = 0; i < out.length; i++) {
    s = (s ^ (s << 13)) >>> 0;
    s = (s ^ (s >>> 17)) >>> 0;
    s = (s ^ (s << 5)) >>> 0;
    const k = (s ^ (s >>> 8) ^ (s >>> 16) ^ (s >>> 24)) >>> 0;
    out[i] ^= (k + Math.imul(i, 0x3D)) & 0xff;
  }
  return out;
}

export function seal(plain, salt) {
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', key(salt), iv);
  const ct = Buffer.concat([cipher.update(plain), cipher.final()]);
  return Buffer.concat([iv, ct, cipher.getAuthTag()]);
}

export function open(packed, salt) {
  const blob = Buffer.from(packed, 'base64');
  const decipher = crypto.createDecipheriv('aes-256-gcm', key(salt), blob.subarray(0, 12));
  decipher.setAuthTag(blob.subarray(blob.length - 16));
  return Buffer.concat([decipher.update(blob.subarray(12, blob.length - 16)), decipher.final()]);
}

export function sealText(text, salt) {
  return seal(mix(Buffer.from(text, 'utf8'), salt), salt).toString('base64');
}

export function openText(packed, salt) {
  return mix(open(packed, salt), salt).toString('utf8');
}

const isMain = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;
if (isMain) {
  const args = process.argv.slice(2);
  if (args[0] === '--open') {
    console.log(openText(args[1], parseInt(args[2] || '0', 10)));
  } else {
    console.log(sealText(args[0], parseInt(args[1] || '0', 10)));
  }
}

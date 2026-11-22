#!/usr/bin/env node
// Generates the app/tray icons as PNGs with no external tools.
// Usage: node scripts/make-icons.js
'use strict';
const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');

const OUT = path.join(__dirname, '..', 'assets');

function png(size, rgba) {
  const raw = Buffer.alloc((size * 4 + 1) * size);
  for (let y = 0; y < size; y++) {
    raw[y * (size * 4 + 1)] = 0;
    rgba.copy(raw, y * (size * 4 + 1) + 1, y * size * 4, (y + 1) * size * 4);
  }
  const chunk = (type, data) => {
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
    const td = Buffer.concat([Buffer.from(type), data]);
    const crc = Buffer.alloc(4); crc.writeUInt32BE(zlib.crc32(td));
    return Buffer.concat([len, td, crc]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(size, 0); ihdr.writeUInt32BE(size, 4);
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr),
    chunk('IDAT', zlib.deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ]);
}

// Signed distance helpers (unit square coordinates)
function sdRoundRect(x, y, half, r) {
  const qx = Math.abs(x - 0.5) - half + r;
  const qy = Math.abs(y - 0.5) - half + r;
  return Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r;
}
function sdSegment(px, py, ax, ay, bx, by) {
  const pax = px - ax, pay = py - ay, bax = bx - ax, bay = by - ay;
  const h = Math.max(0, Math.min(1, (pax * bax + pay * bay) / (bax * bax + bay * bay)));
  return Math.hypot(pax - bax * h, pay - bay * h);
}

// A "W" drawn as a thick polyline on a gradient rounded square
const W = [[0.21, 0.33], [0.355, 0.70], [0.5, 0.43], [0.645, 0.70], [0.79, 0.33]];
const STROKE = 0.085;

function render(size, { bg = true } = {}) {
  const buf = Buffer.alloc(size * size * 4);
  const SS = 4; // supersampling
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      let a = 0, wr = 0, wg = 0, wb = 0;
      for (let sy = 0; sy < SS; sy++) {
        for (let sx = 0; sx < SS; sx++) {
          const u = (x + (sx + 0.5) / SS) / size;
          const v = (y + (sy + 0.5) / SS) / size;
          let dW = Infinity;
          for (let i = 0; i < W.length - 1; i++) {
            dW = Math.min(dW, sdSegment(u, v, W[i][0], W[i][1], W[i + 1][0], W[i + 1][1]));
          }
          const inGlyph = dW < STROKE / 2;
          if (bg) {
            const inBox = sdRoundRect(u, v, 0.46, 0.2) < 0;
            if (!inBox) continue;
            a += 1;
            if (inGlyph) { wr += 255; wg += 255; wb += 255; }
            else {
              // diagonal gradient indigo -> violet
              const t = (u + v) / 2;
              wr += 79 + (139 - 79) * t; wg += 70 + (92 - 70) * t; wb += 229 + (246 - 229) * t;
            }
          } else if (inGlyph) {
            a += 1; wr += 255; wg += 255; wb += 255;
          }
        }
      }
      const i = (y * size + x) * 4;
      if (a > 0) {
        buf[i] = Math.round(wr / a); buf[i + 1] = Math.round(wg / a); buf[i + 2] = Math.round(wb / a);
      }
      buf[i + 3] = Math.round((a / (SS * SS)) * 255);
    }
  }
  return png(size, buf);
}

// Windows .ico with PNG-compressed entries (supported since Windows Vista).
function ico(images) {
  const header = Buffer.alloc(6 + 16 * images.length);
  header.writeUInt16LE(0, 0); header.writeUInt16LE(1, 2); header.writeUInt16LE(images.length, 4);
  let offset = header.length;
  images.forEach(({ size, data }, i) => {
    const e = 6 + 16 * i;
    header[e] = size >= 256 ? 0 : size; header[e + 1] = size >= 256 ? 0 : size;
    header.writeUInt16LE(1, e + 4); header.writeUInt16LE(32, e + 6);
    header.writeUInt32LE(data.length, e + 8); header.writeUInt32LE(offset, e + 12);
    offset += data.length;
  });
  return Buffer.concat([header, ...images.map((i) => i.data)]);
}

fs.mkdirSync(OUT, { recursive: true });
const pngs = {};
for (const s of [16, 24, 32, 48, 64, 128, 256, 512]) {
  pngs[s] = render(s);
  fs.writeFileSync(path.join(OUT, `icon-${s}.png`), pngs[s]);
}
fs.writeFileSync(path.join(OUT, 'icon.ico'), ico([16, 24, 32, 48, 64, 256].map((size) => ({ size, data: pngs[size] }))));
fs.writeFileSync(path.join(OUT, 'icon.png'), render(512));
fs.writeFileSync(path.join(OUT, 'tray.png'), render(22));
fs.writeFileSync(path.join(OUT, 'tray@2x.png'), render(44));
console.log('Icons written to', OUT);

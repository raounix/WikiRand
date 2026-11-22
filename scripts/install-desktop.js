#!/usr/bin/env node
// Adds (or removes) a "WikiRand" launcher in the Linux application menu.
// Usage: npm run install-desktop   |   npm run uninstall-desktop
'use strict';
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const desktopEntry = require('../src/desktop-entry');

if (process.platform !== 'linux') {
  console.log('This script is for Linux desktops. On Windows/macOS, use "Launch at login" in the widget settings.');
  process.exit(0);
}

const root = path.resolve(__dirname, '..');
const target = path.join(os.homedir(), '.local', 'share', 'applications', 'wikirand.desktop');

if (process.argv.includes('--uninstall')) {
  fs.rmSync(target, { force: true });
  console.log('Removed', target);
  process.exit(0);
}

let electronBin;
try {
  electronBin = require('electron'); // resolves to the Electron binary path when run from Node
} catch {
  console.error('Electron is not installed. Run "npm install" first.');
  process.exit(1);
}

fs.mkdirSync(path.dirname(target), { recursive: true });
fs.writeFileSync(target, desktopEntry.build({
  args: [electronBin, root, '--ozone-platform=x11'],
  icon: path.join(root, 'assets', 'icon.png'),
}));
fs.chmodSync(target, 0o755);
console.log('Installed launcher:', target);
console.log('Search for "WikiRand" in your app menu.');

#!/usr/bin/env node
// Adds (or removes) a "WikiRand" launcher:
//   Linux   -> ~/.local/share/applications/wikirand.desktop (app menu)
//   Windows -> Start Menu shortcut
// Usage: npm run install-desktop   |   npm run uninstall-desktop
'use strict';
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const desktopEntry = require('../src/desktop-entry');

const root = path.resolve(__dirname, '..');
const uninstall = process.argv.includes('--uninstall');

function electronBinary() {
  try {
    return require('electron'); // resolves to the Electron binary path when run from Node
  } catch {
    console.error('Electron is not installed. Run "npm install" first.');
    process.exit(1);
  }
}

function linux() {
  const target = path.join(os.homedir(), '.local', 'share', 'applications', 'wikirand.desktop');
  if (uninstall) {
    fs.rmSync(target, { force: true });
    console.log('Removed', target);
    return;
  }
  fs.mkdirSync(path.dirname(target), { recursive: true });
  fs.writeFileSync(target, desktopEntry.build({
    args: [electronBinary(), root, '--ozone-platform=x11'],
    icon: path.join(root, 'assets', 'icon.png'),
  }));
  fs.chmodSync(target, 0o755);
  console.log('Installed launcher:', target);
  console.log('Search for "WikiRand" in your app menu.');
}

function windows() {
  const programs = path.join(process.env.APPDATA, 'Microsoft', 'Windows', 'Start Menu', 'Programs');
  const target = path.join(programs, 'WikiRand.lnk');
  if (uninstall) {
    fs.rmSync(target, { force: true });
    console.log('Removed', target);
    return;
  }
  const q = (s) => `'${String(s).replace(/'/g, "''")}'`; // PowerShell single-quoted string
  const script = [
    `$s = (New-Object -ComObject WScript.Shell).CreateShortcut(${q(target)})`,
    `$s.TargetPath = ${q(electronBinary())}`,
    `$s.Arguments = ${q(`"${root}"`)}`,
    `$s.WorkingDirectory = ${q(root)}`,
    `$s.IconLocation = ${q(path.join(root, 'assets', 'icon.ico'))}`,
    `$s.Description = 'Random Wikipedia article widget'`,
    '$s.Save()',
  ].join('; ');
  execFileSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', script], { stdio: 'inherit' });
  console.log('Installed Start Menu shortcut:', target);
  console.log('Search for "WikiRand" in the Start menu.');
}

if (process.platform === 'linux') linux();
else if (process.platform === 'win32') windows();
else console.log('Not supported on this OS. Run "npm start", and use "Launch at login" in the widget settings.');

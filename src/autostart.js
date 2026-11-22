'use strict';
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { app } = require('electron');
const desktopEntry = require('./desktop-entry');

const LINUX_FILE = path.join(os.homedir(), '.config', 'autostart', 'wikirand.desktop');

// Command line that relaunches this exact app (works both from source and packaged).
function launchArgs() {
  if (process.env.APPIMAGE) return [process.env.APPIMAGE];
  const args = [process.execPath];
  if (!app.isPackaged) args.push(app.getAppPath());
  if (process.platform === 'linux') args.push('--ozone-platform=x11');
  return args;
}

function set(enabled) {
  if (process.platform === 'linux') {
    if (enabled) {
      fs.mkdirSync(path.dirname(LINUX_FILE), { recursive: true });
      fs.writeFileSync(LINUX_FILE, desktopEntry.build({
        args: launchArgs(),
        icon: path.join(__dirname, '..', 'assets', 'icon.png'),
        autostart: true,
      }));
    } else {
      fs.rmSync(LINUX_FILE, { force: true });
    }
    return;
  }
  app.setLoginItemSettings({
    openAtLogin: enabled,
    path: process.execPath,
    args: app.isPackaged ? [] : [app.getAppPath()],
  });
}

module.exports = { set, launchArgs };

'use strict';
const path = require('node:path');
const { app, BrowserWindow, Tray, Menu, ipcMain, shell, nativeImage, screen } = require('electron');
const settings = require('./settings');
const autostart = require('./autostart');
const wiki = require('./wiki');

// Under GNOME/KDE Wayland, apps can't keep themselves on top or choose their own position.
// Running through XWayland makes the widget behave like a widget. (`npm start` also passes this.)
if (process.platform === 'linux') app.commandLine.appendSwitch('ozone-platform', 'x11');

app.setName('WikiRand');

const ASSETS = path.join(__dirname, '..', 'assets');
const DEFAULT_SIZE = { width: 380, height: 520 };

let win = null;
let tray = null;
let quitting = false;
let paused = false;

function onScreen(b) {
  return screen.getAllDisplays().some(({ workArea: a }) =>
    b.x < a.x + a.width - 40 && b.x + b.width > a.x + 40 &&
    b.y < a.y + a.height - 40 && b.y + b.height > a.y);
}

function initialBounds() {
  const saved = settings.get().bounds;
  if (saved && onScreen(saved)) return saved;
  const { workArea } = screen.getPrimaryDisplay();
  return {
    ...DEFAULT_SIZE,
    x: workArea.x + workArea.width - DEFAULT_SIZE.width - 24,
    y: workArea.y + 24,
  };
}

function applyWindowSettings(s) {
  if (!win) return;
  win.setAlwaysOnTop(s.alwaysOnTop, 'floating');
  win.setVisibleOnAllWorkspaces(s.allWorkspaces);
  win.setOpacity(s.opacity);
}

function createWindow() {
  const s = settings.get();
  win = new BrowserWindow({
    ...initialBounds(),
    minWidth: 300,
    minHeight: 380,
    frame: false,
    transparent: true,
    backgroundColor: '#00000000',
    hasShadow: false,
    resizable: true,
    maximizable: false,
    fullscreenable: false,
    skipTaskbar: true,
    // On Linux, skipTaskbar is not honoured; a "utility" window stays out of the dock and Alt-Tab.
    ...(process.platform === 'linux' ? { type: 'utility' } : {}),
    show: false,
    title: 'WikiRand',
    icon: path.join(ASSETS, process.platform === 'win32' ? 'icon.ico' : 'icon-256.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      sandbox: true,
      nodeIntegration: false,
      spellcheck: false,
    },
  });
  applyWindowSettings(s);
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  win.once('ready-to-show', () => {
    win.show();
    applyWindowSettings(settings.get());
  });

  // Closing just tucks the widget into the tray.
  win.on('close', (e) => {
    if (!quitting) { e.preventDefault(); win.hide(); }
  });
  win.on('show', () => { win.webContents.send('visibility', true); buildTrayMenu(); });
  win.on('hide', () => { win.webContents.send('visibility', false); buildTrayMenu(); });

  let saveTimer;
  const saveBounds = () => {
    clearTimeout(saveTimer);
    saveTimer = setTimeout(() => { if (win && !win.isDestroyed()) settings.set({ bounds: win.getBounds() }); }, 400);
  };
  win.on('moved', saveBounds);
  win.on('resized', saveBounds);

  // Never navigate inside the widget; open links in the user's browser instead.
  win.webContents.setWindowOpenHandler(({ url }) => { openExternal(url); return { action: 'deny' }; });
  win.webContents.on('will-navigate', (e) => e.preventDefault());
}

function openExternal(url) {
  try {
    const u = new URL(url);
    if (u.protocol === 'https:' && (u.hostname.endsWith('.wikipedia.org') || u.hostname.endsWith('.wikimedia.org'))) {
      shell.openExternal(u.href);
    }
  } catch { /* ignore malformed URLs */ }
}

function toggleWindow(show = !win.isVisible()) {
  if (show) { win.show(); win.focus(); } else win.hide();
}

function updateSettings(patch) {
  const before = settings.get();
  const s = settings.set(patch);
  if (s.autostart !== before.autostart) {
    try { autostart.set(s.autostart); } catch (err) { console.error('autostart:', err); }
  }
  applyWindowSettings(s);
  win?.webContents.send('settings:changed', s);
  buildTrayMenu();
  return s;
}

function buildTrayMenu() {
  if (!tray) return;
  const s = settings.get();
  const send = (cmd) => () => { if (!win.isVisible()) toggleWindow(true); win.webContents.send('cmd', cmd); };
  tray.setContextMenu(Menu.buildFromTemplate([
    { label: win?.isVisible() ? 'Hide widget' : 'Show widget', click: () => toggleWindow() },
    { label: 'New random article', click: send('next') },
    { type: 'separator' },
    { label: 'Pause auto-refresh', type: 'checkbox', checked: paused, click: () => win.webContents.send('cmd', 'toggle-pause') },
    { label: 'Always on top', type: 'checkbox', checked: s.alwaysOnTop, click: (i) => updateSettings({ alwaysOnTop: i.checked }) },
    { label: 'Settings…', click: send('settings') },
    { label: 'Reset position', click: () => { settings.set({ bounds: null }); win.setBounds(initialBounds()); toggleWindow(true); } },
    { type: 'separator' },
    { label: 'Quit WikiRand', click: () => { quitting = true; app.quit(); } },
  ]));
}

function createTray() {
  const img = nativeImage.createFromPath(path.join(ASSETS, process.platform === 'win32' ? 'icon.ico' : 'tray.png'));
  tray = new Tray(img);
  tray.setToolTip('WikiRand');
  tray.on('click', () => toggleWindow()); // Windows/macOS; Linux AppIndicator only shows the menu
  buildTrayMenu();
}

function registerIpc() {
  ipcMain.handle('wiki:random', (_e, lang, topics) => wiki.random(lang, topics));
  ipcMain.handle('settings:get', () => settings.get());
  ipcMain.handle('settings:set', (_e, patch) => {
    const allowed = ['lang', 'intervalMin', 'alwaysOnTop', 'allWorkspaces', 'autostart', 'pauseOnHover', 'showImage', 'theme', 'opacity', 'topics', 'topicsEnabled'];
    const clean = Object.fromEntries(Object.entries(patch ?? {}).filter(([k]) => allowed.includes(k)));
    return updateSettings(clean);
  });
  ipcMain.handle('open-external', (_e, url) => openExternal(url));
  ipcMain.on('window:hide', () => win?.hide());
  ipcMain.on('state:paused', (_e, p) => { paused = Boolean(p); buildTrayMenu(); });
}

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => win && toggleWindow(true));
  app.on('before-quit', () => { quitting = true; });
  app.on('window-all-closed', () => { /* stay alive in the tray */ });
  app.whenReady().then(() => {
    settings.get();
    registerIpc();
    createWindow();
    createTray();
  });
}

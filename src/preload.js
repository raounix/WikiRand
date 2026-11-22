'use strict';
const { contextBridge, ipcRenderer } = require('electron');

const EVENTS = new Set(['cmd', 'visibility', 'settings:changed']);

contextBridge.exposeInMainWorld('wikirand', {
  random: (lang, topics) => ipcRenderer.invoke('wiki:random', lang, topics),
  getSettings: () => ipcRenderer.invoke('settings:get'),
  setSettings: (patch) => ipcRenderer.invoke('settings:set', patch),
  open: (url) => ipcRenderer.invoke('open-external', url),
  hide: () => ipcRenderer.send('window:hide'),
  reportPaused: (paused) => ipcRenderer.send('state:paused', paused),
  on(channel, cb) {
    if (!EVENTS.has(channel)) return () => {};
    const handler = (_e, ...args) => cb(...args);
    ipcRenderer.on(channel, handler);
    return () => ipcRenderer.removeListener(channel, handler);
  },
});

const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('skadi', {
  snapshot: () => ipcRenderer.invoke('profile:snapshot'),
  save: settings => ipcRenderer.invoke('profile:save', settings),
  pick: () => ipcRenderer.invoke('profile:pick'),
  pickClient: () => ipcRenderer.invoke('profile:pick-client'),
  folder: () => ipcRenderer.invoke('profile:folder'),
  launch: () => ipcRenderer.invoke('game:launch'),
  log: () => ipcRenderer.invoke('game:log'),
  logFolder: () => ipcRenderer.invoke('game:log-folder'),
  windowControl: action => ipcRenderer.invoke('window:control', action),
  onRun: listener => { ipcRenderer.on('game:state', (_event, state) => listener(state)); },
  onMaximize: listener => { ipcRenderer.on('window:maximized', (_event, state) => listener(state)); }
});

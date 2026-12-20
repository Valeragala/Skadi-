const { app, BrowserWindow, dialog, ipcMain, Menu, shell } = require('electron');
const { spawn } = require('node:child_process');
const { randomUUID } = require('node:crypto');
const fs = require('node:fs/promises');
const path = require('node:path');
const { pathToFileURL } = require('node:url');
const {
  PROFILE, DEFAULT_SETTINGS, MAX_MEMORY, readJson, validateSettings, inspectProfile, prepareLaunch
} = require('./minecraft.cjs');

const page = path.join(__dirname, 'ui', 'index.html');
const pageUrl = pathToFileURL(page).href;
const file = name => path.join(app.getPath('userData'), name);
const clientCandidates = [
  path.join(process.resourcesPath, 'client', 'Skadi-Recod-4.jar'),
  path.join(__dirname, '..', 'build', 'libs', 'Skadi-Recod-4.jar')
];
let window;
let runningChild;
let run = { state: 'idle' };

function send(channel, value) {
  if (window && !window.isDestroyed()) window.webContents.send(channel, value);
}

function updateRun(state, detail = '') {
  run = { state, detail };
  send('game:state', run);
}

async function getSettings() {
  try {
    return validateSettings(await readJson(file('settings.json')));
  } catch {
    return DEFAULT_SETTINGS;
  }
}

async function writeSettings(settings) {
  const temporary = file(`settings-${randomUUID()}.tmp`);
  try {
    await fs.writeFile(temporary, JSON.stringify(settings, null, 2) + '\n', 'utf8');
    await fs.rename(temporary, file('settings.json'));
  } finally {
    await fs.rm(temporary, { force: true });
  }
}

async function getSnapshot() {
  const settings = await getSettings();
  let profile;
  try {
    const installed = await inspectProfile(settings, clientCandidates);
    profile = { ready: true, loader: installed.loader, client: path.basename(installed.client.file) };
  } catch (error) {
    profile = { ready: false, problem: error.message };
  }
  return { settings, profile, run, maxMemory: MAX_MEMORY, version: app.getVersion() };
}

async function readLaunchLog() {
  let handle;
  try {
    handle = await fs.open(file('game.log'), 'r');
    const { size } = await handle.stat();
    const buffer = Buffer.alloc(Math.min(size, 65536));
    const start = size - buffer.length;
    const { bytesRead } = await handle.read(buffer, 0, buffer.length, start);
    const contents = buffer.subarray(0, bytesRead).toString('utf8');
    return start ? contents.slice(contents.indexOf('\n') + 1) : contents;
  } catch (error) {
    if (error.code !== 'ENOENT') throw error;
    return '';
  } finally {
    await handle?.close();
  }
}

async function openLocal(target) {
  const result = await shell.openPath(target);
  if (result) throw new Error('Не вдалося відкрити шлях у Провіднику.');
}

async function restoreRunningState() {
  if (runningChild || run.state === 'starting') return;
  try {
    const { pid } = await readJson(file('game-process.json'));
    if (!Number.isInteger(pid) || pid <= 0) throw new Error('Invalid PID');
    process.kill(pid, 0);
    if (run.state !== 'running') updateRun('running');
  } catch {
    if (run.state === 'running') updateRun('idle');
  }
}

async function launchGame() {
  await restoreRunningState();
  if (run.state === 'starting' || run.state === 'running') return;
  updateRun('starting');
  let log;
  try {
    const settings = await getSettings();
    const profile = await inspectProfile(settings, clientCandidates);
    const launch = await prepareLaunch(settings, profile, app.getPath('userData'));
    log = await fs.open(file('game.log'), 'w');
    await log.write(`[Skadi Recode] ${new Date().toISOString()} · Minecraft 26.2 · Fabric ${profile.loader}\n`);
    await log.write(`[Skadi Recode] ${path.basename(profile.client.file)}\n`);

    const child = spawn(launch.java, launch.args, {
      cwd: launch.gameDirectory, stdio: ['ignore', log.fd, log.fd], windowsHide: true, detached: true
    });
    runningChild = child;
    let tracker;
    child.once('spawn', () => {
      updateRun('running');
      tracker = fs.writeFile(file('game-process.json'), JSON.stringify({ pid: child.pid })).catch(() => {});
    });
    child.once('error', () => {
      runningChild = undefined;
      updateRun('error', 'Не вдалося запустити Java. Перевір runtime у папці Minecraft.');
    });
    child.once('exit', code => {
      runningChild = undefined;
      tracker?.then(() => fs.rm(file('game-process.json'), { force: true })).catch(() => {});
      if (code === 0) updateRun('idle', 'Гру закрито.');
      else updateRun('error', `Гра завершилася з кодом ${code ?? 'невідомо'}. Відкрий журнал запуску.`);
    });
    child.unref();
  } catch (error) {
    updateRun('error', error.code ? 'Не вдалося підготувати запуск. Перевір Java та доступ до файлів гри.' : error.message);
  } finally {
    await log?.close();
  }
}

function register(channel, handler) {
  ipcMain.handle(channel, async (event, argument) => {
    if (event.sender !== window?.webContents || event.senderFrame?.url !== pageUrl) {
      return { ok: false, error: 'Дія недоступна.' };
    }
    try {
      return { ok: true, value: await handler(argument) };
    } catch (error) {
      return { ok: false, error: error.message };
    }
  });
}

function createWindow() {
  window = new BrowserWindow({
    width: 1280, height: 800, minWidth: 730, minHeight: 560,
    title: 'Skadi Recode Launcher', frame: false, show: false, backgroundColor: '#0a101a',
    icon: path.join(__dirname, 'ui', 'assets', 'skadi.ico'),
    webPreferences: { preload: path.join(__dirname, 'preload.cjs'), sandbox: true, contextIsolation: true }
  });
  window.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  window.webContents.on('will-navigate', event => event.preventDefault());
  window.webContents.session.setPermissionRequestHandler((_contents, _permission, callback) => callback(false));
  window.once('ready-to-show', () => window.show());
  window.on('maximize', () => send('window:maximized', true));
  window.on('unmaximize', () => send('window:maximized', false));
  window.loadFile(page);
}

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (window?.isMinimized()) window.restore();
    window?.focus();
  });
  app.whenReady().then(async () => {
    Menu.setApplicationMenu(null);
    await fs.mkdir(app.getPath('userData'), { recursive: true });
    await restoreRunningState();
    setInterval(restoreRunningState, 2500).unref();
    register('profile:snapshot', getSnapshot);
    register('profile:save', async input => {
      await writeSettings(validateSettings(input));
      return getSnapshot();
    });
    register('profile:pick', async () => {
      const { root } = await getSettings();
      const result = await dialog.showOpenDialog(window, {
        title: 'Вибери папку Minecraft', defaultPath: root, properties: ['openDirectory']
      });
      return result.canceled ? null : result.filePaths[0];
    });
    register('profile:pick-client', async () => {
      const result = await dialog.showOpenDialog(window, {
        title: 'Вибери клієнт Skadi Recode', properties: ['openFile'],
        filters: [{ name: 'Fabric JAR', extensions: ['jar'] }]
      });
      return result.canceled ? null : result.filePaths[0];
    });
    register('profile:folder', async () => {
      const { root } = await getSettings();
      await openLocal(path.join(root, 'versions', PROFILE));
    });
    register('game:launch', launchGame);
    register('game:log', readLaunchLog);
    register('game:log-folder', () => openLocal(app.getPath('userData')));
    register('window:control', action => {
      if (action === 'minimize') window.minimize();
      if (action === 'maximize') window.isMaximized() ? window.unmaximize() : window.maximize();
      if (action === 'close') window.close();
    });
    createWindow();
  });
  app.on('window-all-closed', () => app.quit());
}

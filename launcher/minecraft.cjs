const { createHash } = require('node:crypto');
const { execFile } = require('node:child_process');
const fs = require('node:fs/promises');
const os = require('node:os');
const path = require('node:path');
const { promisify } = require('node:util');
const yauzl = require('yauzl');

const exec = promisify(execFile);
const PROFILE = 'Skadi';
const DEFAULT_ROOT = path.join(process.env.APPDATA || os.homedir(), '.minecraft');
const USERNAME = /^[A-Za-z0-9_]{3,16}$/;
const MAX_MEMORY = Math.min(24, Math.max(2, Math.floor(os.totalmem() / 2 ** 30) - 2));
const DEFAULT_SETTINGS = { root: DEFAULT_ROOT, username: 'Player', memory: Math.min(4, MAX_MEMORY), client: '' };

async function readJson(file) {
  return JSON.parse((await fs.readFile(file, 'utf8')).replace(/^\uFEFF/, ''));
}

async function exists(file) {
  return fs.access(file).then(() => true, () => false);
}

function validateSettings(settings) {
  const root = typeof settings?.root === 'string' ? settings.root.trim() : '';
  const username = typeof settings?.username === 'string' ? settings.username.trim() : '';
  const client = typeof settings?.client === 'string' ? settings.client.trim() : '';
  const memory = settings?.memory;
  if (!path.isAbsolute(root)) throw new Error('Вибери папку Minecraft з установленим профілем Skadi.');
  if (!USERNAME.test(username)) throw new Error('Введи нік із 3–16 латинських літер, цифр або символів _.');
  if (!Number.isInteger(memory) || memory < 2 || memory > MAX_MEMORY) {
    throw new Error(`Вибери від 2 до ${MAX_MEMORY} ГБ оперативної пам’яті.`);
  }
  if (client && (!path.isAbsolute(client) || path.extname(client).toLowerCase() !== '.jar' || client.includes(';'))) {
    throw new Error('Вибери файл клієнта Skadi Recode у форматі JAR.');
  }
  return { root: path.normalize(root), username, memory, client: client ? path.normalize(client) : '' };
}

function inside(directory, relative) {
  const file = path.resolve(directory, relative);
  const remainder = path.relative(directory, file);
  if (!remainder || remainder === '..' || remainder.startsWith(`..${path.sep}`) || path.isAbsolute(remainder)) {
    throw new Error('У профілі знайдено некоректний шлях до файлу.');
  }
  return file;
}

function coordinatePath(name) {
  const [group, artifact, version, classifier] = name.split(':');
  if (!version) throw new Error(`Некоректна бібліотека в профілі: ${name}.`);
  return path.join(...group.split('.'), artifact, version, `${artifact}-${version}${classifier ? `-${classifier}` : ''}.jar`);
}

function applies(rules) {
  if (!rules?.length) return true;
  let allowed = false;
  for (const rule of rules) {
    const platform = rule.os || {};
    if (platform.name && platform.name !== 'windows') continue;
    if (platform.arch && !['x86_64', 'amd64', 'x64'].includes(platform.arch)) continue;
    if (platform.version && !new RegExp(platform.version).test(os.release())) continue;
    if (Object.values(rule.features || {}).some(Boolean)) continue;
    allowed = rule.action === 'allow';
  }
  return allowed;
}

function expandArguments(entries, values) {
  return entries.flatMap(item => {
    if (typeof item === 'string') return [item];
    if (!applies(item.rules)) return [];
    const argumentsList = item.values ?? item.value;
    return Array.isArray(argumentsList) ? argumentsList : [argumentsList];
  }).map(argument => argument.replace(/\$\{([^}]+)\}/g, (_, name) => {
    if (!Object.hasOwn(values, name)) throw new Error(`Невідомий параметр профілю: ${name}.`);
    return values[name];
  }));
}

async function isSkadiJar(file) {
  let zip;
  let hasEntrypoint = false;
  let hasManifest = false;
  try {
    zip = await yauzl.openPromise(file, { autoClose: false });
    for await (const entry of zip.eachEntry()) {
      if (entry.fileName === 'dev/dimasik/Dimasik.class') hasEntrypoint = true;
      if (entry.fileName === 'fabric.mod.json') {
        if (entry.uncompressedSize > 256 * 1024) return false;
        const stream = await zip.openReadStreamPromise(entry);
        const chunks = [];
        for await (const chunk of stream) chunks.push(chunk);
        const metadata = JSON.parse(Buffer.concat(chunks).toString('utf8'));
        if (metadata.id !== 'dimasik') return false;
        hasManifest = true;
      }
      if (hasEntrypoint && hasManifest) return true;
    }
  } catch {
    return false;
  } finally {
    zip?.close();
  }
  return false;
}

async function listJars(directory) {
  let entries;
  try {
    entries = await fs.readdir(directory, { withFileTypes: true });
  } catch (error) {
    if (error.code === 'ENOENT') return [];
    throw error;
  }
  return entries.filter(entry => !entry.isDirectory() && !entry.name.startsWith('.') && /\.jar$/i.test(entry.name))
    .map(entry => path.join(directory, entry.name));
}

async function locateClient(directory, selectedClient, clientCandidates) {
  const jars = await listJars(path.join(directory, 'mods'));
  const types = await Promise.all(jars.map(isSkadiJar));
  const installed = jars.filter((_file, index) => types[index]);
  let client = selectedClient;
  if (selectedClient) {
    if (!await isSkadiJar(client)) throw new Error('Вибраний JAR не містить клієнта Skadi Recode.');
  } else {
    for (const file of clientCandidates) {
      if (!await isSkadiJar(file)) continue;
      client = file;
      break;
    }
  }
  client ||= installed[0];
  if (!client) throw new Error('Клієнт Skadi Recode не знайдено. Вибери JAR у налаштуваннях.');
  const otherMods = jars.filter((_file, index) => !types[index]);
  return { file: client, keepModsFolder: installed.length === 1 && client === installed[0], otherMods };
}

async function inspectProfile({ root, client: selectedClient }, clientCandidates = []) {
  const directory = path.join(root, 'versions', PROFILE);
  const manifest = path.join(directory, `${PROFILE}.json`);
  let metadata;
  try {
    metadata = await readJson(manifest);
  } catch (error) {
    if (error.code === 'ENOENT') throw new Error('Профіль Skadi не знайдено. Вибери папку Minecraft у налаштуваннях.');
    throw new Error('Не вдалося прочитати Skadi.json. Перевір файли встановленого профілю.');
  }
  const loader = (metadata.libraries || []).find(library => library.name.startsWith('net.fabricmc:fabric-loader:'));
  if (!loader || metadata.mainClass !== 'net.fabricmc.loader.impl.launch.knot.KnotClient' ||
      !metadata.arguments?.jvm || !metadata.arguments?.game || metadata.javaVersion?.majorVersion !== 25) {
    throw new Error('Очікується повний профіль Skadi для Minecraft 26.2, Fabric і Java 25.');
  }
  const component = metadata.javaVersion.component || 'java-runtime-epsilon';
  const locations = [
    inside(path.join(root, 'runtime'), path.join(component, 'windows', component, 'bin', 'java.exe')),
    path.join(DEFAULT_ROOT, 'runtime', 'java-runtime-epsilon', 'windows', 'java-runtime-epsilon', 'bin', 'java.exe'),
    process.env.JAVA_HOME && path.join(process.env.JAVA_HOME, 'bin', 'java.exe')
  ].filter(Boolean);
  const java = (await Promise.all(locations.map(exists))).indexOf(true);
  const assets = path.join(root, 'assets');
  const libraryRoot = path.join(root, 'libraries');
  const jar = path.join(directory, `${PROFILE}.jar`);
  const index = metadata.assetIndex?.id || metadata.assets;
  if (!index || !await exists(inside(path.join(assets, 'indexes'), `${index}.json`))) {
    throw new Error('Бракує індексу ресурсів Minecraft. Перевір встановлення профілю Skadi.');
  }
  if (java === -1) throw new Error('Java 25 не знайдено. Перевір runtime у папці Minecraft або змінну JAVA_HOME.');
  if (!await exists(jar)) throw new Error('Бракує Skadi.jar у папці профілю.');

  const jars = metadata.libraries.filter(library => applies(library.rules) &&
    !/natives-windows-(arm64|x86)$/.test(library.name))
    .map(library => {
      const relative = library.artifact?.path || library.downloads?.artifact?.path || coordinatePath(library.name);
      return inside(libraryRoot, relative.replace(/^libraries[/\\]/, ''));
    });

  const missing = (await Promise.all(jars.map(exists))).indexOf(false);
  if (missing >= 0) throw new Error(`Бракує бібліотеки ${path.basename(jars[missing])}. Перевір встановлення профілю.`);
  const client = await locateClient(directory, selectedClient, clientCandidates);
  return {
    metadata, directory, assets, index, libraryRoot, java: locations[java], client,
    classpath: [...new Set(jars), jar].join(path.delimiter),
    loader: loader.name.split(':').at(-1)
  };
}

function offlineUuid(username) {
  const bytes = createHash('md5').update(`OfflinePlayer:${username}`).digest();
  bytes[6] = (bytes[6] & 0x0f) | 0x30;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  return bytes.toString('hex');
}

async function prepareLaunch(settings, profile, launcherDirectory) {
  const { metadata, assets, java, index, classpath, libraryRoot, directory: gameDirectory, client } = profile;
  const version = await exec(java, ['-version'], { windowsHide: true, timeout: 8000 });
  if (!/version "25(?:[."+\-]|$)/.test(version.stderr + version.stdout)) {
    throw new Error('Для Skadi Recode потрібна Java 25. Перевір runtime або змінну JAVA_HOME.');
  }

  const values = {
    natives_directory: path.join(gameDirectory, 'natives'),
    launcher_name: 'SkadiRecode',
    launcher_version: '1.0.0',
    classpath, library_directory: libraryRoot, classpath_separator: path.delimiter,
    auth_player_name: settings.username,
    version_name: PROFILE,
    game_directory: gameDirectory,
    assets_root: assets,
    assets_index_name: index,
    auth_uuid: offlineUuid(settings.username),
    auth_access_token: '0',
    clientid: '',
    auth_xuid: '',
    user_type: 'legacy',
    version_type: metadata.type || 'release'
  };
  const jvm = expandArguments(metadata.arguments.jvm, values);
  if (!jvm.includes('-cp') && !jvm.includes('-classpath') && !jvm.includes('--class-path')) {
    jvm.push('-cp', classpath);
  }
  if (!client.keepModsFolder) {
    const modsDirectory = path.join(launcherDirectory, 'managed-mods');
    const modList = path.join(launcherDirectory, 'mods-list.txt');
    await fs.mkdir(modsDirectory, { recursive: true });
    await fs.writeFile(modList, [...client.otherMods, client.file].join('\n') + '\n', 'utf8');
    jvm.push(`-Dfabric.modsFolder=${modsDirectory}`, `-Dfabric.addMods=@${modList}`);
  }
  const game = expandArguments(metadata.arguments.game, values);
  const args = [
    '-Xms1G', `-Xmx${settings.memory}G`, '-Dfile.encoding=UTF-8',
    ...jvm.filter(argument => !/^-Xm[sx]/.test(argument)), metadata.mainClass, ...game
  ];
  await fs.mkdir(values.natives_directory, { recursive: true });
  return { java, gameDirectory, args };
}

module.exports = { PROFILE, DEFAULT_SETTINGS, MAX_MEMORY, readJson, validateSettings, inspectProfile, prepareLaunch };

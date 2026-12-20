const $ = selector => document.querySelector(selector);
const api = window.skadi;
const main = $('#main');
const form = $('#settings-form');
const play = $('#launch');
const log = $('#log');
const statusAction = $('#status-action');
const navigation = [...document.querySelectorAll('[data-page]')];
const screens = [...document.querySelectorAll('[data-view]')];
let activePage = 'home';
let snapshot;
let run = { state: 'idle' };
let logTimer;
let logPending = false;

function message(element, text, tone = 'success') {
  element.textContent = text;
  element.dataset.tone = tone;
  if (element === $('#feedback')) element.hidden = !text;
}

async function request(action, onSuccess) {
  try {
    const result = await action();
    if (!result.ok) throw new Error(result.error);
    onSuccess?.(result.value);
  } catch (error) {
    message($('#feedback'), error.message, 'error');
  }
}

function setStatus(state, label, action = null) {
  $('#status').dataset.state = state;
  $('#status-label').textContent = label;
  $('#status-label').title = label;
  statusAction.hidden = !action;
  if (action) {
    statusAction.querySelector('span').textContent = action.label;
    statusAction.dataset.target = action.target;
  }
}

function renderStatus() {
  const profile = snapshot?.profile;
  const openSettings = { label: 'Налаштування', target: 'settings' };
  const openLog = { label: 'Журнал', target: 'logs' };
  play.disabled = !profile?.ready || ['starting', 'running'].includes(run.state);
  $('#open-profile').disabled = !profile?.ready;
  $('#play-label').textContent = {
    starting: 'Запускаємо…', running: 'Гра запущена'
  }[run.state] || 'Запустити гру';

  if (run.state === 'starting') setStatus('starting', 'Готуємо запуск Skadi Recode…');
  else if (run.state === 'running') setStatus('running', 'Minecraft запущено', openLog);
  else if (!profile) setStatus('checking', 'Перевіряємо профіль…');
  else if (!profile.ready) setStatus('missing', profile.problem, openSettings);
  else if (run.state === 'error') setStatus('error', run.detail, openLog);
  else setStatus('ready', run.detail || 'Готово до запуску');
}

function renderSnapshot(state) {
  snapshot = state;
  run = state.run;
  $('#loader-value').textContent = state.profile.loader || '—';
  $('#runtime').textContent = state.profile.ready ? 'Java 25  /  x64' : '';
  $('#username-value').textContent = state.settings.username;
  $('#memory-value').textContent = `${state.settings.memory} ГБ`;
  $('#launcher-version').textContent = `v${state.version}`;
  renderStatus();
}

function fillForm() {
  if (!snapshot) return;
  $('#username').value = snapshot.settings.username;
  $('#root').value = snapshot.settings.root;
  $('#client').value = snapshot.settings.client;
  $('#client').placeholder = snapshot.profile.client || 'Автовибір';
  $('#memory').max = snapshot.maxMemory;
  $('#memory').value = snapshot.settings.memory;
  showMemory();
}

function showMemory() {
  const value = `${$('#memory').value} ГБ`;
  $('#memory-output').value = value;
  $('#memory').setAttribute('aria-valuetext', value);
}

function refreshLog() {
  if (logPending) return;
  logPending = true;
  request(api.log, contents => {
    const text = contents || 'Після запуску тут з’явиться вивід Java та Minecraft.';
    if (text === log.textContent) return;
    const follow = log.scrollHeight - log.scrollTop - log.clientHeight < 40;
    log.textContent = text;
    if (follow) log.scrollTop = log.scrollHeight;
  }).finally(() => { logPending = false; });
}

function showPage(page) {
  if (page === activePage) return;
  activePage = page;
  screens.forEach(screen => { screen.hidden = screen.dataset.view !== page; });
  navigation.forEach(button => {
    if (button.dataset.page === page) button.setAttribute('aria-current', 'page');
    else button.removeAttribute('aria-current');
  });
  main.scrollTop = 0;
  message($('#feedback'), '');
  clearInterval(logTimer);
  if (page === 'logs') {
    refreshLog();
    logTimer = setInterval(refreshLog, 1500);
  }
  screens.find(screen => screen.dataset.view === page)?.querySelector('h1')?.focus({ preventScroll: true });
}

if (api) {
  const update = () => request(api.snapshot, state => { renderSnapshot(state); fillForm(); });
  api.onRun(state => {
    run = state;
    renderStatus();
    if (activePage === 'logs') refreshLog();
  });
  api.onMaximize(maximized => {
    const button = $('[data-window="maximize"]');
    const label = maximized ? 'Відновити розмір' : 'Розгорнути';
    button.querySelector('use').setAttribute('href', maximized ? '#restore' : '#maximize');
    button.setAttribute('aria-label', label);
    button.title = label;
  });
  for (const button of document.querySelectorAll('[data-window]')) {
    button.addEventListener('click', () => request(() => api.windowControl(button.dataset.window)));
  }
  navigation.forEach(button => button.addEventListener('click', () => showPage(button.dataset.page)));
  document.querySelectorAll('[data-go]').forEach(button => button.addEventListener('click', () => showPage(button.dataset.go)));
  statusAction.addEventListener('click', () => showPage(statusAction.dataset.target));
  $('#memory').addEventListener('input', showMemory);
  $('#open-profile').addEventListener('click', () => request(api.folder));
  $('#open-logs').addEventListener('click', () => request(api.logFolder));
  $('#refresh-log').addEventListener('click', refreshLog);
  $('#browse').addEventListener('click', () => request(api.pick, choice => { if (choice) $('#root').value = choice; }));
  $('#browse-client').addEventListener('click', () => request(api.pickClient, choice => { if (choice) $('#client').value = choice; }));
  play.addEventListener('click', () => request(api.launch));
  form.addEventListener('input', () => message($('#form-message'), ''));
  form.addEventListener('submit', async event => {
    event.preventDefault();
    const save = $('#save');
    save.disabled = true;
    message($('#form-message'), '');
    try {
      const result = await api.save({
        username: $('#username').value, root: $('#root').value,
        memory: Number($('#memory').value), client: $('#client').value
      });
      if (!result.ok) throw new Error(result.error);
      renderSnapshot(result.value);
      fillForm();
      const problem = result.value.profile.problem;
      message($('#form-message'), problem || 'Налаштування збережено.', problem ? 'error' : 'success');
    } catch (error) {
      message($('#form-message'), error.message, 'error');
    } finally {
      save.disabled = false;
    }
  });
  update();
} else {
  setStatus('missing', 'Відкрий програму Skadi Recode Launcher.');
}

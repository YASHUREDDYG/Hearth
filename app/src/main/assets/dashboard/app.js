/**
 * HEARTH CLEAN-ROOM DASHBOARD INTERACTIVE SCRIPT
 * Implements Hearth PIN login, live telemetry, local database CRUD,
 * service availability, and the restricted Android diagnostic terminal.
 */

(function () {
  'use strict';

  // --------------------------------------------------------------------------
  // 1. STATE & AUTH MANAGEMENT
  // --------------------------------------------------------------------------
  const state = {
    theme: localStorage.getItem('hearth-theme') || 'light',
    activeView: 'home',
    sidebarExpanded: true,
    token: localStorage.getItem('hearth_session_token') || '',
    deviceIp: 'Unavailable',
    port: 8080,
    activeCollection: ''
  };

  // --------------------------------------------------------------------------
  // 2. SECURE FETCH WRAPPER (Auth Headers & 401 Handling)
  // --------------------------------------------------------------------------
  async function secureFetch(url, options = {}) {
    const defaultHeaders = {
      'Content-Type': 'application/json',
      'X-Requested-With': 'XMLHttpRequest'
    };

    if (state.token) {
      defaultHeaders['X-Hearth-Auth'] = state.token;
    }

    const mergedOptions = {
      ...options,
      headers: {
        ...defaultHeaders,
        ...options.headers
      }
    };

    try {
      const response = await fetch(url, mergedOptions);
      if ((response.status === 401 || response.status === 403) && !url.includes('/api/login')) {
        console.warn('[Hearth Auth] Session unauthorized or expired. Opening login overlay.');
        state.token = '';
        localStorage.removeItem('hearth_session_token');
        showLoginOverlay();
      }
      return response;
    } catch (error) {
      console.error('[Hearth Network] Fetch error:', error);
      throw error;
    }
  }

  async function refreshModels() {
    if (!state.token) return;
    try {
      const response = await secureFetch('/api/ai/models');
      if (!response.ok) return;
      const data = await response.json();
      const root = document.getElementById('ai-models');
      root.replaceChildren();
      for (const model of data.models) {
        const row = document.createElement('div');
        row.className = 'ai-model-row';
        const details = document.createElement('div');
        details.className = 'ai-model-details';
        const name = document.createElement('strong');
        name.textContent = model.name;
        const meta = document.createElement('span');
        const sizeMb = model.bytes ? Math.round(model.bytes / 1024 / 1024) : '—';
        meta.textContent = `${sizeMb} MB${model.installed ? ' · Installed on phone' : ' · Available to download'}`;
        details.append(name, meta);
        row.append(details);
        for (const action of ['select', 'download']) {
          const button = document.createElement('button');
          button.className = `button button-pill ${action === 'select' ? 'button-secondary' : 'button-primary'}`;
          button.textContent = action === 'select' ? (data.selected === model.id ? 'Selected' : 'Use model') : (model.installed ? 'Installed' : 'Download to phone');
          button.disabled = action === 'select' ? data.selected === model.id : model.installed || Boolean(data.downloading);
          button.onclick = async () => {
            button.disabled = true;
            try {
              const response = await secureFetch('/api/ai/models', {method:'POST', body:JSON.stringify({id:model.id, action})});
              const result = await response.json();
              if (!response.ok) throw new Error(result.error || 'Request failed');
              await refreshModels();
            } catch (error) { document.getElementById('ai-download-status').textContent = error.message; button.disabled = false; }
          };
          row.append(button);
        }
        root.append(row);
      }
      document.getElementById('ai-download-status').textContent = data.error ||
        (data.downloading ? 'Downloading ' + data.downloading + ' to phone: ' + Math.round((data.progress || 0) * 100) + '%' : 'Phone folder: ' + data.folder);
    } catch (error) {
      const status = document.getElementById('ai-download-status');
      if (status) status.textContent = 'Could not load model status. Check that the Hearth server is running.';
    }
  }
  setInterval(() => { if (state.activeView === 'ai') refreshModels(); }, 2000);
  const networkForm = document.getElementById('network-ai-form');
  let editingNetwork = false;
  networkForm?.addEventListener('input', () => { editingNetwork = true; });
  async function refreshNetworkAi() {
    if (editingNetwork) return;
    if (!state.token) return;
    try {
      const response = await secureFetch('/api/ai/network');
      const data = await response.json();
      if (editingNetwork || !response.ok) return;
      document.getElementById('network-ai-enabled').checked = Boolean(data.enabled);
      document.getElementById('network-ai-endpoint').value = data.endpoint || '';
      document.getElementById('network-ai-model').value = data.model || '';
      document.getElementById('network-ai-status').textContent = data.enabled ? 'Enabled' : 'Local AI mode';
      document.getElementById('internet-knowledge-enabled').checked = data.internetKnowledge !== false;
    } catch { /* retry when the AI view is opened again */ }
  }
  document.getElementById('network-ai-form')?.addEventListener('submit', async event => {
    event.preventDefault();
    const status = document.getElementById('network-ai-save-status');
    try {
      const response = await secureFetch('/api/ai/network', {method:'POST', body:JSON.stringify({
        enabled: document.getElementById('network-ai-enabled').checked,
        endpoint: document.getElementById('network-ai-endpoint').value,
        model: document.getElementById('network-ai-model').value,
        apiKey: document.getElementById('network-ai-key').value,
        internetKnowledge: document.getElementById('internet-knowledge-enabled').checked
      })});
      const result = await response.json();
      if (!response.ok) throw new Error(result.error || 'Could not save network AI settings');
      editingNetwork = false;
      await refreshNetworkAi();
      status.textContent = result.enabled ? 'Network AI enabled' : 'Local AI mode enabled';
      document.getElementById('network-ai-key').value = '';
    } catch (error) { status.textContent = error.message; }
  });
  setInterval(() => { if (state.activeView === 'ai') refreshNetworkAi(); }, 5000);
  window.secureFetch = secureFetch;
  async function changeWebsite(method) {
    const output = document.getElementById('site-status');
    const badge = document.getElementById('site-status-badge');
    try {
      const options = {method};
      if (method === 'PUT') options.body = JSON.stringify({html: document.getElementById('site-html').value});
      const response = await secureFetch('/api/website', options);
      const result = await response.json();
      output.textContent = result.error || result.status || 'Request failed';
      if (badge) {
        badge.textContent = result.running ? 'Sharing on LAN' : 'Not published';
        badge.classList.toggle('online', Boolean(result.running));
      }
      if (result.running) {
        const link = document.createElement('a');
        const url = new URL(location.origin);
        url.port = '8088';
        link.href = url.href;
        link.textContent = 'Open site';
        link.target = '_blank';
        link.rel = 'noopener';
        output.append(' ', link);
        const endpoint = document.getElementById('site-endpoint');
        if (endpoint) endpoint.textContent = `${url.origin}/`.replace(`:${url.port}`, ':8088');
      }
    } catch { output.textContent = 'Could not connect to Hearth.'; if (badge) badge.textContent = 'Connection error'; }
  }
  document.getElementById('website-form')?.addEventListener('submit', e => { e.preventDefault(); changeWebsite('PUT'); });
  document.getElementById('stop-site')?.addEventListener('click', () => changeWebsite('DELETE'));
  document.getElementById('local-chat-form')?.addEventListener('submit', async event => {
    event.preventDefault();
    const button = event.currentTarget.querySelector('button');
    const answer = document.getElementById('local-answer');
    button.disabled = true;
    answer.textContent = 'Generating…';
    try {
      const prompt = document.getElementById('local-prompt').value;
      const ask = async confirmed => {
        const response = await secureFetch('/api/ai/chat', {method: 'POST', body: JSON.stringify({prompt, confirmed})});
        return response.json();
      };
      let result = await ask();
      if (result.confirm) {
        if (!window.confirm(result.label + '?')) {
          answer.textContent = 'Cancelled. No changes made.';
          return;
        }
        result = await ask(result.confirm);
      }
      answer.textContent = result.answer || result.error || 'Request failed.';
    } catch { answer.textContent = 'Could not connect to Hearth.'; }
    finally {
      button.disabled = false;
      const answerStatus = document.getElementById('local-answer-status');
      if (answerStatus) answerStatus.textContent = answer.textContent ? 'Updated just now' : '';
    }
  });

  // --------------------------------------------------------------------------
  // 3. LOGIN & AUTHENTICATION OVERLAY
  // --------------------------------------------------------------------------
  const loginOverlay = document.getElementById('login-overlay');
  const loginForm = document.getElementById('login-form');
  const loginPinInput = document.getElementById('login-pin-input');
  const loginErrorMsg = document.getElementById('login-error-msg');
  const logoutBtn = document.getElementById('logout-btn');

  function showLoginOverlay() {
    if (loginOverlay) loginOverlay.classList.remove('hidden');
  }

  function hideLoginOverlay() {
    if (loginOverlay) loginOverlay.classList.add('hidden');
  }

  loginForm?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const pin = loginPinInput?.value.trim();
    if (!pin) return;

    if (loginErrorMsg) loginErrorMsg.classList.add('hidden');

    try {
      const res = await fetch('/api/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ pin: pin })
      });

      const data = await res.json();

      if (res.ok && data.success) {
        state.token = data.token;
        localStorage.setItem('hearth_session_token', data.token);

        hideLoginOverlay();
        loginPinInput.value = '';
        loadDashboardData();
      } else {
        if (loginErrorMsg) {
          loginErrorMsg.textContent = data.error || 'Invalid 6-Digit Session PIN. Check device screen.';
          loginErrorMsg.classList.remove('hidden');
        }
      }
    } catch (err) {
      if (loginErrorMsg) {
        loginErrorMsg.textContent = 'Connection error. Ensure Hearth server is running.';
        loginErrorMsg.classList.remove('hidden');
      }
    }
  });

  logoutBtn?.addEventListener('click', () => {
    localStorage.removeItem('hearth_session_token');
    editingNetwork = false;
    networkForm?.reset();
    state.token = '';
    showLoginOverlay();
  });

  // --------------------------------------------------------------------------
  // 4. NAVIGATION & VIEW SWITCHER
  // --------------------------------------------------------------------------
  const navLinks = document.querySelectorAll('.nav-link');
  const views = document.querySelectorAll('.view');
  const sidebarToggleBtn = document.getElementById('sidebar-toggle');
  const sidebar = document.getElementById('sidebar');

  function switchView(viewId) {
    state.activeView = viewId;
    if (viewId === 'ai') {
      refreshModels();
      refreshNetworkAi();
    }

    views.forEach(v => {
      if (v.id === viewId) {
        v.classList.add('active');
      } else {
        v.classList.remove('active');
      }
    });

    navLinks.forEach(link => {
      if (link.getAttribute('data-target') === viewId) {
        link.classList.add('active');
      } else {
        link.classList.remove('active');
      }
    });

    if (viewId === 'database') {
      fetchDbCollections();
    } else if (viewId === 'spaces') {
      fetchSpaces();
    }

    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  navLinks.forEach(link => {
    link.addEventListener('click', () => {
      const target = link.getAttribute('data-target');
      if (target) switchView(target);
    });
  });

  sidebarToggleBtn?.addEventListener('click', () => {
    state.sidebarExpanded = !state.sidebarExpanded;
    if (sidebar) {
      sidebar.style.display = state.sidebarExpanded ? 'flex' : 'none';
    }
  });

  // --------------------------------------------------------------------------
  // 5. THEME SWITCHER
  // --------------------------------------------------------------------------
  const themeToggleBtn = document.getElementById('theme-toggle');
  const iconSun = document.getElementById('theme-icon-sun');
  const iconMoon = document.getElementById('theme-icon-moon');

  function applyTheme(themeName) {
    state.theme = themeName;
    document.documentElement.setAttribute('data-theme', themeName);
    localStorage.setItem('hearth-theme', themeName);

    if (themeName === 'dark') {
      iconSun?.classList.add('hidden');
      iconMoon?.classList.remove('hidden');
    } else {
      iconSun?.classList.remove('hidden');
      iconMoon?.classList.add('hidden');
    }
  }

  function toggleTheme() {
    const nextTheme = state.theme === 'light' ? 'dark' : 'light';
    applyTheme(nextTheme);
  }

  themeToggleBtn?.addEventListener('click', toggleTheme);
  applyTheme(state.theme);

  // --------------------------------------------------------------------------
  // 6. REAL TELEMETRY DATA FETCHING (/api/status)
  // --------------------------------------------------------------------------
  async function fetchStatus() {
    try {
      const res = await secureFetch('/api/status');
      if (!res.ok) return;

      const data = await res.json();
      state.deviceIp = data.deviceIp || 'Unavailable';

      const batEl = document.getElementById('battery-value');
      const tempEl = document.getElementById('temp-value');
      const storageEl = document.getElementById('storage-value');
      const storageTotalEl = document.getElementById('storage-total');
      const ipEl = document.getElementById('ip-value');
      const pinEl = document.getElementById('pin-value');
      const headerUptime = document.getElementById('header-uptime');
      const sidebarIp = document.getElementById('sidebar-ip');
      const sidebarPin = document.getElementById('sidebar-pin');
      const sessionBadge = document.getElementById('session-badge');
      const connectionDot = document.getElementById('connection-banner-dot');
      const connectionTitle = document.getElementById('connection-banner-title');
      const connectionCopy = document.getElementById('connection-banner-copy');
      const connectionMeta = document.getElementById('connection-banner-meta');

      if (batEl) batEl.textContent = Number.isFinite(data.batteryLevel) && data.batteryLevel >= 0 ? `${data.batteryLevel}%` : 'Unavailable';
      if (tempEl) tempEl.textContent = Number.isFinite(data.temperatureCelsius) ? `${data.temperatureCelsius.toFixed(1)}°C` : 'Unavailable';

      const hasStorage = Number.isFinite(data.totalStorageBytes) && data.totalStorageBytes > 0 && Number.isFinite(data.usableStorageBytes);
      const usableGb = hasStorage ? (data.usableStorageBytes / (1024 * 1024 * 1024)).toFixed(1) : '--';
      const totalGb = hasStorage ? (data.totalStorageBytes / (1024 * 1024 * 1024)).toFixed(1) : '--';

      if (storageEl) storageEl.textContent = `${usableGb} GB`;
      if (storageTotalEl) storageTotalEl.textContent = `of ${totalGb} GB total`;

      if (ipEl) ipEl.textContent = data.deviceIp || 'Unavailable';
      if (pinEl) pinEl.textContent = 'PIN required at sign in';
      if (headerUptime) headerUptime.textContent = `Server: ${data.serverStatus || 'Unknown'}`;
      if (sessionBadge) {
        const running = data.serverStatus === 'RUNNING';
        sessionBadge.textContent = running ? 'Online' : 'Offline';
        sessionBadge.classList.toggle('success', running);
        connectionDot?.classList.toggle('online', running);
        if (connectionTitle) connectionTitle.textContent = running ? 'Hearth server is online' : 'Hearth server is stopped';
        if (connectionCopy) connectionCopy.textContent = running ? 'Live telemetry is connected to this authenticated phone session.' : 'Start the server in the Android app, then refresh this dashboard.';
        if (connectionMeta) connectionMeta.textContent = running ? 'Connected' : 'Offline';
      }

      if (sidebarIp) sidebarIp.textContent = `IP: ${data.deviceIp || 'Unavailable'}`;
      if (sidebarPin) sidebarPin.textContent = 'PIN: hidden';


      hideLoginOverlay();
    } catch (e) {
      console.warn('[Hearth Telemetry] Error polling status:', e);
      const connectionDot = document.getElementById('connection-banner-dot');
      const connectionTitle = document.getElementById('connection-banner-title');
      const connectionCopy = document.getElementById('connection-banner-copy');
      const connectionMeta = document.getElementById('connection-banner-meta');
      connectionDot?.classList.remove('online');
      if (connectionTitle) connectionTitle.textContent = 'Waiting for Hearth server';
      if (connectionCopy) connectionCopy.textContent = 'Start the server and sign in with the current six-digit PIN to load live values.';
      if (connectionMeta) connectionMeta.textContent = 'Waiting';
    }
  }

  // --------------------------------------------------------------------------
  // 7. HEARTH DATABASE FETCH & CRUD (/api/db/*)
  // --------------------------------------------------------------------------
  const dbCollectionsList = document.getElementById('db-collections-list');
  const dbDocumentsList = document.getElementById('db-documents-list');
  const dbActiveTitle = document.getElementById('db-active-collection-title');
  const dbDocCountBadge = document.getElementById('db-doc-count-badge');
  const dbInsertForm = document.getElementById('db-insert-form');
  const dbInputCollection = document.getElementById('db-input-collection');
  const dbInputJson = document.getElementById('db-input-json');
  const dbSnippetText = document.getElementById('db-snippet-text');
  const refreshDbBtn = document.getElementById('refresh-db-btn');

  async function fetchDbCollections() {
    try {
      const res = await secureFetch('/api/db');
      if (!res.ok) return;

      const data = await res.json();
      const collections = data.collections || [];
      const collectionCount = document.getElementById('db-collection-count');
      if (collectionCount) collectionCount.textContent = String(collections.length);

      if (dbCollectionsList) {
        dbCollectionsList.innerHTML = '';
        if (collections.length === 0) {
          dbCollectionsList.innerHTML = '<span style="color:#706E6B; font-size:13px;">No collections yet. Create one below.</span>';
        } else {
          collections.forEach(col => {
            const btn = document.createElement('button');
            btn.className = `db-col-btn ${col === state.activeCollection ? 'active' : ''}`;
            btn.type = 'button';
            const label = document.createElement('span');
            label.textContent = `📂 ${col}`;
            btn.appendChild(label);
            btn.addEventListener('click', () => {
              state.activeCollection = col;
              fetchDbCollections();
              fetchDbDocuments(col);
            });
            dbCollectionsList.appendChild(btn);
          });
        }
      }

      if (collections.length > 0 && !collections.includes(state.activeCollection)) {
        state.activeCollection = collections[0];
      }

      fetchDbDocuments(state.activeCollection);
    } catch (e) {
      const feedback = document.getElementById('db-feedback');
      if (feedback) feedback.textContent = 'Could not load collections.';
      console.error('[Hearth DB] Error fetching collections:', e);
    }
  }

  async function fetchDbDocuments(collectionName) {
    if (!collectionName) return;
    if (dbActiveTitle) dbActiveTitle.textContent = `Collection: '${collectionName}'`;
    if (dbInputCollection) dbInputCollection.value = collectionName;

    updateApiCodeSnippet(collectionName);

    try {
      const res = await secureFetch(`/api/db/${encodeURIComponent(collectionName)}`);
      if (!res.ok) return;

      const docs = await res.json();

      if (dbDocCountBadge) dbDocCountBadge.textContent = `${docs.length} Docs`;

      if (dbDocumentsList) {
        dbDocumentsList.innerHTML = '';
        if (!docs || docs.length === 0) {
          const emptyMessage = document.createElement('span');
          emptyMessage.style.cssText = 'color:#706E6B; font-size:13px;';
          emptyMessage.textContent = `No documents in '${collectionName}'. Use the form below to insert one.`;
          dbDocumentsList.appendChild(emptyMessage);
        } else {
          docs.forEach(doc => {
            const card = document.createElement('div');
            card.className = 'doc-card';

            const docId = doc.id || doc._id || 'unknown';
            const jsonStr = JSON.stringify(doc, null, 2);

            const header = document.createElement('div');
            header.style.cssText = 'display:flex; justify-content:space-between; align-items:center; margin-bottom:6px;';
            const idLabel = document.createElement('strong');
            idLabel.style.cssText = 'font-family:monospace; color:#C96442; font-size:12px;';
            idLabel.textContent = `ID: ${docId}`;
            const deleteButton = document.createElement('button');
            deleteButton.className = 'button button-pill button-secondary';
            deleteButton.style.cssText = 'padding:2px 8px; font-size:11px;';
            deleteButton.type = 'button';
            deleteButton.textContent = 'Delete';
            header.append(idLabel, deleteButton);
            const pre = document.createElement('pre');
            pre.style.cssText = 'margin:0; font-size:11px; font-family:monospace; white-space:pre-wrap; max-height:100px; overflow-y:auto; color:var(--text-primary);';
            pre.textContent = jsonStr;
            card.append(header, pre);

            deleteButton.addEventListener('click', () => {
              deleteDbDocument(collectionName, docId);
            });

            dbDocumentsList.appendChild(card);
          });
        }
      }
    } catch (e) {
      console.error(`[Hearth DB] Error fetching documents for ${collectionName}:`, e);
    }
  }

  async function deleteDbDocument(collectionName, docId) {
    try {
      const res = await secureFetch(`/api/db/${encodeURIComponent(collectionName)}/${encodeURIComponent(docId)}`, { method: 'DELETE' });
      if (res.ok) {
        fetchDbDocuments(collectionName);
        fetchDbCollections();
      }
    } catch (e) {
      console.error('[Hearth DB] Delete document error:', e);
    }
  }

  dbInsertForm?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const col = dbInputCollection?.value.trim();
    const jsonText = dbInputJson?.value.trim();

    if (!col || !jsonText) return;

    try {
      JSON.parse(jsonText);
    } catch (err) {
      alert('Invalid JSON format. Please ensure valid JSON structure.');
      return;
    }

    try {
      const res = await secureFetch(`/api/db/${encodeURIComponent(col)}`, {
        method: 'POST',
        body: jsonText
      });

      if (res.ok) {
        state.activeCollection = col;
        dbInputJson.value = '';
        const feedback = document.getElementById('db-feedback');
        if (feedback) feedback.textContent = 'Document added.';
        fetchDbCollections();
      } else {
        const feedback = document.getElementById('db-feedback');
        if (feedback) feedback.textContent = 'Could not add document.';
      }
    } catch (err) {
      const feedback = document.getElementById('db-feedback');
      if (feedback) feedback.textContent = 'Database request failed.';
      console.error('[Hearth DB] Insert document error:', err);
    }
  });

  refreshDbBtn?.addEventListener('click', () => {
    fetchDbCollections();
  });

  function updateApiCodeSnippet(col) {
    if (dbSnippetText) {
      dbSnippetText.textContent = `// Fetch Collection documents over REST
fetch('http://${state.deviceIp}:${state.port}/api/db/${col}', {
  headers: {
    'X-Hearth-Auth': 'YOUR_SESSION_TOKEN'
  }
})
  .then(res => res.json())
  .then(data => console.log('Hearth DB Docs:', data));`;
    }
  }

  // --------------------------------------------------------------------------
  // 8. REAL SPACES FETCHING (/api/spaces)
  // --------------------------------------------------------------------------
  async function fetchSpaces() {
    const container = document.getElementById('spaces-cards-container');
    if (!container) return;

    try {
      const res = await secureFetch('/api/spaces');
      if (!res.ok) return;

      const data = await res.json();
      const services = data.services || [];
      const summary = document.getElementById('spaces-summary');
      if (summary) summary.textContent = `${services.filter(s => s.isRunning).length} of ${services.length} services online`;

      container.innerHTML = '';
      services.forEach(svc => {
        const card = document.createElement('article');
        card.className = 'space-card';
        const isRunning = svc.isRunning;

        const header = document.createElement('div');
        header.className = 'space-header';
        const icon = document.createElement('span');
        icon.className = 'space-icon';
        icon.textContent = '🖥️';
        const status = document.createElement('span');
        status.className = `pill-badge ${isRunning ? 'success' : ''}`;
        status.textContent = isRunning ? 'RUNNING' : 'OFFLINE';
        header.append(icon, status);
        const title = document.createElement('h3');
        title.className = 'space-title';
        title.textContent = svc.name || 'Unnamed service';
        const meta = document.createElement('p');
        meta.className = 'space-meta';
        meta.textContent = svc.version ? `Version: ${svc.version}` : `Port: ${svc.port || 'Unavailable'}`;
        card.append(header, title, meta);
        container.appendChild(card);
      });
    } catch (e) {
      console.error('[Hearth Spaces] Error fetching spaces:', e);
    }
  }

  // --------------------------------------------------------------------------
  // 9. ANDROID HOST DIAGNOSTIC TERMINAL (/api/terminal/exec)
  // --------------------------------------------------------------------------
  const alpineForm = document.getElementById('alpine-term-form');
  const alpineInput = document.getElementById('alpine-term-input');
  const alpineOutput = document.getElementById('alpine-term-output');

  alpineForm?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const cmd = alpineInput?.value.trim();
    if (!cmd) return;

    const cmdLine = document.createElement('div');
    cmdLine.style.color = '#4CAF50';
    cmdLine.textContent = `hearth$ ${cmd}`;
    alpineOutput?.appendChild(cmdLine);

    alpineInput.value = '';

    try {
      const res = await secureFetch('/api/terminal/exec', {
        method: 'POST',
        body: JSON.stringify({ command: cmd })
      });

      const resLine = document.createElement('div');
      if (res.ok) {
        const data = await res.json();
        resLine.style.color = '#E0E0E0';
        resLine.style.whiteSpace = 'pre-wrap';
        resLine.textContent = data.output || data.stdout || '(no output)';
      } else {
        resLine.style.color = '#FF5252';
        resLine.textContent = `[Error ${res.status}] Failed to execute command`;
      }
      alpineOutput?.appendChild(resLine);
    } catch (err) {
      const errLine = document.createElement('div');
      errLine.style.color = '#FF5252';
      errLine.textContent = `[Network Error] Could not connect to terminal server.`;
      alpineOutput?.appendChild(errLine);
    }

    if (alpineOutput) alpineOutput.scrollTop = alpineOutput.scrollHeight;
  });

  // --------------------------------------------------------------------------
  // 10. INITIALIZATION & REFRESH LOOPS
  // --------------------------------------------------------------------------
  function downloadProjectConfig(text) {
    const url = URL.createObjectURL(new Blob([text], { type: 'application/json' }));
    const link = Object.assign(document.createElement('a'), { href: url, download: 'hearth-config.json' });
    document.body.appendChild(link); link.click(); link.remove(); URL.revokeObjectURL(url);
  }

  async function refreshProjects() {
    const list = document.getElementById('project-list');
    if (!list) return;
    const response = await secureFetch('/api/projects');
    if (!response?.ok) return;
    const projects = await response.json(); list.textContent = '';
    projects.forEach((project) => {
      const row = document.createElement('div'); row.style.cssText = 'display:flex;gap:10px;align-items:center;justify-content:space-between';
      const label = document.createElement('span'); label.textContent = `${project.name} · ${project.namespace}`;
      const rotate = document.createElement('button'); rotate.className = 'button button-pill button-secondary'; rotate.textContent = 'Download new key';
      rotate.onclick = async () => { const r = await secureFetch(`/api/projects/${encodeURIComponent(project.id)}/rotate`, { method: 'POST' }); if (r?.ok) downloadProjectConfig(await r.text()); };
      const remove = document.createElement('button'); remove.className = 'button button-pill button-secondary'; remove.textContent = 'Revoke';
      remove.onclick = async () => { if (confirm('Revoke this project key?')) { await secureFetch(`/api/projects/${encodeURIComponent(project.id)}`, { method: 'DELETE' }); refreshProjects(); } };
      row.append(label, rotate, remove); list.appendChild(row);
    });
  }

  const projectForm = document.getElementById('project-create-form');
  projectForm?.addEventListener('submit', async (event) => {
    event.preventDefault();
    const error = document.getElementById('project-error'); error?.classList.add('hidden');
    const body = { name: document.getElementById('project-name').value.trim(), namespace: document.getElementById('project-namespace').value.trim(), collections: document.getElementById('project-collections').value.split(',').map((v) => v.trim()).filter(Boolean) };
    const response = await secureFetch('/api/projects', { method: 'POST', body: JSON.stringify(body) });
    if (response?.ok) { downloadProjectConfig(await response.text()); projectForm.reset(); refreshProjects(); }
    else if (error) { error.textContent = 'Could not create project'; error.classList.remove('hidden'); }
  });

  function loadDashboardData() {
    fetchStatus();
    fetchDbCollections();
    fetchSpaces();
    refreshProjects();
  }

  document.getElementById('refresh-telemetry-btn')?.addEventListener('click', fetchStatus);

  // Initial check
  if (!state.token) {
    showLoginOverlay();
  } else {
    loadDashboardData();
  }

  // Periodic Telemetry Poll (every 4 seconds)
  setInterval(() => {
    if (!loginOverlay || loginOverlay.classList.contains('hidden')) {
      fetchStatus();
    }
  }, 4000);

  console.log('[Hearth Dashboard] Initialized interactive web dashboard with PIN authentication and REST DB.');

})();

/**
 * HEARTH CLEAN-ROOM DASHBOARD INTERACTIVE SCRIPT
 * Implements Web PIN Login (/api/login), Real-time Telemetry,
 * Firebase-Alternative REST Database Inspector (/api/db/*),
 * AI Chat Engine, and Interactive Shell Terminal.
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
    csrfToken: document.querySelector('meta[name="csrf-token"]')?.getAttribute('content') || 'default_csrf_token',
    token: localStorage.getItem('hearth_session_token') || '',
    pin: localStorage.getItem('hearth_session_pin') || '',
    deviceIp: '192.168.1.100',
    port: 8080,
    activeCollection: 'devices',
    gauges: {
      battery: { value: 78, waveOffset: 0 },
      storage: { value: 36, waveOffset: 0.5 }
    },
    pulseData: {
      cpu: Array(30).fill(18),
      memory: Array(30).fill(42)
    }
  };

  // --------------------------------------------------------------------------
  // 2. SECURE FETCH WRAPPER (Auth Headers & 401 Handling)
  // --------------------------------------------------------------------------
  async function secureFetch(url, options = {}) {
    const authHeaderValue = state.token || state.pin;
    const defaultHeaders = {
      'Content-Type': 'application/json',
      'X-CSRF-Token': state.csrfToken,
      'X-Requested-With': 'XMLHttpRequest'
    };

    if (authHeaderValue) {
      defaultHeaders['X-Hearth-Auth'] = authHeaderValue;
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
        showLoginOverlay();
      }
      return response;
    } catch (error) {
      console.error('[Hearth Network] Fetch error:', error);
      throw error;
    }
  }

  window.secureFetch = secureFetch;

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
        state.pin = data.pin || pin;
        localStorage.setItem('hearth_session_token', data.token);
        localStorage.setItem('hearth_session_pin', state.pin);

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
    localStorage.removeItem('hearth_session_pin');
    state.token = '';
    state.pin = '';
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
      state.deviceIp = data.deviceIp || state.deviceIp;
      state.pin = data.sessionPin || state.pin;

      const batEl = document.getElementById('battery-value');
      const tempEl = document.getElementById('temp-value');
      const storageEl = document.getElementById('storage-value');
      const storageTotalEl = document.getElementById('storage-total');
      const ipEl = document.getElementById('ip-value');
      const pinEl = document.getElementById('pin-value');
      const headerUptime = document.getElementById('header-uptime');
      const sidebarIp = document.getElementById('sidebar-ip');
      const sidebarPin = document.getElementById('sidebar-pin');

      if (batEl) batEl.textContent = `${data.batteryLevel}%`;
      if (tempEl) tempEl.textContent = `${data.temperatureCelsius.toFixed(1)}°C`;

      const usableGb = (data.usableStorageBytes / (1024 * 1024 * 1024)).toFixed(1);
      const totalGb = (data.totalStorageBytes / (1024 * 1024 * 1024)).toFixed(1);

      if (storageEl) storageEl.textContent = `${usableGb} GB`;
      if (storageTotalEl) storageTotalEl.textContent = `of ${totalGb} GB total`;

      if (ipEl) ipEl.textContent = data.deviceIp || '192.168.1.100';
      if (pinEl) pinEl.textContent = `Session PIN: ${data.sessionPin || '******'}`;
      if (headerUptime) headerUptime.textContent = `Server: ${data.serverStatus || 'RUNNING'}`;

      if (sidebarIp) sidebarIp.textContent = `IP: ${data.deviceIp || '192.168.1.100'}`;
      if (sidebarPin) sidebarPin.textContent = `PIN: ${data.sessionPin || '******'}`;

      state.gauges.battery.value = data.batteryLevel || 78;

      hideLoginOverlay();
    } catch (e) {
      console.warn('[Hearth Telemetry] Error polling status:', e);
    }
  }

  // --------------------------------------------------------------------------
  // 7. HEARTH REST DATABASE (FIREBASE ALT) FETCH & CRUD (/api/db/*)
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

      if (dbCollectionsList) {
        dbCollectionsList.innerHTML = '';
        if (collections.length === 0) {
          dbCollectionsList.innerHTML = '<span style="color:#706E6B; font-size:13px;">No collections yet. Create one below.</span>';
        } else {
          collections.forEach(col => {
            const btn = document.createElement('button');
            btn.className = `db-col-btn ${col === state.activeCollection ? 'active' : ''}`;
            btn.type = 'button';
            btn.innerHTML = `<span>📂 ${col}</span>`;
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
      console.error('[Hearth DB] Error fetching collections:', e);
    }
  }

  async function fetchDbDocuments(collectionName) {
    if (!collectionName) return;
    if (dbActiveTitle) dbActiveTitle.textContent = `Collection: '${collectionName}'`;
    if (dbInputCollection) dbInputCollection.value = collectionName;

    updateApiCodeSnippet(collectionName);

    try {
      const res = await secureFetch(`/api/db/${collectionName}`);
      if (!res.ok) return;

      const docs = await res.json();

      if (dbDocCountBadge) dbDocCountBadge.textContent = `${docs.length} Docs`;

      if (dbDocumentsList) {
        dbDocumentsList.innerHTML = '';
        if (!docs || docs.length === 0) {
          dbDocumentsList.innerHTML = `<span style="color:#706E6B; font-size:13px;">No documents in '${collectionName}'. Use the form below to insert one.</span>`;
        } else {
          docs.forEach(doc => {
            const card = document.createElement('div');
            card.className = 'doc-card';

            const docId = doc.id || doc._id || 'unknown';
            const jsonStr = JSON.stringify(doc, null, 2);

            card.innerHTML = `
              <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:6px;">
                <strong style="font-family:monospace; color:#C96442; font-size:12px;">ID: ${docId}</strong>
                <button class="button button-pill button-secondary delete-doc-btn" style="padding:2px 8px; font-size:11px;">Delete</button>
              </div>
              <pre style="margin:0; font-size:11px; font-family:monospace; white-space:pre-wrap; max-height:100px; overflow-y:auto; color:var(--text-primary);">${jsonStr}</pre>
            `;

            card.querySelector('.delete-doc-btn')?.addEventListener('click', () => {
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
      const res = await secureFetch(`/api/db/${collectionName}/${docId}`, { method: 'DELETE' });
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
      const res = await secureFetch(`/api/db/${col}`, {
        method: 'POST',
        body: jsonText
      });

      if (res.ok) {
        state.activeCollection = col;
        dbInputJson.value = '';
        fetchDbCollections();
      } else {
        alert('Failed to insert document.');
      }
    } catch (err) {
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
    'X-Hearth-Auth': '${state.pin || 'YOUR_SESSION_PIN'}'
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

      container.innerHTML = '';
      services.forEach(svc => {
        const card = document.createElement('article');
        card.className = 'space-card';
        const isRunning = svc.isRunning;

        card.innerHTML = `
          <div class="space-header">
            <span class="space-icon">🖥️</span>
            <span class="pill-badge ${isRunning ? 'success' : ''}">${isRunning ? 'RUNNING' : 'OFFLINE'}</span>
          </div>
          <h3 class="space-title">${svc.name}</h3>
          <p class="space-meta">${svc.version ? 'Version: ' + svc.version : 'Port: ' + (svc.port || 8080)}</p>
        `;
        container.appendChild(card);
      });
    } catch (e) {
      console.error('[Hearth Spaces] Error fetching spaces:', e);
    }
  }

  // --------------------------------------------------------------------------
  // 9. AI CHAT HANDLER (/api/ai/chat)
  // --------------------------------------------------------------------------
  const aiForm = document.getElementById('ai-chat-form');
  const aiInput = document.getElementById('ai-chat-input');
  const aiMessages = document.getElementById('ai-messages');

  aiForm?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const promptText = aiInput?.value.trim();
    if (!promptText) return;

    const userDiv = document.createElement('div');
    userDiv.className = 'ai-msg user';
    userDiv.style.cssText = 'background:#C96442; color:#FFFFFF; padding:12px; border-radius:12px; margin-bottom:10px; margin-left:20px;';
    userDiv.innerHTML = `<strong>You:</strong> <p>${escapeHtml(promptText)}</p>`;
    aiMessages?.appendChild(userDiv);

    aiInput.value = '';
    if (aiMessages) aiMessages.scrollTop = aiMessages.scrollHeight;

    const botDiv = document.createElement('div');
    botDiv.className = 'ai-msg assistant';
    botDiv.style.cssText = 'background:#FFFFFF; border:1px solid #E6E3D8; padding:12px; border-radius:12px; margin-bottom:10px;';
    botDiv.innerHTML = `<strong style="font-family:serif; color:#C96442;">Hearth AI Engine:</strong> <p>Thinking...</p>`;
    aiMessages?.appendChild(botDiv);

    try {
      const res = await secureFetch('/api/ai/chat', {
        method: 'POST',
        body: JSON.stringify({ prompt: promptText })
      });

      if (res.ok) {
        const data = await res.json();
        botDiv.innerHTML = `<strong style="font-family:serif; color:#C96442;">Hearth AI Engine:</strong> <p>${escapeHtml(data.response || 'No response')}</p>`;
      } else {
        botDiv.innerHTML = `<strong style="font-family:serif; color:#C96442;">Hearth AI Engine:</strong> <p>Error generating AI response.</p>`;
      }
    } catch (err) {
      botDiv.innerHTML = `<strong style="font-family:serif; color:#C96442;">Hearth AI Engine:</strong> <p>Network error connecting to Hearth AI.</p>`;
    }

    if (aiMessages) aiMessages.scrollTop = aiMessages.scrollHeight;
  });

  // --------------------------------------------------------------------------
  // 10. ALPINE CONSOLE TERMINAL HANDLER (/api/terminal/exec)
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
    cmdLine.textContent = `root@hearth-alpine:~# ${cmd}`;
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

  function escapeHtml(text) {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  // --------------------------------------------------------------------------
  // 11. INITIALIZATION & REFRESH LOOPS
  // --------------------------------------------------------------------------
  function loadDashboardData() {
    fetchStatus();
    fetchDbCollections();
    fetchSpaces();
  }

  document.getElementById('refresh-telemetry-btn')?.addEventListener('click', fetchStatus);

  // Initial check
  if (!state.token && !state.pin) {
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

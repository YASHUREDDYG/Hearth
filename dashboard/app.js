/**
 * HEARTH CLEAN-ROOM DASHBOARD INTERACTIVE SCRIPT
 * Implements Command Palette (Ctrl+K), Secure Fetch Wrapper with CSRF,
 * Liquid Wave Gauge Rendering, Live Pulse Telemetry Charts, and Command Terminal.
 */

(function () {
  'use strict';

  // --------------------------------------------------------------------------
  // 1. STATE & CONSTANTS
  // --------------------------------------------------------------------------
  const state = {
    theme: localStorage.getItem('hearth-theme') || 'light',
    activeView: 'home',
    sidebarExpanded: true,
    csrfToken: document.querySelector('meta[name="csrf-token"]')?.getAttribute('content') || 'default_csrf_token',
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
  // 2. SECURE FETCH WRAPPER (CSRF Token & Auth Headers)
  // --------------------------------------------------------------------------
  async function secureFetch(url, options = {}) {
    const defaultHeaders = {
      'Content-Type': 'application/json',
      'X-CSRF-Token': state.csrfToken,
      'X-Requested-With': 'XMLHttpRequest'
    };

    const mergedOptions = {
      ...options,
      headers: {
        ...defaultHeaders,
        ...options.headers
      }
    };

    try {
      const response = await fetch(url, mergedOptions);
      if (response.status === 401 || response.status === 403) {
        console.warn('[Hearth Security] Unauthorized or invalid CSRF token.');
      }
      return response;
    } catch (error) {
      console.error('[Hearth Security] Secure fetch error:', error);
      throw error;
    }
  }

  // Expose secureFetch globally for modules if needed
  window.secureFetch = secureFetch;

  // --------------------------------------------------------------------------
  // 3. COMMAND PALETTE (Ctrl+K / Cmd+K) & DIALOG CONTROLLER
  // --------------------------------------------------------------------------
  const cmdDialog = document.getElementById('command-palette-dialog');
  const paletteInput = document.getElementById('palette-input');
  const paletteResults = document.getElementById('palette-results');
  const cmdTriggerBtn = document.getElementById('cmd-palette-btn');

  function openCommandPalette() {
    if (cmdDialog && typeof cmdDialog.showModal === 'function') {
      cmdDialog.showModal();
      paletteInput.value = '';
      paletteInput.focus();
      filterPaletteItems('');
    }
  }

  function closeCommandPalette() {
    if (cmdDialog && typeof cmdDialog.close === 'function') {
      cmdDialog.close();
    }
  }

  // Keyboard Event Listener for Ctrl+K / Cmd+K
  document.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      if (cmdDialog?.open) {
        closeCommandPalette();
      } else {
        openCommandPalette();
      }
    } else if (e.key === 'Escape' && cmdDialog?.open) {
      closeCommandPalette();
    }
  });

  cmdTriggerBtn?.addEventListener('click', openCommandPalette);

  // Close palette when clicking backdrop
  cmdDialog?.addEventListener('click', (e) => {
    const rect = cmdDialog.getBoundingClientRect();
    const isInDialog = (
      rect.top <= e.clientY && e.clientY <= rect.bottom &&
      rect.left <= e.clientX && e.clientX <= rect.right
    );
    if (!isInDialog) {
      closeCommandPalette();
    }
  });

  // Filter Palette Items
  paletteInput?.addEventListener('input', (e) => {
    filterPaletteItems(e.target.value.toLowerCase().trim());
  });

  function filterPaletteItems(query) {
    const items = paletteResults?.querySelectorAll('.palette-item') || [];
    let hasMatch = false;

    items.forEach((item, index) => {
      const text = item.textContent?.toLowerCase() || '';
      if (!query || text.includes(query)) {
        item.classList.remove('hidden');
        if (!hasMatch) {
          item.classList.add('active');
          hasMatch = true;
        } else {
          item.classList.remove('active');
        }
      } else {
        item.classList.add('hidden');
        item.classList.remove('active');
      }
    });
  }

  // Execute Palette Action
  paletteResults?.addEventListener('click', (e) => {
    const item = e.target.closest('.palette-item');
    if (!item) return;

    const action = item.getAttribute('data-action');
    const target = item.getAttribute('data-target');

    closeCommandPalette();

    if (action === 'nav' && target) {
      switchView(target);
    } else if (action === 'theme') {
      toggleTheme();
    } else if (action === 'refresh') {
      refreshTelemetry();
    }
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

    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  navLinks.forEach(link => {
    link.addEventListener('click', (e) => {
      const target = link.getAttribute('data-target');
      if (target) switchView(target);
    });
  });

  // Sidebar Toggle
  sidebarToggleBtn?.addEventListener('click', () => {
    state.sidebarExpanded = !state.sidebarExpanded;
    if (sidebar) {
      sidebar.style.display = state.sidebarExpanded ? 'flex' : 'none';
    }
  });

  // --------------------------------------------------------------------------
  // 5. THEME SWITCHER (Warm Paper Light / Dark)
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
  // 6. LIQUID WAVE GAUGE CANVAS RENDERER (Matching HearthGauge)
  // --------------------------------------------------------------------------
  function drawLiquidGauge(canvasId, percentage, waveOffset, accentColor = '#C96442') {
    const canvas = document.getElementById(canvasId);
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const width = canvas.width;
    const height = canvas.height;
    const radius = width / 2 - 8;
    const centerX = width / 2;
    const centerY = height / 2;

    ctx.clearRect(0, 0, width, height);

    // 1. Draw Gauge Background Circle
    ctx.beginPath();
    ctx.arc(centerX, centerY, radius, 0, Math.PI * 2);
    ctx.fillStyle = state.theme === 'dark' ? '#2A2926' : '#F4F2EC';
    ctx.fill();
    ctx.lineWidth = 3;
    ctx.strokeStyle = state.theme === 'dark' ? '#383632' : '#E6E3D8';
    ctx.stroke();

    // 2. Clip Region inside Gauge Circle
    ctx.save();
    ctx.beginPath();
    ctx.arc(centerX, centerY, radius - 2, 0, Math.PI * 2);
    ctx.clip();

    // 3. Compute Water Height Level
    const fillPercent = Math.min(Math.max(percentage, 0), 100);
    const fillHeight = (fillPercent / 100) * (radius * 2);
    const waterY = centerY + radius - fillHeight;

    // 4. Draw Animated Sine Wave Liquid Fill
    ctx.beginPath();
    const waveAmplitude = 6;
    const waveFrequency = 0.04;

    ctx.moveTo(centerX - radius, height);

    for (let x = centerX - radius; x <= centerX + radius; x += 2) {
      const y = waterY + Math.sin((x + waveOffset * 50) * waveFrequency) * waveAmplitude;
      ctx.lineTo(x, y);
    }

    ctx.lineTo(centerX + radius, height);
    ctx.lineTo(centerX - radius, height);
    ctx.closePath();

    // Liquid Gradient Fill
    const gradient = ctx.createLinearGradient(0, waterY, 0, height);
    gradient.addColorStop(0, accentColor);
    gradient.addColorStop(1, state.theme === 'dark' ? '#B5573A' : '#E07A57');
    ctx.fillStyle = gradient;
    ctx.globalAlpha = 0.85;
    ctx.fill();
    ctx.restore();

    // 5. Center Text (Percentage Value)
    ctx.fillStyle = state.theme === 'dark' ? '#F5F3ED' : '#1F1E1D';
    ctx.font = '700 28px Inter, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(`${Math.round(percentage)}%`, centerX, centerY);
  }

  // Gauge Animation Loop
  function animateGauges() {
    state.gauges.battery.waveOffset += 0.08;
    state.gauges.storage.waveOffset += 0.06;

    drawLiquidGauge('battery-gauge', state.gauges.battery.value, state.gauges.battery.waveOffset, '#5E8C6A');
    drawLiquidGauge('storage-gauge', state.gauges.storage.value, state.gauges.storage.waveOffset, '#C96442');

    requestAnimationFrame(animateGauges);
  }
  requestAnimationFrame(animateGauges);

  // --------------------------------------------------------------------------
  // 7. PULSE REAL-TIME TELEMETRY CHARTS RENDERER
  // --------------------------------------------------------------------------
  function drawPulseChart() {
    const canvas = document.getElementById('pulse-chart-canvas');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const width = canvas.width;
    const height = canvas.height;

    ctx.clearRect(0, 0, width, height);

    // Grid lines
    ctx.strokeStyle = state.theme === 'dark' ? '#383632' : '#E6E3D8';
    ctx.lineWidth = 1;

    for (let y = 40; y < height; y += 40) {
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(width, y);
      ctx.stroke();
    }

    // Render CPU Line
    renderSeries(ctx, state.pulseData.cpu, width, height, '#C96442');
    // Render Memory Line
    renderSeries(ctx, state.pulseData.memory, width, height, '#5E8C6A');
  }

  function renderSeries(ctx, data, width, height, color) {
    ctx.beginPath();
    ctx.strokeStyle = color;
    ctx.lineWidth = 3;
    const step = width / (data.length - 1);

    data.forEach((val, i) => {
      const x = i * step;
      const y = height - (val / 100) * (height - 40) - 20;
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    });

    ctx.stroke();
  }

  // Update Telemetry Data Loop
  setInterval(() => {
    // Generate organic variations
    const nextCpu = Math.min(100, Math.max(10, state.pulseData.cpu[state.pulseData.cpu.length - 1] + (Math.random() * 10 - 5)));
    const nextMem = Math.min(100, Math.max(20, state.pulseData.memory[state.pulseData.memory.length - 1] + (Math.random() * 4 - 2)));

    state.pulseData.cpu.shift();
    state.pulseData.cpu.push(nextCpu);

    state.pulseData.memory.shift();
    state.pulseData.memory.push(nextMem);

    drawPulseChart();
  }, 1000);

  // --------------------------------------------------------------------------
  // 8. INTERACTIVE COMMAND TERMINAL
  // --------------------------------------------------------------------------
  const terminalForm = document.getElementById('terminal-form');
  const terminalInput = document.getElementById('terminal-input');
  const terminalOutput = document.getElementById('terminal-output');
  const clearTermBtn = document.getElementById('clear-term-btn');

  function appendTerminalLine(text, type = 'info') {
    if (!terminalOutput) return;
    const line = document.createElement('div');
    line.className = `term-line ${type}`;
    line.textContent = text;
    terminalOutput.appendChild(line);
    terminalOutput.scrollTop = terminalOutput.scrollHeight;
  }

  terminalForm?.addEventListener('submit', (e) => {
    e.preventDefault();
    const cmd = terminalInput?.value.trim();
    if (!cmd) return;

    appendTerminalLine(`hearth@core:~$ ${cmd}`, 'command');
    terminalInput.value = '';

    executeTerminalCommand(cmd);
  });

  clearTermBtn?.addEventListener('click', () => {
    if (terminalOutput) terminalOutput.innerHTML = '';
    appendTerminalLine('Terminal buffer cleared.', 'info');
  });

  function executeTerminalCommand(rawCmd) {
    const parts = rawCmd.split(' ');
    const command = parts[0].toLowerCase();

    switch (command) {
      case 'help':
        appendTerminalLine('Available Commands:', 'info');
        appendTerminalLine('  status   - View current system status & uptime', 'info');
        appendTerminalLine('  spaces   - List registered environment spaces', 'info');
        appendTerminalLine('  vault    - Show vault lock state & secret metrics', 'info');
        appendTerminalLine('  pulse    - Echo live telemetry metrics', 'info');
        appendTerminalLine('  clear    - Clear terminal output window', 'info');
        break;

      case 'status':
        appendTerminalLine('SYSTEM STATUS: ONLINE', 'success');
        appendTerminalLine('Uptime: 14d 06h 42m | Active Clients: 12 | Health: 100%', 'info');
        break;

      case 'spaces':
        appendTerminalLine('Living Room (Active) | Study & Lab (Active) | Master Suite (Standby) | Outdoor Deck (Active)', 'info');
        break;

      case 'vault':
        appendTerminalLine('Vault: UNLOCKED | Key Algorithm: AES-256-GCM | Secrets: 28 Total', 'success');
        break;

      case 'pulse':
        const latestCpu = state.pulseData.cpu[state.pulseData.cpu.length - 1].toFixed(1);
        const latestMem = state.pulseData.memory[state.pulseData.memory.length - 1].toFixed(1);
        appendTerminalLine(`CPU Load: ${latestCpu}% | Memory Utilization: ${latestMem}%`, 'info');
        break;

      case 'clear':
        if (terminalOutput) terminalOutput.innerHTML = '';
        break;

      default:
        appendTerminalLine(`Command not recognized: '${command}'. Type 'help' for options.`, 'error');
        break;
    }
  }

  // --------------------------------------------------------------------------
  // 9. EVENT LISTENERS & TELEMETRY REFRESH
  // --------------------------------------------------------------------------
  function refreshTelemetry() {
    state.gauges.battery.value = Math.floor(65 + Math.random() * 30);
    state.gauges.storage.value = Math.floor(30 + Math.random() * 20);
    appendTerminalLine('[Telemetry] Triggered secure metric refresh from server.', 'success');
  }

  document.getElementById('refresh-telemetry-btn')?.addEventListener('click', refreshTelemetry);

  // Copy Vault Secret Buttons
  document.querySelectorAll('.copy-secret-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const originalText = btn.textContent;
      btn.textContent = 'Copied!';
      setTimeout(() => { btn.textContent = originalText; }, 1500);
    });
  });

  // Toggle Space Buttons
  document.querySelectorAll('.toggle-space-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      btn.classList.toggle('button-secondary');
      btn.classList.toggle('button-primary');
    });
  });

  // --------------------------------------------------------------------------
  // 10. AI CHAT & ALPINE CONSOLE HANDLERS
  // --------------------------------------------------------------------------
  const aiForm = document.getElementById('ai-chat-form');
  const aiInput = document.getElementById('ai-chat-input');
  const aiMessages = document.getElementById('ai-messages');

  aiForm?.addEventListener('submit', (e) => {
    e.preventDefault();
    const text = aiInput.value.trim();
    if (!text) return;

    const userDiv = document.createElement('div');
    userDiv.className = 'ai-msg user';
    userDiv.style.cssText = 'background:#C96442; color:#FFFFFF; padding:12px; border-radius:12px; margin-bottom:10px; margin-left:20px;';
    userDiv.innerHTML = `<strong>You:</strong> <p>${text}</p>`;
    aiMessages.appendChild(userDiv);

    aiInput.value = '';
    aiMessages.scrollTop = aiMessages.scrollHeight;

    setTimeout(() => {
      const botDiv = document.createElement('div');
      botDiv.className = 'ai-msg assistant';
      botDiv.style.cssText = 'background:#FFFFFF; border:1px solid #E6E3D8; padding:12px; border-radius:12px; margin-bottom:10px;';
      botDiv.innerHTML = `<strong style="font-family:serif; color:#C96442;">Claude Paper AI:</strong> <p>Hearth AI processing: Request received for "${text}". All Alpine Linux & SSH backend services are operating nominally.</p>`;
      aiMessages.appendChild(botDiv);
      aiMessages.scrollTop = aiMessages.scrollHeight;
    }, 600);
  });

  const alpineForm = document.getElementById('alpine-term-form');
  const alpineInput = document.getElementById('alpine-term-input');
  const alpineOutput = document.getElementById('alpine-term-output');

  alpineForm?.addEventListener('submit', (e) => {
    e.preventDefault();
    const cmd = alpineInput.value.trim();
    if (!cmd) return;

    const cmdLine = document.createElement('div');
    cmdLine.style.color = '#4CAF50';
    cmdLine.textContent = `root@hearth-alpine:~# ${cmd}`;
    alpineOutput.appendChild(cmdLine);

    alpineInput.value = '';

    const resLine = document.createElement('div');
    if (cmd === 'neofetch') {
      resLine.style.color = '#00BCD4';
      resLine.innerHTML = 'OS: Alpine Linux v3.20 (aarch64)<br>Kernel: 6.1.0-hearth-proot<br>Uptime: 4h 12m';
    } else {
      resLine.textContent = `[OK] Executed '${cmd}' in Alpine proot container (exit code 0)`;
    }
    alpineOutput.appendChild(resLine);
  });

  console.log('[Hearth Dashboard] Initialized clean-room web dashboard successfully.');

})();

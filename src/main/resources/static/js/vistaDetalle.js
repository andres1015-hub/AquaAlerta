/* ══════════════════════════════════════════════════════════════
   AquaAlerta — Vista Detallada
   Gráfica, historial, estadísticas y guía por sensor.
   Los datos provienen del backend (mediciones reales de las
   últimas 24 horas). No se generan valores simulados.
   ══════════════════════════════════════════════════════════════ */

(function () {
  "use strict";

  /* ── Config de sensores (solo metadatos de presentación) ── */
  const SENSORS = {
    ph: {
      label: 'Acidez del agua',
      fullLabel: 'Acidez del agua',
      desc: 'Indica qué tan ácida o alcalina es el agua, en una escala de 0 a 14. Agua neutra = 7.0.',
      unit: 'pH', color: '#34d399',
      absMin: 0, absMax: 14, safeMin: 6.5, safeMax: 8.5,
      tips: [
        { icon: '✔', label: 'Favorable', text: 'Entre 6.5 y 8.5 — seguro para consumo y operación' },
        { icon: '▲', label: 'Precaución', text: 'Menos de 6.5 — agua ácida, puede corroer tuberías' },
        { icon: '✖', label: 'Fuera de rango', text: 'Más de 8.5 — agua alcalina, causa depósitos calcáreos' },
      ],
    },
    turb: {
      label: 'Claridad del agua',
      fullLabel: 'Claridad del agua',
      desc: 'Qué tan clara está el agua. Un valor más bajo significa agua más clara (unidad de medida: NTU).',
      unit: 'NTU', color: '#f59e0b',
      absMin: 0, absMax: 15, safeMin: 0, safeMax: 5,
      tips: [
        { icon: '✔', label: 'Favorable', text: 'Menos de 1 — agua muy clara' },
        { icon: '▲', label: 'Precaución', text: 'Entre 1 y 5 — aceptable, conviene vigilarla' },
        { icon: '✖', label: 'Fuera de rango', text: 'Más de 5 — agua turbia, requiere filtración inmediata' },
      ],
    },
  };

  /* ── Lectura de los datos reales inyectados por el servidor ── */
  function leerMediciones() {
    const el = document.getElementById('datos-mediciones');
    if (!el) return [];
    try {
      const parsed = JSON.parse(el.textContent || '{}');
      return Array.isArray(parsed.mediciones) ? parsed.mediciones : [];
    } catch (e) {
      return [];
    }
  }

  const MEDICIONES = leerMediciones();

  function serie(clave) {
    return MEDICIONES
      .filter(m => typeof m[clave] === 'number' && isFinite(m[clave]))
      .map(m => ({ time: m.hora || '', value: m[clave] }));
  }

  const state = {
    ph: { history: serie('ph') },
    turb: { history: serie('turb') },
  };

  // Arrancar en el primer sensor que tenga datos
  let active = (state.ph.history.length === 0 && state.turb.history.length > 0) ? 'turb' : 'ph';

  /* ── Anime.js (si el CDN no cargó, se omite sin romper nada) ── */
  function hayAnime() {
    return typeof window.anime === 'function';
  }

  document.addEventListener('DOMContentLoaded', function () {
    if (hayAnime()) {
      const chartCard = document.querySelector('.chart-card');
      if (chartCard) {
        window.anime({ targets: chartCard, opacity: [0, 1], translateY: [20, 0], easing: 'easeOutExpo', duration: 800 });
      }
      document.querySelectorAll('.side-card').forEach(function (card, index) {
        window.anime({ targets: card, opacity: [0, 1], translateY: [20, 0], easing: 'easeOutExpo', delay: index * 100, duration: 500 });
      });
      const hero = document.querySelector('.hero-row');
      if (hero) {
        window.anime({ targets: hero, opacity: [0, 1], easing: 'easeOutExpo', duration: 600, delay: 300 });
      }
    }

    document.addEventListener('click', function (e) {
      const btn = e.target.closest('.sensor-tab, .other-btn');
      if (btn && btn.dataset.sensor) {
        switchSensor(btn.dataset.sensor);
      }
    });

    switchSensor(active);
  });

  /* ── Gráfica ── */
  function drawChart(sensor) {
    const cfg = SENSORS[sensor];
    const hist = state[sensor].history;
    const contenedor = document.getElementById('main-chart');
    contenedor.innerHTML = '';
    if (!hist.length) return;

    const W = 560, H = 150, PL = 44, PR = 12, PT = 12, PB = 30;
    const iW = W - PL - PR, iH = H - PT - PB;
    const { absMin, absMax, safeMin, safeMax, color } = cfg;
    const range = absMax - absMin || 1;
    const tx = i => hist.length === 1 ? PL + iW / 2 : PL + (i / (hist.length - 1)) * iW;
    const ty = v => PT + iH - ((v - absMin) / range) * iH;
    const pts = hist.map((r, i) => `${tx(i)},${ty(r.value)}`).join(' ');
    const safeTop = ty(safeMax);
    const safeH   = ty(safeMin) - ty(safeMax);
    const yTicks  = [0, 0.25, 0.5, 0.75, 1];
    const last = hist[hist.length - 1];
    const gradId = 'cg-' + sensor;

    let svg = `<defs>
      <linearGradient id="${gradId}" x1="0" x2="0" y1="0" y2="1">
        <stop offset="0%" stop-color="${color}" stop-opacity="0.28"/>
        <stop offset="100%" stop-color="${color}" stop-opacity="0.02"/>
      </linearGradient>
    </defs>`;

    svg += `<rect x="${PL}" y="${safeTop}" width="${iW}" height="${safeH}" fill="${color}" opacity="0.07" rx="2"/>`;

    yTicks.forEach(f => {
      const y = PT + iH * (1 - f);
      const v = (absMin + range * f).toFixed(1);
      svg += `<line x1="${PL}" x2="${PL + iW}" y1="${y}" y2="${y}" stroke="rgba(255,255,255,0.05)" stroke-width="1"/>`;
      svg += `<text x="${PL - 8}" y="${y + 3.5}" text-anchor="end" font-size="10" fill="var(--muted)" font-family="JetBrains Mono, monospace">${v}</text>`;
    });

    if (hist.length >= 2) {
      const area = `${PL},${PT + iH} ${pts} ${tx(hist.length - 1)},${PT + iH}`;
      svg += `<polygon points="${area}" fill="url(#${gradId})"/>`;
      svg += `<polyline points="${pts}" fill="none" stroke="${color}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>`;
    }

    svg += `<circle cx="${tx(hist.length - 1)}" cy="${ty(last.value)}" r="4" fill="${color}" stroke="var(--surface)" stroke-width="2"/>`;

    const tickCount = Math.min(5, hist.length);
    const indices = [];
    for (let k = 0; k < tickCount; k++) {
      indices.push(Math.round(k * (hist.length - 1) / Math.max(tickCount - 1, 1)));
    }
    [...new Set(indices)].forEach(i => {
      svg += `<text x="${tx(i)}" y="${H - 4}" text-anchor="middle" font-size="10" fill="var(--muted)" font-family="JetBrains Mono, monospace">${hist[i] ? hist[i].time : ''}</text>`;
    });

    contenedor.innerHTML = svg;
  }

  /* ── Historial ── */
  function renderTable(sensor) {
    const cfg = SENSORS[sensor];
    const rows = [...state[sensor].history].reverse().slice(0, 6);
    const tbody = document.getElementById('history-tbody');
    if (!rows.length) {
      tbody.innerHTML = `<tr><td class="td-time" colspan="3">Sin mediciones registradas</td></tr>`;
      return;
    }
    tbody.innerHTML = rows.map((r, i) => {
      const ok = r.value >= cfg.safeMin && r.value <= cfg.safeMax;
      const bg = i % 2 !== 0 ? 'background:rgba(255,255,255,0.015)' : '';
      return `<tr>
        <td class="td-time" style="${bg}">${r.time}</td>
        <td class="td-val td-val-${sensor}" style="${bg}">${r.value.toFixed(2)} ${cfg.unit}</td>
        <td class="${ok ? 'td-ok' : 'td-warn'}" style="${bg}">${ok ? '✓ Normal' : '⚠ Alerta'}</td>
      </tr>`;
    }).join('');
  }

  /* ── Estadísticas ── */
  function renderStats(sensor) {
    const cfg = SENSORS[sensor];
    const values = state[sensor].history.map(r => r.value);
    ['stat-unit-1', 'stat-unit-2', 'stat-unit-3', 'stat-unit-4'].forEach(id =>
      document.getElementById(id).textContent = cfg.unit
    );
    if (!values.length) {
      ['stat-avg', 'stat-min', 'stat-max', 'stat-cur'].forEach(id =>
        document.getElementById(id).textContent = '--'
      );
      return;
    }
    const avg = (values.reduce((a, b) => a + b, 0) / values.length).toFixed(2);
    document.getElementById('stat-avg').textContent = avg;
    document.getElementById('stat-min').textContent = Math.min(...values).toFixed(2);
    document.getElementById('stat-max').textContent = Math.max(...values).toFixed(2);
    document.getElementById('stat-cur').textContent = values[values.length - 1].toFixed(2);
  }

  /* ── Guía ── */
  function renderTips(sensor) {
    const tips = SENSORS[sensor].tips;
    document.getElementById('tips-container').innerHTML = tips.map(t =>
      `<div class="tip-row">
        <span class="tip-icon" aria-hidden="true">${t.icon}</span>
        <span class="tip-text"><strong>${t.label}:</strong> ${t.text}</span>
      </div>`
    ).join('');
  }

  /* ── Otros sensores ── */
  function renderOthers(sensor) {
    const others = Object.entries(SENSORS).filter(([k]) => k !== sensor);
    document.getElementById('other-sensors').innerHTML = others.map(([k, cfg]) => {
      const hist = state[k].history;
      const valor = hist.length ? hist[hist.length - 1].value.toFixed(2) + ' ' + cfg.unit : '--';
      return `<button class="other-btn" data-sensor="${k}">
        <span class="other-btn-left">${cfg.label}</span>
        <span class="other-btn-right">
          <span class="other-val" style="color:${cfg.color}">${valor}</span>
          <span class="other-dot"></span>
        </span>
      </button>`;
    }).join('');
  }

  /* ── Encabezado del sensor ── */
  function renderHero(sensor) {
    const cfg = SENSORS[sensor];
    const hist = state[sensor].history;
    const badge = document.getElementById('hero-status-badge');
    const trendEl = document.getElementById('hero-trend');

    document.getElementById('hero-label').textContent = cfg.fullLabel;
    document.getElementById('hero-unit').textContent  = cfg.unit;
    document.getElementById('hero-desc').textContent  = cfg.desc;

    ['ph', 'turb'].forEach(k => {
      const el = document.getElementById('hero-val-' + k);
      el.classList.toggle('hidden', k !== sensor);
    });
    const valorEl = document.getElementById('hero-val-' + sensor);

    if (!hist.length) {
      valorEl.textContent = '--';
      document.getElementById('hero-status-label').textContent = 'Sin datos';
      badge.className = 'status-badge status-empty';
      trendEl.textContent = 'Sin variación';
      trendEl.className = 'trend-tag';
      return;
    }

    const values = hist.map(r => r.value);
    const cur = values[values.length - 1];
    const delta = values.length >= 2 ? +(cur - values[0]).toFixed(2) : 0;

    valorEl.textContent = cur.toFixed(2);

    const ok = cur >= cfg.safeMin && cur <= cfg.safeMax;
    document.getElementById('hero-status-label').textContent = ok ? 'Normal' : 'Alerta';
    badge.className = 'status-badge ' + (ok ? 'status-ok' : 'status-warn');

    if (values.length < 2) {
      trendEl.textContent = 'Sin variación';
      trendEl.className = 'trend-tag';
    } else {
      trendEl.textContent = (delta >= 0 ? '▲ ' : '▼ ') + Math.abs(delta) + ' ' + cfg.unit + ' desde la primera lectura';
      trendEl.className = 'trend-tag ' + (delta >= 0 ? 'trend-up' : 'trend-down');
    }

    document.getElementById('chart-note').textContent =
      `La zona sombreada indica el rango seguro de operación (${cfg.safeMin}–${cfg.safeMax} ${cfg.unit})`;
  }

  /* ── Cambio de sensor ── */
  function switchSensor(sensor) {
    active = sensor;
    document.querySelectorAll('.sensor-tab').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.sensor === sensor);
    });
    renderAll();
  }

  function renderAll() {
    renderHero(active);
    drawChart(active);
    renderTable(active);
    renderStats(active);
    renderTips(active);
    renderOthers(active);
  }
})();

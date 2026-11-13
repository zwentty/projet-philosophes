// Tableau de bord du monitor-service : interroge l'API REST toutes les secondes.
(() => {
  'use strict';

  const REFRESH_MS = 1000;
  const STATE_LABEL = { THINKING: 'Pense', HUNGRY: 'A faim', EATING: 'Mange', UNKNOWN: 'Inconnu', INACTIVE: 'Inactif' };

  const $ = (id) => document.getElementById(id);
  let paused = false;
  let selectedId = null;

  const fmtTime = (iso) => iso ? new Date(iso).toLocaleTimeString('fr-FR', { hour12: false }) + '.' +
    String(new Date(iso).getMilliseconds()).padStart(3, '0') : '—';
  const ago = (iso) => {
    if (!iso) return '—';
    const s = Math.max(0, (Date.now() - new Date(iso).getTime()) / 1000);
    return s < 60 ? `${s.toFixed(0)} s` : `${(s / 60).toFixed(0)} min`;
  };
  const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const visualState = (p) => p.active ? p.state : 'INACTIVE';

  async function getJson(url) {
    const res = await fetch(url, { cache: 'no-store' });
    if (!res.ok) throw new Error(`${url} -> ${res.status}`);
    return res.json();
  }

  function renderStats(s) {
    const items = [
      ['Philosophes', `${s.active} / ${s.philosophers}`, 'actifs / connus'],
      ['Mangent', s.eatingNow, 'en ce moment'],
      ['Ont faim', s.hungryNow, 'en ce moment'],
      ['Max simultané', s.maxSimultaneousEaters, 'mangeurs en même temps'],
      ['Repas', s.totalMeals, 'terminés'],
      ['Événements', s.totalEvents, 'reçus'],
    ];
    $('stats').innerHTML = items.map(([title, value, label]) =>
      `<div class="stat"><div class="label">${title}</div><div class="value">${value}</div><div class="label">${label}</div></div>`).join('');
  }

  function renderCards(list) {
    if (!list.length) {
      $('cards').innerHTML = '<p class="empty">En attente des premiers événements…</p>';
      return;
    }
    $('cards').innerHTML = list.map((p) => {
      const vs = visualState(p);
      const warn = (n) => n > 0 ? ' class="warn"' : '';
      return `<div class="card ${vs} ${p.id === selectedId ? 'selected' : ''}" data-id="${p.id}">
        <div class="top"><span class="name">${esc(p.name)}</span><span class="state ${vs}">${STATE_LABEL[vs]}</span></div>
        <dl>
          <dt>Repas terminés</dt><dd>${p.mealsCompleted}</dd>
          <dt>Horloge logique H</dt><dd>${p.lastClock}</dd>
          <dt>Événements reçus</dt><dd>${p.received}</dd>
          <dt>Manquants</dt><dd${warn(p.missing)}>${p.missing}</dd>
          <dt>Réordonnés / doublons</dt><dd>${p.late} / ${p.duplicates}</dd>
          <dt>Redémarrages</dt><dd${warn(p.restarts)}>${p.restarts}</dd>
          <dt>Anomalies</dt><dd${warn(p.anomalies.length)} title="${esc(p.anomalies.join('\n'))}">${p.anomalies.length}</dd>
          <dt>Dernier signe de vie</dt><dd>${ago(p.lastSeen)}</dd>
        </dl>
      </div>`;
    }).join('');
  }

  function renderTimeline(tl) {
    const svg = $('timeline');
    const W = 1000, LABEL = 120, ROW = 26, TOP = 8, AXIS = 22;
    const H = TOP + Math.max(1, tl.rows.length) * ROW + AXIS;
    svg.setAttribute('viewBox', `0 0 ${W} ${H}`);
    const from = new Date(tl.from).getTime();
    const to = new Date(tl.to).getTime();
    const x = (t) => LABEL + (new Date(t).getTime() - from) / (to - from) * (W - LABEL);
    let out = '';
    tl.rows.forEach((row, i) => {
      const y = TOP + i * ROW;
      out += `<text x="0" y="${y + ROW / 2 + 4}">${esc(row.name)}</text>`;
      out += `<line x1="${LABEL}" x2="${W}" y1="${y + ROW - 2}" y2="${y + ROW - 2}"></line>`;
      for (const seg of row.segments) {
        const x1 = x(seg.start), x2 = x(seg.end);
        out += `<rect class="${seg.state}" x="${x1}" y="${y + 3}" width="${Math.max(0.5, x2 - x1)}" height="${ROW - 8}" rx="2">` +
          `<title>${esc(row.name)} · ${STATE_LABEL[seg.state]} · H=${seg.clock}</title></rect>`;
      }
    });
    const seconds = Math.round((to - from) / 1000);
    const step = seconds <= 60 ? 10 : seconds <= 120 ? 20 : 60;
    for (let s = 0; s <= seconds; s += step) {
      const px = LABEL + (s / seconds) * (W - LABEL);
      const label = s === seconds ? 'maintenant' : `-${seconds - s} s`;
      const anchor = s === 0 ? 'start' : s === seconds ? 'end' : 'middle';
      out += `<text class="axis" x="${px}" y="${H - 6}" text-anchor="${anchor}">${label}</text>`;
    }
    svg.innerHTML = out;
  }

  function renderEvents(events) {
    $('events').innerHTML = events.map((r) => {
      const e = r.event;
      return `<tr><td>${r.arrivalSeq}</td><td>${fmtTime(r.receivedAt)}</td><td>${esc(e.philosopherName)}</td>
        <td class="type-${e.type}">${e.type}${r.late ? '<span class="tag" title="Arrivé après un événement plus récent">tardif</span>' : ''}</td>
        <td>${e.logicalClock}</td><td>${e.mealNumber}</td></tr>`;
    }).join('');
  }

  async function renderHistory() {
    if (selectedId == null) return;
    try {
      const events = await getJson(`/api/philosophers/${selectedId}/events?limit=200`);
      $('history-title').textContent = `(philosophe ${selectedId}, trié par H)`;
      $('history').innerHTML = events.slice().reverse().map((r) => {
        const e = r.event;
        return `<tr><td>${e.logicalClock}</td><td class="type-${e.type}">${e.type}</td><td>${e.mealNumber}</td>
          <td>${fmtTime(e.physicalTime)}</td><td>#${r.arrivalSeq}${r.late ? '<span class="tag">tardif</span>' : ''}</td></tr>`;
      }).join('');
    } catch (err) {
      $('history').innerHTML = '';
      selectedId = null;
    }
  }

  async function refresh() {
    if (paused) return;
    try {
      const seconds = $('window').value;
      const [stats, philosophers, timeline, events] = await Promise.all([
        getJson('/api/stats'),
        getJson('/api/philosophers'),
        getJson(`/api/timeline?seconds=${seconds}`),
        getJson('/api/events?limit=60'),
      ]);
      renderStats(stats);
      renderCards(philosophers);
      renderTimeline(timeline);
      renderEvents(events);
      await renderHistory();
      $('connection').textContent = 'connecté';
      $('connection').className = 'pill ok';
    } catch (err) {
      $('connection').textContent = 'moniteur injoignable';
      $('connection').className = 'pill ko';
    }
  }

  $('cards').addEventListener('click', (ev) => {
    const card = ev.target.closest('.card');
    if (!card) return;
    selectedId = Number(card.dataset.id);
    refresh();
  });
  $('pause').addEventListener('click', () => {
    paused = !paused;
    $('pause').textContent = paused ? 'Reprendre' : 'Pause';
    if (!paused) refresh();
  });
  $('reset').addEventListener('click', async () => {
    if (!confirm('Effacer tout l\'historique du moniteur ?')) return;
    await fetch('/api/events', { method: 'DELETE' });
    selectedId = null;
    $('history').innerHTML = '';
    refresh();
  });
  $('window').addEventListener('change', refresh);

  refresh();
  setInterval(refresh, REFRESH_MS);
})();

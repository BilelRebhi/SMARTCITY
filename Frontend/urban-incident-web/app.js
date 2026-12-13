/* Urban Pulse — Smart City · Urban Incident workflow frontend.
   Actors: CITIZEN reports → MUNICIPALITY AGENT reviews → RESPONSIBLE (admin) organizes
           → TECHNICIAN executes → citizen verifies the resolution.
   Talks to the urban-incident microservice at http://localhost:8082 (H2 + Swagger).
   If the backend is offline it falls back to a local DEMO dataset so the UI always runs. */
'use strict';

const API = 'http://localhost:8082';
const CITIZEN_ID = 1;
const CITIZEN_NAME = 'Youssef Citizen';
const MAP = { minLat: 36.74, maxLat: 36.88, minLng: 10.10, maxLng: 10.26 };

const ICONS = {
  pin: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 21s-7-5.5-7-11a7 7 0 1 1 14 0c0 5.5-7 11-7 11z"/><circle cx="12" cy="10" r="2.6" fill="currentColor" stroke="none"/></svg>',
  check: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4"><rect x="4" y="4" width="16" height="16" rx="4"/><path d="m8.5 12.2 2.4 2.4 4.6-5"/></svg>',
  calendar: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3.5" y="5" width="17" height="16" rx="3"/><path d="M3.5 10h17M8 2.8V6M16 2.8V6"/></svg>',
  wrench: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 6.5a4 4 0 0 1 5.2-3.8l-2.9 2.9 2 2 2.9-2.9a4 4 0 0 1-5.4 5.1L7 19a2.1 2.1 0 0 1-3-3l9-9.5a4 4 0 0 1 1.5 0z" transform="scale(.92) translate(1 1)"/></svg>',
  bell: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M18 9a6 6 0 1 0-12 0c0 6-2.5 7-2.5 7h17S18 15 18 9z"/><path d="M10 20a2.2 2.2 0 0 0 4 0"/></svg>',
  camera: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13.5" r="3.4"/></svg>',
  send: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M3 20.5 21 12 3 3.5l-.2 6.2L17 12 2.8 14.3z"/></svg>',
  play: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M7 4.8v14.4L19 12z"/></svg>',
  shield: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2.8 20 6v6c0 5-3.4 7.8-8 9.2C7.4 19.8 4 17 4 12V6z"/><path d="m8.8 12 2.2 2.2 4.2-4.4"/></svg>',
  flag: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M5 21V4h12l-2.5 4L17 12H7v9z"/></svg>',
  clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></svg>',
  route: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="6" cy="19" r="2.6"/><circle cx="18" cy="5" r="2.6"/><path d="M8.6 19H15a3 3 0 0 0 0-6H9a3 3 0 0 1 0-6h.4" stroke-dasharray="3 3"/></svg>'
};

const ACTORS = [
  { key: 'citizen', name: 'CITIZEN', tag: 'Report incident', icon: 'pin', color: 'linear-gradient(140deg,#00a8e8,#0fb5ba)',
    points: ['Add description & photos', 'Pin location', 'Track status'] },
  { key: 'agent', name: 'MUNICIPALITY AGENT', tag: 'Review & validate', icon: 'check', color: 'linear-gradient(140deg,#0fb5ba,#1fbf8f)',
    points: ['Check report', 'Accept / reject', 'Set category & priority'] },
  { key: 'admin', name: 'MUNICIPALITY RESPONSIBLE (ADMIN)', tag: 'Organize intervention', icon: 'calendar', color: 'linear-gradient(140deg,#2f83b8,#7c5cff)',
    points: ['Create work order', 'Assign technician', 'Schedule repair'] },
  { key: 'technician', name: 'TECHNICIAN', tag: 'Execute & update', icon: 'wrench', color: 'linear-gradient(140deg,#ff8a3d,#ffb020)',
    points: ['Perform repair', 'Update progress', 'Record result'] }
];

const STATUS_COLORS = {
  REPORTED: '#ff7a45', UNDER_REVIEW: '#e8a100', ACCEPTED: '#00a8e8', REJECTED: '#ff5d73',
  ASSIGNED: '#7c5cff', IN_PROGRESS: '#0a7dcc', RESOLVED: '#1fbf8f', VERIFIED: '#0d9d6c', CLOSED: '#7d94a8', CANCELLED: '#7d94a8'
};
const CATEGORIES = ['ROAD_DAMAGE','STREET_LIGHT','WATER_LEAK','WASTE_MANAGEMENT','PUBLIC_SAFETY','VANDALISM','NOISE_POLLUTION','TRAFFIC','PARK_MAINTENANCE','OTHER'];
const PRIORITIES = ['LOW','MEDIUM','HIGH','CRITICAL'];
const SEVERITIES = ['MINOR','MODERATE','MAJOR','SEVERE'];

/* ---------------- State ---------------- */
const state = {
  online: false,
  role: 'citizen',
  incidents: [], workOrders: [], technicians: [], interventions: [],
  notifications: [], stats: null,
  selectedIncidentId: null, selectedWoId: null,
  review: { incidentId: null, decision: 'ACCEPT', priority: 'HIGH', category: '', severity: 'MODERATE', reason: '', reviewedBy: 'Nadia Agent' },
  adminTechId: null,
  techId: 1, techProgress: 0,
  draftPin: { lat: 36.7992, lng: 10.1802 },
  draftPhotoUrls: [], draftFiles: [],
  drawerIncidentId: null, timeline: []
};

/* ---------------- Demo fallback data (mirrors the backend DataSeeder) ---------------- */
function demoData() {
  const now = Date.now();
  const iso = (minsAgo) => new Date(now - minsAgo * 60000).toISOString();
  return {
    technicians: [
      { id: 1, name: 'Lina Ben Ali', specialty: 'Roads & asphalt', phone: '+216 20 111 001', available: true, avatarColor: '#00C2FF' },
      { id: 2, name: 'Karim Trabelsi', specialty: 'Street lighting', phone: '+216 20 111 002', available: true, avatarColor: '#7C5CFF' },
      { id: 3, name: 'Amine Gharbi', specialty: 'Water network', phone: '+216 20 111 003', available: true, avatarColor: '#00E0B8' },
      { id: 4, name: 'Sara Mansour', specialty: 'Waste & parks', phone: '+216 20 111 004', available: true, avatarColor: '#FFB020' }
    ],
    incidents: [
      { id: 1, title: 'Deep pothole on Avenue Habib Bourguiba', description: 'A large crater opened near the tram crossing. Cars swerve into the bike lane.', category: 'ROAD_DAMAGE', photoUrls: [], latitude: 36.7992, longitude: 10.1802, address: 'Avenue Habib Bourguiba, Tunis', createdAt: iso(180), updatedAt: iso(180), status: 'REPORTED', priority: null, severity: null, citizenId: 1, citizenName: 'Youssef Citizen', rejectionReason: null, reviewedBy: null, reviewedAt: null, workOrderId: null, workOrderProgress: null, resolutionVerified: null },
      { id: 2, title: 'Dark stretch near Belvedere Park', description: 'Three street lights are out. The sidewalk feels unsafe after 8pm.', category: 'STREET_LIGHT', photoUrls: [], latitude: 36.8225, longitude: 10.1708, address: 'Parc du Belvédère, Tunis', createdAt: iso(1400), updatedAt: iso(300), status: 'ACCEPTED', priority: 'HIGH', severity: 'MODERATE', citizenId: 1, citizenName: 'Youssef Citizen', rejectionReason: null, reviewedBy: 'Nadia Agent', reviewedAt: iso(300), workOrderId: null, workOrderProgress: null, resolutionVerified: null },
      { id: 3, title: 'Overflowing bins at the market entrance', description: 'Bins not collected for a week, smell is unbearable.', category: 'WASTE_MANAGEMENT', photoUrls: [], latitude: 36.7880, longitude: 10.1650, address: 'Central Market, Tunis', createdAt: iso(3000), updatedAt: iso(120), status: 'RESOLVED', priority: 'MEDIUM', severity: 'MINOR', citizenId: 1, citizenName: 'Youssef Citizen', rejectionReason: null, reviewedBy: 'Nadia Agent', reviewedAt: iso(2900), workOrderId: 2, workOrderProgress: 100, resolutionVerified: null }
    ],
    workOrders: [
      { id: 2, title: 'Clean bins - Central Market', description: 'Empty and wash all bins', priority: 'MEDIUM', status: 'COMPLETED', plannedDate: '2026-12-12', startTime: '07:00', estimatedDuration: 90, technicianId: 4, progressPercent: 100, resultNotes: 'All bins emptied and disinfected', incidentId: 3, incidentTitle: 'Overflowing bins at the market entrance', latitude: 36.788, longitude: 10.165, address: 'Central Market, Tunis', interventionId: 2 }
    ],
    interventions: [
      { id: 2, workOrderId: 2, workOrderTitle: 'Clean bins - Central Market', technicianId: 4, startDateTime: iso(200), completedAt: iso(120), workDate: '2026-12-12', workDescription: 'Deep cleaning', result: 'All bins emptied and disinfected', progressPercent: 100, resultPhotoUrls: [] }
    ],
    notifications: [
      { id: 1, recipientId: 1, recipientType: 'CITIZEN', message: 'Repair finished for "Overflowing bins at the market entrance". Please verify the resolution.', notificationType: 'IN_APP', isRead: false, createdAt: iso(120) }
    ]
  };
}

/* ---------------- API helpers ---------------- */
async function api(path, options = {}) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), 3500);
  try {
    const res = await fetch(API + path, { signal: ctrl.signal, ...options });
    clearTimeout(timer);
    if (!res.ok) {
      let msg = 'HTTP ' + res.status;
      try { const b = await res.json(); if (b.message) msg = b.message; } catch (_) {}
      throw new Error(msg);
    }
    if (res.status === 204) return null;
    return await res.json();
  } catch (e) {
    clearTimeout(timer);
    throw e;
  }
}
const jsonOpts = (method, body) => ({ method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
const byId = (arr, id) => arr.find(x => x.id === Number(id));
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmtDate = (iso) => iso ? new Date(iso).toLocaleString(undefined, { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }) : '—';
const mediaUrl = (u) => !u ? '' : (u.startsWith('http') ? u : (state.online ? API + u : u));
const initials = (name) => (name || '?').split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase();
const techName = (id) => (byId(state.technicians, id) || {}).name || ('#' + id);

/* ---------------- Loading ---------------- */
async function load() {
  try {
    const [incidents, workOrders, technicians, allInterventions, stats, notifs] = await Promise.all([
      api('/api/incidents'), api('/api/work-orders'), api('/api/technicians'),
      api('/api/interventions'), api('/api/incidents/stats'),
      api('/api/notifications/recipient/' + CITIZEN_ID).catch(() => [])
    ]);
    state.online = true;
    state.incidents = incidents; state.workOrders = workOrders; state.technicians = technicians;
    state.interventions = allInterventions; state.stats = stats; state.notifications = notifs;
  } catch (_) {
    state.online = false;
    const demo = demoData();
    state.incidents = demo.incidents; state.workOrders = demo.workOrders; state.technicians = demo.technicians;
    state.interventions = demo.interventions; state.notifications = demo.notifications;
    state.stats = computeDemoStats();
  }
  renderAll();
}
function computeDemoStats() {
  const c = (s) => state.incidents.filter(i => i.status === s).length;
  return {
    totalIncidents: state.incidents.length, reported: c('REPORTED'), accepted: c('ACCEPTED'),
    inProgress: c('IN_PROGRESS') + c('ASSIGNED'),
    resolved: c('RESOLVED') + c('VERIFIED') + c('CLOSED'), rejected: c('REJECTED'),
    openWorkOrders: state.workOrders.filter(w => !['COMPLETED', 'CANCELLED'].includes(w.status)).length,
    techniciansAvailable: state.technicians.filter(t => t.available).length
  };
}
function refreshStats() { if (!state.online) state.stats = computeDemoStats(); }

/* ---------------- Toasts ---------------- */
function toast(msg, isErr) {
  const box = document.getElementById('toasts');
  const el = document.createElement('div');
  el.className = 'toast' + (isErr ? ' err' : '');
  el.innerHTML = (isErr ? ICONS.flag : ICONS.check) + '<span>' + esc(msg) + '</span>';
  box.appendChild(el);
  setTimeout(() => { el.classList.add('out'); setTimeout(() => el.remove(), 380); }, 3400);
}

/* ---------------- Render: chrome ---------------- */
function renderChrome() {
  document.getElementById('brandBadge').innerHTML = ICONS.pin;
  document.getElementById('bellIcon').innerHTML = ICONS.bell;
  const badge = document.getElementById('liveBadge');
  badge.className = 'live-badge' + (state.online ? '' : ' off');
  badge.innerHTML = '<i></i>' + (state.online ? 'API LIVE · :8082' : 'DEMO MODE · backend offline');
  const unread = state.notifications.filter(n => !n.isRead).length;
  const bc = document.getElementById('bellCount');
  bc.textContent = unread; bc.style.display = unread ? 'grid' : 'none';
  renderNotifications();
}
function renderNotifications() {
  const panel = document.getElementById('notifPanel');
  const list = [...state.notifications].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  panel.innerHTML = '<div style="padding:8px 12px;font-weight:900;color:var(--navy)">Your notifications</div>' +
    (list.length ? list.map(n =>
      `<div class="notif-item" onclick="markRead(${n.id})" style="cursor:pointer;${n.isRead ? 'opacity:.55' : ''}">
         ${esc(n.message)}<small>${fmtDate(n.createdAt)} · ${n.isRead ? 'read' : 'unread — click to mark read'}</small></div>`).join('')
      : '<div class="notif-item">No notifications yet. They appear at every workflow step.</div>');
}
async function toggleNotifications() {
  document.getElementById('notifPanel').classList.toggle('open');
}
async function markRead(id) {
  const n = byId(state.notifications, id);
  if (state.online) { try { await api(`/api/notifications/${id}/read`, { method: 'PATCH' }); } catch (_) {} }
  if (n) n.isRead = true;
  renderChrome();
}

/* ---------------- Render: actor cards ---------------- */
function renderActors() {
  document.getElementById('actorCards').innerHTML = ACTORS.map((a, i) => `
    <button class="actor-card ${state.role === a.key ? 'active' : ''}" onclick="switchRole('${a.key}')" style="animation-delay:${i * 70}ms">
      ${i < 3 ? '<span class="actor-arrow">›</span>' : ''}
      <div class="actor-icon" style="background:${a.color}">${ICONS[a.icon]}</div>
      <h3>${a.name}</h3><span class="role-tag">${a.tag}</span>
      <ul>${a.points.map(p => `<li>${p}</li>`).join('')}</ul>
    </button>`).join('');
}
function switchRole(role) {
  state.role = role;
  state.selectedIncidentId = null; state.selectedWoId = null; state.review.incidentId = null;
  renderActors(); renderRole(); renderMap();
  document.getElementById('rolePanel').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

/* ---------------- Render: stats ---------------- */
function countUp(el, target) {
  const dur = 900, t0 = performance.now();
  const tick = (t) => {
    const p = Math.min(1, (t - t0) / dur);
    el.textContent = Math.round(target * (1 - Math.pow(1 - p, 3)));
    if (p < 1) requestAnimationFrame(tick);
  };
  requestAnimationFrame(tick);
}
function renderStats() {
  const s = state.stats || computeDemoStats();
  const defs = [
    ['Total incidents', s.totalIncidents, '#00a8e8'], ['Reported', s.reported, '#ff7a45'],
    ['Accepted', s.accepted, '#0fb5ba'], ['In progress', s.inProgress, '#0a7dcc'],
    ['Resolved', s.resolved, '#1fbf8f'], ['Open work orders', s.openWorkOrders, '#7c5cff']
  ];
  document.getElementById('statsRow').innerHTML = defs.map(([lbl, val, c], i) => `
    <div class="stat" style="--c:${c}"><div class="num" data-count="${val}">0</div><div class="lbl">${lbl}</div></div>`).join('');
  document.querySelectorAll('#statsRow .num').forEach(el => countUp(el, Number(el.dataset.count)));
}

/* ---------------- Render: role views ---------------- */
function statusChip(s) { return `<span class="chip ${s}">${s.replace('_', ' ')}</span>`; }
function prioChip(p) { return p ? `<span class="prio ${p}">${p}</span>` : ''; }
function progressBar(pct) {
  const p = pct == null ? 0 : pct;
  return `<div class="progress"><i data-w="${p}"></i></div>
          <div class="progress-lbl"><span>Repair progress</span><span>${p}%</span></div>`;
}
function photosHtml(urls) {
  if (!urls || !urls.length) return '';
  return `<div class="thumbs">${urls.map(u => `<span class="thumb"><img src="${esc(mediaUrl(u))}" alt="incident photo" onerror="this.parentElement.style.display='none'"></span>`).join('')}</div>`;
}
function panelHead(title, sub, badge) {
  return `<div class="panel-head"><div><h2>${title}</h2><p>${sub}</p></div><span class="panel-badge">${badge}</span></div>`;
}

function citizenView() {
  const mine = state.incidents.filter(i => i.citizenId === CITIZEN_ID)
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  return `<div class="view-anim">
    ${panelHead('Report an incident', 'Describe the problem, attach photos and pin the exact location on the city map — then track every step from here.', 'STEP 1 · CITIZEN')}
    <form id="reportForm" onsubmit="return submitReport(event)">
      <div class="f-grid">
        <div class="field full"><label>Title *</label><input id="rTitle" required placeholder="e.g. Deep pothole near the tram crossing"></div>
        <div class="field"><label>Category</label><select id="rCategory">${CATEGORIES.map(c => `<option>${c}</option>`).join('')}</select></div>
        <div class="field"><label>Address</label><input id="rAddress" placeholder="Street, district, landmark…"></div>
        <div class="field full"><label>Description *</label><textarea id="rDesc" required placeholder="What did you see? Since when? Is it dangerous?"></textarea></div>
        <div class="field full"><label>Pinned location (click the city map)</label>
          <div class="pin-readout">${ICONS.pin}<span>Latitude <b id="pinLat">${state.draftPin.lat.toFixed(4)}</b> · Longitude <b id="pinLng">${state.draftPin.lng.toFixed(4)}</b> — click anywhere on the map to move the pin</span></div>
        </div>
        <div class="field"><label>Photo URL</label>
          <div style="display:flex;gap:8px"><input id="rPhotoUrl" placeholder="https://…" style="flex:1">
          <button type="button" class="mini-btn" onclick="addPhotoUrl()">Add</button></div>
          <div class="thumbs" id="draftThumbs"></div>
        </div>
        <div class="field"><label>Upload photos</label>
          <label class="dropzone" for="rFiles">${ICONS.camera}<div style="font-weight:900;color:var(--navy2);margin-top:5px">Click to upload</div>
          <div style="font-size:12px;color:var(--muted);font-weight:700">JPG / PNG — stored by the micro-service</div></label>
          <input type="file" id="rFiles" accept="image/*" multiple onchange="previewFiles(this)" style="display:none">
          <div class="thumbs" id="fileThumbs"></div>
        </div>
      </div>
      <button class="btn btn-primary btn-block" id="reportBtn" type="submit">${ICONS.send} Report incident</button>
    </form>

    <h3 class="section-title">My reports · status tracking</h3>
    <div class="list">
      ${mine.length ? mine.map(i => `
        <div class="item-card" onclick="openDrawer(${i.id})">
          <div class="item-top"><h4>${esc(i.title)}</h4>${statusChip(i.status)}</div>
          <div class="meta">${esc(i.category)} · ${fmtDate(i.createdAt)} · ${esc(i.address || '')}</div>
          <p class="desc">${esc(i.description || '')}</p>
          ${photosHtml(i.photoUrls)}
          ${i.workOrderProgress != null ? progressBar(i.workOrderProgress) : ''}
          ${i.status === 'RESOLVED' ? `<div class="mini-actions"><button class="mini-btn primary" onclick="event.stopPropagation();openDrawer(${i.id})">Verify the resolution</button></div>` : ''}
          ${i.status === 'REJECTED' ? `<p class="desc"><b>Rejected:</b> ${esc(i.rejectionReason || '')}</p>` : ''}
        </div>`).join('') : '<div class="empty"><span class="big">⌖</span>No reports yet — your reports will appear here.</div>'}
    </div>
  </div>`;
}

function agentView() {
  const queue = state.incidents.filter(i => ['REPORTED', 'UNDER_REVIEW'].includes(i.status))
    .sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt));
  const sel = byId(state.incidents, state.review.incidentId);
  const d = state.review;
  return `<div class="view-anim">
    ${panelHead('Review & validate', 'Check each citizen report, then accept it (setting category & priority) or reject it with a reason.', 'STEP 2 · AGENT')}
    <div class="list">
      ${queue.length ? queue.map(i => `
        <div class="item-card ${sel && sel.id === i.id ? 'selected' : ''}" onclick="selectForReview(${i.id})">
          <div class="item-top"><h4>${esc(i.title)}</h4>${statusChip(i.status)}</div>
          <div class="meta">${esc(i.category)} · by ${esc(i.citizenName || 'Citizen #' + i.citizenId)} · ${fmtDate(i.createdAt)}</div>
          <p class="desc">${esc(i.description || '')}</p>
          ${photosHtml(i.photoUrls)}
        </div>`).join('') : '<div class="empty"><span class="big">✓</span>The queue is empty — every report has been reviewed. Great work!</div>'}
    </div>
    ${sel ? `
    <h3 class="section-title">Reviewing: ${esc(sel.title)}</h3>
    <div class="field" style="margin-top:12px"><label>Decision</label>
      <div class="decision-toggle">
        <button type="button" class="${d.decision === 'ACCEPT' ? 'on-accept' : ''}" onclick="setDecision('ACCEPT')">✓ Accept</button>
        <button type="button" class="${d.decision === 'REJECT' ? 'on-reject' : ''}" onclick="setDecision('REJECT')">✕ Reject</button>
      </div>
    </div>
    <div class="f-grid">
      <div class="field"><label>Category</label><select id="revCategory" onchange="state.review.category=this.value">
        ${CATEGORIES.map(c => `<option ${(sel.category || d.category) === c ? 'selected' : ''}>${c}</option>`).join('')}</select></div>
      <div class="field"><label>Severity</label><select id="revSeverity" onchange="state.review.severity=this.value">
        ${SEVERITIES.map(s => `<option ${d.severity === s ? 'selected' : ''}>${s}</option>`).join('')}</select></div>
      <div class="field full"><label>Priority (Low → Critical)</label>
        <div class="seg">${PRIORITIES.map(p => `<button type="button" class="${d.priority === p ? 'on-' + p : ''}" onclick="setPriority('${p}')">${p}</button>`).join('')}</div></div>
      <div class="field"><label>Your name</label><input id="revBy" value="${esc(d.reviewedBy)}" oninput="state.review.reviewedBy=this.value"></div>
      ${d.decision === 'REJECT' ? `<div class="field"><label>Rejection reason *</label><input id="revReason" value="${esc(d.reason)}" oninput="state.review.reason=this.value" placeholder="Why is this report refused?"></div>` : ''}
    </div>
    <button class="btn ${d.decision === 'ACCEPT' ? 'btn-green' : 'btn-red'} btn-block" onclick="submitReview()">${d.decision === 'ACCEPT' ? '✓ Accept incident · notify citizen' : '✕ Reject incident · notify citizen'}</button>` : ''}
  </div>`;
}

function techCards(selectedId, onclickExpr) {
  return `<div class="tech-grid">${state.technicians.map(t => `
    <div class="tech-card ${selectedId === t.id ? 'selected' : ''}" onclick="${onclickExpr}(${t.id})">
      <div class="avatar" style="background:${t.avatarColor || '#00a8e8'}">${initials(t.name)}<span class="dot ${t.available ? 'on' : ''}"></span></div>
      <h5>${esc(t.name)}</h5><p>${esc(t.specialty || '')}</p><p>${t.available ? 'Available' : 'Unavailable'}</p>
    </div>`).join('')}</div>`;
}

function adminView() {
  const accepted = state.incidents.filter(i => i.status === 'ACCEPTED');
  const sel = byId(state.incidents, state.selectedIncidentId);
  const assigned = state.workOrders.filter(w => w.status !== 'CANCELLED');
  return `<div class="view-anim">
    ${panelHead('Organize the intervention', 'Accepted incidents wait for you here. Create the work order, assign a technician and schedule the repair.', 'STEP 3 · ADMIN')}
    <h3 class="section-title" style="margin-top:14px">Waiting to be organized</h3>
    <div class="list">
      ${accepted.length ? accepted.map(i => `
        <div class="item-card ${sel && sel.id === i.id ? 'selected' : ''}" onclick="selectForAdmin(${i.id})">
          <div class="item-top"><h4>${esc(i.title)}</h4><span>${prioChip(i.priority)} ${statusChip(i.status)}</span></div>
          <div class="meta">${esc(i.category)} · ${esc(i.address || '')} · ${fmtDate(i.createdAt)}</div>
          <p class="desc">${esc(i.description || '')}</p>
        </div>`).join('') : '<div class="empty"><span class="big">▦</span>No accepted incident waiting. Accept one in the Agent view first.</div>'}
    </div>
    ${sel ? `
    <h3 class="section-title">New work order — ${esc(sel.title)}</h3>
    <div class="f-grid">
      <div class="field full"><label>Work order title</label><input id="woTitle" value="Repair: ${esc(sel.title)}"></div>
      <div class="field full"><label>Description</label><textarea id="woDesc" placeholder="What must be done on site?"></textarea></div>
      <div class="field"><label>Planned date</label><input type="date" id="woDate" value="${new Date(Date.now() + 86400000).toISOString().slice(0, 10)}"></div>
      <div class="field"><label>Start time · duration (min)</label>
        <div style="display:flex;gap:8px"><input type="time" id="woTime" value="08:00"><input type="number" id="woDuration" value="120" min="15" step="15"></div></div>
    </div>
    <div class="field" style="margin-top:14px"><label>Assign a technician</label>${techCards(state.adminTechId, 'pickAdminTech')}</div>
    <button class="btn btn-primary btn-block" onclick="submitWorkOrder(${sel.id})">${ICONS.calendar} Create work order (one per incident)</button>` : ''}
    <h3 class="section-title">Work orders board</h3>
    <div class="list">
      ${assigned.length ? assigned.map(w => `
        <div class="item-card" onclick="openDrawer(${w.incidentId})">
          <div class="item-top"><h4>${esc(w.title)}</h4><span>${prioChip(w.priority)} ${statusChip(w.status)}</span></div>
          <div class="meta">Incident: ${esc(w.incidentTitle || '#' + w.incidentId)} · ${w.plannedDate ? 'Planned ' + w.plannedDate + ' ' + (w.startTime || '') : 'Not scheduled yet'}</div>
          ${w.technicianId ? `<div class="meta">Technician: <b>${esc(techName(w.technicianId))}</b></div>` : `
            <div class="mini-actions"><select id="assign-${w.id}" style="flex:1;border:2px solid var(--line);border-radius:10px;padding:7px;font-weight:800">
              ${state.technicians.map(t => `<option value="${t.id}">${esc(t.name)} — ${esc(t.specialty || '')}</option>`).join('')}</select>
            <button class="mini-btn primary" onclick="event.stopPropagation();assignTech(${w.id})">Assign</button></div>`}
          ${w.progressPercent != null ? progressBar(w.progressPercent) : ''}
          ${w.status === 'ASSIGNED' ? `<div class="mini-actions"><input type="date" id="sched-${w.id}" style="border:2px solid var(--line);border-radius:10px;padding:6px;font-weight:800">
            <button class="mini-btn" onclick="event.stopPropagation();scheduleWo(${w.id})">Schedule repair</button></div>` : ''}
        </div>`).join('') : '<div class="empty"><span class="big">▤</span>No work orders yet.</div>'}
    </div>
  </div>`;
}

function ringSvg(pct) {
  const r = 62, c = 2 * Math.PI * r, off = c * (1 - pct / 100);
  return `<div class="ring"><svg width="150" height="150">
    <circle cx="75" cy="75" r="${r}" fill="none" stroke="#e2effa" stroke-width="13"/>
    <circle cx="75" cy="75" r="${r}" fill="none" stroke="url(#rg)" stroke-width="13" stroke-linecap="round"
      stroke-dasharray="${c}" stroke-dashoffset="${off}" style="transition:stroke-dashoffset .6s cubic-bezier(.2,.8,.3,1)"/>
    <defs><linearGradient id="rg" x1="0" x2="1"><stop offset="0" stop-color="#00a8e8"/><stop offset="1" stop-color="#1fbf8f"/></linearGradient></defs>
  </svg><div class="ring-val"><div>${pct}<small>%</small></div></div></div>`;
}

function technicianView() {
  const mine = state.workOrders.filter(w => w.technicianId === state.techId && w.status !== 'CANCELLED');
  const sel = byId(state.workOrders, state.selectedWoId);
  const intervention = sel ? state.interventions.find(iv => iv.workOrderId === sel.id) : null;
  const pct = intervention ? intervention.progressPercent : state.techProgress;
  return `<div class="view-anim">
    ${panelHead('Execute & update', 'You are on the field. Start the intervention, move the progress ring as you work, then record the final result with photos.', 'STEP 4 · TECHNICIAN')}
    <div class="field" style="margin-top:10px"><label>Who are you?</label>${techCards(state.techId, 'pickTech')}</div>
    <h3 class="section-title">My assigned work orders</h3>
    <div class="list">
      ${mine.length ? mine.map(w => `
        <div class="item-card ${sel && sel.id === w.id ? 'selected' : ''}" onclick="selectWo(${w.id})">
          <div class="item-top"><h4>${esc(w.title)}</h4><span>${prioChip(w.priority)} ${statusChip(w.status)}</span></div>
          <div class="meta">${esc(w.incidentTitle || '')} · ${esc(w.address || '')} ${w.plannedDate ? '· Planned ' + w.plannedDate : ''}</div>
          ${w.progressPercent != null ? progressBar(w.progressPercent) : ''}
        </div>`).join('') : '<div class="empty"><span class="big">⚙</span>No work order assigned to this technician yet.</div>'}
    </div>
    ${sel ? `
    <h3 class="section-title">${esc(sel.title)}</h3>
    ${!intervention ? `
      <p class="desc" style="font-weight:700;color:#41678a">Assigned and scheduled by the municipality responsible. Ready to go on site?</p>
      <button class="btn btn-primary btn-block" onclick="startIntervention(${sel.id})">${ICONS.play} Start intervention</button>` : `
      <div class="ring-wrap">
        ${ringSvg(intervention.completedAt ? 100 : state.techProgress)}
        <div style="flex:1;min-width:220px">
          <div class="field"><label>Progress — ${intervention.completedAt ? 'completed' : state.techProgress + '%'}</label>
          <input type="range" min="0" max="100" step="5" value="${intervention.completedAt ? 100 : state.techProgress}"
            ${intervention.completedAt ? 'disabled' : ''} oninput="state.techProgress=Number(this.value);renderRole(true)">
          </div>
          <div class="field" style="margin-top:10px"><label>Work description</label>
            <textarea id="techDesc" ${intervention.completedAt ? 'disabled' : ''} placeholder="What are you doing right now?">${esc(intervention.workDescription || '')}</textarea></div>
          ${intervention.completedAt ? '' : `<button class="btn btn-ghost btn-block" onclick="updateProgress(${intervention.id})">Update progress</button>`}
        </div>
      </div>
      ${intervention.completedAt ? `
        <div class="verify-box"><h4>Result recorded</h4><p>${esc(intervention.result || '')}</p>
        <p style="margin-top:4px">Completed ${fmtDate(intervention.completedAt)} — the citizen can now verify the resolution.</p></div>
        ${photosHtml(intervention.resultPhotoUrls)}` : `
        <div class="f-grid">
          <div class="field full"><label>Final result (required to complete)</label>
            <textarea id="techResult" placeholder="e.g. Lamp replaced and tested — street is lit again."></textarea></div>
          <div class="field full"><label>Result photos</label>
            <label class="dropzone" for="techFiles">${ICONS.camera}<div style="font-weight:900;color:var(--navy2)">Upload "after" photos</div></label>
            <input type="file" id="techFiles" accept="image/*" multiple style="display:none" onchange="techPhotoFiles=this.files">
          </div>
        </div>
        <button class="btn btn-green btn-block" onclick="completeIntervention(${intervention.id})">${ICONS.check} Complete repair · record result</button>`}
    `}` : ''}
  </div>`;
}

function renderRole(keepScroll) {
  const panel = document.getElementById('rolePanel');
  const y = panel.scrollTop;
  panel.innerHTML = state.role === 'citizen' ? citizenView()
    : state.role === 'agent' ? agentView()
    : state.role === 'admin' ? adminView() : technicianView();
  // Animate progress bars after insertion
  requestAnimationFrame(() => document.querySelectorAll('.progress i').forEach(el => { el.style.width = el.dataset.w + '%'; }));
  if (keepScroll) panel.scrollTop = y;
}

/* ---------------- Render: map ---------------- */
function latLngToPct(lat, lng) {
  const x = ((lng - MAP.minLng) / (MAP.maxLng - MAP.minLng)) * 100;
  const y = 100 - ((lat - MAP.minLat) / (MAP.maxLat - MAP.minLat)) * 100;
  return { x: Math.max(3, Math.min(97, x)), y: Math.max(6, Math.min(96, y)) };
}
function renderMap() {
  const map = document.getElementById('cityMap');
  if (!map.dataset.built) {
    map.dataset.built = '1';
    const streets = [
      ['left:6%;top:24%;width:88%;height:13px'], ['left:6%;top:52%;width:88%;height:13px;transform:rotate(-2deg)'],
      ['left:18%;top:0;width:13px;height:100%'], ['left:48%;top:0;width:13px;height:100%;transform:rotate(1.5deg)'],
      ['left:76%;top:0;width:13px;height:100%'], ['left:0;top:76%;width:100%;height:11px']
    ];
    map.innerHTML = streets.map(s => `<div class="street" style="${s}"></div>`).join('') +
      `<svg class="route" viewBox="0 0 100 100" preserveAspectRatio="none"><path d="M4 82 C30 60, 42 44, 55 38 S 84 18, 96 12"/></svg>
       <div id="pinsLayer" style="position:absolute;inset:0"></div><div id="draftLayer" style="position:absolute;inset:0"></div>`;
    map.addEventListener('click', onMapClick);
  }
  const layer = document.getElementById('pinsLayer');
  layer.innerHTML = state.incidents.map(i => {
    const p = latLngToPct(i.latitude, i.longitude);
    const c = STATUS_COLORS[i.status] || '#00a8e8';
    return `<div class="map-pin" style="left:${p.x}%;top:${p.y}%" title="${esc(i.title)}" onclick="event.stopPropagation();openDrawer(${i.id})">
      <span class="pulse"></span><div class="pin-head" style="background:${c}">${i.id}</div></div>`;
  }).join('');
  const draft = document.getElementById('draftLayer');
  if (state.role === 'citizen') {
    const p = latLngToPct(state.draftPin.lat, state.draftPin.lng);
    draft.innerHTML = `<div class="draft-pin" style="left:${p.x}%;top:${p.y}%"><div class="pin-head">${ICONS.pin}</div></div>`;
  } else draft.innerHTML = '';
  const hint = document.getElementById('mapHint');
  hint.textContent = state.role === 'citizen'
    ? 'Click the map to pin the incident location'
    : 'Pulsing pins = incidents · click a pin for details';
  const legend = document.getElementById('mapLegend');
  const counts = {};
  state.incidents.forEach(i => counts[i.status] = (counts[i.status] || 0) + 1);
  legend.innerHTML = Object.entries(counts).map(([s, n]) =>
    `<span><i style="background:${STATUS_COLORS[s]}"></i>${s.replace('_', ' ')} · ${n}</span>`).join('');
}
function onMapClick(ev) {
  if (state.role !== 'citizen') return;
  const map = document.getElementById('cityMap');
  const r = map.getBoundingClientRect();
  const x = (ev.clientX - r.left) / r.width, y = (ev.clientY - r.top) / r.height;
  state.draftPin.lng = MAP.minLng + x * (MAP.maxLng - MAP.minLng);
  state.draftPin.lat = MAP.maxLat - y * (MAP.maxLat - MAP.minLat);
  const latEl = document.getElementById('pinLat'), lngEl = document.getElementById('pinLng');
  if (latEl) latEl.textContent = state.draftPin.lat.toFixed(4);
  if (lngEl) lngEl.textContent = state.draftPin.lng.toFixed(4);
  renderMap();
}

/* ---------------- Citizen actions ---------------- */
function addPhotoUrl() {
  const input = document.getElementById('rPhotoUrl');
  const v = input.value.trim();
  if (!v) return;
  state.draftPhotoUrls.push(v); input.value = '';
  renderDraftThumbs();
}
function renderDraftThumbs() {
  const box = document.getElementById('draftThumbs');
  if (box) box.innerHTML = state.draftPhotoUrls.map((u, idx) =>
    `<span class="thumb"><img src="${esc(u)}" alt="" onerror="this.parentElement.style.display='none'"><button type="button" onclick="removeDraftPhoto(${idx})">×</button></span>`).join('');
}
function removeDraftPhoto(idx) { state.draftPhotoUrls.splice(idx, 1); renderDraftThumbs(); }
function previewFiles(input) {
  state.draftFiles = [...input.files];
  const box = document.getElementById('fileThumbs');
  box.innerHTML = state.draftFiles.map(f =>
    `<span class="thumb"><img src="${URL.createObjectURL(f)}" alt=""></span>`).join('');
}
async function uploadFiles(endpoint, files) {
  if (!files.length) return;
  const fd = new FormData();
  files.forEach(f => fd.append('files', f));
  await api(endpoint, { method: 'POST', body: fd });
}
async function submitReport(ev) {
  ev.preventDefault();
  const btn = document.getElementById('reportBtn');
  btn.disabled = true; btn.innerHTML = '<span class="spin"></span> Sending to the municipality…';
  const payload = {
    title: document.getElementById('rTitle').value.trim(),
    description: document.getElementById('rDesc').value.trim(),
    category: document.getElementById('rCategory').value,
    latitude: Number(state.draftPin.lat.toFixed(4)), longitude: Number(state.draftPin.lng.toFixed(4)),
    address: document.getElementById('rAddress').value.trim(),
    citizenId: CITIZEN_ID, citizenName: CITIZEN_NAME,
    photoUrls: state.draftPhotoUrls
  };
  try {
    if (state.online) {
      const created = await api('/api/incidents', jsonOpts('POST', payload));
      if (state.draftFiles.length) await uploadFiles(`/api/incidents/${created.id}/photos`, state.draftFiles);
      toast('Incident reported — the agent will review it. Track it below!');
    } else {
      const id = Math.max(0, ...state.incidents.map(i => i.id)) + 1;
      state.incidents.unshift({ ...payload, id, status: 'REPORTED', priority: null, severity: null,
        photoUrls: [...payload.photoUrls, ...state.draftFiles.map(() => 'demo-photo')], createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(), rejectionReason: null, reviewedBy: null, reviewedAt: null,
        workOrderId: null, workOrderProgress: null, resolutionVerified: null, citizenId: CITIZEN_ID });
      toast('Demo mode: incident reported locally (start the backend to persist it).');
    }
    state.draftPhotoUrls = []; state.draftFiles = [];
    refreshStats();
    if (state.online) await load(); else renderAll();
  } catch (e) {
    toast('Could not report: ' + e.message, true);
  } finally {
    btn.disabled = false; btn.innerHTML = ICONS.send + ' Report incident';
  }
  return false;
}

/* ---------------- Agent actions ---------------- */
function selectForReview(id) {
  const inc = byId(state.incidents, id);
  state.review = { incidentId: id, decision: 'ACCEPT', priority: inc.priority || 'HIGH',
    category: inc.category || '', severity: 'MODERATE', reason: '', reviewedBy: 'Nadia Agent' };
  renderRole();
}
function setDecision(d) { state.review.decision = d; renderRole(); }
function setPriority(p) { state.review.priority = p; renderRole(); }
async function submitReview() {
  const d = state.review;
  const body = { decision: d.decision, category: document.getElementById('revCategory')?.value || d.category,
    priority: d.priority, severity: document.getElementById('revSeverity')?.value || d.severity,
    rejectionReason: d.decision === 'REJECT' ? (document.getElementById('revReason')?.value || d.reason) : null,
    reviewedBy: d.reviewedBy };
  try {
    if (state.online) {
      await api(`/api/incidents/${d.incidentId}/review`, jsonOpts('PATCH', body));
      toast(d.decision === 'ACCEPT' ? 'Accepted — the responsible admin can now organize the intervention.' : 'Rejected — the citizen was notified with the reason.');
    } else {
      const inc = byId(state.incidents, d.incidentId);
      if (d.decision === 'REJECT' && !body.rejectionReason) throw new Error('A rejection reason is required.');
      inc.status = d.decision === 'ACCEPT' ? 'ACCEPTED' : 'REJECTED';
      inc.category = body.category; inc.priority = body.priority; inc.severity = body.severity;
      inc.rejectionReason = body.rejectionReason; inc.reviewedBy = body.reviewedBy;
      inc.reviewedAt = new Date().toISOString(); inc.updatedAt = inc.reviewedAt;
      toast('Demo mode: incident ' + inc.status.toLowerCase() + '.');
    }
    state.review.incidentId = null; refreshStats();
    if (state.online) await load(); else renderAll();
  } catch (e) { toast(e.message, true); }
}

/* ---------------- Admin actions ---------------- */
function selectForAdmin(id) { state.selectedIncidentId = id; state.adminTechId = state.adminTechId || 1; renderRole(); }
function pickAdminTech(id) { state.adminTechId = id; renderRole(); }
async function submitWorkOrder(incidentId) {
  const body = {
    incidentId, title: document.getElementById('woTitle').value.trim(),
    description: document.getElementById('woDesc').value.trim(),
    plannedDate: document.getElementById('woDate').value || null,
    startTime: document.getElementById('woTime').value || null,
    estimatedDuration: Number(document.getElementById('woDuration').value || 120),
    technicianId: state.adminTechId || null
  };
  try {
    if (state.online) {
      await api('/api/work-orders', jsonOpts('POST', body));
      toast('Work order created' + (body.technicianId ? ' and assigned to ' + techName(body.technicianId) : '') + '.');
    } else {
      const inc = byId(state.incidents, incidentId);
      const id = Math.max(0, ...state.workOrders.map(w => w.id)) + 1;
      state.workOrders.unshift({ id, ...body, status: body.technicianId ? 'ASSIGNED' : 'PENDING',
        priority: inc.priority, progressPercent: null, resultNotes: null,
        incidentTitle: inc.title, latitude: inc.latitude, longitude: inc.longitude, address: inc.address, interventionId: null });
      inc.status = body.technicianId ? 'ASSIGNED' : 'ACCEPTED'; inc.workOrderId = id;
      toast('Demo mode: work order created locally.');
    }
    state.selectedIncidentId = null; refreshStats();
    if (state.online) await load(); else renderAll();
  } catch (e) { toast(e.message, true); }
}
async function assignTech(woId) {
  const techId = Number(document.getElementById('assign-' + woId).value);
  try {
    let wo;
    if (state.online) { wo = await api(`/api/work-orders/${woId}/assign?technicianId=${techId}`, { method: 'PATCH' }); }
    else { wo = byId(state.workOrders, woId); wo.technicianId = techId; wo.status = 'ASSIGNED';
      const inc = byId(state.incidents, wo.incidentId); if (inc) inc.status = 'ASSIGNED'; }
    toast('Assigned to ' + techName(techId) + ' — incident is now ASSIGNED.');
    refreshStats();
    if (state.online) await load(); else renderAll();
  } catch (e) { toast(e.message, true); }
}
async function scheduleWo(woId) {
  const date = document.getElementById('sched-' + woId).value;
  if (!date) { toast('Pick a planned date first.', true); return; }
  try {
    if (state.online) await api(`/api/work-orders/${woId}/schedule`, jsonOpts('PATCH', { plannedDate: date }));
    else byId(state.workOrders, woId).plannedDate = date;
    toast('Repair scheduled for ' + date + '.');
    if (state.online) await load(); else renderAll();
  } catch (e) { toast(e.message, true); }
}

/* ---------------- Technician actions ---------------- */
function pickTech(id) { state.techId = id; state.selectedWoId = null; renderRole(); }
function selectWo(id) {
  state.selectedWoId = id;
  const iv = state.interventions.find(x => x.workOrderId === id);
  state.techProgress = iv ? iv.progressPercent : 0;
  renderRole();
}
async function startIntervention(woId) {
  try {
    if (state.online) {
      await api(`/api/interventions/start?workOrderId=${woId}`, { method: 'POST' });
      toast('Intervention started — incident is now IN_PROGRESS.');
    } else {
      const wo = byId(state.workOrders, woId);
      const id = Math.max(0, ...state.interventions.map(x => x.id)) + 1;
      state.interventions.unshift({ id, workOrderId: woId, workOrderTitle: wo.title, technicianId: wo.technicianId,
        startDateTime: new Date().toISOString(), completedAt: null, workDate: new Date().toISOString().slice(0, 10),
        workDescription: '', result: null, progressPercent: 0, resultPhotoUrls: [] });
      wo.status = 'IN_PROGRESS'; wo.interventionId = id; wo.progressPercent = 0;
      const inc = byId(state.incidents, wo.incidentId); if (inc) { inc.status = 'IN_PROGRESS'; inc.workOrderProgress = 0; }
      state.techProgress = 0;
      toast('Demo mode: intervention started locally.');
    }
    refreshStats();
    if (state.online) await load(); else renderAll();
    state.selectedWoId = woId; renderRole();
  } catch (e) { toast(e.message, true); }
}
async function updateProgress(interventionId) {
  const body = { progressPercent: state.techProgress, workDescription: document.getElementById('techDesc')?.value || '' };
  try {
    if (state.online) await api(`/api/interventions/${interventionId}/progress`, jsonOpts('PATCH', body));
    else {
      const iv = byId(state.interventions, interventionId);
      iv.progressPercent = body.progressPercent; iv.workDescription = body.workDescription;
      const wo = byId(state.workOrders, iv.workOrderId); if (wo) wo.progressPercent = iv.progressPercent;
      const inc = byId(state.incidents, wo.incidentId); if (inc) inc.workOrderProgress = iv.progressPercent;
    }
    toast('Progress updated: ' + body.progressPercent + '%');
    if (state.online) await load(); else renderAll();
    state.selectedWoId = byId(state.interventions, interventionId)?.workOrderId; renderRole();
  } catch (e) { toast(e.message, true); }
}
async function completeIntervention(interventionId) {
  const result = document.getElementById('techResult')?.value.trim();
  if (!result) { toast('Write the final result before completing.', true); return; }
  const body = { progressPercent: 100, result, workDescription: document.getElementById('techDesc')?.value || '' };
  try {
    if (state.online) {
      await api(`/api/interventions/${interventionId}/complete`, jsonOpts('PATCH', body));
      const files = document.getElementById('techFiles')?.files;
      if (files && files.length) await uploadFiles(`/api/interventions/${interventionId}/photos`, [...files]);
      toast('Repair completed — incident RESOLVED. The citizen can verify now.');
    } else {
      const iv = byId(state.interventions, interventionId);
      iv.progressPercent = 100; iv.result = result; iv.completedAt = new Date().toISOString();
      const wo = byId(state.workOrders, iv.workOrderId);
      if (wo) { wo.status = 'COMPLETED'; wo.progressPercent = 100; wo.resultNotes = result; }
      const inc = wo && byId(state.incidents, wo.incidentId);
      if (inc) { inc.status = 'RESOLVED'; inc.workOrderProgress = 100; }
      toast('Demo mode: repair completed locally.');
    }
    if (state.online) await load(); else renderAll();
    state.selectedWoId = byId(state.interventions, interventionId)?.workOrderId; renderRole();
  } catch (e) { toast(e.message, true); }
}

/* ---------------- Drawer / timeline / verification ---------------- */
const STEPS = ['Reported', 'Reviewed', 'Assigned', 'In progress', 'Resolved', 'Verified'];
function stepIndex(status) {
  return { REPORTED: 0, UNDER_REVIEW: 1, ACCEPTED: 1, REJECTED: 1, ASSIGNED: 2, IN_PROGRESS: 3, RESOLVED: 4, VERIFIED: 5, CLOSED: 5, CANCELLED: 0 }[status] ?? 0;
}
const ACTOR_COLORS = { CITIZEN: '#ff7a45', 'MUNICIPALITY AGENT': '#0fb5ba', 'MUNICIPALITY RESPONSIBLE': '#7c5cff', TECHNICIAN: '#ffb020', RESOLUTION: '#1fbf8f' };
function localTimeline(inc) {
  const ev = [{ actor: 'CITIZEN', action: 'Reported incident', detail: inc.title, at: inc.createdAt }];
  if (inc.reviewedAt) ev.push({ actor: 'MUNICIPALITY AGENT', action: 'Review & validate',
    detail: inc.status === 'REJECTED' ? 'Rejected: ' + (inc.rejectionReason || '') : `Accepted - category ${inc.category} - priority ${inc.priority}`, at: inc.reviewedAt });
  const wo = state.workOrders.find(w => w.incidentId === inc.id);
  if (wo) ev.push({ actor: 'MUNICIPALITY RESPONSIBLE', action: 'Work order created', detail: wo.title + (wo.technicianId ? ' - technician #' + wo.technicianId : ''), at: inc.updatedAt });
  const iv = wo && state.interventions.find(x => x.workOrderId === wo.id);
  if (iv) {
    ev.push({ actor: 'TECHNICIAN', action: 'Intervention started', detail: iv.workDescription || '', at: iv.startDateTime });
    if (iv.completedAt) ev.push({ actor: 'TECHNICIAN', action: 'Result recorded', detail: iv.result || '', at: iv.completedAt });
  }
  if (inc.resolutionVerified != null) ev.push({ actor: 'RESOLUTION', action: inc.resolutionVerified ? 'Resolution verified' : 'Resolution disputed', detail: '', at: inc.updatedAt });
  return ev.sort((a, b) => new Date(a.at) - new Date(b.at));
}
async function openDrawer(id) {
  const inc = byId(state.incidents, id);
  if (!inc) return;
  state.drawerIncidentId = id;
  state.timeline = localTimeline(inc);
  renderDrawer(inc);
  document.getElementById('drawerScrim').classList.add('open');
  document.getElementById('drawer').classList.add('open');
  document.getElementById('drawer').setAttribute('aria-hidden', 'false');
  if (state.online) {
    try {
      state.timeline = await api(`/api/incidents/${id}/timeline`);
      renderDrawer(byId(state.incidents, id) || inc);
    } catch (_) {}
  }
}
function closeDrawer() {
  document.getElementById('drawerScrim').classList.remove('open');
  document.getElementById('drawer').classList.remove('open');
}
function renderDrawer(inc) {
  const idx = stepIndex(inc.status);
  const fillPct = (idx / (STEPS.length - 1)) * 84;
  const wo = state.workOrders.find(w => w.incidentId === inc.id);
  const drawer = document.getElementById('drawer');
  drawer.innerHTML = `
    <button class="drawer-close" onclick="closeDrawer()" aria-label="Close">✕</button>
    <div style="display:flex;gap:8px;flex-wrap:wrap">${statusChip(inc.status)} ${prioChip(inc.priority)}</div>
    <h2 style="margin-top:10px">${esc(inc.title)}</h2>
    <p class="sub">${esc(inc.description || '')}</p>
    ${photosHtml(inc.photoUrls)}
    <dl class="kv">
      <dt>Category</dt><dd>${esc(inc.category || '—')}</dd>
      <dt>Address</dt><dd>${esc(inc.address || '—')}</dd>
      <dt>Location</dt><dd>${inc.latitude}, ${inc.longitude}</dd>
      <dt>Reported by</dt><dd>${esc(inc.citizenName || ('Citizen #' + inc.citizenId))} · ${fmtDate(inc.createdAt)}</dd>
      ${inc.reviewedBy ? `<dt>Reviewed by</dt><dd>${esc(inc.reviewedBy)} · ${fmtDate(inc.reviewedAt)}</dd>` : ''}
      ${wo ? `<dt>Work order</dt><dd>${esc(wo.title)} (${wo.status})</dd>` : ''}
      ${wo && wo.technicianId ? `<dt>Technician</dt><dd>${esc(techName(wo.technicianId))}</dd>` : ''}
      ${wo && wo.plannedDate ? `<dt>Planned</dt><dd>${wo.plannedDate} ${wo.startTime || ''} (${wo.estimatedDuration || '?'} min)</dd>` : ''}
      ${inc.status === 'REJECTED' ? `<dt>Reason</dt><dd>${esc(inc.rejectionReason || '')}</dd>` : ''}
    </dl>
    ${inc.workOrderProgress != null ? progressBar(inc.workOrderProgress) : ''}
    <div class="stepper"><div class="fill-line" style="width:${fillPct}%"></div>
      ${STEPS.map((s, i) => `<div class="step ${i < idx ? 'done' : i === idx ? 'now' : ''}"><div class="dot">${i < idx ? '✓' : i + 1}</div><span>${s}</span></div>`).join('')}
    </div>
    <h3 class="section-title">Status tracking timeline</h3>
    <div class="timeline">
      ${state.timeline.map((e, i) => `
        <div class="tl-event" style="animation-delay:${i * 90}ms">
          <span class="actor" style="background:${ACTOR_COLORS[e.actor] || '#00a8e8'}">${esc(e.actor)}</span>
          <h5>${esc(e.action)}</h5><p>${esc(e.detail || '')}</p><time>${fmtDate(e.at)}</time>
        </div>`).join('')}
    </div>
    ${inc.status === 'RESOLVED' ? `
    <div class="verify-box">
      <h4>Resolution verification</h4>
      <p>The technician recorded a result. Is the problem really fixed?</p>
      <div class="field" style="margin-top:10px"><label>Your feedback</label>
        <textarea id="verifyFeedback" placeholder="e.g. Perfect, thank you!"></textarea></div>
      <div style="display:flex;gap:9px;margin-top:12px">
        <button class="btn btn-green" style="flex:1" onclick="verifyResolution(${inc.id}, true)">✓ Yes, resolved</button>
        <button class="btn btn-red" style="flex:1" onclick="verifyResolution(${inc.id}, false)">✕ Not fixed</button>
      </div>
    </div>` : ''}
    ${inc.status === 'VERIFIED' ? `<div class="verify-box"><h4>✓ Resolution verified</h4><p>Thank you! This case is closed-worthy — the municipality keeps the full history in the timeline above.</p></div>` : ''}
  `;
  requestAnimationFrame(() => drawer.querySelectorAll('.progress i').forEach(el => { el.style.width = el.dataset.w + '%'; }));
}
async function verifyResolution(incidentId, resolved) {
  const feedback = document.getElementById('verifyFeedback')?.value.trim() || (resolved ? 'Verified by the citizen.' : 'Problem still there.');
  try {
    if (state.online) {
      await api('/api/confirmations', jsonOpts('POST', { incidentId, isResolved: resolved, feedback, confirmedBy: CITIZEN_NAME }));
      toast(resolved ? 'Resolution verified — incident VERIFIED. Thank you!' : 'Disputed — the team will resume work on it.');
    } else {
      const inc = byId(state.incidents, incidentId);
      inc.status = resolved ? 'VERIFIED' : 'IN_PROGRESS'; inc.resolutionVerified = resolved; inc.updatedAt = new Date().toISOString();
      toast(resolved ? 'Demo mode: resolution verified locally.' : 'Demo mode: sent back to IN_PROGRESS locally.');
    }
    if (state.online) await load(); else renderAll();
    const inc = byId(state.incidents, incidentId);
    if (inc) { state.timeline = localTimeline(inc); renderDrawer(inc); }
  } catch (e) { toast(e.message, true); }
}

/* ---------------- Sky windows ---------------- */
function buildWindows() {
  const box = document.getElementById('windows');
  let html = '';
  for (let i = 0; i < 90; i++) {
    const x = Math.random() * 98, y = 15 + Math.random() * 80;
    html += `<span class="win" style="left:${x}%;bottom:${y}px;animation-delay:${(Math.random() * 4).toFixed(1)}s"></span>`;
  }
  box.innerHTML = html;
}

/* ---------------- Boot ---------------- */
function renderAll() {
  renderChrome(); renderActors(); renderStats(); renderRole(); renderMap();
}
buildWindows();
load();

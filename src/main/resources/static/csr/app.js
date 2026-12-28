'use strict';

const state = {
  view: 'dashboard',
  etudiants: [],
  enseignants: [],
  entreprises: [],
  stages: [],
  selectedStageId: null,
  activeTab: 'etapes',
  filters: { encadrantId: '', etudiantId: '' },
};

const LIBELLES = {
  PLANIFIE: 'Planifié',
  EN_COURS: 'En cours',
  TERMINE: 'Terminé',
  ANNULE: 'Annulé',
  A_FAIRE: 'À faire',
  VALIDEE: 'Validée',
  OBSERVATION: 'Observation',
  RECOMMANDATION: 'Recommandation',
};

const $ = (sel) => document.querySelector(sel);
const $$ = (sel) => Array.from(document.querySelectorAll(sel));

function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === null || v === undefined) continue;
    if (k === 'class') node.className = v;
    else if (k === 'text') node.textContent = String(v);
    else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2), v);
    else node.setAttribute(k, String(v));
  }
  for (const child of children) {
    if (child === null || child === undefined) continue;
    node.append(typeof child === 'string' ? document.createTextNode(child) : child);
  }
  return node;
}

function showFeedback(message, type = 'success') {
  const box = $('#feedback');
  box.textContent = message;
  box.className = `feedback is-${type}`;
  box.setAttribute('role', type === 'error' ? 'alert' : 'status');
  box.hidden = false;
}

function clearFeedback() {
  $('#feedback').hidden = true;
}

async function api(url, options = {}) {
  const opts = {
    headers: { Accept: 'application/json', ...(options.body ? { 'Content-Type': 'application/json' } : {}) },
    ...options,
  };
  const res = await fetch(url, opts);
  if (res.status === 204) return null;
  const isJson = (res.headers.get('Content-Type') || '').includes('json');
  const data = isJson ? await res.json() : null;
  if (!res.ok) {
    const err = new Error(data?.message || `Erreur HTTP ${res.status}`);
    err.status = res.status;
    err.erreursChamps = data?.erreursChamps || {};
    throw err;
  }
  return data;
}

function badge(code) {
  return el('span', {
    class: `badge badge-${String(code).toLowerCase()}`,
    text: LIBELLES[code] || code,
  });
}

function formatDate(iso) {
  if (!iso) return '—';
  return iso.slice(0, 10).split('-').reverse().join('/');
}

function formatDateTime(iso) {
  if (!iso) return '—';
  return `${formatDate(iso)} ${iso.slice(11, 16)}`;
}

// --- Confirm dialog ---
function confirmAction(title, message) {
  const dlg = $('#modal-confirm');
  $('#modal-confirm-title').textContent = title;
  $('#modal-confirm-message').textContent = message;
  return new Promise((resolve) => {
    const onClose = () => {
      const val = dlg.returnValue;
      dlg.returnValue = '';
      resolve(val === 'confirm');
    };
    dlg.addEventListener('close', onClose, { once: true });
    dlg.showModal();
  });
}

// --- Generic form modal ---
let currentFormHandler = null;

function openFormModal({ title, fields, onSubmit }) {
  const dlg = $('#modal-form');
  const container = $('#dynamic-form-fields');
  const errBox = $('#modal-form-error');
  $('#modal-form-title').textContent = title;
  errBox.hidden = true;
  errBox.textContent = '';
  container.replaceChildren();

  fields.forEach((f, idx) => {
    const id = `field-${f.name}`;
    const wrapper = el('div', { class: 'form-field' });
    const label = el('label', { for: id }, f.label, f.required ? ' *' : '');
    let control;

    if (f.type === 'select') {
      control = el('select', { id, name: f.name, ...(f.required ? { required: '' } : {}) });
      if (f.placeholder) control.append(el('option', { value: '', text: f.placeholder }));
      for (const opt of f.options || []) {
        const optionEl = el('option', { value: opt.value, text: opt.label });
        if (String(opt.value) === String(f.value ?? '')) optionEl.selected = true;
        control.append(optionEl);
      }
    } else if (f.type === 'textarea') {
      control = el('textarea', { id, name: f.name, ...(f.required ? { required: '' } : {}) });
      control.value = f.value ?? '';
    } else {
      control = el('input', {
        id,
        name: f.name,
        type: f.type || 'text',
        value: f.value ?? '',
        ...(f.required ? { required: '' } : {}),
        ...(f.min !== undefined ? { min: f.min } : {}),
        ...(f.max !== undefined ? { max: f.max } : {}),
        ...(f.type === 'email' || f.type === 'url' ? { autocorrect: 'off', autocapitalize: 'none', spellcheck: 'false' } : {}),
      });
    }

    if (idx === 0) control.setAttribute('autofocus', '');
    const fieldErr = el('p', { class: 'field-error', id: `err-${f.name}`, hidden: '' });
    control.addEventListener('input', () => {
      control.removeAttribute('aria-invalid');
      fieldErr.hidden = true;
    });
    wrapper.append(label, control, fieldErr);
    container.append(wrapper);
  });

  currentFormHandler = async (e) => {
    e.preventDefault();
    errBox.hidden = true;
    const submitBtn = $('#btn-submit-modal-form');
    submitBtn.disabled = true;
    const formData = new FormData(e.target);
    const payload = {};
    for (const f of fields) {
      let raw = formData.get(f.name);
      if (raw === '' && !f.required) raw = null;
      else if (f.asNumber && raw !== null && raw !== '') raw = Number(raw);
      payload[f.name] = raw;
    }
    try {
      await onSubmit(payload);
      dlg.close();
    } catch (err) {
      errBox.textContent = err.message;
      errBox.hidden = false;
      let firstInvalid = null;
      for (const [fieldName, msg] of Object.entries(err.erreursChamps || {})) {
        const input = container.querySelector(`[name="${fieldName}"]`);
        const msgEl = container.querySelector(`#err-${fieldName}`);
        if (input) {
          input.setAttribute('aria-invalid', 'true');
          input.setAttribute('aria-describedby', `err-${fieldName}`);
          if (!firstInvalid) firstInvalid = input;
        }
        if (msgEl) {
          msgEl.textContent = msg;
          msgEl.hidden = false;
        }
      }
      if (firstInvalid) firstInvalid.focus();
    } finally {
      submitBtn.disabled = false;
    }
  };

  dlg.showModal();
}

// --- Data loading ---
async function loadReferentiels() {
  const [etudiants, enseignants, entreprises] = await Promise.all([
    api('/api/etudiants'),
    api('/api/enseignants'),
    api('/api/entreprises'),
  ]);
  state.etudiants = etudiants;
  state.enseignants = enseignants;
  state.entreprises = entreprises;
  populateFilterSelects();
}

function populateFilterSelects() {
  const encSel = $('#filter-encadrant');
  const etuSel = $('#filter-etudiant');
  encSel.replaceChildren(
    el('option', { value: '', text: 'Tous les encadrants' }),
    ...state.enseignants.map((e) => el('option', { value: e.id, text: e.nomComplet }))
  );
  encSel.value = state.filters.encadrantId;

  etuSel.replaceChildren(
    el('option', { value: '', text: 'Tous les étudiants' }),
    ...state.etudiants.map((e) => el('option', { value: e.id, text: `${e.nomComplet} (${e.matricule})` }))
  );
  etuSel.value = state.filters.etudiantId;
}

async function loadDashboard() {
  await loadReferentiels();
  const [stats, stages] = await Promise.all([api('/api/stages/statistiques'), api('/api/stages')]);
  state.stages = stages;

  const cards = [
    { label: 'Total stages', value: stats.total },
    { label: 'Planifiés', value: stats.parStatut?.PLANIFIE ?? 0 },
    { label: 'En cours', value: stats.parStatut?.EN_COURS ?? 0 },
    { label: 'Terminés', value: stats.parStatut?.TERMINE ?? 0 },
    { label: 'Sans encadrant', value: stats.sansEncadrant },
    { label: 'Étudiants', value: state.etudiants.length },
    { label: 'Enseignants', value: state.enseignants.length },
    { label: 'Entreprises', value: state.entreprises.length },
  ];
  $('#stats-grid').replaceChildren(
    ...cards.map((c) =>
      el('div', { class: 'stat-card' },
        el('p', { class: 'stat-label', text: c.label }),
        el('p', { class: 'stat-value', text: c.value }))
    )
  );

  const tbody = $('#table-recent-stages tbody');
  const recent = stages.slice(0, 6);
  if (!recent.length) {
    tbody.replaceChildren(el('tr', {}, el('td', { colspan: 6, class: 'empty-state', text: 'Aucun stage enregistré.' })));
    return;
  }
  tbody.replaceChildren(
    ...recent.map((s) =>
      el('tr', {},
        el('th', { scope: 'row', text: s.sujet }),
        el('td', { 'data-label': 'Étudiant', text: s.etudiant.nomComplet }),
        el('td', { 'data-label': 'Entreprise', text: s.entreprise.raisonSociale }),
        el('td', { 'data-label': 'Encadrant', text: s.encadrant ? s.encadrant.nomComplet : 'Non affecté' }),
        el('td', { 'data-label': 'Statut' }, badge(s.statut)),
        el('td', { 'data-label': 'Actions' },
          el('button', {
            type: 'button',
            class: 'btn btn-secondary btn-sm',
            text: 'Ouvrir suivi',
            onclick: () => {
              state.selectedStageId = s.id;
              switchView('stages');
            },
          }))
      )
    )
  );
}

async function loadStages() {
  await loadReferentiels();
  const params = new URLSearchParams();
  if (state.filters.encadrantId) params.set('encadrantId', state.filters.encadrantId);
  if (state.filters.etudiantId) params.set('etudiantId', state.filters.etudiantId);
  const query = params.toString() ? `?${params.toString()}` : '';
  state.stages = await api(`/api/stages${query}`);

  const tbody = $('#table-stages tbody');
  if (!state.stages.length) {
    tbody.replaceChildren(el('tr', {}, el('td', { colspan: 7, class: 'empty-state', text: 'Aucun stage trouvé.' })));
    $('#stage-detail-panel').hidden = true;
    return;
  }

  tbody.replaceChildren(
    ...state.stages.map((s) =>
      el('tr', {},
        el('th', { scope: 'row', text: s.sujet }),
        el('td', { 'data-label': 'Période', text: `${formatDate(s.dateDebut)} → ${formatDate(s.dateFin)}` }),
        el('td', { 'data-label': 'Étudiant', text: s.etudiant.nomComplet }),
        el('td', { 'data-label': 'Entreprise', text: s.entreprise.raisonSociale }),
        el('td', { 'data-label': 'Encadrant', text: s.encadrant ? s.encadrant.nomComplet : 'Non affecté' }),
        el('td', { 'data-label': 'Statut' }, badge(s.statut)),
        el('td', { 'data-label': 'Actions' },
          el('div', { class: 'actions-row' },
            el('button', { type: 'button', class: 'btn btn-primary btn-sm', text: 'Suivi', onclick: () => openStageDetail(s.id).catch((err) => showFeedback(err.message, 'error')) }),
            !s.clos ? el('button', { type: 'button', class: 'btn btn-secondary btn-sm', text: 'Modifier', onclick: () => editStage(s) }) : null,
            !s.clos ? el('button', { type: 'button', class: 'btn btn-secondary btn-sm', text: 'Encadrant', onclick: () => assignEncadrant(s) }) : null,
            el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Supprimer', onclick: () => deleteStage(s) })
          ))
      )
    )
  );

  if (state.selectedStageId && state.stages.some((s) => s.id === state.selectedStageId)) {
    await openStageDetail(state.selectedStageId);
  } else {
    $('#stage-detail-panel').hidden = true;
  }
}

async function openStageDetail(stageId) {
  state.selectedStageId = stageId;
  const stage = await api(`/api/stages/${stageId}`);
  const panel = $('#stage-detail-panel');
  panel.hidden = false;

  $('#detail-stage-title').textContent = stage.sujet;
  $('#detail-stage-meta').textContent =
    `${stage.etudiant.nomComplet} · ${stage.entreprise.raisonSociale} · ` +
    `Encadrant : ${stage.encadrant ? stage.encadrant.nomComplet : 'Non affecté'} · ` +
    `${formatDate(stage.dateDebut)} → ${formatDate(stage.dateFin)}`;
  $('#detail-stage-description').textContent = stage.description || '';

  const lifecycle = $('#detail-stage-lifecycle');
  lifecycle.replaceChildren(badge(stage.statut));
  if (stage.statut === 'PLANIFIE') {
    lifecycle.append(
      el('button', { type: 'button', class: 'btn btn-primary btn-sm', text: 'Démarrer', onclick: () => transitionStage(stage.id, 'demarrer', 'Stage démarré.') }),
      el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Annuler', onclick: () => transitionStage(stage.id, 'annuler', 'Stage annulé.') })
    );
  } else if (stage.statut === 'EN_COURS') {
    lifecycle.append(
      el('button', { type: 'button', class: 'btn btn-primary btn-sm', text: 'Terminer', onclick: () => transitionStage(stage.id, 'terminer', 'Stage terminé.') }),
      el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Annuler', onclick: () => transitionStage(stage.id, 'annuler', 'Stage annulé.') })
    );
  }

  await loadStageSuivi(stage);
}

async function transitionStage(stageId, action, okMsg) {
  try {
    await api(`/api/stages/${stageId}/${action}`, { method: 'POST' });
    showFeedback(okMsg);
    await loadStages();
  } catch (err) {
    showFeedback(err.message, 'error');
  }
}

async function loadStageSuivi(stage) {
  const [etapes, reunions, observations, avancements, livrables] = await Promise.all([
    api(`/api/stages/${stage.id}/etapes`),
    api(`/api/stages/${stage.id}/reunions`),
    api(`/api/stages/${stage.id}/observations`),
    api(`/api/stages/${stage.id}/avancements`),
    api(`/api/stages/${stage.id}/livrables`),
  ]);

  // Étapes
  const listEtapes = $('#list-etapes');
  if (!etapes.length) {
    listEtapes.replaceChildren(el('p', { class: 'empty-state', text: 'Aucune étape définie.' }));
  } else {
    listEtapes.replaceChildren(
      ...etapes.map((e) =>
        el('div', { class: 'item-card' },
          el('div', {},
            el('h4', { text: `${e.ordre}. ${e.titre}` }),
            el('p', { text: `Échéance : ${formatDate(e.dateLimite)}${e.dateValidation ? ` · Validée le ${formatDate(e.dateValidation)}` : ''}` })),
          el('div', { class: 'actions-row' },
            badge(e.statut),
            e.statut === 'A_FAIRE' && stage.encadrant && !stage.clos
              ? el('button', {
                  type: 'button',
                  class: 'btn btn-primary btn-sm',
                  text: 'Valider',
                  onclick: async () => {
                    try {
                      await api(`/api/stages/${stage.id}/etapes/${e.id}/valider?enseignantId=${stage.encadrant.id}`, { method: 'POST' });
                      showFeedback('Étape validée.');
                      await openStageDetail(stage.id);
                    } catch (err) {
                      showFeedback(err.message, 'error');
                    }
                  },
                })
              : null
          )
        )
      )
    );
  }

  // Réunions
  const listReunions = $('#list-reunions');
  if (!reunions.length) {
    listReunions.replaceChildren(el('p', { class: 'empty-state', text: 'Aucune réunion planifiée.' }));
  } else {
    listReunions.replaceChildren(
      ...reunions.map((r) =>
        el('div', { class: 'item-card' },
          el('div', {},
            el('h4', { text: `${formatDateTime(r.dateHeure)} — ${r.lieu}` }),
            el('p', { text: `Ordre du jour : ${r.ordreDuJour}` }),
            r.compteRendu ? el('p', { text: `Compte rendu : ${r.compteRendu}` }) : null),
          stage.encadrant && !stage.clos
            ? el('div', { class: 'actions-row' },
                el('button', { type: 'button', class: 'btn btn-secondary btn-sm', text: 'Modifier', onclick: () => editReunion(stage, r) }),
                el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Supprimer', onclick: () => deleteReunion(stage, r) }))
            : null
        )
      )
    );
  }

  // Observations
  const listObs = $('#list-observations');
  if (!observations.length) {
    listObs.replaceChildren(el('p', { class: 'empty-state', text: 'Aucune observation enregistrée.' }));
  } else {
    listObs.replaceChildren(
      ...observations.map((o) =>
        el('div', { class: 'item-card' },
          el('div', {},
            el('h4', { text: LIBELLES[o.type] || o.type }),
            el('p', { text: o.contenu }),
            el('p', { text: formatDateTime(o.dateCreation) })))
      )
    );
  }

  // Avancements
  const listAv = $('#list-avancements');
  if (!avancements.length) {
    listAv.replaceChildren(el('p', { class: 'empty-state', text: 'Aucun avancement déclaré.' }));
  } else {
    listAv.replaceChildren(
      ...avancements.map((a) =>
        el('div', { class: 'item-card' },
          el('div', {},
            el('h4', { text: `${a.pourcentage} % — ${formatDateTime(a.dateDeclaration)}` }),
            el('div', { class: 'progress-bar' }, el('div', { class: 'progress-fill', style: `width: ${a.pourcentage}%` })),
            el('p', { text: a.description })))
      )
    );
  }

  // Livrables
  const listLiv = $('#list-livrables');
  if (!livrables.length) {
    listLiv.replaceChildren(el('p', { class: 'empty-state', text: 'Aucun livrable déposé.' }));
  } else {
    listLiv.replaceChildren(
      ...livrables.map((l) =>
        el('div', { class: 'item-card' },
          el('div', {},
            el('h4', { text: l.titre }),
            el('p', {}, el('a', { href: l.lien, target: '_blank', rel: 'noopener noreferrer', text: l.lien })),
            l.description ? el('p', { text: l.description }) : null,
            el('p', { text: `Déposé le ${formatDateTime(l.dateDepot)}` })))
      )
    );
  }
}

// --- CRUD Stage & Suivi modals ---
function createStage() {
  openFormModal({
    title: 'Nouveau stage',
    fields: [
      { name: 'sujet', label: 'Sujet', required: true },
      { name: 'description', label: 'Description', type: 'textarea' },
      { name: 'dateDebut', label: 'Date de début', type: 'date', required: true },
      { name: 'dateFin', label: 'Date de fin', type: 'date', required: true },
      {
        name: 'etudiantId', label: 'Étudiant', type: 'select', required: true, asNumber: true,
        placeholder: 'Choisir un étudiant',
        options: state.etudiants.map((e) => ({ value: e.id, label: `${e.nomComplet} (${e.matricule})` })),
      },
      {
        name: 'entrepriseId', label: 'Entreprise', type: 'select', required: true, asNumber: true,
        placeholder: 'Choisir une entreprise',
        options: state.entreprises.map((e) => ({ value: e.id, label: `${e.raisonSociale} (${e.ville})` })),
      },
    ],
    onSubmit: async (payload) => {
      const created = await api('/api/stages', { method: 'POST', body: JSON.stringify(payload) });
      state.selectedStageId = created.id;
      showFeedback('Stage créé avec succès.');
      await loadStages();
    },
  });
}

function editStage(stage) {
  openFormModal({
    title: 'Modifier le stage',
    fields: [
      { name: 'sujet', label: 'Sujet', value: stage.sujet, required: true },
      { name: 'description', label: 'Description', type: 'textarea', value: stage.description || '' },
      { name: 'dateDebut', label: 'Date de début', type: 'date', value: stage.dateDebut, required: true },
      { name: 'dateFin', label: 'Date de fin', type: 'date', value: stage.dateFin, required: true },
      {
        name: 'entrepriseId', label: 'Entreprise', type: 'select', required: true, asNumber: true,
        value: stage.entreprise.id,
        options: state.entreprises.map((e) => ({ value: e.id, label: `${e.raisonSociale} (${e.ville})` })),
      },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}`, { method: 'PUT', body: JSON.stringify(payload) });
      showFeedback('Stage mis à jour.');
      await loadStages();
    },
  });
}

function assignEncadrant(stage) {
  openFormModal({
    title: 'Affecter un encadrant',
    fields: [
      {
        name: 'enseignantId', label: 'Enseignant encadrant', type: 'select', required: true, asNumber: true,
        value: stage.encadrant?.id ?? '',
        placeholder: 'Choisir un enseignant',
        options: state.enseignants.map((e) => ({ value: e.id, label: `${e.nomComplet} (${e.departement})` })),
      },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/encadrant`, { method: 'PUT', body: JSON.stringify(payload) });
      showFeedback('Encadrant affecté.');
      await loadStages();
    },
  });
}

async function deleteStage(stage) {
  const ok = await confirmAction('Supprimer le stage', `Voulez-vous vraiment supprimer « ${stage.sujet} » ?`);
  if (!ok) return;
  try {
    await api(`/api/stages/${stage.id}`, { method: 'DELETE' });
    if (state.selectedStageId === stage.id) state.selectedStageId = null;
    showFeedback('Stage supprimé.');
    await loadStages();
  } catch (err) {
    showFeedback(err.message, 'error');
  }
}

function getSelectedStage() {
  return state.stages.find((s) => s.id === state.selectedStageId) || null;
}

function addEtape() {
  const stage = getSelectedStage();
  if (!stage?.encadrant) return showFeedback('Un encadrant doit être affecté au stage.', 'error');
  openFormModal({
    title: 'Ajouter une étape',
    fields: [
      { name: 'titre', label: 'Titre', required: true },
      { name: 'ordre', label: 'Ordre', type: 'number', min: 1, value: 1, required: true, asNumber: true },
      { name: 'dateLimite', label: 'Date limite', type: 'date' },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/etapes`, {
        method: 'POST',
        body: JSON.stringify({ ...payload, enseignantId: stage.encadrant.id }),
      });
      showFeedback('Étape ajoutée.');
      await openStageDetail(stage.id);
    },
  });
}

function addReunion() {
  const stage = getSelectedStage();
  if (!stage?.encadrant) return showFeedback('Un encadrant doit être affecté au stage.', 'error');
  openFormModal({
    title: 'Planifier une réunion',
    fields: [
      { name: 'dateHeure', label: 'Date et heure', type: 'datetime-local', required: true },
      { name: 'lieu', label: 'Lieu', required: true },
      { name: 'ordreDuJour', label: 'Ordre du jour', required: true },
      { name: 'compteRendu', label: 'Compte rendu', type: 'textarea' },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/reunions`, {
        method: 'POST',
        body: JSON.stringify({ ...payload, enseignantId: stage.encadrant.id }),
      });
      showFeedback('Réunion planifiée.');
      await openStageDetail(stage.id);
    },
  });
}

function editReunion(stage, reunion) {
  openFormModal({
    title: 'Modifier la réunion',
    fields: [
      { name: 'dateHeure', label: 'Date et heure', type: 'datetime-local', value: (reunion.dateHeure || '').slice(0, 16), required: true },
      { name: 'lieu', label: 'Lieu', value: reunion.lieu, required: true },
      { name: 'ordreDuJour', label: 'Ordre du jour', value: reunion.ordreDuJour, required: true },
      { name: 'compteRendu', label: 'Compte rendu', type: 'textarea', value: reunion.compteRendu || '' },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/reunions/${reunion.id}`, {
        method: 'PUT',
        body: JSON.stringify({ ...payload, enseignantId: stage.encadrant.id }),
      });
      showFeedback('Réunion mise à jour.');
      await openStageDetail(stage.id);
    },
  });
}

async function deleteReunion(stage, reunion) {
  const ok = await confirmAction('Supprimer la réunion', `Supprimer la réunion du ${formatDateTime(reunion.dateHeure)} ?`);
  if (!ok) return;
  try {
    await api(`/api/stages/${stage.id}/reunions/${reunion.id}?enseignantId=${stage.encadrant.id}`, { method: 'DELETE' });
    showFeedback('Réunion supprimée.');
    await openStageDetail(stage.id);
  } catch (err) {
    showFeedback(err.message, 'error');
  }
}

function addObservation() {
  const stage = getSelectedStage();
  if (!stage?.encadrant) return showFeedback('Un encadrant doit être affecté au stage.', 'error');
  openFormModal({
    title: 'Ajouter une observation',
    fields: [
      {
        name: 'type', label: 'Type', type: 'select', required: true,
        options: [
          { value: 'OBSERVATION', label: LIBELLES.OBSERVATION },
          { value: 'RECOMMANDATION', label: LIBELLES.RECOMMANDATION },
        ],
      },
      { name: 'contenu', label: 'Contenu', type: 'textarea', required: true },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/observations`, {
        method: 'POST',
        body: JSON.stringify({ ...payload, enseignantId: stage.encadrant.id }),
      });
      showFeedback('Observation enregistrée.');
      await openStageDetail(stage.id);
    },
  });
}

function addAvancement() {
  const stage = getSelectedStage();
  if (!stage) return;
  openFormModal({
    title: 'Déclarer un avancement',
    fields: [
      { name: 'pourcentage', label: 'Pourcentage (0 à 100)', type: 'number', min: 0, max: 100, value: 50, required: true, asNumber: true },
      { name: 'description', label: 'Description', type: 'textarea', required: true },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/avancements`, {
        method: 'POST',
        body: JSON.stringify({ ...payload, etudiantId: stage.etudiant.id }),
      });
      showFeedback('Avancement déclaré.');
      await openStageDetail(stage.id);
    },
  });
}

function addLivrable() {
  const stage = getSelectedStage();
  if (!stage) return;
  openFormModal({
    title: 'Déposer un livrable',
    fields: [
      { name: 'titre', label: 'Titre', required: true },
      { name: 'lien', label: 'Lien (URL)', type: 'url', required: true },
      { name: 'description', label: 'Description', type: 'textarea' },
    ],
    onSubmit: async (payload) => {
      await api(`/api/stages/${stage.id}/livrables`, {
        method: 'POST',
        body: JSON.stringify({ ...payload, etudiantId: stage.etudiant.id }),
      });
      showFeedback('Livrable déposé.');
      await openStageDetail(stage.id);
    },
  });
}

// --- CRUD Étudiants, Enseignants, Entreprises ---
async function loadEtudiants() {
  state.etudiants = await api('/api/etudiants');
  const tbody = $('#table-etudiants tbody');
  if (!state.etudiants.length) {
    tbody.replaceChildren(el('tr', {}, el('td', { colspan: 6, class: 'empty-state', text: 'Aucun étudiant.' })));
    return;
  }
  tbody.replaceChildren(
    ...state.etudiants.map((e) =>
      el('tr', {},
        el('th', { scope: 'row', text: e.nomComplet }),
        el('td', { 'data-label': 'Matricule', text: e.matricule }),
        el('td', { 'data-label': 'Email', text: e.email }),
        el('td', { 'data-label': 'Filière', text: e.filiere }),
        el('td', { 'data-label': 'Niveau', text: e.niveau }),
        el('td', { 'data-label': 'Actions' },
          el('div', { class: 'actions-row' },
            el('button', { type: 'button', class: 'btn btn-secondary btn-sm', text: 'Modifier', onclick: () => openEtudiantModal(e) }),
            el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Supprimer', onclick: () => deleteResource('/api/etudiants', e.id, e.nomComplet, loadEtudiants) })
          ))
      )
    )
  );
}

function openEtudiantModal(existing = null) {
  openFormModal({
    title: existing ? 'Modifier un étudiant' : 'Nouvel étudiant',
    fields: [
      { name: 'nom', label: 'Nom', value: existing?.nom || '', required: true },
      { name: 'prenom', label: 'Prénom', value: existing?.prenom || '', required: true },
      { name: 'email', label: 'Email', type: 'email', value: existing?.email || '', required: true },
      { name: 'matricule', label: 'Matricule', value: existing?.matricule || '', required: true },
      { name: 'filiere', label: 'Filière', value: existing?.filiere || '', required: true },
      { name: 'niveau', label: 'Niveau', value: existing?.niveau || '', required: true },
    ],
    onSubmit: async (payload) => {
      await api(existing ? `/api/etudiants/${existing.id}` : '/api/etudiants', {
        method: existing ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });
      showFeedback(existing ? 'Étudiant mis à jour.' : 'Étudiant créé.');
      await loadEtudiants();
    },
  });
}

async function loadEnseignants() {
  state.enseignants = await api('/api/enseignants');
  const tbody = $('#table-enseignants tbody');
  if (!state.enseignants.length) {
    tbody.replaceChildren(el('tr', {}, el('td', { colspan: 5, class: 'empty-state', text: 'Aucun enseignant.' })));
    return;
  }
  tbody.replaceChildren(
    ...state.enseignants.map((e) =>
      el('tr', {},
        el('th', { scope: 'row', text: e.nomComplet }),
        el('td', { 'data-label': 'Email', text: e.email }),
        el('td', { 'data-label': 'Département', text: e.departement }),
        el('td', { 'data-label': 'Spécialité', text: e.specialite || '—' }),
        el('td', { 'data-label': 'Actions' },
          el('div', { class: 'actions-row' },
            el('button', { type: 'button', class: 'btn btn-secondary btn-sm', text: 'Modifier', onclick: () => openEnseignantModal(e) }),
            el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Supprimer', onclick: () => deleteResource('/api/enseignants', e.id, e.nomComplet, loadEnseignants) })
          ))
      )
    )
  );
}

function openEnseignantModal(existing = null) {
  openFormModal({
    title: existing ? 'Modifier un enseignant' : 'Nouvel enseignant',
    fields: [
      { name: 'nom', label: 'Nom', value: existing?.nom || '', required: true },
      { name: 'prenom', label: 'Prénom', value: existing?.prenom || '', required: true },
      { name: 'email', label: 'Email', type: 'email', value: existing?.email || '', required: true },
      { name: 'departement', label: 'Département', value: existing?.departement || '', required: true },
      { name: 'specialite', label: 'Spécialité', value: existing?.specialite || '' },
    ],
    onSubmit: async (payload) => {
      await api(existing ? `/api/enseignants/${existing.id}` : '/api/enseignants', {
        method: existing ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });
      showFeedback(existing ? 'Enseignant mis à jour.' : 'Enseignant créé.');
      await loadEnseignants();
    },
  });
}

async function loadEntreprises() {
  state.entreprises = await api('/api/entreprises');
  const tbody = $('#table-entreprises tbody');
  if (!state.entreprises.length) {
    tbody.replaceChildren(el('tr', {}, el('td', { colspan: 5, class: 'empty-state', text: 'Aucune entreprise.' })));
    return;
  }
  tbody.replaceChildren(
    ...state.entreprises.map((e) =>
      el('tr', {},
        el('th', { scope: 'row', text: e.raisonSociale }),
        el('td', { 'data-label': 'Secteur', text: e.secteur }),
        el('td', { 'data-label': 'Ville', text: e.ville }),
        el('td', { 'data-label': 'Contact', text: [e.email, e.telephone].filter(Boolean).join(' · ') || '—' }),
        el('td', { 'data-label': 'Actions' },
          el('div', { class: 'actions-row' },
            el('button', { type: 'button', class: 'btn btn-secondary btn-sm', text: 'Modifier', onclick: () => openEntrepriseModal(e) }),
            el('button', { type: 'button', class: 'btn btn-danger btn-sm', text: 'Supprimer', onclick: () => deleteResource('/api/entreprises', e.id, e.raisonSociale, loadEntreprises) })
          ))
      )
    )
  );
}

function openEntrepriseModal(existing = null) {
  openFormModal({
    title: existing ? 'Modifier une entreprise' : 'Nouvelle entreprise',
    fields: [
      { name: 'raisonSociale', label: 'Raison sociale', value: existing?.raisonSociale || '', required: true },
      { name: 'secteur', label: 'Secteur', value: existing?.secteur || '', required: true },
      { name: 'ville', label: 'Ville', value: existing?.ville || '', required: true },
      { name: 'adresse', label: 'Adresse', value: existing?.adresse || '' },
      { name: 'email', label: 'Email', type: 'email', value: existing?.email || '' },
      { name: 'telephone', label: 'Téléphone', type: 'tel', value: existing?.telephone || '' },
    ],
    onSubmit: async (payload) => {
      await api(existing ? `/api/entreprises/${existing.id}` : '/api/entreprises', {
        method: existing ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
      });
      showFeedback(existing ? 'Entreprise mise à jour.' : 'Entreprise créée.');
      await loadEntreprises();
    },
  });
}

async function deleteResource(basePath, id, label, reloadFn) {
  const ok = await confirmAction('Confirmer la suppression', `Supprimer « ${label} » ?`);
  if (!ok) return;
  try {
    await api(`${basePath}/${id}`, { method: 'DELETE' });
    showFeedback('Suppression effectuée.');
    await reloadFn();
  } catch (err) {
    showFeedback(err.message, 'error');
  }
}

// --- Navigation & events ---
async function switchView(viewName) {
  state.view = viewName;
  clearFeedback();
  $$('.view').forEach((v) => { v.hidden = v.id !== `view-${viewName}`; });
  $$('.nav-btn').forEach((btn) => {
    const active = btn.dataset.view === viewName;
    btn.classList.toggle('is-active', active);
    if (active) btn.setAttribute('aria-current', 'page');
    else btn.removeAttribute('aria-current');
  });

  try {
    if (viewName === 'dashboard') await loadDashboard();
    else if (viewName === 'stages') await loadStages();
    else if (viewName === 'etudiants') await loadEtudiants();
    else if (viewName === 'enseignants') await loadEnseignants();
    else if (viewName === 'entreprises') await loadEntreprises();
  } catch (err) {
    showFeedback(err.message, 'error');
  }
}

function switchTab(tabName) {
  state.activeTab = tabName;
  $$('.tab-btn').forEach((btn) => {
    const active = btn.dataset.tab === tabName;
    btn.classList.toggle('is-active', active);
    btn.setAttribute('aria-selected', String(active));
  });
  $$('.tab-panel').forEach((panel) => {
    panel.hidden = panel.id !== `tab-${tabName}`;
  });
}

function init() {
  $$('.nav-btn').forEach((btn) => btn.addEventListener('click', () => switchView(btn.dataset.view)));
  $$('[data-jump]').forEach((btn) => btn.addEventListener('click', () => switchView(btn.dataset.jump)));
  $$('.tab-btn').forEach((btn) => btn.addEventListener('click', () => switchTab(btn.dataset.tab)));

  $('#btn-refresh-dashboard').addEventListener('click', () => switchView('dashboard'));
  $('#btn-new-stage').addEventListener('click', createStage);
  $('#btn-new-etudiant').addEventListener('click', () => openEtudiantModal());
  $('#btn-new-enseignant').addEventListener('click', () => openEnseignantModal());
  $('#btn-new-entreprise').addEventListener('click', () => openEntrepriseModal());

  $('#btn-new-etape').addEventListener('click', addEtape);
  $('#btn-new-reunion').addEventListener('click', addReunion);
  $('#btn-new-observation').addEventListener('click', addObservation);
  $('#btn-new-avancement').addEventListener('click', addAvancement);
  $('#btn-new-livrable').addEventListener('click', addLivrable);

  $('#form-stage-filters').addEventListener('submit', (e) => {
    e.preventDefault();
    state.filters.encadrantId = $('#filter-encadrant').value;
    state.filters.etudiantId = $('#filter-etudiant').value;
    switchView('stages');
  });
  $('#btn-reset-filters').addEventListener('click', () => {
    state.filters = { encadrantId: '', etudiantId: '' };
    switchView('stages');
  });

  $('#dynamic-form').addEventListener('submit', (e) => currentFormHandler && currentFormHandler(e));
  $('#btn-close-modal-form').addEventListener('click', () => $('#modal-form').close());
  $('#btn-cancel-modal-form').addEventListener('click', () => $('#modal-form').close());

  switchView('dashboard');
}

document.addEventListener('DOMContentLoaded', init);

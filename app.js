(() => {
  'use strict';

  const STORE = { messages: 'escriad-v1-messages', events: 'escriad-v2-events', users: 'escriad-v2-users', session: 'escriad-v1-demo-session' };
  const THEME_KEY = 'icaro-site-theme';
  const initialEvents = [
    { id: 'e1', date: '2026-11-05', time: '09:30', title: 'Reunião interna (exemplo)', owner: 'Ícaro Simão' },
    { id: 'e2', date: '2026-11-06', time: '14:00', title: 'Revisão de agenda (exemplo)', owner: 'Ícaro Simão' }
  ];
  const initialUsers = [
    { id: 'u1', name: 'Ícaro Simão', email: 'adv.icarosimao@gmail.com', role: 'Advogado', area: 'Administrativo, Penal, Civil, Família e Sucessões' },
    { id: 'u3', name: 'Acesso de demonstração', email: 'admin@local', role: 'Administrador', area: 'Gestão demonstrativa' }
  ];

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const memoryStorage = new Map();
  const storage = {
    get(storeName, key) {
      try { return window[storeName].getItem(key) ?? memoryStorage.get(`${storeName}:${key}`) ?? null; }
      catch { return memoryStorage.get(`${storeName}:${key}`) ?? null; }
    },
    set(storeName, key, value) {
      memoryStorage.set(`${storeName}:${key}`, String(value));
      try { window[storeName].setItem(key, String(value)); } catch { /* Keep this session usable when browser storage is blocked. */ }
    },
    remove(storeName, key) {
      memoryStorage.delete(`${storeName}:${key}`);
      try { window[storeName].removeItem(key); } catch { /* The session can still continue without persistent storage. */ }
    }
  };
  const read = (key, fallback) => {
    try { const value = JSON.parse(storage.get('localStorage', key)); return value ?? fallback; }
    catch { return fallback; }
  };
  const write = (key, value) => storage.set('localStorage', key, JSON.stringify(value));
  const escapeHtml = (value) => String(value).replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
  const initials = (name) => name.trim().split(/\s+/).slice(0, 2).map((part) => part[0] || '').join('').toUpperCase();
  const formatDate = (date) => new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: 'short' }).format(new Date(`${date}T12:00:00`)).replace('.', '');
  const toast = (message) => {
    const el = $('#toast'); el.textContent = message; el.classList.add('visible');
    clearTimeout(toast.timer); toast.timer = setTimeout(() => el.classList.remove('visible'), 2800);
  };
  const setTheme = (theme) => {
    const isDark = theme === 'dark';
    document.body.dataset.theme = isDark ? 'dark' : 'light';
    storage.set('localStorage', THEME_KEY, document.body.dataset.theme);
    $$('.theme-toggle').forEach((button) => {
      button.setAttribute('aria-label', isDark ? 'Ativar tema claro' : 'Ativar tema escuro');
      $('.theme-label', button).textContent = isDark ? 'Claro' : 'Escuro';
      $('.theme-icon', button).textContent = isDark ? '☀' : '◐';
    });
    $('meta[name="theme-color"]').content = isDark ? '#101b21' : '#132a36';
  };

  if (!storage.get('localStorage', STORE.events)) write(STORE.events, initialEvents);
  if (!storage.get('localStorage', STORE.users)) write(STORE.users, initialUsers);

  const modal = $('#modal-backdrop');
  const openModal = (mode = 'login') => {
    const forms = { login: ['login-form', 'DEMONSTRAÇÃO LOCAL', 'Acesso restrito', 'Entre no painel de demonstração.'], event: ['event-form', 'AGENDA · DEMONSTRAÇÃO LOCAL', 'Novo compromisso', 'Adicione um compromisso fictício à agenda deste navegador.'], user: ['user-form', 'EQUIPE · DEMONSTRAÇÃO LOCAL', 'Novo perfil', 'Inclua um perfil fictício na lista deste navegador.'], privacy: [null, 'PRIVACIDADE · PROTÓTIPO', 'Aviso de privacidade', 'Esta demonstração grava localmente no seu navegador os dados enviados pelo formulário e os registros criados no painel. Nenhum dado é enviado a um servidor. Não insira informações reais, sensíveis ou relacionadas a processos. Para um site real, o escritório deverá definir finalidade, base legal, retenção, canal de atendimento aos titulares e medidas de segurança com orientação profissional.'] };
    const [formId, eyebrow, title, copy] = forms[mode];
    ['login-form', 'event-form', 'user-form'].forEach((id) => { $(`#${id}`).hidden = id !== formId; });
    $('#modal-eyebrow').textContent = eyebrow; $('#modal-title').textContent = title; $('#modal-copy').textContent = copy;
    if (mode === 'login') { $('#login-password').value = ''; $('#login-feedback').textContent = ''; }
    modal.hidden = false; document.body.classList.add('admin-open');
    const focusTarget = formId ? $(`#${formId} input, #${formId} select`) : $('#modal-close');
    setTimeout(() => focusTarget.focus(), 50);
  };
  const closeModal = () => {
    modal.hidden = true; document.body.classList.remove('admin-open');
    ['login-form', 'event-form', 'user-form'].forEach((id) => { $(`#${id}`).hidden = id !== 'login-form'; });
    $('#modal-eyebrow').textContent = 'DEMONSTRAÇÃO LOCAL';
    $('#modal-title').textContent = 'Acesso restrito'; $('#modal-copy').textContent = 'Entre no painel de demonstração.';
  };
  const showView = (admin) => {
    $('#public-view').hidden = admin;
    $('#admin-view').hidden = !admin;
    document.body.classList.toggle('admin-open', admin);
    if (admin) { renderAdmin(); switchPanel('overview'); window.scrollTo(0, 0); }
    else { storage.remove('sessionStorage', STORE.session); window.scrollTo(0, 0); }
  };
  const switchPanel = (panel) => {
    $$('.admin-nav-item').forEach((button) => button.classList.toggle('active', button.dataset.panel === panel));
    $$('.admin-panel').forEach((section) => section.classList.toggle('active', section.id === `panel-${panel}`));
  };
  const getMessages = () => read(STORE.messages, []);
  const getEvents = () => read(STORE.events, initialEvents).sort((a, b) => `${a.date}T${a.time}`.localeCompare(`${b.date}T${b.time}`));
  const getUsers = () => read(STORE.users, initialUsers);

  $('#open-admin').addEventListener('click', () => openModal());
  $$('.theme-toggle').forEach((button) => button.addEventListener('click', () => {
    setTheme(document.body.dataset.theme === 'dark' ? 'light' : 'dark');
  }));
  $('#modal-close').addEventListener('click', closeModal);
  modal.addEventListener('click', (event) => { if (event.target === modal) closeModal(); });
  document.addEventListener('keydown', (event) => { if (event.key === 'Escape' && !modal.hidden) closeModal(); });
  $('#login-form').addEventListener('submit', (event) => {
    event.preventDefault();
    if ($('#login-user').value.trim() === 'admin' && $('#login-password').value === 'demo2026') {
      storage.set('sessionStorage', STORE.session, 'demo'); closeModal(); showView(true);
    } else $('#login-feedback').textContent = 'Credenciais incorretas. Use o acesso de demonstração exibido abaixo.';
  });
  $('#admin-logout').addEventListener('click', () => showView(false));
  $('#back-to-site').addEventListener('click', () => showView(false));
  $('#admin-home').addEventListener('click', (event) => { event.preventDefault(); switchPanel('overview'); });
  $$('.admin-nav-item').forEach((button) => button.addEventListener('click', () => switchPanel(button.dataset.panel)));
  $$('[data-goto]').forEach((button) => button.addEventListener('click', () => switchPanel(button.dataset.goto)));
  $('#admin-date').textContent = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'long' }).format(new Date());

  const renderMessages = () => {
    const messages = getMessages().sort((a, b) => b.created.localeCompare(a.created));
    const badge = $('#message-badge'); badge.textContent = messages.length; badge.hidden = !messages.length;
    $('#stat-messages').textContent = messages.length;
    const renderRows = (items) => items.length ? items.map((message) => `<article class="message-row"><div class="message-avatar">${escapeHtml(initials(message.name))}</div><div class="message-meta"><strong>${escapeHtml(message.name)}</strong><small>${escapeHtml(message.email)} · ${escapeHtml(message.subject)}</small></div><div class="message-subject">${escapeHtml(message.message)}</div><time class="message-date">${escapeHtml(formatDate(message.created.slice(0, 10)))}</time></article>`).join('') : '<div class="empty-state"><strong>Nenhuma mensagem por aqui.</strong>Os contatos enviados pelo site aparecem nesta caixa demonstrativa.</div>';
    $('#recent-messages').innerHTML = renderRows(messages.slice(0, 4));
    $('#all-messages').innerHTML = renderRows(messages);
  };
  const renderEvents = () => {
    const events = getEvents();
    $('#stat-events').textContent = events.length;
    $('#upcoming-preview').innerHTML = events.length ? events.slice(0, 2).map((item) => `<div class="preview-event"><div class="event-date"><span>${escapeHtml(formatDate(item.date).split(' ')[1].toUpperCase())}</span><b>${escapeHtml(item.date.slice(8, 10))}</b></div><div class="event-info"><strong>${escapeHtml(item.title)}</strong><small>${escapeHtml(item.time)} · ${escapeHtml(item.owner)}</small></div></div>`).join('') : '<div class="empty-state">Nenhum compromisso cadastrado.</div>';
    $('#all-events').innerHTML = events.length ? events.map((item) => `<article class="agenda-row"><div class="agenda-time"><strong>${escapeHtml(formatDate(item.date))}</strong><small>${escapeHtml(item.time)}</small></div><div class="agenda-event"><strong>${escapeHtml(item.title)}</strong><small>Compromisso demonstrativo</small></div><div>${escapeHtml(item.owner)}</div><button class="row-action" data-delete-event="${escapeHtml(item.id)}" aria-label="Remover ${escapeHtml(item.title)}">×</button></article>`).join('') : '<div class="empty-state"><strong>Agenda vazia.</strong>Adicione um compromisso de demonstração para visualizar a organização.</div>';
    $$('[data-delete-event]').forEach((button) => button.addEventListener('click', () => {
      write(STORE.events, getEvents().filter((item) => item.id !== button.dataset.deleteEvent)); renderAdmin(); toast('Compromisso removido desta demonstração.');
    }));
  };
  const renderUsers = () => {
    const users = getUsers(); $('#stat-users').textContent = users.length;
    $('#all-users').innerHTML = users.map((user) => `<article class="user-row"><div class="user-person"><div class="message-avatar">${escapeHtml(initials(user.name))}</div><div><strong>${escapeHtml(user.name)}</strong><small>${escapeHtml(user.email)}</small></div></div><span class="role-pill">${escapeHtml(user.role)}</span><span>${escapeHtml(user.area)}</span><button class="row-action" data-delete-user="${escapeHtml(user.id)}" aria-label="Remover perfil ${escapeHtml(user.name)}" ${user.id === 'u3' ? 'disabled title="Perfil administrador de demonstração"' : ''}>×</button></article>`).join('');
    $$('[data-delete-user]').forEach((button) => button.addEventListener('click', () => {
      write(STORE.users, getUsers().filter((item) => item.id !== button.dataset.deleteUser)); renderUsers(); toast('Perfil removido da lista demonstrativa.');
    }));
  };
  function renderAdmin() { renderMessages(); renderEvents(); renderUsers(); }

  $('#contact-form').addEventListener('submit', (event) => {
    event.preventDefault();
    if (!event.currentTarget.reportValidity()) return;
    const data = new FormData(event.currentTarget);
    const message = { id: crypto.randomUUID(), name: data.get('name').trim(), email: data.get('email').trim(), phone: data.get('phone').trim(), subject: data.get('subject'), message: data.get('message').trim(), created: new Date().toISOString() };
    write(STORE.messages, [...getMessages(), message]); event.currentTarget.reset(); $('#form-feedback').textContent = 'Mensagem registrada nesta demonstração local. Nenhum e-mail foi enviado.';
  });

  $('#clear-messages').addEventListener('click', () => {
    if (!getMessages().length) { toast('A caixa de entrada já está vazia.'); return; }
    if (window.confirm('Apagar todas as mensagens salvas neste navegador?')) { write(STORE.messages, []); renderAdmin(); toast('Mensagens removidas deste navegador.'); }
  });
  $('#add-event').addEventListener('click', () => {
    $('#event-date').value = new Date().toISOString().slice(0, 10);
    $('#event-owner').innerHTML = getUsers().filter((user) => user.role !== 'Administrador').map((user) => `<option>${escapeHtml(user.name)}</option>`).join('') || '<option>Equipe</option>';
    openModal('event');
  });
  $('#event-form').addEventListener('submit', (event) => {
    event.preventDefault(); if (!event.currentTarget.reportValidity()) return;
    write(STORE.events, [...getEvents(), { id: crypto.randomUUID(), date: $('#event-date').value, time: $('#event-time').value, title: $('#event-title').value.trim(), owner: $('#event-owner').value }]);
    closeModal(); renderAdmin(); toast('Compromisso adicionado à agenda local.');
  });
  $('#add-user').addEventListener('click', () => {
    openModal('user');
  });
  $('#user-form').addEventListener('submit', (event) => {
    event.preventDefault(); if (!event.currentTarget.reportValidity()) return;
    write(STORE.users, [...getUsers(), { id: crypto.randomUUID(), name: $('#user-name').value.trim(), email: $('#user-email').value.trim(), area: $('#user-area').value.trim(), role: 'Advogado' }]);
    closeModal(); renderUsers(); $('#stat-users').textContent = getUsers().length; toast('Perfil adicionado apenas à lista demonstrativa.'); event.currentTarget.reset();
  });
  $('#privacy-link').addEventListener('click', (event) => {
    event.preventDefault(); openModal('privacy');
  });
  $('#menu-toggle').addEventListener('click', () => {
    const nav = $('#main-nav'); const isOpen = nav.classList.toggle('open'); $('#menu-toggle').setAttribute('aria-expanded', String(isOpen));
  });
  $$('#main-nav a').forEach((link) => link.addEventListener('click', () => { $('#main-nav').classList.remove('open'); $('#menu-toggle').setAttribute('aria-expanded', 'false'); }));

  setTheme(storage.get('localStorage', THEME_KEY) || 'light');
  if (storage.get('sessionStorage', STORE.session) === 'demo') showView(true);
})();

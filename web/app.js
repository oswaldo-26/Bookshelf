(() => {
  'use strict';

  const DB_NAME = 'bookshelf_pwa_db';
  const DB_VERSION = 1;
  const FONT_MAP = {
    sans: 'system-ui, -apple-system, "Segoe UI", Roboto, sans-serif',
    serif: 'Georgia, "Times New Roman", serif',
    mono: '"SFMono-Regular", Consolas, "Liberation Mono", monospace',
    cursive: '"Segoe Script", "Brush Script MT", cursive',
    condensed: '"Arial Narrow", "Roboto Condensed", sans-serif',
    casual: '"Comic Sans MS", "Bradley Hand", system-ui, sans-serif'
  };

  const state = {
    books: [],
    projects: [],
    settings: { theme: 'auto', tone: 'white', font: 'sans', fontSize: 18 },
    activeTab: 'library',
    activeShelf: 'All',
    activeBookId: null,
    activePage: 1,
    activePdf: null,
    zoom: 1,
    zoomLocked: false,
    activeProjectId: null,
    activeChapterId: null,
    readingMode: false,
    focusMode: false,
    deferredInstallPrompt: null,
    saveTimer: null,
    lastCheckpointAt: 0
  };

  const $ = (sel) => document.querySelector(sel);
  const $$ = (sel) => Array.from(document.querySelectorAll(sel));
  const uid = () => (crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`);

  function toast(msg, ms = 2400) {
    const el = $('#toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.classList.add('hidden'), ms);
  }

  function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function stripHtml(html) {
    const div = document.createElement('div');
    div.innerHTML = html || '';
    return (div.textContent || div.innerText || '').trim();
  }

  function wordCountFromHtml(html) {
    const text = stripHtml(html);
    return text ? text.split(/\s+/).filter(Boolean).length : 0;
  }

  // ---------- IndexedDB ----------
  function openDb() {
    return new Promise((resolve, reject) => {
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains('kv')) db.createObjectStore('kv');
        if (!db.objectStoreNames.contains('pdfs')) db.createObjectStore('pdfs');
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function dbGet(store, key) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readonly');
      const req = tx.objectStore(store).get(key);
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function dbSet(store, key, val) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readwrite');
      tx.objectStore(store).put(val, key);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  }

  async function dbDelete(store, key) {
    const db = await openDb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(store, 'readwrite');
      tx.objectStore(store).delete(key);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  }

  async function persistState() {
    await dbSet('kv', 'state', {
      books: state.books,
      projects: state.projects,
      settings: state.settings
    });
  }

  async function loadState() {
    const saved = await dbGet('kv', 'state');
    if (saved) {
      state.books = Array.isArray(saved.books) ? saved.books : [];
      state.projects = Array.isArray(saved.projects) ? saved.projects : [];
      state.settings = { ...state.settings, ...(saved.settings || {}) };
    }
    applyTheme();
  }

  function applyTheme() {
    document.documentElement.setAttribute('data-theme', state.settings.theme || 'auto');
    $('#setting-theme').value = state.settings.theme || 'auto';
    $('#setting-tone').value = state.settings.tone || 'white';
    $('#reader-tone').value = state.settings.tone || 'white';
    $('#reader-viewport').setAttribute('data-tone', state.settings.tone || 'white');
  }

  // ---------- Modal helper ----------
  function showModal({ title, bodyEl, actions = [] }) {
    $('#modal-title').textContent = title;
    const body = $('#modal-body');
    const footer = $('#modal-footer');
    body.innerHTML = '';
    footer.innerHTML = '';
    if (typeof bodyEl === 'string') {
      const p = document.createElement('p');
      p.textContent = bodyEl;
      body.appendChild(p);
    } else if (bodyEl) {
      body.appendChild(bodyEl);
    }
    actions.forEach(({ label, className = 'btn btn-tonal', onClick }) => {
      const b = document.createElement('button');
      b.className = className;
      b.textContent = label;
      b.onclick = () => onClick(closeModal);
      footer.appendChild(b);
    });
    $('#modal-backdrop').classList.remove('hidden');
  }

  function closeModal() {
    $('#modal-backdrop').classList.add('hidden');
  }

  // ---------- Navigation ----------
  function switchTab(tab) {
    state.activeTab = tab;
    $$('.nav-item').forEach((btn) => btn.classList.toggle('active', btn.dataset.tab === tab));
    $$('.view').forEach((v) => v.classList.remove('active'));
    $(`#view-${tab}`).classList.add('active');
    if (tab === 'library') renderLibrary();
    if (tab === 'write') renderWriteView();
    if (tab === 'profile') renderProfile();
  }

  // ---------- Library ----------
  function renderLibrary() {
    const query = ($('#library-search').value || '').trim().toLowerCase();
    const status = $('#library-status').value;
    const sort = $('#library-sort').value;

    const shelves = ['All', ...new Set(state.books.map((b) => b.shelf).filter(Boolean))];
    if (!shelves.includes(state.activeShelf)) state.activeShelf = 'All';

    const shelfRow = $('#library-shelves');
    shelfRow.innerHTML = '';
    if (shelves.length > 1) {
      shelves.forEach((s) => {
        const chip = document.createElement('button');
        chip.className = `chip ${state.activeShelf === s ? 'active' : ''}`;
        chip.textContent = s;
        chip.onclick = () => { state.activeShelf = s; renderLibrary(); };
        shelfRow.appendChild(chip);
      });
    }

    let list = state.books.filter((b) => {
      const notesText = Object.values(b.notes || {}).join(' ').toLowerCase();
      const matchesQ = !query || b.title.toLowerCase().includes(query) || (b.author || '').toLowerCase().includes(query) || notesText.includes(query);
      const matchesShelf = state.activeShelf === 'All' || b.shelf === state.activeShelf;
      const pct = b.pages > 0 ? b.page / b.pages : 0;
      const matchesStatus = status === 'all' ||
        (status === 'unread' && b.page <= 1 && !b.opened) ||
        (status === 'reading' && b.opened && b.page < b.pages) ||
        (status === 'finished' && b.pages > 0 && b.page >= b.pages);
      return matchesQ && matchesShelf && matchesStatus && pct >= 0;
    });

    list.sort((a, b) => {
      if (sort === 'title-asc') return a.title.localeCompare(b.title);
      if (sort === 'title-desc') return b.title.localeCompare(a.title);
      if (sort === 'added') return (b.added || 0) - (a.added || 0);
      if (sort === 'progress') return ((b.page / (b.pages || 1)) - (a.page / (a.pages || 1)));
      return (b.seen || 0) - (a.seen || 0);
    });

    const grid = $('#library-grid');
    grid.innerHTML = '';
    if (!list.length) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.innerHTML = '<h3>Your library is empty</h3><p>Click <b>+ Import PDF</b> to add a book. PDFs stay stored privately in your browser.</p>';
      grid.appendChild(empty);
      return;
    }

    list.forEach((book) => {
      const pct = book.pages > 0 ? Math.min(100, Math.round((book.page / book.pages) * 100)) : 0;
      const card = document.createElement('div');
      card.className = 'book-card';
      card.innerHTML = `
        <div class="book-cover">${escapeHtml(book.title.slice(0, 2).toUpperCase())}</div>
        <div class="book-title">${escapeHtml(book.title)}</div>
        <div class="muted small">${escapeHtml(book.author || 'Unknown author')} · Page ${book.page || 1}${book.pages ? ` / ${book.pages}` : ''}</div>
        <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
        <div class="row-between small">
          <span class="muted">${pct}% read</span>
          <button class="btn btn-ghost small-btn" data-act="menu">•••</button>
        </div>
      `;
      card.onclick = (e) => {
        if (e.target.closest('[data-act="menu"]')) {
          e.stopPropagation();
          openBookMenu(book);
        } else {
          openBook(book.id);
        }
      };
      grid.appendChild(card);
    });
  }

  function openBookMenu(book) {
    const wrap = document.createElement('div');
    wrap.innerHTML = `
      <label class="small muted">Title</label>
      <input id="bm-title" class="input full-width" value="${escapeHtml(book.title)}" />
      <label class="small muted">Author</label>
      <input id="bm-author" class="input full-width" value="${escapeHtml(book.author || '')}" />
      <label class="small muted">Shelf</label>
      <input id="bm-shelf" class="input full-width" value="${escapeHtml(book.shelf || '')}" placeholder="e.g. Fiction, Study" />
    `;
    showModal({
      title: 'Book details',
      bodyEl: wrap,
      actions: [
        {
          label: 'Delete book',
          className: 'btn btn-danger-ghost',
          onClick: async (close) => {
            state.books = state.books.filter((x) => x.id !== book.id);
            await dbDelete('pdfs', book.id);
            await persistState();
            close();
            renderLibrary();
            toast('Book removed');
          }
        },
        { label: 'Cancel', className: 'btn btn-ghost', onClick: (close) => close() },
        {
          label: 'Save',
          className: 'btn btn-primary',
          onClick: async (close) => {
            book.title = $('#bm-title').value.trim() || book.title;
            book.author = $('#bm-author').value.trim();
            book.shelf = $('#bm-shelf').value.trim();
            await persistState();
            close();
            renderLibrary();
            toast('Saved');
          }
        }
      ]
    });
  }

  async function importPdfFiles(files) {
    if (!files || !files.length) return;
    for (const file of files) {
      const id = uid();
      const buffer = await file.arrayBuffer();
      await dbSet('pdfs', id, buffer);
      let pages = 0;
      if (window.pdfjsLib) {
        try {
          window.pdfjsLib.GlobalWorkerOptions.workerSrc = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';
          const doc = await window.pdfjsLib.getDocument({ data: buffer.slice(0) }).promise;
          pages = doc.numPages;
        } catch (_) { /* ignore */ }
      }
      state.books.unshift({
        id,
        title: file.name.replace(/\.pdf$/i, ''),
        author: '',
        shelf: '',
        pages,
        page: 1,
        opened: false,
        added: Date.now(),
        seen: Date.now(),
        bookmarks: [],
        notes: {}
      });
    }
    await persistState();
    renderLibrary();
    toast(`Imported ${files.length} PDF${files.length === 1 ? '' : 's'}`);
  }

  // ---------- PDF Reader ----------
  async function openBook(bookId) {
    const book = state.books.find((b) => b.id === bookId);
    if (!book) return;
    const buffer = await dbGet('pdfs', bookId);
    if (!buffer) { toast('PDF file not found on this device'); return; }
    state.activeBookId = bookId;
    state.activePage = Math.max(1, book.page || 1);
    state.zoom = 1;
    state.zoomLocked = false;
    book.opened = true;
    book.seen = Date.now();
    await persistState();

    $$('.view').forEach((v) => v.classList.remove('active'));
    $('#view-reader').classList.add('active');
    $('#reader-book-title').textContent = book.title;
    $('#reader-fallback').classList.add('hidden');
    $('#reader-canvas').classList.remove('hidden');

    if (!window.pdfjsLib) {
      $('#reader-canvas').classList.add('hidden');
      $('#reader-fallback').classList.remove('hidden');
      $('#reader-fallback').innerHTML = '<h3>PDF viewer needs PDF.js</h3><p>Connect to the internet once so your browser can load PDF.js.</p>';
      return;
    }

    try {
      window.pdfjsLib.GlobalWorkerOptions.workerSrc = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';
      state.activePdf = await window.pdfjsLib.getDocument({ data: buffer.slice(0) }).promise;
      book.pages = state.activePdf.numPages;
      state.activePage = Math.min(state.activePage, book.pages);
      await persistState();
      await renderReaderPage();
    } catch (err) {
      $('#reader-canvas').classList.add('hidden');
      $('#reader-fallback').classList.remove('hidden');
      $('#reader-fallback').textContent = 'Could not render this PDF.';
    }
  }

  async function renderReaderPage() {
    const book = state.books.find((b) => b.id === state.activeBookId);
    if (!book || !state.activePdf) return;
    const pageNum = Math.max(1, Math.min(state.activePdf.numPages, state.activePage));
    state.activePage = pageNum;
    book.page = pageNum;
    book.seen = Date.now();

    const page = await state.activePdf.getPage(pageNum);
    const viewport = $('#reader-viewport');
    const baseViewport = page.getViewport({ scale: 1 });
    const fitWidth = Math.max(280, viewport.clientWidth - 44);
    const fitScale = fitWidth / baseViewport.width;
    const finalViewport = page.getViewport({ scale: fitScale * state.zoom * (window.devicePixelRatio || 1) });
    const displayViewport = page.getViewport({ scale: fitScale * state.zoom });

    const canvas = $('#reader-canvas');
    const ctx = canvas.getContext('2d');
    canvas.width = Math.floor(finalViewport.width);
    canvas.height = Math.floor(finalViewport.height);
    canvas.style.width = `${Math.floor(displayViewport.width)}px`;
    canvas.style.height = `${Math.floor(displayViewport.height)}px`;

    await page.render({ canvasContext: ctx, viewport: finalViewport }).promise;

    $('#reader-page-info').textContent = `Page ${pageNum} of ${state.activePdf.numPages}`;
    $('#reader-page-slider').max = state.activePdf.numPages;
    $('#reader-page-slider').value = pageNum;
    $('#reader-page-input').max = state.activePdf.numPages;
    $('#reader-page-input').value = pageNum;
    $('#reader-zoom-label').textContent = `${Math.round(state.zoom * 100)}%`;
    $('#btn-zoom-lock').textContent = state.zoomLocked ? '🔒' : '🔓';
    $('#btn-zoom-lock').classList.toggle('active', state.zoomLocked);
    const isBookmarked = (book.bookmarks || []).includes(pageNum);
    $('#btn-reader-bookmark').textContent = isBookmarked ? '★' : '☆';
    $('#btn-reader-bookmark').classList.toggle('active', isBookmarked);

    if (state.zoomLocked) {
      viewport.scrollLeft = Math.max(0, (viewport.scrollWidth - viewport.clientWidth) / 2);
      viewport.scrollTop = 0;
    }
    persistState();
  }

  // ---------- Write / Projects / Chapters ----------
  function renderWriteView() {
    const projectsPane = $('#write-projects-pane');
    const chaptersPane = $('#write-chapters-pane');
    const editorPane = $('#write-editor-pane');
    projectsPane.classList.add('hidden');
    chaptersPane.classList.add('hidden');
    editorPane.classList.add('hidden');

    if (state.activeProjectId && state.activeChapterId) {
      editorPane.classList.remove('hidden');
      loadChapterIntoEditor();
    } else if (state.activeProjectId) {
      chaptersPane.classList.remove('hidden');
      renderChaptersPane();
    } else {
      projectsPane.classList.remove('hidden');
      renderProjectsList();
    }
  }

  function renderProjectsList() {
    const list = $('#write-projects-list');
    list.innerHTML = '';
    if (!state.projects.length) {
      list.innerHTML = '<div class="empty-state"><h3>Start your first book</h3><p>Click <b>+ New book</b> or <b>Import</b> a .txt, .md, or .docx file.</p></div>';
      return;
    }
    state.projects.forEach((p) => {
      const words = p.chapters.reduce((sum, ch) => sum + wordCountFromHtml(ch.html), 0);
      const pct = p.wordGoal > 0 ? Math.min(100, Math.round((words / p.wordGoal) * 100)) : 0;
      const card = document.createElement('div');
      card.className = 'project-card';
      card.innerHTML = `
        <div style="flex:1;min-width:0">
          <div class="book-title">${escapeHtml(p.title)}</div>
          <div class="muted small">${p.chapters.length} ${p.chapters.length === 1 ? 'chapter' : 'chapters'} · ${words} words</div>
          ${p.wordGoal > 0 ? `<div class="progress-track" style="margin-top:8px"><div class="progress-fill" style="width:${pct}%"></div></div>` : ''}
        </div>
        <span class="muted">›</span>
      `;
      card.onclick = () => { state.activeProjectId = p.id; state.activeChapterId = null; renderWriteView(); };
      list.appendChild(card);
    });
  }

  function renderChaptersPane() {
    const project = state.projects.find((p) => p.id === state.activeProjectId);
    if (!project) { state.activeProjectId = null; return renderWriteView(); }
    const totalWords = project.chapters.reduce((s, c) => s + wordCountFromHtml(c.html), 0);
    $('#project-title-heading').textContent = project.title;
    $('#project-meta-text').textContent = `${project.chapters.length} chapters · ${totalWords} words`;

    const goalCard = $('#project-goal-bar');
    if (project.wordGoal > 0) {
      goalCard.classList.remove('hidden');
      $('#project-goal-label').textContent = `${totalWords} / ${project.wordGoal} words`;
      $('#project-goal-fill').style.width = `${Math.min(100, Math.round((totalWords / project.wordGoal) * 100))}%`;
    } else {
      goalCard.classList.add('hidden');
    }

    const list = $('#chapters-list');
    list.innerHTML = '';
    project.chapters.forEach((ch, idx) => {
      const preview = stripHtml(ch.html).slice(0, 120);
      const card = document.createElement('div');
      card.className = 'chapter-card';
      card.innerHTML = `
        <span class="chapter-num">${idx + 1}</span>
        <div style="flex:1;min-width:0">
          <div class="book-title">${escapeHtml(ch.title || 'Untitled chapter')}</div>
          ${ch.notes ? `<div class="note-preview">Note: ${escapeHtml(ch.notes.slice(0, 90))}</div>` : ''}
          <div class="muted small">${escapeHtml(preview || 'Click to write')}</div>
        </div>
        <div class="row-gap">
          <button class="btn btn-ghost small-btn" data-act="up" ${idx === 0 ? 'disabled' : ''}>↑</button>
          <button class="btn btn-ghost small-btn" data-act="down" ${idx === project.chapters.length - 1 ? 'disabled' : ''}>↓</button>
          <button class="btn btn-danger-ghost small-btn" data-act="del">🗑</button>
        </div>
      `;
      card.onclick = async (e) => {
        const act = e.target.closest('button')?.dataset?.act;
        if (act === 'up' && idx > 0) {
          e.stopPropagation();
          [project.chapters[idx - 1], project.chapters[idx]] = [project.chapters[idx], project.chapters[idx - 1]];
          await persistState(); renderChaptersPane();
        } else if (act === 'down' && idx < project.chapters.length - 1) {
          e.stopPropagation();
          [project.chapters[idx + 1], project.chapters[idx]] = [project.chapters[idx], project.chapters[idx + 1]];
          await persistState(); renderChaptersPane();
        } else if (act === 'del') {
          e.stopPropagation();
          if (confirm(`Delete chapter "${ch.title}"?`)) {
            project.chapters.splice(idx, 1);
            await persistState(); renderChaptersPane();
          }
        } else {
          state.activeChapterId = ch.id;
          state.readingMode = false;
          renderWriteView();
        }
      };
      list.appendChild(card);
    });
  }

  function getActiveChapter() {
    const p = state.projects.find((x) => x.id === state.activeProjectId);
    const ch = p?.chapters.find((x) => x.id === state.activeChapterId);
    return { project: p, chapter: ch };
  }

  function loadChapterIntoEditor() {
    const { project, chapter } = getActiveChapter();
    if (!project || !chapter) { state.activeChapterId = null; return renderWriteView(); }
    $('#editor-project-label').textContent = state.focusMode ? 'Focus mode' : project.title;
    $('#editor-chapter-title').value = chapter.title || '';
    const editor = $('#editor-body');
    editor.innerHTML = chapter.html || '';
    editor.style.fontFamily = FONT_MAP[state.settings.font] || FONT_MAP.sans;
    editor.style.fontSize = `${state.settings.fontSize || 18}px`;
    $('#editor-font-select').value = state.settings.font || 'sans';
    $('#editor-save-state').textContent = 'Saved locally';
    $('#editor-surface').classList.toggle('hidden', state.readingMode);
    $('#editor-toolbar').classList.toggle('hidden', state.readingMode);
    $('#editor-chapter-title').classList.toggle('hidden', state.readingMode);
    $('#editor-reading-view').classList.toggle('hidden', !state.readingMode);
    $('#btn-editor-read').textContent = state.readingMode ? 'Edit' : 'Read';
    $('#btn-editor-focus').textContent = state.focusMode ? 'Exit focus' : 'Focus';

    const idx = project.chapters.findIndex((c) => c.id === chapter.id);
    $('#btn-prev-chapter').disabled = idx <= 0;
    $('#btn-next-chapter').disabled = idx >= project.chapters.length - 1;
    const jump = $('#editor-chapter-jump');
    jump.innerHTML = project.chapters.map((c, i) => `<option value="${c.id}" ${c.id === chapter.id ? 'selected' : ''}>${i + 1}. ${escapeHtml(c.title)}</option>`).join('');

    if (state.readingMode) renderReadingView(project);
    updateEditorStats();
    updateToolbarActiveStates();
  }

  function renderReadingView(project) {
    const rv = $('#editor-reading-view');
    rv.style.fontFamily = FONT_MAP[state.settings.font] || FONT_MAP.serif;
    rv.style.fontSize = `${state.settings.fontSize || 18}px`;
    rv.innerHTML = project.chapters.map((ch) => `
      <article style="margin-bottom:48px">
        <h1>${escapeHtml(ch.title || 'Untitled chapter')}</h1>
        <div>${ch.html || '<p class="muted">This chapter is empty.</p>'}</div>
      </article>
    `).join('');
  }

  function updateEditorStats() {
    const text = stripHtml($('#editor-body').innerHTML);
    const words = text ? text.split(/\s+/).filter(Boolean).length : 0;
    const chars = text.length;
    const mins = words > 0 ? Math.max(1, Math.round(words / 200)) : 0;
    $('#editor-stats').textContent = `${words} words · ${chars} characters · ${mins} min read`;
  }

  function scheduleSave() {
    const { project, chapter } = getActiveChapter();
    if (!project || !chapter) return;
    $('#editor-save-state').textContent = 'Saving…';
    clearTimeout(state.saveTimer);
    state.saveTimer = setTimeout(async () => {
      chapter.title = $('#editor-chapter-title').value.trim() || 'Untitled chapter';
      chapter.html = $('#editor-body').innerHTML;
      project.updated = Date.now();
      await persistState();
      $('#editor-save-state').textContent = 'Saved locally';
      if (Date.now() - state.lastCheckpointAt > 5 * 60 * 1000) {
        createCheckpoint(chapter);
      }
    }, 380);
  }

  function createCheckpoint(chapter) {
    chapter.revisions = chapter.revisions || [];
    const latest = chapter.revisions[0];
    if (latest && latest.html === chapter.html && latest.title === chapter.title) return;
    chapter.revisions.unshift({
      id: uid(),
      title: chapter.title,
      html: chapter.html,
      created: Date.now(),
      words: wordCountFromHtml(chapter.html)
    });
    chapter.revisions = chapter.revisions.slice(0, 12);
    state.lastCheckpointAt = Date.now();
  }

  function updateToolbarActiveStates() {
    ['bold', 'italic', 'underline', 'strikeThrough', 'justifyLeft', 'justifyCenter', 'justifyRight', 'justifyFull', 'insertUnorderedList', 'insertOrderedList'].forEach((cmd) => {
      const btn = $(`.tool-btn[data-cmd="${cmd}"]`);
      if (!btn) return;
      try { btn.classList.toggle('active', document.queryCommandState(cmd)); } catch (_) { /* ignore */ }
    });
  }

  // ---------- Markdown conversion & Import ----------
  function markdownToHtml(md) {
    const lines = md.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n');
    return lines.map((line) => {
      const safe = escapeHtml(line)
        .replace(/\*\*\*(.+?)\*\*\*/g, '<b><i>$1</i></b>')
        .replace(/\*\*(.+?)\*\*/g, '<b>$1</b>')
        .replace(/\*(?!\s)(.+?)(?<!\s)\*/g, '<i>$1</i>')
        .replace(/__(.+?)__/g, '<u>$1</u>')
        .replace(/~~(.+?)~~/g, '<s>$1</s>');
      if (safe.startsWith('### ')) return `<h3>${safe.slice(4)}</h3>`;
      if (safe.startsWith('## ')) return `<h2>${safe.slice(3)}</h2>`;
      if (safe.startsWith('# ')) return `<h1>${safe.slice(2)}</h1>`;
      if (safe.startsWith('&gt; ')) return `<blockquote>${safe.slice(5)}</blockquote>`;
      if (!safe.trim()) return '<p><br></p>';
      return `<p>${safe}</p>`;
    }).join('');
  }

  function htmlToMarkdown(html) {
    const div = document.createElement('div');
    div.innerHTML = html || '';
    function walk(node) {
      if (node.nodeType === Node.TEXT_NODE) return node.textContent;
      if (node.nodeType !== Node.ELEMENT_NODE) return '';
      const tag = node.tagName.toLowerCase();
      const inner = Array.from(node.childNodes).map(walk).join('');
      if (tag === 'b' || tag === 'strong') return `**${inner}**`;
      if (tag === 'i' || tag === 'em') return `*${inner}*`;
      if (tag === 'u') return `__${inner}__`;
      if (tag === 's' || tag === 'strike' || tag === 'del') return `~~${inner}~~`;
      if (tag === 'h1') return `# ${inner}\n\n`;
      if (tag === 'h2') return `## ${inner}\n\n`;
      if (tag === 'h3') return `### ${inner}\n\n`;
      if (tag === 'blockquote') return `> ${inner.trim()}\n\n`;
      if (tag === 'li') return `- ${inner}\n`;
      if (tag === 'p' || tag === 'div') return `${inner}\n\n`;
      if (tag === 'br') return '\n';
      return inner;
    }
    return walk(div).replace(/\n{3,}/g, '\n\n').trim();
  }

  async function readImportedWritingFile(file) {
    const baseTitle = file.name.replace(/\.[^.]+$/, '') || 'Imported draft';
    if (file.name.toLowerCase().endsWith('.docx')) {
      const buf = await file.arrayBuffer();
      const xmlText = await extractDocxXml(new Uint8Array(buf));
      if (!xmlText) throw new Error('Invalid DOCX');
      const parser = new DOMParser();
      const xml = parser.parseFromString(xmlText, 'application/xml');
      const ps = Array.from(xml.getElementsByTagNameNS('*', 'p'));
      const html = ps.map((p) => {
        const runs = Array.from(p.getElementsByTagNameNS('*', 'r')).map((r) => {
          const tNodes = Array.from(r.getElementsByTagNameNS('*', 't')).map((t) => escapeHtml(t.textContent || '')).join('');
          if (!tNodes) return '';
          let out = tNodes;
          const rPr = r.getElementsByTagNameNS('*', 'rPr')[0];
          if (rPr) {
            if (rPr.getElementsByTagNameNS('*', 'strike').length) out = `<s>${out}</s>`;
            if (rPr.getElementsByTagNameNS('*', 'u').length) out = `<u>${out}</u>`;
            if (rPr.getElementsByTagNameNS('*', 'i').length) out = `<i>${out}</i>`;
            if (rPr.getElementsByTagNameNS('*', 'b').length) out = `<b>${out}</b>`;
          }
          return out;
        }).join('');
        const pStyle = p.getElementsByTagNameNS('*', 'pStyle')[0]?.getAttribute('w:val') || '';
        if (/heading1|title/i.test(pStyle)) return `<h1>${runs}</h1>`;
        if (/heading2/i.test(pStyle)) return `<h2>${runs}</h2>`;
        if (/heading3/i.test(pStyle)) return `<h3>${runs}</h3>`;
        if (/quote/i.test(pStyle)) return `<blockquote>${runs}</blockquote>`;
        return runs.trim() ? `<p>${runs}</p>` : '<p><br></p>';
      }).join('');
      return { title: baseTitle, html };
    }
    const text = (await file.text()).replace(/^\uFEFF/, '');
    return { title: baseTitle, html: markdownToHtml(text) };
  }

  async function extractDocxXml(bytes) {
    // Minimal ZIP central directory reader using browser DecompressionStream
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    let offset = 0;
    while (offset + 30 < bytes.length) {
      const sig = view.getUint32(offset, true);
      if (sig !== 0x04034b50) break;
      const method = view.getUint16(offset + 8, true);
      const compSize = view.getUint32(offset + 18, true);
      const nameLen = view.getUint16(offset + 26, true);
      const extraLen = view.getUint16(offset + 28, true);
      const name = new TextDecoder().decode(bytes.subarray(offset + 30, offset + 30 + nameLen));
      const dataStart = offset + 30 + nameLen + extraLen;
      const data = bytes.subarray(dataStart, dataStart + compSize);
      if (name.toLowerCase() === 'word/document.xml') {
        if (method === 0) return new TextDecoder().decode(data);
        if (method === 8 && typeof DecompressionStream !== 'undefined') {
          const ds = new DecompressionStream('deflate-raw');
          const stream = new Blob([data]).stream().pipeThrough(ds);
          return await new Response(stream).text();
        }
        return null;
      }
      offset = dataStart + compSize;
    }
    return null;
  }

  // ---------- Profile ----------
  function renderProfile() {
    const totalBooks = state.books.length;
    const totalPagesRead = state.books.reduce((s, b) => s + Math.max(0, b.page || 0), 0);
    const totalChapters = state.projects.reduce((s, p) => s + p.chapters.length, 0);
    const totalWords = state.projects.reduce((s, p) => s + p.chapters.reduce((cs, c) => cs + wordCountFromHtml(c.html), 0), 0);

    $('#profile-stats').innerHTML = `
      <div class="stat-card"><div class="stat-value">${totalBooks}</div><div class="muted small">PDF books</div></div>
      <div class="stat-card"><div class="stat-value">${totalPagesRead}</div><div class="muted small">Pages reached</div></div>
      <div class="stat-card"><div class="stat-value">${state.projects.length}</div><div class="muted small">Writing projects</div></div>
      <div class="stat-card"><div class="stat-value">${totalChapters}</div><div class="muted small">Chapters</div></div>
      <div class="stat-card"><div class="stat-value">${totalWords.toLocaleString()}</div><div class="muted small">Words written</div></div>
    `;
  }

  function downloadBlob(content, filename, type) {
    const blob = new Blob([content], { type });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = filename;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1500);
  }

  // ---------- Bind events ----------
  function bindEvents() {
    $$('.nav-item').forEach((btn) => btn.addEventListener('click', () => switchTab(btn.dataset.tab)));
    $('#modal-close').onclick = closeModal;
    $('#modal-backdrop').onclick = (e) => { if (e.target.id === 'modal-backdrop') closeModal(); };

    // Library
    $('#btn-import-pdf').onclick = () => $('#input-import-pdf').click();
    $('#input-import-pdf').onchange = (e) => { importPdfFiles(Array.from(e.target.files || [])); e.target.value = ''; };
    $('#library-search').oninput = renderLibrary;
    $('#library-status').onchange = renderLibrary;
    $('#library-sort').onchange = renderLibrary;

    // Reader
    $('#btn-reader-back').onclick = () => { state.activePdf = null; switchTab('library'); };
    $('#reader-tone').onchange = async (e) => {
      state.settings.tone = e.target.value;
      applyTheme();
      await persistState();
    };
    $('#btn-prev-page').onclick = () => { if (state.activePage > 1) { state.activePage--; renderReaderPage(); } };
    $('#btn-next-page').onclick = () => { if (state.activePdf && state.activePage < state.activePdf.numPages) { state.activePage++; renderReaderPage(); } };
    $('#reader-page-slider').oninput = (e) => { state.activePage = Number(e.target.value); renderReaderPage(); };
    $('#reader-page-input').onchange = (e) => { state.activePage = Number(e.target.value) || 1; renderReaderPage(); };
    $('#btn-zoom-out').onclick = () => { state.zoom = Math.max(0.75, +(state.zoom - 0.25).toFixed(2)); if (state.zoom <= 1) state.zoomLocked = false; renderReaderPage(); };
    $('#btn-zoom-in').onclick = () => { state.zoom = Math.min(3, +(state.zoom + 0.25).toFixed(2)); renderReaderPage(); };
    $('#btn-zoom-lock').onclick = () => {
      state.zoomLocked = !state.zoomLocked;
      renderReaderPage();
      if (state.zoomLocked) toast(`Zoom locked & centered (${Math.round(state.zoom * 100)}%)`);
    };
    $('#btn-reader-bookmark').onclick = async () => {
      const book = state.books.find((b) => b.id === state.activeBookId);
      if (!book) return;
      book.bookmarks = book.bookmarks || [];
      const i = book.bookmarks.indexOf(state.activePage);
      if (i >= 0) book.bookmarks.splice(i, 1); else book.bookmarks.push(state.activePage);
      await persistState();
      renderReaderPage();
    };
    $('#btn-reader-note').onclick = () => {
      const book = state.books.find((b) => b.id === state.activeBookId);
      if (!book) return;
      book.notes = book.notes || {};
      const wrap = document.createElement('div');
      wrap.innerHTML = `<textarea id="rn-text" class="textarea" placeholder="Add a note for page ${state.activePage}…">${escapeHtml(book.notes[state.activePage] || '')}</textarea>`;
      showModal({
        title: `Note · Page ${state.activePage}`,
        bodyEl: wrap,
        actions: [
          { label: 'Cancel', className: 'btn btn-ghost', onClick: (c) => c() },
          {
            label: 'Save note',
            className: 'btn btn-primary',
            onClick: async (c) => {
              const v = $('#rn-text').value.trim();
              if (v) book.notes[state.activePage] = v; else delete book.notes[state.activePage];
              await persistState();
              c();
              toast('Page note saved');
            }
          }
        ]
      });
    };

    // Write projects & chapters
    $('#btn-new-book').onclick = () => {
      const wrap = document.createElement('div');
      wrap.innerHTML = '<input id="nb-title" class="input full-width" placeholder="Book title" autofocus />';
      showModal({
        title: 'New book project',
        bodyEl: wrap,
        actions: [
          { label: 'Cancel', className: 'btn btn-ghost', onClick: (c) => c() },
          {
            label: 'Create',
            className: 'btn btn-primary',
            onClick: async (c) => {
              const title = $('#nb-title').value.trim() || 'Untitled book';
              const project = { id: uid(), title, wordGoal: 0, updated: Date.now(), chapters: [{ id: uid(), title: 'Chapter 1', html: '', notes: '', revisions: [] }] };
              state.projects.unshift(project);
              state.activeProjectId = project.id;
              state.activeChapterId = project.chapters[0].id;
              await persistState();
              c();
              renderWriteView();
            }
          }
        ]
      });
    };
    $('#btn-import-book').onclick = () => $('#input-import-book').click();
    $('#input-import-book').onchange = async (e) => {
      const file = e.target.files?.[0];
      e.target.value = '';
      if (!file) return;
      try {
        const doc = await readImportedWritingFile(file);
        const project = { id: uid(), title: doc.title, wordGoal: 0, updated: Date.now(), chapters: [{ id: uid(), title: doc.title, html: doc.html, notes: '', revisions: [] }] };
        state.projects.unshift(project);
        state.activeProjectId = project.id;
        state.activeChapterId = project.chapters[0].id;
        await persistState();
        renderWriteView();
        toast(`Imported “${doc.title}”`);
      } catch (_) {
        toast('Could not import file. Try .txt, .md, or .docx.');
      }
    };
    $('#btn-back-to-books').onclick = () => { state.activeProjectId = null; state.activeChapterId = null; renderWriteView(); };
    $('#btn-add-chapter').onclick = async () => {
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!p) return;
      const ch = { id: uid(), title: `Chapter ${p.chapters.length + 1}`, html: '', notes: '', revisions: [] };
      p.chapters.push(ch);
      state.activeChapterId = ch.id;
      await persistState();
      renderWriteView();
    };
    $('#btn-import-chapter').onclick = () => $('#input-import-chapter').click();
    $('#input-import-chapter').onchange = async (e) => {
      const file = e.target.files?.[0];
      e.target.value = '';
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!file || !p) return;
      try {
        const doc = await readImportedWritingFile(file);
        const ch = { id: uid(), title: doc.title, html: doc.html, notes: '', revisions: [] };
        p.chapters.push(ch);
        state.activeChapterId = ch.id;
        await persistState();
        renderWriteView();
        toast(`Imported chapter “${doc.title}”`);
      } catch (_) {
        toast('Could not import file.');
      }
    };
    $('#btn-project-goal').onclick = () => {
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!p) return;
      const wrap = document.createElement('div');
      wrap.innerHTML = `<input id="wg-val" class="input full-width" type="number" min="0" value="${p.wordGoal || ''}" placeholder="e.g. 50000" />`;
      showModal({
        title: 'Manuscript word goal',
        bodyEl: wrap,
        actions: [
          { label: 'Remove', className: 'btn btn-ghost', onClick: async (c) => { p.wordGoal = 0; await persistState(); c(); renderChaptersPane(); } },
          { label: 'Save', className: 'btn btn-primary', onClick: async (c) => { p.wordGoal = Math.max(0, Number($('#wg-val').value) || 0); await persistState(); c(); renderChaptersPane(); } }
        ]
      });
    };
    $('#btn-rename-book').onclick = () => {
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!p) return;
      const wrap = document.createElement('div');
      wrap.innerHTML = `<input id="rb-val" class="input full-width" value="${escapeHtml(p.title)}" />`;
      showModal({
        title: 'Rename book',
        bodyEl: wrap,
        actions: [
          { label: 'Cancel', className: 'btn btn-ghost', onClick: (c) => c() },
          { label: 'Save', className: 'btn btn-primary', onClick: async (c) => { p.title = $('#rb-val').value.trim() || p.title; await persistState(); c(); renderChaptersPane(); } }
        ]
      });
    };
    $('#btn-delete-book').onclick = async () => {
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!p || !confirm(`Delete “${p.title}” and all its chapters?`)) return;
      state.projects = state.projects.filter((x) => x.id !== p.id);
      state.activeProjectId = null;
      await persistState();
      renderWriteView();
      toast('Project deleted');
    };
    $('#btn-export-md').onclick = () => {
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!p) return;
      const md = `# ${p.title}\n\n` + p.chapters.map((c) => `## ${c.title}\n\n${htmlToMarkdown(c.html)}`).join('\n\n---\n\n');
      downloadBlob(md, `${p.title.replace(/[^\w\- ]+/g, '').trim() || 'manuscript'}.md`, 'text/markdown;charset=utf-8');
      toast('Exported Markdown');
    };
    $('#btn-export-print').onclick = () => {
      const p = state.projects.find((x) => x.id === state.activeProjectId);
      if (!p) return;
      const win = window.open('', '_blank');
      if (!win) { toast('Allow pop-ups to print / save PDF'); return; }
      win.document.write(`<!doctype html><html><head><title>${escapeHtml(p.title)}</title><style>body{font-family:Georgia,serif;max-width:720px;margin:40px auto;line-height:1.7}article{page-break-before:always}blockquote{border-left:3px solid #777;padding-left:14px;color:#444;font-style:italic}</style></head><body><h1 style="text-align:center;margin-top:30vh">${escapeHtml(p.title)}</h1>${p.chapters.map((c) => `<article><h1>${escapeHtml(c.title)}</h1>${c.html || ''}</article>`).join('')}</body></html>`);
      win.document.close();
      win.focus();
      win.print();
    };

    // Editor
    $('#btn-back-to-chapters').onclick = () => { state.activeChapterId = null; state.readingMode = false; renderWriteView(); };
    $('#editor-chapter-title').oninput = scheduleSave;
    $('#editor-body').addEventListener('input', () => { updateEditorStats(); scheduleSave(); });
    document.addEventListener('selectionchange', () => { if (state.activeChapterId && !state.readingMode) updateToolbarActiveStates(); });
    $$('.tool-btn[data-cmd]').forEach((btn) => {
      btn.addEventListener('mousedown', (e) => {
        e.preventDefault();
        document.execCommand(btn.dataset.cmd, false, null);
        $('#editor-body').focus();
        updateToolbarActiveStates();
        scheduleSave();
      });
    });
    $('#editor-block-select').onchange = (e) => {
      document.execCommand('formatBlock', false, e.target.value);
      $('#editor-body').focus();
      scheduleSave();
    };
    $('#editor-font-select').onchange = async (e) => {
      state.settings.font = e.target.value;
      $('#editor-body').style.fontFamily = FONT_MAP[state.settings.font] || FONT_MAP.sans;
      await persistState();
    };
    $('#btn-font-dec').onclick = async () => {
      state.settings.fontSize = Math.max(14, (state.settings.fontSize || 18) - 1);
      $('#editor-body').style.fontSize = `${state.settings.fontSize}px`;
      await persistState();
    };
    $('#btn-font-inc').onclick = async () => {
      state.settings.fontSize = Math.min(30, (state.settings.fontSize || 18) + 1);
      $('#editor-body').style.fontSize = `${state.settings.fontSize}px`;
      await persistState();
    };
    $('#btn-insert-break').onclick = () => { document.execCommand('insertHTML', false, '<p style="text-align:center">* * *</p><p><br></p>'); scheduleSave(); };
    $('#btn-insert-emdash').onclick = () => { document.execCommand('insertText', false, '—'); scheduleSave(); };
    $('#btn-insert-ellipsis').onclick = () => { document.execCommand('insertText', false, '…'); scheduleSave(); };
    $('#btn-editor-focus').onclick = () => { state.focusMode = !state.focusMode; loadChapterIntoEditor(); };
    $('#btn-editor-read').onclick = () => { state.readingMode = !state.readingMode; loadChapterIntoEditor(); };
    $('#btn-prev-chapter').onclick = () => {
      const { project, chapter } = getActiveChapter();
      const idx = project?.chapters.findIndex((c) => c.id === chapter?.id) ?? -1;
      if (idx > 0) { state.activeChapterId = project.chapters[idx - 1].id; loadChapterIntoEditor(); }
    };
    $('#btn-next-chapter').onclick = () => {
      const { project, chapter } = getActiveChapter();
      const idx = project?.chapters.findIndex((c) => c.id === chapter?.id) ?? -1;
      if (project && idx >= 0 && idx < project.chapters.length - 1) { state.activeChapterId = project.chapters[idx + 1].id; loadChapterIntoEditor(); }
    };
    $('#editor-chapter-jump').onchange = (e) => { state.activeChapterId = e.target.value; loadChapterIntoEditor(); };

    $('#btn-chapter-notes').onclick = () => {
      const { chapter } = getActiveChapter();
      if (!chapter) return;
      const wrap = document.createElement('div');
      wrap.innerHTML = `<textarea id="cn-val" class="textarea" placeholder="Outline beats, synopsis, or reminders…">${escapeHtml(chapter.notes || '')}</textarea>`;
      showModal({
        title: 'Chapter notes & synopsis',
        bodyEl: wrap,
        actions: [
          { label: 'Cancel', className: 'btn btn-ghost', onClick: (c) => c() },
          { label: 'Save notes', className: 'btn btn-primary', onClick: async (c) => { chapter.notes = $('#cn-val').value.trim(); await persistState(); c(); toast('Notes saved'); } }
        ]
      });
    };

    $('#btn-editor-history').onclick = () => {
      const { chapter } = getActiveChapter();
      if (!chapter) return;
      chapter.revisions = chapter.revisions || [];
      const wrap = document.createElement('div');
      if (!chapter.revisions.length) {
        wrap.innerHTML = '<p class="muted">No checkpoints yet. Create one to save a snapshot you can restore later.</p>';
      } else {
        chapter.revisions.forEach((rev) => {
          const row = document.createElement('div');
          row.className = 'chapter-card';
          row.innerHTML = `<div><div class="book-title">${escapeHtml(rev.title)}</div><div class="muted small">${new Date(rev.created).toLocaleString()} · ${rev.words} words</div></div><button class="btn btn-tonal small-btn">Restore</button>`;
          row.querySelector('button').onclick = async () => {
            createCheckpoint(chapter);
            chapter.title = rev.title;
            chapter.html = rev.html;
            await persistState();
            closeModal();
            loadChapterIntoEditor();
            toast('Version restored');
          };
          wrap.appendChild(row);
        });
      }
      showModal({
        title: 'Draft history',
        bodyEl: wrap,
        actions: [
          { label: 'Create checkpoint', className: 'btn btn-primary', onClick: async (c) => { chapter.title = $('#editor-chapter-title').value.trim() || chapter.title; chapter.html = $('#editor-body').innerHTML; createCheckpoint(chapter); await persistState(); c(); toast('Checkpoint saved'); } },
          { label: 'Close', className: 'btn btn-ghost', onClick: (c) => c() }
        ]
      });
    };

    $('#btn-open-find').onclick = () => {
      const wrap = document.createElement('div');
      wrap.innerHTML = `
        <input id="fr-find" class="input full-width" placeholder="Find…" />
        <input id="fr-rep" class="input full-width" placeholder="Replace with…" />
        <div class="row-gap small">
          <label><input id="fr-case" type="checkbox" /> Match case</label>
          <label><input id="fr-word" type="checkbox" /> Whole word</label>
        </div>
        <div id="fr-count" class="muted small">Enter text to search</div>
      `;
      const getRegex = () => {
        const q = $('#fr-find').value;
        if (!q) return null;
        const esc = q.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
        const pat = $('#fr-word').checked ? `(?<!\\w)${esc}(?!\\w)` : esc;
        return new RegExp(pat, $('#fr-case').checked ? 'g' : 'gi');
      };
      const updateCount = () => {
        const rx = getRegex();
        if (!rx) { $('#fr-count').textContent = 'Enter text to search'; return; }
        const matches = (stripHtml($('#editor-body').innerHTML).match(rx) || []).length;
        $('#fr-count').textContent = matches === 0 ? 'No matches' : `${matches} ${matches === 1 ? 'match' : 'matches'}`;
      };
      setTimeout(() => {
        $('#fr-find').oninput = updateCount;
        $('#fr-case').onchange = updateCount;
        $('#fr-word').onchange = updateCount;
      }, 0);
      showModal({
        title: 'Find and replace',
        bodyEl: wrap,
        actions: [
          { label: 'Close', className: 'btn btn-ghost', onClick: (c) => c() },
          {
            label: 'Replace all',
            className: 'btn btn-primary',
            onClick: (c) => {
              const rx = getRegex();
              const rep = $('#fr-rep').value;
              if (!rx) return;
              const walker = document.createTreeWalker($('#editor-body'), NodeFilter.SHOW_TEXT);
              let count = 0;
              let node;
              while ((node = walker.nextNode())) {
                node.textContent = node.textContent.replace(rx, () => { count++; return rep; });
              }
              updateEditorStats();
              scheduleSave();
              c();
              toast(`Replaced ${count} ${count === 1 ? 'match' : 'matches'}`);
            }
          }
        ]
      });
    };

    // Settings
    $('#setting-theme').onchange = async (e) => { state.settings.theme = e.target.value; applyTheme(); await persistState(); };
    $('#setting-tone').onchange = async (e) => { state.settings.tone = e.target.value; applyTheme(); await persistState(); };
    $('#btn-backup-export').onclick = () => {
      downloadBlob(JSON.stringify({ books: state.books, projects: state.projects, settings: state.settings }, null, 2), 'Bookshelf-web-backup.json', 'application/json');
      toast('Backup downloaded');
    };
    $('#btn-backup-import').onclick = () => $('#input-backup-import').click();
    $('#input-backup-import').onchange = async (e) => {
      const file = e.target.files?.[0];
      e.target.value = '';
      if (!file) return;
      try {
        const data = JSON.parse(await file.text());
        if (Array.isArray(data.books)) state.books = data.books;
        if (Array.isArray(data.projects)) state.projects = data.projects;
        if (data.settings) state.settings = { ...state.settings, ...data.settings };
        await persistState();
        applyTheme();
        switchTab(state.activeTab);
        toast('Backup restored');
      } catch (_) {
        toast('Invalid backup file');
      }
    };
    $('#btn-reset-all').onclick = async () => {
      if (!confirm('Reset all local Bookshelf web data?')) return;
      state.books = [];
      state.projects = [];
      state.settings = { theme: 'auto', tone: 'white', font: 'sans', fontSize: 18 };
      await persistState();
      applyTheme();
      switchTab('library');
      toast('All local data cleared');
    };

    // Keyboard shortcuts inside PDF reader
    window.addEventListener('keydown', (e) => {
      if ($('#view-reader').classList.contains('active')) {
        if (e.key === 'ArrowRight') { if (state.activePdf && state.activePage < state.activePdf.numPages) { state.activePage++; renderReaderPage(); } }
        if (e.key === 'ArrowLeft') { if (state.activePage > 1) { state.activePage--; renderReaderPage(); } }
      }
    });

    // PWA install indicator & prompt
    const isInstalled = () =>
      window.matchMedia('(display-mode: standalone)').matches ||
      window.navigator.standalone === true;

    const setInstallVisible = (visible) => {
      $$('.install-trigger').forEach((el) => el.classList.toggle('hidden', !visible));
    };

    if (isInstalled()) {
      setInstallVisible(false);
    } else {
      // Show subtle install icon when running in a browser tab (not yet installed)
      setInstallVisible(true);
    }

    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      state.deferredInstallPrompt = e;
      if (!isInstalled()) setInstallVisible(true);
    });

    window.addEventListener('appinstalled', () => {
      state.deferredInstallPrompt = null;
      setInstallVisible(false);
      toast('Bookshelf installed');
    });

    window.matchMedia('(display-mode: standalone)').addEventListener?.('change', (e) => {
      if (e.matches) setInstallVisible(false);
    });

    const triggerInstall = async () => {
      if (state.deferredInstallPrompt) {
        state.deferredInstallPrompt.prompt();
        const choice = await state.deferredInstallPrompt.userChoice;
        state.deferredInstallPrompt = null;
        if (choice?.outcome === 'accepted') {
          setInstallVisible(false);
        }
        return;
      }
      showModal({
        title: 'Install Bookshelf',
        bodyEl: 'Use your browser’s menu to install this web app:\n• Chrome / Edge: click the Install icon in the address bar or Menu → Install Bookshelf.\n• Safari (iPhone/iPad/Mac): tap Share → Add to Home Screen / Add to Dock.',
        actions: [{ label: 'Got it', className: 'btn btn-primary', onClick: (c) => c() }]
      });
    };

    $$('.install-trigger').forEach((btn) => { btn.onclick = triggerInstall; });
  }

  // ---------- Init ----------
  async function init() {
    await loadState();
    bindEvents();
    renderLibrary();
    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('./sw.js').catch(() => { /* ignore on file:// */ });
    }
  }

  document.addEventListener('DOMContentLoaded', init);
})();

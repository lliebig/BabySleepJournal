// Kanban board for the Markdown tickets in .tickets/. Plain JS, no build step.
// Each ticket is a .md file with YAML-ish front matter (key: value # comment)
// followed by a Markdown body. template.md is the blueprint for new tickets.
"use strict";

const TEMPLATE_FILE = "template.md";
const DEFAULTS = {
  type: ["bug", "feature", "chore", "spike"],
  status: ["backlog", "in_progress", "in_review", "done", "blocked"],
  priority: ["low", "mid", "high"],
};
const PRIORITY_RANK = { high: 0, mid: 1, low: 2 };

const state = {
  tickets: [],   // parsed tickets, without the template
  template: null,
  options: { type: [], status: [], priority: [] },
  current: null, // ticket open in the dialog, or a draft for a new one
  board: null,   // title and icon from .tickets/board.json
};

const $ = (sel, root = document) => root.querySelector(sel);
const board = $("#board");
const filters = $("#filters");
const dialog = $("#dialog");
const editForm = $("#edit-form");

// --- Front matter ---------------------------------------------------------

function parseTicket(file, content) {
  const match = content.match(/^---\r?\n([\s\S]*?)\r?\n---[ \t]*(?:\r?\n|$)([\s\S]*)$/);
  const lines = match ? match[1].split(/\r?\n/) : [];
  const meta = {};
  const comments = {};
  for (const line of lines) {
    const m = line.match(/^([A-Za-z0-9_-]+):\s*(.*)$/);
    if (!m) continue;
    const { value, comment } = splitComment(m[2]);
    meta[m[1]] = value;
    comments[m[1]] = comment;
  }
  const body = (match ? match[2] : content).replace(/^(\r?\n)+/, "");
  return { file, meta, comments, lines, body };
}

// "bug # bug | feature" -> value "bug", comment "bug | feature"
function splitComment(raw) {
  let value = raw;
  let comment = "";
  const quoted = raw.match(/^("(?:[^"\\]|\\.)*"|'(?:[^']|'')*')\s*(?:#\s?(.*))?$/);
  if (quoted) {
    value = quoted[1].startsWith('"')
      ? JSON.parse(quoted[1])
      : quoted[1].slice(1, -1).replace(/''/g, "'");
    comment = quoted[2] || "";
  } else {
    const hash = raw.search(/\s#/);
    if (hash >= 0) {
      value = raw.slice(0, hash);
      comment = raw.slice(hash).replace(/^\s*#\s?/, "");
    }
  }
  return { value: value.trim(), comment: comment.trim() };
}

function formatValue(value) {
  const v = String(value ?? "");
  return /^[\s"'#&*!|>%@`{[\]-]|:\s|\s#|:$|\s$/.test(v) ? JSON.stringify(v) : v;
}

// Write meta back into the original front matter lines, keeping key order
// and the inline "# a | b" comments. New keys are appended at the end.
function serializeTicket(ticket, meta, body) {
  const done = new Set();
  const lines = ticket.lines.map((line) => {
    const m = line.match(/^([A-Za-z0-9_-]+):/);
    if (!m || !(m[1] in meta)) return line;
    done.add(m[1]);
    const comment = ticket.comments[m[1]];
    return `${m[1]}: ${formatValue(meta[m[1]])}${comment ? " # " + comment : ""}`;
  });
  for (const key of Object.keys(meta)) {
    if (!done.has(key)) lines.push(`${key}: ${formatValue(meta[key])}`);
  }
  const text = body.replace(/\s+$/, "");
  return `---\n${lines.join("\n")}\n---\n\n${text}\n`;
}

// --- Loading --------------------------------------------------------------

async function load() {
  let data;
  try {
    const res = await fetch("/api/tickets", { cache: "no-store" });
    if (!res.ok) throw new Error(res.statusText);
    data = await res.json();
  } catch (err) {
    showMessage(`Could not load tickets: ${err.message}. Is server.py running?`, true);
    return;
  }
  applyBoard(data.board || { title: data.project });
  const parsed = data.files.map((f) => parseTicket(f.file, f.content));
  state.template = parsed.find((t) => t.file === TEMPLATE_FILE) || null;
  state.tickets = parsed.filter((t) => t.file !== TEMPLATE_FILE);
  state.options = {
    type: optionsFor("type"),
    status: optionsFor("status"),
    priority: optionsFor("priority"),
  };
  if (!state.tickets.length) {
    showMessage(`No tickets in ${data.dir} yet.`);
  } else {
    hideMessage();
  }
  fillFilterOptions();
  render();
}

// Allowed values come from the template's "# a | b | c" comment, then any
// other value that a ticket actually uses.
function optionsFor(key) {
  const comment = state.template?.comments[key] || "";
  const fromTemplate = comment.includes("|")
    ? comment.split("|").map((s) => s.trim()).filter(Boolean)
    : DEFAULTS[key];
  const list = [...fromTemplate];
  for (const t of state.tickets) {
    const v = t.meta[key];
    if (v && !list.includes(v)) list.push(v);
  }
  return list;
}

function fillFilterOptions() {
  for (const key of ["type", "priority"]) {
    const select = filters.elements[key];
    const current = select.value;
    select.replaceChildren(new Option("All", ""));
    for (const v of state.options[key]) select.add(new Option(label(v), v));
    select.value = state.options[key].includes(current) ? current : "";
  }
}

// --- Board ----------------------------------------------------------------

function matchesFilters(t) {
  const f = Object.fromEntries(new FormData(filters));
  const created = t.meta.created || "";
  if (f.type && t.meta.type !== f.type) return false;
  if (f.priority && t.meta.priority !== f.priority) return false;
  if (f.from && (!created || created < f.from)) return false;
  if (f.to && (!created || created > f.to)) return false;
  return true;
}

function compareTickets(a, b) {
  const pa = PRIORITY_RANK[a.meta.priority] ?? 9;
  const pb = PRIORITY_RANK[b.meta.priority] ?? 9;
  if (pa !== pb) return pa - pb;
  return (a.meta.id || a.file).localeCompare(b.meta.id || b.file, undefined, { numeric: true });
}

function render() {
  const visible = state.tickets.filter(matchesFilters);
  board.replaceChildren();
  for (const status of state.options.status) {
    const items = visible.filter((t) => (t.meta.status || state.options.status[0]) === status)
      .sort(compareTickets);
    const total = state.tickets.filter((t) => t.meta.status === status).length;

    const lane = document.createElement("section");
    lane.className = "lane";
    lane.dataset.status = status;
    lane.innerHTML = `<h2>${escapeHtml(label(status))} <span class="count"></span></h2><div class="cards"></div>`;
    $(".count", lane).textContent = items.length === total ? total : `${items.length} / ${total}`;
    const cards = $(".cards", lane);
    for (const t of items) cards.append(renderCard(t));
    addDropTarget(lane);
    board.append(lane);
  }
}

function renderCard(t) {
  const card = document.createElement("article");
  card.className = "card";
  card.draggable = true;
  card.tabIndex = 0;
  card.dataset.file = t.file;
  card.innerHTML = `
    <div class="card-top"><span class="id"></span><span class="badge type"></span></div>
    <h3></h3>
    <div class="card-bottom">
      <span class="badge priority"></span><span class="owner"></span><span class="date"></span>
    </div>`;
  $(".id", card).textContent = t.meta.id || t.file;
  $(".type", card).textContent = t.meta.type || "";
  $(".type", card).dataset.value = t.meta.type || "";
  $("h3", card).textContent = t.meta.title || "(untitled)";
  $(".priority", card).textContent = t.meta.priority || "";
  $(".priority", card).dataset.value = t.meta.priority || "";
  $(".owner", card).textContent = t.meta.owner && t.meta.owner !== "unassigned" ? t.meta.owner : "";
  $(".date", card).textContent = t.meta.created || "";

  card.addEventListener("click", () => openView(t));
  card.addEventListener("keydown", (e) => { if (e.key === "Enter") openView(t); });
  card.addEventListener("dragstart", (e) => {
    e.dataTransfer.setData("text/plain", t.file);
    e.dataTransfer.effectAllowed = "move";
    card.classList.add("dragging");
  });
  card.addEventListener("dragend", () => card.classList.remove("dragging"));
  return card;
}

function addDropTarget(lane) {
  lane.addEventListener("dragover", (e) => {
    e.preventDefault();
    e.dataTransfer.dropEffect = "move";
    lane.classList.add("over");
  });
  lane.addEventListener("dragleave", (e) => {
    if (!lane.contains(e.relatedTarget)) lane.classList.remove("over");
  });
  lane.addEventListener("drop", async (e) => {
    e.preventDefault();
    lane.classList.remove("over");
    const t = state.tickets.find((x) => x.file === e.dataTransfer.getData("text/plain"));
    if (!t || t.meta.status === lane.dataset.status) return;
    await save(t, { ...t.meta, status: lane.dataset.status }, t.body);
  });
}

// --- Dialog: view, edit, create ------------------------------------------

function openView(t) {
  state.current = t;
  $("#dialog-title").textContent = `${t.meta.id || ""} ${t.meta.title || ""}`.trim();
  const meta = $("#view-meta");
  meta.replaceChildren();
  for (const key of ["type", "status", "priority", "owner", "created"]) {
    const item = document.createElement("div");
    item.innerHTML = `<span class="key"></span><span class="badge"></span>`;
    $(".key", item).textContent = key;
    $(".badge", item).textContent = t.meta[key] ? label(t.meta[key]) : "–";
    $(".badge", item).dataset.value = t.meta[key] || "";
    $(".badge", item).classList.add(key);
    meta.append(item);
  }
  $("#view-body").innerHTML = renderMarkdown(t.body);
  $("#view-file").textContent = t.file;
  $("#view").hidden = false;
  editForm.hidden = true;
  if (!dialog.open) dialog.showModal();
}

function openEdit(t, isNew = false) {
  state.current = t;
  $("#dialog-title").textContent = isNew ? "New ticket" : `Edit ${t.meta.id || t.file}`;
  for (const key of ["type", "status", "priority"]) {
    const select = editForm.elements[key];
    select.replaceChildren(...state.options[key].map((v) => new Option(label(v), v)));
    if (t.meta[key] && !state.options[key].includes(t.meta[key])) select.add(new Option(t.meta[key]));
    select.value = t.meta[key] || state.options[key][0];
  }
  for (const key of ["title", "owner", "created", "id"]) editForm.elements[key].value = t.meta[key] || "";
  editForm.elements.body.value = t.body;
  $("#edit-file").textContent = isNew ? "" : t.file;
  editForm.dataset.isNew = isNew ? "1" : "";
  $("#view").hidden = true;
  editForm.hidden = false;
  if (!dialog.open) dialog.showModal();
  editForm.elements.title.focus();
}

function newTicket() {
  const today = localDate();
  const base = state.template
    ? parseTicket("", serializeTicket(state.template, state.template.meta, state.template.body))
    : parseTicket("", "---\nid:\ntitle:\ntype:\nstatus:\npriority:\nowner:\ncreated:\n---\n");
  // The template's own date (e.g. in "## Log") becomes today's date.
  const templateDate = base.meta.created;
  if (templateDate) base.body = base.body.split(templateDate).join(today);
  base.meta.id = nextId(base.meta.id);
  base.meta.title = "";
  base.meta.created = today;
  return base;
}

function nextId(templateId) {
  const prefix = (templateId || "TKT-001").replace(/\d+$/, "");
  const width = ((templateId || "").match(/\d+$/) || ["001"])[0].length;
  let max = 0;
  for (const t of state.tickets) {
    const m = (t.meta.id || "").match(/(\d+)$/);
    if (m) max = Math.max(max, Number(m[1]));
  }
  return prefix + String(max + 1).padStart(width, "0");
}

function fileNameFor(meta) {
  const slug = (meta.title || "")
    .toLowerCase()
    .normalize("NFKD").replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "")
    .slice(0, 50).replace(/-+$/, "");
  return `${meta.id.toLowerCase()}${slug ? "-" + slug : ""}.md`;
}

editForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const t = state.current;
  const fields = Object.fromEntries(new FormData(editForm));
  const meta = { ...t.meta };
  for (const key of ["title", "type", "status", "priority", "owner", "created"]) meta[key] = fields[key].trim();
  const body = fields.body;
  const isNew = editForm.dataset.isNew === "1";
  const saved = isNew ? await create(t, meta, body) : await save(t, meta, body);
  if (saved) openView(saved);
});

async function save(t, meta, body) {
  return write("PUT", t.file, serializeTicket(t, meta, body));
}

async function create(draft, meta, body) {
  return write("POST", fileNameFor(meta), serializeTicket(draft, meta, body));
}

async function write(method, file, content) {
  try {
    const res = await fetch(`/api/tickets/${encodeURIComponent(file)}`, {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ content }),
    });
    if (!res.ok) throw new Error((await res.json().catch(() => ({}))).error || res.statusText);
  } catch (err) {
    showMessage(`Could not save ${file}: ${err.message}`, true);
    return null;
  }
  await load();
  return state.tickets.find((t) => t.file === file) || null;
}

// --- Board title and icon (stored in .tickets/board.json) -----------------

const titleEl = $("#board-title");
const settingsDialog = $("#settings-dialog");
const settingsForm = $("#settings-form");

function applyBoard(b) {
  state.board = b;
  if (!titleEl.isContentEditable) titleEl.textContent = b.title || "Tickets";
  document.title = b.title ? `${b.title} tickets` : "Tickets";
  const icon = $("#board-icon");
  icon.hidden = !b.iconUrl;
  if (b.iconUrl) icon.src = b.iconUrl;
  $("#favicon").href = b.iconUrl || "data:,";
}

async function saveBoard(changes) {
  try {
    const res = await fetch("/api/board", {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(changes),
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || res.statusText);
    applyBoard(data);
    return data;
  } catch (err) {
    showMessage(`Could not save the board settings: ${err.message}`, true);
    return null;
  }
}

// In-place rename: click the title, type, Enter (or click away) to save,
// Escape to cancel. An empty title goes back to the folder name.
function startRename() {
  if (titleEl.isContentEditable) return;
  titleEl.contentEditable = "plaintext-only";
  if (!titleEl.isContentEditable) titleEl.contentEditable = "true"; // Firefox < 136
  titleEl.focus();
  getSelection().selectAllChildren(titleEl);
}

async function finishRename(keep) {
  if (!titleEl.isContentEditable) return;
  const value = titleEl.textContent.replace(/\s+/g, " ").trim();
  titleEl.removeAttribute("contenteditable");
  getSelection().removeAllRanges();
  const b = state.board || {};
  if (!keep || value === b.title) {
    titleEl.textContent = b.title || "Tickets";
    return;
  }
  titleEl.textContent = value || b.defaultTitle || "Tickets";
  if (!(await saveBoard({ title: value }))) titleEl.textContent = b.title || "Tickets";
}

titleEl.addEventListener("click", startRename);
titleEl.addEventListener("keydown", (e) => {
  if (!titleEl.isContentEditable) return;
  if (e.key === "Enter") { e.preventDefault(); finishRename(true); }
  if (e.key === "Escape") { e.preventDefault(); finishRename(false); }
});
titleEl.addEventListener("blur", () => finishRename(true));

function openSettings() {
  const b = state.board || {};
  settingsForm.elements.title.value = b.customTitle || "";
  settingsForm.elements.title.placeholder = b.defaultTitle || "";
  settingsForm.elements.icon.value = b.icon || "";
  $("#default-title").textContent = b.defaultTitle || "";
  $("#settings-file").textContent = b.file ? b.file.split(/[\\/]/).slice(-2).join("/") : "";
  $("#settings-file").title = b.file || "";
  showIconPreview(b);
  settingsDialog.showModal();
  settingsForm.elements.title.focus();
}

function showIconPreview(b) {
  const preview = $("#icon-preview");
  preview.hidden = !b.iconUrl;
  if (b.iconUrl) preview.src = b.iconUrl;
  $("#icon-error").textContent = b.iconError || "";
  $("#icon-error").hidden = !b.iconError;
}

settingsForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const saved = await saveBoard({
    title: settingsForm.elements.title.value,
    icon: settingsForm.elements.icon.value,
  });
  if (!saved) return;
  // Keep the dialog open when the icon path does not point at an image.
  if (saved.iconError) showIconPreview(saved);
  else settingsDialog.close();
});
settingsDialog.addEventListener("click", (e) => {
  if (e.target.closest("[data-close]") || e.target === settingsDialog) settingsDialog.close();
});
$("#settings").addEventListener("click", openSettings);

// --- Markdown (just enough for ticket bodies) -----------------------------

function renderMarkdown(text) {
  const out = [];
  let list = false;
  let para = [];
  const flushPara = () => { if (para.length) out.push(`<p>${para.join("<br>")}</p>`); para = []; };
  const closeList = () => { if (list) out.push("</ul>"); list = false; };
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trimEnd();
    let m;
    if ((m = line.match(/^(#{1,6})\s+(.*)$/))) {
      flushPara(); closeList();
      const level = Math.min(m[1].length + 2, 6);
      out.push(`<h${level}>${inline(m[2])}</h${level}>`);
    } else if ((m = line.match(/^\s*[-*]\s+(?:\[([ xX])\]\s*)?(.*)$/))) {
      flushPara();
      if (!list) { out.push("<ul>"); list = true; }
      const box = m[1] === undefined ? "" : `<input type="checkbox" disabled${m[1] === " " ? "" : " checked"}> `;
      out.push(`<li${box ? ' class="task"' : ""}>${box}${inline(m[2])}</li>`);
    } else if (!line.trim()) {
      flushPara(); closeList();
    } else {
      closeList();
      para.push(inline(line));
    }
  }
  flushPara(); closeList();
  return out.join("\n") || '<p class="empty">No description.</p>';
}

function inline(s) {
  return escapeHtml(s)
    .replace(/`([^`]+)`/g, "<code>$1</code>")
    .replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>")
    .replace(/\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g, '<a href="$2" target="_blank" rel="noopener">$1</a>');
}

// --- Small helpers --------------------------------------------------------

function escapeHtml(s) {
  return String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function label(value) {
  const s = String(value).replace(/_/g, " ");
  return s.charAt(0).toUpperCase() + s.slice(1);
}

function localDate() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

function showMessage(text, isError = false) {
  const el = $("#message");
  el.textContent = text;
  el.classList.toggle("error", isError);
  el.hidden = false;
}

function hideMessage() { $("#message").hidden = true; }

// --- Wiring ---------------------------------------------------------------

filters.addEventListener("input", render);
filters.addEventListener("change", render);
filters.addEventListener("reset", () => setTimeout(render));
$("#reload").addEventListener("click", load);

function updateThemeButton() {
  const dark = document.documentElement.dataset.theme === "dark";
  const button = $("#theme");
  button.textContent = dark ? "☀︎" : "☾";
  button.title = dark ? "Switch to light mode" : "Switch to dark mode";
  button.setAttribute("aria-label", button.title);
}
$("#theme").addEventListener("click", () => {
  const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
  document.documentElement.dataset.theme = next;
  localStorage.setItem("theme", next);
  updateThemeButton();
});
updateThemeButton();
$("#new").addEventListener("click", () => openEdit(newTicket(), true));
$("#edit").addEventListener("click", () => openEdit(state.current));
$("#cancel").addEventListener("click", () => {
  if (editForm.dataset.isNew === "1") dialog.close();
  else openView(state.current);
});
dialog.addEventListener("click", (e) => {
  if (e.target.closest("[data-close]") || e.target === dialog) dialog.close();
});
// Pick up edits made in an editor while the board was in the background.
window.addEventListener("focus", () => {
  if (!dialog.open && !settingsDialog.open && !titleEl.isContentEditable) load();
});

load();

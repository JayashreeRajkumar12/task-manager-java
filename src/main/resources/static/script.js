const $ = id => document.getElementById(id);
const fields = ["title", "description", "due_date", "priority"];
let editingId = null;

function show(text, isError = false) {
  $("message").textContent = text;
  $("message").className = isError ? "error" : "";
}

async function api(url, method = "GET", body) {
  const res = await fetch(url, {
    method,
    headers: { "Content-Type": "application/json" },
    body: body && JSON.stringify(body),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Request failed");
  return data;
}

// textContent (not innerHTML) keeps user input safe from XSS
function el(tag, text, className = "") {
  const node = document.createElement(tag);
  node.textContent = text;
  node.className = className;
  return node;
}

let latest = 0;
async function load() {
  const request = ++latest;
  const query = new URLSearchParams({
    search: $("search").value, status: $("status").value, sort: $("sort").value,
  });
  try {
    const tasks = await api(`/tasks?${query}`);
    if (request !== latest) return;
    $("list").replaceChildren(...tasks.map(card));
    if (!tasks.length) $("list").append(el("li", "No tasks found"));
    return true;
  } catch (e) { show(e.message, true); }
}

function card(t) {
  const done = t.status === "Completed";
  const today = new Date().toLocaleDateString("en-CA");
  const overdue = !done && t.due_date && t.due_date < today;
  const li = el("li", "", `${t.priority} ${done ? "done" : ""} ${overdue ? "overdue" : ""}`);
  const actions = el("div", "", "actions");
  const button = (label, onClick, cls) => {
    const b = el("button", label, cls);
    b.onclick = onClick;
    actions.append(b);
  };
  button(done ? "Undo" : "Complete", () =>
    act(`/tasks/${t.id}/complete`, "PATCH", { completed: !done }, "Status updated"));
  button("Edit", () => edit(t));
  button("Delete", () => {
    if (confirm(`Delete "${t.title}"?`)) {
      if (editingId === t.id) reset();
      act(`/tasks/${t.id}`, "DELETE", null, "Task deleted");
    }
  }, "danger");
  li.append(el("h3", t.title), el("p", t.description),
    el("p", `${t.priority} priority. ${t.status}. Due: ${t.due_date || "not set"}${overdue ? " (overdue)" : ""}`),
    actions);
  return li;
}

async function act(url, method, body, success) {
  show("Loading...");
  try {
    await api(url, method, body || undefined);
    if (await load()) show(success);
    return true;
  } catch (e) { show(e.message, true); }
}

function edit(t) {
  editingId = t.id;
  fields.forEach(f => ($(f).value = t[f]));
  $("formTitle").textContent = "Edit task";
  $("save").textContent = "Save changes";
  $("cancel").hidden = false;
  $("form").scrollIntoView();
  $("title").focus();
}

function reset() {
  editingId = null;
  $("form").reset();
  $("formTitle").textContent = "New task";
  $("save").textContent = "Add task";
  $("cancel").hidden = true;
}

$("form").onsubmit = async e => {
  e.preventDefault();
  const task = Object.fromEntries(fields.map(f => [f, $(f).value]));
  if (!task.title.trim()) return show("Title is required", true);
  $("save").disabled = true;
  const ok = await act(editingId ? `/tasks/${editingId}` : "/tasks",
    editingId ? "PUT" : "POST", task, editingId ? "Changes saved" : "Task added");
  $("save").disabled = false;
  if (ok) reset();
};
$("cancel").onclick = reset;
$("search").oninput = $("status").onchange = $("sort").onchange = load;
$("theme").onclick = () => document.body.classList.toggle("dark");
load();

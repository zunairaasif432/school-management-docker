// The browser only shows the screens. All data is stored and checked
// by the Java server, and every action below calls the server's API.

const GENDERS = ["Male", "Female", "Other"];

const modules = {
  student: {
    entity: "Student", title: "Student Management System", color: "#191970",
    fields: [
      { key: "id", label: "Student ID", type: "text" },
      { key: "birthdate", label: "Birthdate", type: "date" },
      { key: "age", label: "Age", type: "text" },
      { key: "name", label: "Student Name", type: "text" },
      { key: "fatherName", label: "Father Name", type: "text" },
      { key: "email", label: "Email", type: "email" },
      { key: "address", label: "Address", type: "text" },
      { key: "contactNo", label: "Contact No", type: "text" },
      { key: "gender", label: "Gender", type: "select", options: GENDERS },
      { key: "cgpa", label: "CGPA", type: "text" }
    ]
  },
  teacher: {
    entity: "Teacher", title: "Teacher Management System", color: "#006400",
    fields: [
      { key: "teacherId", label: "Teacher ID", type: "text" },
      { key: "teacherName", label: "Teacher Name", type: "text" },
      { key: "experience", label: "Experience (years)", type: "text" },
      { key: "subject", label: "Subject", type: "text" },
      { key: "teacherEmail", label: "Teacher Email", type: "email" },
      { key: "contactNo", label: "Contact No", type: "text" },
      { key: "gender", label: "Gender", type: "select", options: GENDERS }
    ]
  },
  course: {
    entity: "Course", title: "Course Management System", color: "#b86900",
    fields: [
      { key: "courseId", label: "Course ID", type: "text" },
      { key: "courseName", label: "Course Name", type: "text" },
      { key: "creditHours", label: "Credit Hours", type: "text" }
    ]
  },
  attendance: {
    entity: "Attendance", title: "Attendance Management System", color: "#8a2be2",
    keys: ["studentId", "date"],          // one record = one student on one date
    fields: [
      { key: "studentId", label: "Student ID", type: "text" },
      { key: "date", label: "Date", type: "date" },
      { key: "status", label: "Status", type: "select", options: ["Present", "Absent"] }
    ]
  },
  feedback: {
    entity: "Feedback", title: "Feedback Management System", color: "#dc143c",
    keys: ["studentId", "teacherId"],     // one record = one student's feedback for one teacher
    fields: [
      { key: "studentId", label: "Student ID", type: "text" },
      { key: "teacherId", label: "Teacher ID", type: "text" },
      { key: "rating", label: "Rating (1-5)", type: "select", options: ["1", "2", "3", "4", "5"] },
      { key: "message", label: "Message", type: "text" }
    ]
  }
};

// the fields that identify a record (the first field unless "keys" is given)
const keyFields = () => modules[current].keys || [modules[current].fields[0].key];
const keyOfRec = rec => keyFields().map(k => rec[k]).join("_");

const $ = id => document.getElementById(id);
let token = null;          // given by the server after login
let current = null;        // open module
let rows = [];             // records last received from the server
let selectedId = null;

// ---------- talk to the Java server ----------
async function api(method, path, data) {
  const options = { method, headers: { "X-Token": token || "" } };
  if (data) {
    options.headers["Content-Type"] = "application/x-www-form-urlencoded";
    options.body = new URLSearchParams(data).toString();
  }
  const res = await fetch("/api/" + path, options);
  const json = await res.json();
  if (!res.ok) throw new Error(json.error || "Request failed");
  return json;
}

function showScreen(name) {
  ["loginScreen", "dashboardScreen", "moduleScreen"].forEach(s =>
    $(s).classList.toggle("hidden", s !== name));
}

function setMsg(text, ok = true) {
  $("moduleMsg").textContent = text;
  $("moduleMsg").className = "msg " + (ok ? "ok" : "error");
}

// ---------- login ----------
async function login() {
  try {
    const r = await fetch("/api/login", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ username: $("username").value, password: $("password").value }).toString()
    });
    const json = await r.json();
    if (!r.ok) throw new Error(json.error);
    token = json.token;
    $("loginMsg").textContent = "";
    $("username").value = "";
    $("password").value = "";
    showScreen("dashboardScreen");
  } catch (e) {
    $("loginMsg").textContent = e.message;
    $("loginMsg").className = "msg error";
  }
}
$("btnLogin").addEventListener("click", login);
["username", "password"].forEach(id =>
  $(id).addEventListener("keydown", e => { if (e.key === "Enter") login(); }));
$("btnLogout").addEventListener("click", () => { token = null; showScreen("loginScreen"); });

// ---------- dashboard ----------
document.querySelectorAll("[data-module]").forEach(b =>
  b.addEventListener("click", () => openModule(b.dataset.module)));

// ---------- module screen ----------
async function openModule(key) {
  current = key;
  selectedId = null;
  const m = modules[key];
  $("moduleTitle").textContent = m.title;
  $("tableTitle").textContent = "Saved " + m.entity + " records";
  $("moduleScreen").style.setProperty("--accent", m.color);
  buildForm();
  buildHead();
  setMsg("");
  showScreen("moduleScreen");
  await loadRows();
}

function buildForm() {
  const wrap = $("formFields");
  wrap.innerHTML = "";
  modules[current].fields.forEach(f => {
    const label = document.createElement("label");
    label.textContent = f.label;
    let input;
    if (f.type === "select") {
      input = document.createElement("select");
      ["", ...f.options].forEach(o => {
        const opt = document.createElement("option");
        opt.value = o;
        opt.textContent = o || "-- select --";
        input.appendChild(opt);
      });
    } else {
      input = document.createElement("input");
      input.type = f.type;
    }
    input.id = "f_" + f.key;
    label.appendChild(input);
    wrap.appendChild(label);
  });
}

function buildHead() {
  const tr = document.createElement("tr");
  modules[current].fields.forEach(f => {
    const th = document.createElement("th");
    th.textContent = f.label;
    tr.appendChild(th);
  });
  $("tableHead").innerHTML = "";
  $("tableHead").appendChild(tr);
}

async function loadRows() {
  rows = await api("GET", current);
  renderTable();
}

function renderTable() {
  const body = $("tableBody");
  body.innerHTML = "";
  const fields = modules[current].fields;
  if (rows.length === 0) {
    body.innerHTML = '<tr><td class="empty" colspan="' + fields.length + '">No records saved yet</td></tr>';
    return;
  }
  rows.forEach(rec => {
    const tr = document.createElement("tr");
    if (keyOfRec(rec) === selectedId) tr.classList.add("selected");
    fields.forEach(f => {
      const td = document.createElement("td");
      td.textContent = rec[f.key];
      tr.appendChild(td);
    });
    tr.addEventListener("click", () => { selectedId = keyOfRec(rec); fillForm(rec); renderTable(); });
    body.appendChild(tr);
  });
}

function fillForm(rec) {
  modules[current].fields.forEach(f => { $("f_" + f.key).value = rec[f.key]; });
}

function clearForm() {
  modules[current].fields.forEach(f => { $("f_" + f.key).value = ""; });
  selectedId = null;
  renderTable();
}

function readForm() {
  const data = {};
  modules[current].fields.forEach(f => { data[f.key] = $("f_" + f.key).value.trim(); });
  return data;
}

// the record's ID taken from the form (for attendance: student ID + date, etc.)
const formKey = () => keyFields().map(k => $("f_" + k).value.trim()).join("_");
const idValue = () => encodeURIComponent(formKey());

function needKey() {
  if (keyFields().some(k => $("f_" + k).value.trim() === "")) {
    const names = keyFields().map(k => modules[current].fields.find(f => f.key === k).label);
    throw new Error("Please enter " + names.join(" and "));
  }
}

// run an action and show the server's message (or error)
async function run(action) {
  try {
    const r = await action();
    if (r && r.message) setMsg(r.message);
  } catch (e) {
    setMsg(e.message, false);
  }
}

$("btnAdd").addEventListener("click", () => run(async () => {
  const r = await api("POST", current, readForm());
  await loadRows();
  clearForm();
  return r;
}));

$("btnUpdate").addEventListener("click", () => run(async () => {
  needKey();
  const r = await api("PUT", current + "/" + idValue(), readForm());
  selectedId = formKey();
  await loadRows();
  return r;
}));

$("btnDelete").addEventListener("click", () => run(async () => {
  needKey();
  const r = await api("DELETE", current + "/" + idValue());
  await loadRows();
  clearForm();
  return r;
}));

$("btnSearch").addEventListener("click", () => run(async () => {
  needKey();
  const rec = await api("GET", current + "/" + idValue());
  selectedId = keyOfRec(rec);
  fillForm(rec);
  renderTable();
  return { message: modules[current].entity + " found" };
}));

$("btnClear").addEventListener("click", () => { clearForm(); setMsg(""); });
$("btnBack").addEventListener("click", () => showScreen("dashboardScreen"));
$("moduleForm").addEventListener("submit", e => e.preventDefault());

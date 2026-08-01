// Fleet.Log — API client (PostgreSQL-backed Spring Boot)

let currentUser = null;
let rateType = "pmt",
  balType = "",
  cvBalType = "",
  editRateType = "pmt",
  editBalType = "";
let records = [],
  queries = [];
let viewRecId = null, viewMode = "vehicle";
let users = [];
let masterParties = [];
let masterVehicle = [];
let masterOwner = [];

async function api(method, path, body) {
  const opt = {
    method,
    credentials: "include",
    headers: { "Content-Type": "application/json" },
  };
  if (body !== undefined) opt.body = JSON.stringify(body);
  const res = await fetch(path, opt);
  if (res.status === 401) {
    throw new Error("Session expired. Please sign in again.");
  }
  if (!res.ok) {
    let msg = res.statusText;
    try {
      const t = await res.text();
      if (t) msg = t;
    } catch (_) {}
    throw new Error(msg);
  }
  if (res.status === 204) return null;
  const ct = res.headers.get("content-type");
  if (ct && ct.includes("application/json")) return res.json();
  return null;
}

async function refreshMasters() {
  const [parties, vehs, owns] = await Promise.all([
    api("GET", "/api/master/parties"),
    api("GET", "/api/master/vehicles"),
    api("GET", "/api/master/owners"),
  ]);
  masterParties = parties;
  masterVehicle = vehs.map((v) => ({
    id: v.id,
    no: v.no,
    ownerContact: v.ownerContact,
    ownerName: v.ownerName,
  }));
  masterOwner = owns.map((o) => ({
    id: o.id,
    contact: o.contact,
    name: o.name,
  }));
  renderMaster();
  populatePartyFilter();
}

async function refreshData() {
  const [loads, enqs] = await Promise.all([
    api("GET", "/api/confirmed-loads"),
    api("GET", "/api/enquiries"),
  ]);
  records = loads;
  queries = enqs;
  await refreshMasters();
  if (isAdmin()) {
    users = await api("GET", "/api/users");
  } else {
    users = [];
  }
  renderAll();
}

const isAdmin = () => currentUser && currentUser.role === "admin";
const initials = (n) =>
  n
    .split(" ")
    .map((w) => w[0])
    .join("")
    .toUpperCase()
    .slice(0, 2);

function fmtDateTime(iso) {
  const d = new Date(iso);
  return (
    d.toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    }) +
    " · " +
    d.toLocaleTimeString("en-IN", {
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
    })
  );
}

function fmtDate(d) {
  if (!d) return "—";
  const dt = new Date(d + "T00:00:00");
  return dt.toLocaleDateString("en-IN", {
    weekday: "short",
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

async function doLogin() {
  const lid = document.getElementById("login-id").value.trim();
  const pw = document.getElementById("login-pw").value;
  try {
    const u = await api("POST", "/api/auth/login", { loginId: lid, password: pw });
    document.getElementById("login-err").style.display = "none";
    currentUser = {
      uid: u.uid,
      name: u.name,
      role: u.role,
      color: u.color,
      loginId: u.loginId,
    };
    document.getElementById("login-screen").style.display = "none";
    document.getElementById("app-shell").style.display = "block";
    document.getElementById("bar-username").textContent = u.name;
    document.getElementById("bar-avatar").textContent = initials(u.name);
    document.getElementById("bar-avatar").style.background = u.color;
    const rb = document.getElementById("bar-rolebadge");
    rb.textContent = u.role === "admin" ? "Admin" : "Employee";
    rb.className = "badge " + (u.role === "admin" ? "b-red" : "b-blue");
    document.getElementById("adminPanelBtn").style.display = isAdmin() ? "inline-block" : "none";
    document.getElementById("masterTabNav").style.display = isAdmin() ? "inline-block" : "none";
    document.getElementById("conf-export-btn").style.display = isAdmin() ? "inline-block" : "none";
    document.getElementById("qry-export-btn").style.display = isAdmin() ? "inline-block" : "none";
    const today = new Date().toISOString().split("T")[0];
    document.getElementById("c-date").value = today;
    document.getElementById("q-date").value = today;
    goTabByName("confirm");
    await refreshData();
  } catch (e) {
    document.getElementById("login-err").style.display = "block";
    document.getElementById("login-pw").value = "";
    toast(e.message || "Login failed.");
  }
}

async function doLogout() {
  try {
    await api("POST", "/api/auth/logout");
  } catch (_) {}
  currentUser = null;
  records = [];
  queries = [];
  users = [];
  document.getElementById("app-shell").style.display = "none";
  document.getElementById("login-screen").style.display = "flex";
  document.getElementById("login-id").value = "";
  document.getElementById("login-pw").value = "";
}

function togglePw(id, eye) {
  const el = document.getElementById(id);
  el.type = el.type === "password" ? "text" : "password";
  eye.textContent = el.type === "password" ? "👁" : "🙈";
}

const TAB_NAMES = ["confirm", "query", "conf-rec", "qry-rec", "master"];
function goTab(name, el) {
  TAB_NAMES.forEach((t) => (document.getElementById("tab-" + t).style.display = t === name ? "block" : "none"));
  document.querySelectorAll(".tab").forEach((b) => b.classList.remove("on"));
  if (el && el.classList) el.classList.add("on");
  if (name === "conf-rec") {
    renderConfirmed();
    updateConfStats();
  }
  if (name === "qry-rec") renderQueryRecords();
  if (name === "master") {
    renderMaster();
    renderUserTable();
  }
}

function goTabByName(name) {
  TAB_NAMES.forEach((t) => (document.getElementById("tab-" + t).style.display = t === name ? "block" : "none"));
  document.querySelectorAll(".tab").forEach((b) => {
    b.classList.remove("on");
    const oc = b.getAttribute("onclick") || "";
    if (oc.includes("'" + name + "'")) b.classList.add("on");
  });
}

function renderAll() {
  renderConfirmed();
  renderQueryRecords();
  updateConfStats();
  populatePartyFilter();
  populateUserFilter();
}

function fmtVeh(id) {
  const el = document.getElementById(id);
  let v = el.value.replace(/[^a-zA-Z0-9]/g, "").toUpperCase().slice(0, 10);
  if (v.length >= 9) {
    const splitAt = v.length === 10 ? 6 : 5;
    v = v.slice(0, splitAt) + "-" + v.slice(splitAt);
  }
  el.value = v;
}

function fmtAdvance(id) {
  const el = document.getElementById(id);
  const raw = el.value.replace(/[^0-9]/g, "");
  el.value = raw ? "₹" + parseInt(raw, 10).toLocaleString("en-IN") : "";
}

function numOnly(id) {
  document.getElementById(id).value = document
    .getElementById(id)
    .value.replace(/\D/g, "")
    .slice(0, 10);
}

function fillOwnerName(conId, nameId) {
  const m = masterOwner.find((o) => o.contact === document.getElementById(conId).value.trim());
  if (m) document.getElementById(nameId).value = m.name;
  syncDriverIfOwner(conId.split("-")[0]);
}

function setRateType(t) {
  rateType = t;
  document.getElementById("rt-pmt").className = t === "pmt" ? "sel" : "";
  document.getElementById("rt-fix").className = t === "fix" ? "sel" : "";
}

function setBalance(v) {
  balType = v;
  document.getElementById("bal-return").className = v === "Return" ? "sel-return" : "";
  document.getElementById("bal-topay").className = v === "To Pay" ? "sel-topay" : "";
}

function setCvBal(v) {
  cvBalType = v;
  document.getElementById("cvbal-return").className = v === "Return" ? "sel-return" : "";
  document.getElementById("cvbal-topay").className = v === "To Pay" ? "sel-topay" : "";
}

function setEditRateType(t) {
  editRateType = t;
  document.getElementById("ert-pmt").className = t === "pmt" ? "sel" : "";
  document.getElementById("ert-fix").className = t === "fix" ? "sel" : "";
}

function setEditBalance(v) {
  editBalType = v;
  document.getElementById("ebal-return").className = v === "Return" ? "sel-return" : "";
  document.getElementById("ebal-topay").className = v === "To Pay" ? "sel-topay" : "";
}

function acSearch(inputId, type, groupId) {
  const val = document.getElementById(inputId).value.toLowerCase().trim();
  const list = document.getElementById(groupId + "-list");
  if (!val) {
    list.style.display = "none";
    return;
  }
  let items = [];
  if (type === "vehicle")
    items = masterVehicle
      .filter((v) => v.no.toLowerCase().includes(val))
      .map((v) => ({ label: v.no, sub: v.ownerName + " · " + v.ownerContact }));
  if (type === "party")
    items = masterParties
      .filter((p) => p.name.toLowerCase().includes(val))
      .map((p) => ({ label: p.name, sub: "" }));
  if (type === "owner")
    items = masterOwner
      .filter((o) => o.name.toLowerCase().includes(val) || o.contact.includes(val))
      .map((o) => ({ label: o.name, sub: o.contact }));
  if (!items.length) {
    list.style.display = "none";
    return;
  }
  list.innerHTML = items
    .map(
      (i) =>
        `<div class="ac-item" onmousedown="acPick('${inputId}','${i.label.replace(/'/g, "\\'")}','${type}','${(i.sub || "").replace(/'/g, "\\'")}','${groupId}')">${i.label}${i.sub ? `<small>${i.sub}</small>` : ""}</div>`
    )
    .join("");
  list.style.display = "block";
}

function acPick(inputId, val, type, sub, groupId) {
  document.getElementById(inputId).value = val;
  document.getElementById(groupId + "-list").style.display = "none";
  if (type === "vehicle") {
    const v = masterVehicle.find((x) => x.no === val);
    if (v) {
      const px = inputId.split("-")[0];
      const ci = px + "-ocon",
        ni = px + "-oname";
      if (document.getElementById(ci)) document.getElementById(ci).value = v.ownerContact;
      if (document.getElementById(ni)) document.getElementById(ni).value = v.ownerName;
      syncDriverIfOwner(px);
    }
  }
  if (type === "owner") {
    const conTarget = inputId.replace("oname", "ocon");
    if (document.getElementById(conTarget)) document.getElementById(conTarget).value = sub;
    syncDriverIfOwner(inputId.split("-")[0]);
  }
}

function hideAc(g) {
  setTimeout(() => {
    const l = document.getElementById(g + "-list");
    if (l) l.style.display = "none";
  }, 180);
}

function buildMessage(r) {
  const eff = (parseFloat(r.rate) || 0) + (parseFloat(r.margin) || 0);
  const showCommission = String(r.commission ?? "").trim() !== "";
  const lines = [
    `${r.vehicle} ${r.tonnage || "—"} MT`,
    `Driver no- ${r.driverContact || "—"}`,
    `Load from ${r.from || "—"} to ${r.to || "—"} @ ${eff.toLocaleString("en-IN")} pmt`,
    `Advance- ${r.advance || "Nil"}`,
    `Balance- ${r.balance || "—"}`,
  ];
  if (showCommission) lines.push(`Commission- ${r.commission}`);
  if (r.party) lines.push(`A/C- ${r.party}`);
  lines.push("Anand Transport");
  return lines.join("\n");
}

function isVehicleFormatValid(vehicle) {
  return /^[A-Z0-9]{5,6}-[A-Z0-9]{4}$/.test(vehicle);
}

async function submitConfirm() {
  const veh = document.getElementById("c-veh").value.trim(),
    party = document.getElementById("c-party").value.trim();
  if (!document.getElementById("c-date").value) { toast("Date is required."); return; }
  if (!veh) { toast("Vehicle No. is required."); return; }
  if (!isVehicleFormatValid(veh)) { toast("Vehicle number format: XXXXX-XXXX or XXXXXX-XXXX."); return; }
  if (!document.getElementById("c-ton").value.trim()) { toast("Tonnage is required."); return; }
  if (!document.getElementById("c-from").value.trim()) { toast("Load From is required."); return; }
  if (!document.getElementById("c-to").value.trim()) { toast("Load To is required."); return; }
  if (!document.getElementById("c-rate").value.trim()) { toast("Rate is required."); return; }
  if (!document.getElementById("c-advance").value.trim()) { toast("Advance is required."); return; }
  if (!balType) { toast("Balance type (Return / To Pay) is required."); return; }
  const dcon = document.getElementById("c-dcon").value.trim();
  if (!dcon || dcon.length !== 10) { toast("Driver Contact must be 10 digits."); return; }
  if (!document.getElementById("c-dname").value.trim()) { toast("Driver Name is required."); return; }
  const ocon = document.getElementById("c-ocon").value.trim();
  if (!ocon || ocon.length !== 10) { toast("Owner Contact must be 10 digits."); return; }
  if (!document.getElementById("c-oname").value.trim()) { toast("Owner Name is required."); return; }
  try {
    const body = {
      date: document.getElementById("c-date").value,
      vehicle: veh,
      tonnage: document.getElementById("c-ton").value.trim(),
      from: document.getElementById("c-from").value.trim(),
      to: document.getElementById("c-to").value.trim(),
      rate: document.getElementById("c-rate").value.trim(),
      rateType,
      margin: document.getElementById("c-margin").value.trim(),
      party,
      advance: document.getElementById("c-advance").value.trim(),
      balance: balType || "—",
      commission: document.getElementById("c-commission").value.trim(),
      driverContact: document.getElementById("c-dcon").value.trim(),
      driverName: document.getElementById("c-dname").value.trim(),
      ownerContact: document.getElementById("c-ocon").value.trim(),
      ownerName: document.getElementById("c-oname").value.trim(),
    };
    const r = await api("POST", "/api/confirmed-loads", body);
    records = await api("GET", "/api/confirmed-loads");
    document.getElementById("msg-content").textContent = buildMessage(r);
    document.getElementById("msg-area").style.display = "block";
    document.getElementById("msg-area").scrollIntoView({ behavior: "smooth", block: "nearest" });
    updateConfStats();
    populatePartyFilter();
    populateUserFilter();
    toast("Record saved!");
  } catch (e) {
    toast(e.message || "Save failed");
  }
}

function clearConfirm() {
  ["c-veh", "c-ton", "c-from", "c-to", "c-rate", "c-margin", "c-party", "c-advance", "c-commission", "c-dcon", "c-dname", "c-ocon", "c-oname"].forEach(
    (id) => (document.getElementById(id).value = "")
  );
  setRateType("pmt");
  setBalance("");
  const ocd = document.getElementById("c-ocd");
  if (ocd) {
    ocd.checked = false;
    document.getElementById("c-dcon").readOnly = false;
    document.getElementById("c-dname").readOnly = false;
  }
  document.getElementById("msg-area").style.display = "none";
}

function copyMsg(spanId) {
  const t = document.getElementById(spanId).textContent;
  navigator.clipboard.writeText(t).then(
    () => toast("Copied!"),
    () => {
      const ta = document.createElement("textarea");
      ta.value = t;
      document.body.appendChild(ta);
      ta.select();
      document.execCommand("copy");
      document.body.removeChild(ta);
      toast("Copied!");
    }
  );
}

function renderConfirmed() {
  const q = (document.getElementById("conf-search").value || "").toLowerCase();
  const fd = document.getElementById("conf-fdate").value;
  const fp = document.getElementById("conf-fparty").value;
  const fu = document.getElementById("conf-fuser").value;
  const fs = document.getElementById("conf-fstatus").value;
  let data = records.filter((r) => {
    const mq =
      !q ||
      [r.vehicle, r.party, r.from, r.to, r.driverName, r.ownerName, r.recordedBy && r.recordedBy.name].some(
        (v) => v && v.toLowerCase().includes(q)
      );
    return (
      mq &&
      (!fd || r.date === fd) &&
      (!fp || r.party === fp) &&
      (!fu || String((r.recordedBy && r.recordedBy.uid) || "") === fu) &&
      (!fs || (fs === "flagged" ? r.flagged : !r.flagged))
    );
  });
  const tbody = document.getElementById("conf-tbody"),
    empty = document.getElementById("conf-empty");
  if (!data.length) {
    tbody.innerHTML = "";
    empty.style.display = "block";
    return;
  }
  empty.style.display = "none";
  const groups = {};
  data.forEach((r) => {
    (groups[r.date] = groups[r.date] || []).push(r);
  });
  const dates = Object.keys(groups).sort((a, b) => b.localeCompare(a));
  let html = "";
  dates.forEach((date) => {
    html += `<tr><td colspan="12" class="date-group-head">${fmtDate(date)} &mdash; ${groups[date].length} record${groups[date].length > 1 ? "s" : ""}</td></tr>`;
    groups[date].forEach((r) => {
      const eff = (parseFloat(r.rate) || 0) + (parseFloat(r.margin) || 0);
      const rb = r.recordedBy || { name: "—", color: "#888", uid: 0 };
      const canEdit = isAdmin() || (currentUser && currentUser.uid === rb.uid);
      const canDelete = isAdmin();
      const commentCount = r.flagComments ? r.flagComments.length : 0;
      const flagCell = r.flagged
        ? `<span onclick="openFlag(${r.id})" style="cursor:pointer;font-size:17px" title="${r.flagType}: ${commentCount} comment${commentCount !== 1 ? "s" : ""}">🚩 ${commentCount > 0 ? `<span style="font-size:10px;vertical-align:middle;color:var(--red)">${commentCount}</span>` : ""}</span>`
        : `<span onclick="openFlag(${r.id})" style="cursor:pointer;font-size:17px;color:var(--text3)" title="Flag this record">⚑</span>`;
      html += `<tr class="${r.flagged ? "flagged-row" : ""}">
        <td><strong>${r.vehicle}</strong></td>
        <td>${r.tonnage || "—"} MT</td>
        <td style="white-space:nowrap">${r.from || "?"} → ${r.to || "?"}</td>
        <td>₹${eff.toLocaleString("en-IN")} <span class="badge ${r.rateType === "pmt" ? "b-blue" : "b-gray"}">${r.rateType === "pmt" ? "PMT" : "Fixed"}</span></td>
        <td>${r.party}</td>
        <td>${r.advance || "—"}</td>
        <td><span class="badge ${r.balance === "Return" ? "b-green" : "b-amber"}">${r.balance}</span></td>
        <td style="white-space:nowrap">${r.driverName || "—"}<br><span style="font-size:11px;color:var(--text3)">${r.driverContact || ""}</span></td>
        <td style="white-space:nowrap">${r.ownerName || "—"}<br><span style="font-size:11px;color:var(--text3)">${r.ownerContact || ""}</span></td>
        <td>
          <span class="rec-by"><span class="rec-by-dot" style="background:${rb.color}">${initials(rb.name)}</span>${rb.name}</span>
          ${r.createdAt ? `<br><span style="font-size:10px;color:var(--text3)">${fmtDateTime(r.createdAt)}</span>` : ""}
          ${r.editedBy && r.editedBy.name ? `<br><span style="font-size:10px;color:var(--amber)">✎ ${r.editedBy.name}${r.editedAt ? " · " + fmtDateTime(r.editedAt) : ""}</span>` : ""}
        </td>
        <td style="text-align:center">${flagCell}</td>
        <td><div class="row-acts">
          <button class="btn btn-blue btn-sm" onclick="viewRec(${r.id})">View</button>
          ${canEdit ? `<button class="btn btn-amber btn-sm" onclick="openEdit(${r.id})">Edit</button>` : ""}
          ${canDelete ? `<button class="btn btn-red btn-sm" onclick="delRec(${r.id})">Del</button>` : ""}
        </div></td>
      </tr>`;
    });
  });
  tbody.innerHTML = html;
}

function updateConfStats() {
  const total = records.length,
    flagged = records.filter((r) => r.flagged).length,
    toPay = records.filter((r) => r.balance === "To Pay").length,
    ret = records.filter((r) => r.balance === "Return").length;
  document.getElementById("conf-stats").innerHTML = `
    <div class="stat"><div class="stat-lbl">Total</div><div class="stat-val" style="color:var(--accent)">${total}</div></div>
    <div class="stat"><div class="stat-lbl">Flagged</div><div class="stat-val" style="color:var(--red)">${flagged}</div></div>
    <div class="stat"><div class="stat-lbl">To Pay</div><div class="stat-val" style="color:var(--amber)">${toPay}</div></div>
    <div class="stat"><div class="stat-lbl">Return</div><div class="stat-val" style="color:var(--green)">${ret}</div></div>`;
}

function populatePartyFilter() {
  const sel = document.getElementById("conf-fparty"),
    prev = sel.value;
  sel.innerHTML =
    '<option value="">All Parties</option>' +
    [...new Set(records.map((r) => r.party).filter(Boolean))]
      .sort()
      .map((p) => `<option>${p}</option>`)
      .join("");
  sel.value = prev;
}

function populateUserFilter() {
  const ru = [...new Map(records.map((r) => r.recordedBy).filter(Boolean).map((u) => [u.uid, u])).values()];
  const qu = [...new Map(queries.map((r) => r.recordedBy).filter(Boolean).map((u) => [u.uid, u])).values()];
  const c = document.getElementById("conf-fuser"),
    cp = c.value;
  c.innerHTML =
    '<option value="">All Users</option>' + ru.map((u) => `<option value="${u.uid}">${u.name}</option>`).join("");
  c.value = cp;
  const q = document.getElementById("qr-fuser"),
    qp = q.value;
  q.innerHTML =
    '<option value="">All Users</option>' + qu.map((u) => `<option value="${u.uid}">${u.name}</option>`).join("");
  q.value = qp;
}

async function delRec(id) {
  if (!isAdmin()) {
    toast("Only admin can delete records.");
    return;
  }
  if (!confirm("Delete this record?")) return;
  try {
    await api("DELETE", "/api/confirmed-loads/" + id);
    records = await api("GET", "/api/confirmed-loads");
    renderConfirmed();
    updateConfStats();
    toast("Deleted.");
  } catch (e) {
    toast(e.message || "Delete failed");
  }
}

function viewRec(id) {
  viewRecId = id;
  viewMode = "vehicle";
  document.getElementById("vm-vehicle").className = "sel";
  document.getElementById("vm-party").className = "";
  renderViewBody();
  document.getElementById("view-msg").style.display = "block";
  document.getElementById("view-bd").style.display = "flex";
}

function setViewMode(mode) {
  viewMode = mode;
  document.getElementById("vm-vehicle").className = mode === "vehicle" ? "sel" : "";
  document.getElementById("vm-party").className = mode === "party" ? "sel" : "";
  renderViewBody();
}

function renderViewBody() {
  const r = records.find((x) => x.id === viewRecId);
  if (!r) return;
  const isParty = viewMode === "party";
  const baseRate = parseFloat(r.rate) || 0;
  const eff = baseRate + (parseFloat(r.margin) || 0);
  const displayRate = isParty ? eff : baseRate;
  const rb = r.recordedBy || { name: "—", color: "#888" };
  const cc = r.flagComments ? r.flagComments.length : 0;
  const rows = [
    ["Party", r.party || "—"],
    ["Route", `${r.from || "?"} → ${r.to || "?"}`],
    ["Tonnage", r.tonnage + " MT"],
    ["Rate", "₹" + displayRate.toLocaleString("en-IN") + " " + (r.rateType === "pmt" ? "Per MT" : "Fixed")],
    ["Advance", r.advance || "—"],
    ["Balance", r.balance],
    ["Commission", r.commission || "—"],
    ["Driver", `${r.driverName || "—"} (${r.driverContact || "—"})`],
  ];
  if (!isParty) {
    rows.push(["Owner", `${r.ownerName || "—"} (${r.ownerContact || "—"})`]);
  }
  rows.push(["Recorded By", `<span class="rec-by"><span class="rec-by-dot" style="background:${rb.color}">${initials(rb.name)}</span>${rb.name}</span>`]);
  rows.push(["Flag", r.flagged ? `<span class="flag-type-pill ft-${r.flagType}">${r.flagType}</span> · ${cc} comment${cc !== 1 ? "s" : ""}` : "None"]);
  if (r.createdAt) rows.push(["Logged At", fmtDateTime(r.createdAt)]);
  if (r.editedBy && r.editedBy.name) rows.push(["Edited By", r.editedBy.name + (r.editedAt ? " · " + fmtDateTime(r.editedAt) : "")]);
  document.getElementById("view-title").textContent = r.vehicle + " — " + fmtDate(r.date);
  document.getElementById("view-body").innerHTML =
    `<table style="width:100%;font-size:13px;border-collapse:collapse">` +
    rows.map(([k, v]) => `<tr><td style="color:var(--text2);padding:6px 0;border-bottom:1px solid var(--border);width:100px;white-space:nowrap">${k}</td><td style="padding:6px 0;border-bottom:1px solid var(--border)">${v}</td></tr>`).join("") +
    `</table>`;
  document.getElementById("view-msg-content").textContent = buildMessage(r);
}

function openEdit(id) {
  const r = records.find((x) => x.id === id);
  if (!r) return;
  if (!isAdmin() && currentUser.uid !== r.recordedBy.uid) {
    toast("You can only edit records you created.");
    return;
  }
  document.getElementById("edit-rid").value = id;
  document.getElementById("e-date").value = r.date;
  document.getElementById("e-veh").value = r.vehicle;
  document.getElementById("e-ton").value = r.tonnage;
  document.getElementById("e-from").value = r.from;
  document.getElementById("e-to").value = r.to;
  document.getElementById("e-rate").value = r.rate;
  document.getElementById("e-margin").value = r.margin;
  document.getElementById("e-party").value = r.party;
  document.getElementById("e-advance").value = r.advance;
  document.getElementById("e-commission").value = r.commission || "";
  document.getElementById("e-dcon").value = r.driverContact;
  document.getElementById("e-dname").value = r.driverName;
  document.getElementById("e-ocon").value = r.ownerContact;
  document.getElementById("e-oname").value = r.ownerName;
  editRateType = r.rateType || "pmt";
  setEditRateType(editRateType);
  editBalType = r.balance;
  setEditBalance(editBalType);
  const eocd = document.getElementById("e-ocd");
  if (eocd) {
    eocd.checked = false;
    document.getElementById("e-dcon").readOnly = false;
    document.getElementById("e-dname").readOnly = false;
  }
  document.getElementById("edit-bd").style.display = "flex";
}

async function saveEdit() {
  const id = parseInt(document.getElementById("edit-rid").value, 10);
  const r = records.find((x) => x.id === id);
  if (!r) return;
  const editedVehicle = document.getElementById("e-veh").value.trim();
  if (!isVehicleFormatValid(editedVehicle)) {
    toast("Vehicle number format: XXXXX-XXXX or XXXXXX-XXXX.");
    return;
  }
  try {
    const body = {
      date: document.getElementById("e-date").value,
      vehicle: editedVehicle,
      tonnage: document.getElementById("e-ton").value.trim(),
      from: document.getElementById("e-from").value.trim(),
      to: document.getElementById("e-to").value.trim(),
      rate: document.getElementById("e-rate").value.trim(),
      rateType: editRateType,
      margin: document.getElementById("e-margin").value.trim(),
      party: document.getElementById("e-party").value.trim(),
      advance: document.getElementById("e-advance").value.trim(),
      balance: editBalType || r.balance,
      commission: document.getElementById("e-commission").value.trim(),
      driverContact: document.getElementById("e-dcon").value.trim(),
      driverName: document.getElementById("e-dname").value.trim(),
      ownerContact: document.getElementById("e-ocon").value.trim(),
      ownerName: document.getElementById("e-oname").value.trim(),
    };
    await api("PUT", "/api/confirmed-loads/" + id, body);
    records = await api("GET", "/api/confirmed-loads");
    document.getElementById("edit-bd").style.display = "none";
    renderConfirmed();
    updateConfStats();
    populatePartyFilter();
    toast("Record updated.");
  } catch (e) {
    toast(e.message || "Update failed");
  }
}

function openFlag(id) {
  const r = records.find((x) => x.id === id);
  if (!r) return;
  if (!r.flagComments) r.flagComments = [];
  document.getElementById("flag-rid").value = id;
  document.getElementById("flag-modal-title").textContent = r.flagged ? "Flag Details — " + r.vehicle : "Flag Record — " + r.vehicle;

  if (r.flagged) {
    document.getElementById("flag-setup-section").style.display = "none";
    document.getElementById("flag-comment-section").style.display = "block";
    document.getElementById("flag-save-btn").style.display = "none";
    document.getElementById("flag-remove-btn").style.display = "inline-block";
    const pill = document.getElementById("flag-type-display");
    pill.textContent = r.flagType;
    pill.className = "flag-type-pill ft-" + r.flagType;
    document.getElementById("flag-type-edit").value = r.flagType;
    renderCommentThread(r);
    document.getElementById("new-comment-text").value = "";
  } else {
    document.getElementById("flag-setup-section").style.display = "block";
    document.getElementById("flag-comment-section").style.display = "none";
    document.getElementById("flag-save-btn").style.display = "inline-block";
    document.getElementById("flag-remove-btn").style.display = "none";
    document.getElementById("flag-type").value = "Payment";
    document.getElementById("flag-init-remark").value = "";
  }
  document.getElementById("flag-bd").style.display = "flex";
}

function renderCommentThread(r) {
  const thread = document.getElementById("comment-thread");
  if (!r.flagComments || r.flagComments.length === 0) {
    thread.innerHTML = '<div class="comment-empty">No comments yet. Add the first one below.</div>';
    return;
  }
  thread.innerHTML = r.flagComments
    .map(
      (c) => `
    <div class="comment-item">
      <div class="comment-header">
        <span class="comment-avatar" style="background:${c.userColor}">${initials(c.userName)}</span>
        <span class="comment-author">${c.userName}</span>
        <span class="comment-time">${fmtDateTime(c.postedAt)}</span>
      </div>
      <div class="comment-body">${c.text.replace(/\n/g, "<br/>")}</div>
    </div>
  `
    )
    .join("");
  thread.scrollTop = thread.scrollHeight;
}

async function saveFlag() {
  const id = parseInt(document.getElementById("flag-rid").value, 10);
  try {
    const type = document.getElementById("flag-type").value;
    const remark = document.getElementById("flag-init-remark").value.trim();
    await api("POST", "/api/confirmed-loads/" + id + "/flag", {
      flagType: type,
      initialRemark: remark,
    });
    records = await api("GET", "/api/confirmed-loads");
    document.getElementById("flag-bd").style.display = "none";
    renderConfirmed();
    toast("Record flagged.");
  } catch (e) {
    toast(e.message || "Flag failed");
  }
}

async function removeFlag() {
  if (!confirm("Remove this flag and all its comments?")) return;
  const id = parseInt(document.getElementById("flag-rid").value, 10);
  try {
    await api("DELETE", "/api/confirmed-loads/" + id + "/flag");
    records = await api("GET", "/api/confirmed-loads");
    document.getElementById("flag-bd").style.display = "none";
    renderConfirmed();
    toast("Flag removed.");
  } catch (e) {
    toast(e.message || "Remove failed");
  }
}

async function updateFlagType() {
  const id = parseInt(document.getElementById("flag-rid").value, 10);
  const r = records.find((x) => x.id === id);
  if (!r) return;
  const newType = document.getElementById("flag-type-edit").value;
  if (newType === r.flagType) {
    toast("No change.");
    return;
  }
  try {
    await api("PATCH", "/api/confirmed-loads/" + id + "/flag/type", { flagType: newType });
    records = await api("GET", "/api/confirmed-loads");
    const updated = records.find((x) => x.id === id);
    const pill = document.getElementById("flag-type-display");
    pill.textContent = newType;
    pill.className = "flag-type-pill ft-" + newType;
    renderCommentThread(updated);
    renderConfirmed();
    toast("Issue type updated.");
  } catch (e) {
    toast(e.message || "Update failed");
  }
}

async function postComment() {
  const id = parseInt(document.getElementById("flag-rid").value, 10);
  const text = document.getElementById("new-comment-text").value.trim();
  if (!text) {
    toast("Comment cannot be empty.");
    return;
  }
  try {
    await api("POST", "/api/confirmed-loads/" + id + "/flag/comments", { text });
    records = await api("GET", "/api/confirmed-loads");
    const updated = records.find((x) => x.id === id);
    document.getElementById("new-comment-text").value = "";
    renderCommentThread(updated);
    renderConfirmed();
    toast("Comment posted.");
  } catch (e) {
    toast(e.message || "Post failed");
  }
}

async function submitQuery() {
  const veh = document.getElementById("q-veh").value.trim();
  if (!veh) {
    toast("Vehicle number is required.");
    return;
  }
  if (!isVehicleFormatValid(veh)) {
    toast("Vehicle number format: XXXXX-XXXX or XXXXXX-XXXX.");
    return;
  }
  try {
    await api("POST", "/api/enquiries", {
      date: document.getElementById("q-date").value,
      vehicle: veh,
      tonnage: document.getElementById("q-ton").value.trim(),
      driverContact: document.getElementById("q-dcon").value.trim(),
      location: document.getElementById("q-loc").value.trim(),
      destination: document.getElementById("q-dest").value.trim(),
    });
    queries = await api("GET", "/api/enquiries");
    clearQuery();
    populateUserFilter();
    toast("Query saved!");
  } catch (e) {
    toast(e.message || "Save failed");
  }
}

function clearQuery() {
  ["q-veh", "q-ton", "q-dcon", "q-loc", "q-dest"].forEach((id) => (document.getElementById(id).value = ""));
}

function renderQueryRecords() {
  const q = (document.getElementById("qr-search").value || "").toLowerCase();
  const fd = document.getElementById("qr-fdate").value;
  const fu = document.getElementById("qr-fuser").value;
  let data = queries.filter((r) => {
    const mq =
      !q ||
      [r.vehicle, r.location, r.destination, r.driverContact, r.recordedBy && r.recordedBy.name].some(
        (v) => v && v.toLowerCase().includes(q)
      );
    return mq && (!fd || r.date === fd) && (!fu || String((r.recordedBy && r.recordedBy.uid) || "") === fu);
  });
  const tbody = document.getElementById("qr-tbody"),
    empty = document.getElementById("qr-empty");
  if (!data.length) {
    tbody.innerHTML = "";
    empty.style.display = "block";
    return;
  }
  empty.style.display = "none";
  tbody.innerHTML = data
    .map((q) => {
      const rb = q.recordedBy || { name: "—", color: "#888" };
      return `<tr>
      <td>${fmtDate(q.date)}</td><td><strong>${q.vehicle}</strong></td>
      <td>${q.tonnage || "—"} MT</td><td>${q.driverContact || "—"}</td>
      <td>${q.location || "—"}</td><td>${q.destination || "—"}</td>
      <td><span class="rec-by"><span class="rec-by-dot" style="background:${rb.color}">${initials(rb.name)}</span>${rb.name}</span></td>
      <td><span class="badge ${q.status === "open" ? "b-amber" : "b-green"}">${q.status}</span></td>
      <td><div class="row-acts">
        <button class="btn btn-green btn-sm" onclick="openConvert(${q.id})">Confirm</button>
        ${isAdmin() ? `<button class="btn btn-red btn-sm" onclick="delQuery(${q.id})">Del</button>` : ""}
      </div></td>
    </tr>`;
    })
    .join("");
}

async function delQuery(id) {
  if (!isAdmin()) {
    toast("Only admin can delete.");
    return;
  }
  try {
    await api("DELETE", "/api/enquiries/" + id);
    queries = await api("GET", "/api/enquiries");
    renderQueryRecords();
    toast("Deleted.");
  } catch (e) {
    toast(e.message || "Delete failed");
  }
}

function openConvert(id) {
  const q = queries.find((x) => x.id === id);
  if (!q) return;
  document.getElementById("conv-qid").value = id;
  document.getElementById("cv-from").value = q.location || "";
  ["cv-rate", "cv-margin", "cv-party", "cv-adv", "cv-commission", "cv-dname", "cv-oname", "cv-ocon"].forEach((i) => (document.getElementById(i).value = ""));
  cvBalType = "";
  document.getElementById("cvbal-return").className = "";
  document.getElementById("cvbal-topay").className = "";
  document.getElementById("conv-bd").style.display = "flex";
}

async function doConvert() {
  const id = parseInt(document.getElementById("conv-qid").value, 10);
  const party = document.getElementById("cv-party").value.trim();
  try {
    await api("POST", "/api/enquiries/" + id + "/convert", {
      rate: document.getElementById("cv-rate").value.trim(),
      margin: document.getElementById("cv-margin").value.trim(),
      party,
      advance: document.getElementById("cv-adv").value.trim(),
      balance: cvBalType || "—",
      commission: document.getElementById("cv-commission").value.trim(),
      from: document.getElementById("cv-from").value.trim(),
      driverName: document.getElementById("cv-dname").value.trim(),
      ownerContact: document.getElementById("cv-ocon").value.trim(),
      ownerName: document.getElementById("cv-oname").value.trim(),
    });
    [records, queries] = await Promise.all([
      api("GET", "/api/confirmed-loads"),
      api("GET", "/api/enquiries"),
    ]);
    document.getElementById("conv-bd").style.display = "none";
    renderQueryRecords();
    updateConfStats();
    populatePartyFilter();
    populateUserFilter();
    toast("Confirmed and moved to Confirmed Loads!");
  } catch (e) {
    toast(e.message || "Convert failed");
  }
}

function renderUserTable() {
  if (!isAdmin()) return;
  const empCount = users.filter((u) => u.role === "employee").length;
  document.getElementById("user-count-badge").textContent = `${users.length}/10 users`;
  document.getElementById("add-user-btn").style.display = empCount < 9 ? "inline-block" : "none";
  document.getElementById("user-table-el").innerHTML =
    `<thead><tr><th>Name</th><th>Login ID</th><th>Password</th><th>Role</th><th>Actions</th></tr></thead><tbody>` +
    users
      .map(
        (u) => `<tr>
    <td><span style="display:inline-flex;align-items:center;gap:7px"><span style="width:24px;height:24px;border-radius:50%;background:${u.color};display:inline-flex;align-items:center;justify-content:center;font-size:9px;color:#fff">${initials(u.name)}</span>${u.name}</span></td>
    <td><code style="font-size:12px">${u.loginId}</code></td>
    <td><span style="color:var(--text3);letter-spacing:2px">••••••</span></td>
    <td><span style="font-size:11px;color:${u.role === "admin" ? "var(--accent)" : "var(--blue)"}">${u.role === "admin" ? "Admin" : "Employee"}</span></td>
    <td><button class="btn btn-sm ${u.role === "admin" ? "btn-amber" : "btn-purple"}" onclick="openUserModal(${u.uid})">Edit</button></td>
  </tr>`
      )
      .join("") +
    `</tbody>`;
}

function openUserModal(uid) {
  const u = uid ? users.find((x) => x.uid === uid) : null;
  const isAdminUser = u && u.role === "admin";
  document.getElementById("user-modal-title").textContent = isAdminUser ? "Edit Admin Profile" : (u ? "Edit Employee" : "Add Employee");
  document.getElementById("user-modal-uid").value = uid || "";
  document.getElementById("um-name").value = u ? u.name : "";
  document.getElementById("um-lid").value = u ? u.loginId : "";
  document.getElementById("um-pw").value = "";
  document.getElementById("del-user-btn").style.display = (u && !isAdminUser) ? "inline-block" : "none";
  document.getElementById("user-bd").style.display = "flex";
}

async function saveUser() {
  const uid = parseInt(document.getElementById("user-modal-uid").value, 10) || null;
  const name = document.getElementById("um-name").value.trim(),
    lid = document.getElementById("um-lid").value.trim(),
    pw = document.getElementById("um-pw").value.trim();
  if (!name || !lid || !pw) {
    toast("All fields are required.");
    return;
  }
  try {
    if (uid) {
      await api("PUT", "/api/users/" + uid, { name, loginId: lid, password: pw });
      toast("User updated.");
    } else {
      await api("POST", "/api/users", { name, loginId: lid, password: pw });
      toast("Employee added.");
    }
    users = await api("GET", "/api/users");
    document.getElementById("user-bd").style.display = "none";
    renderUserTable();
  } catch (e) {
    toast(e.message || "Save failed");
  }
}

async function deleteUser() {
  const uid = parseInt(document.getElementById("user-modal-uid").value, 10);
  if (!uid) return;
  if (!confirm("Delete this user?")) return;
  try {
    await api("DELETE", "/api/users/" + uid);
    users = await api("GET", "/api/users");
    document.getElementById("user-bd").style.display = "none";
    renderUserTable();
    toast("User deleted.");
  } catch (e) {
    toast(e.message || "Delete failed");
  }
}

function renderMaster() {
  const pq = (document.getElementById("ml-party-search").value || "").toLowerCase();
  const vq = (document.getElementById("ml-vehicle-search").value || "").toLowerCase();
  const oq = (document.getElementById("ml-owner-search").value || "").toLowerCase();

  document.getElementById("ml-party").innerHTML = masterParties
    .filter((p) => !pq || (p.name || "").toLowerCase().includes(pq))
    .map(
      (p) =>
        `<div class="ml-row party-row"><span class="ml-id">#${p.id}</span><span class="ml-key">${p.name}</span><button class="btn btn-red btn-sm" onclick="mlDel('party',${p.id})">✕</button></div>`
    )
    .join("");
  document.getElementById("ml-vehicle").innerHTML = masterVehicle
    .filter(
      (v) =>
        !vq ||
        (v.no || "").toLowerCase().includes(vq) ||
        (v.ownerContact || "").toLowerCase().includes(vq) ||
        (v.ownerName || "").toLowerCase().includes(vq)
    )
    .map(
      (v) =>
        `<div class="ml-row veh-row"><span class="ml-key">${v.no}</span><span class="ml-val">${v.ownerContact}</span><span class="ml-val">${v.ownerName}</span><button class="btn btn-red btn-sm" onclick="mlDel('vehicle',${v.id})">✕</button></div>`
    )
    .join("");
  document.getElementById("ml-owner").innerHTML = masterOwner
    .filter(
      (o) =>
        !oq || (o.contact || "").toLowerCase().includes(oq) || (o.name || "").toLowerCase().includes(oq)
    )
    .map(
      (o) =>
        `<div class="ml-row own-row"><span class="ml-key">${o.contact}</span><span class="ml-val">${o.name}</span><button class="btn btn-red btn-sm" onclick="mlDel('owner',${o.id})">✕</button></div>`
    )
    .join("");
}

function exportParties() {
  if (!isAdmin()) { toast("Only admin can export."); return; }
  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, XLSX.utils.json_to_sheet(masterParties.map((p) => ({ "Party ID": p.id, Name: p.name }))), "Parties");
  XLSX.writeFile(wb, `FleetLog_Parties_${new Date().toISOString().split("T")[0]}.xlsx`);
  toast("Parties exported.");
}

function exportVehicles() {
  if (!isAdmin()) { toast("Only admin can export."); return; }
  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, XLSX.utils.json_to_sheet(masterVehicle.map((v) => ({ "Vehicle No.": v.no, "Owner Contact": v.ownerContact, "Owner Name": v.ownerName }))), "Vehicles");
  XLSX.writeFile(wb, `FleetLog_Vehicles_${new Date().toISOString().split("T")[0]}.xlsx`);
  toast("Vehicles exported.");
}

function exportOwners() {
  if (!isAdmin()) { toast("Only admin can export."); return; }
  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, XLSX.utils.json_to_sheet(masterOwner.map((o) => ({ "Contact No.": o.contact, "Owner Name": o.name }))), "Owners");
  XLSX.writeFile(wb, `FleetLog_Owners_${new Date().toISOString().split("T")[0]}.xlsx`);
  toast("Owners exported.");
}

async function importParties(ev) {
  if (!isAdmin()) { toast("Only admin can import."); return; }
  const file = ev.target.files && ev.target.files[0];
  if (!file) return;
  if (!confirm("This will REPLACE all existing parties. Continue?")) { ev.target.value = ""; return; }
  try {
    const wb = XLSX.read(await file.arrayBuffer(), { type: "array" });
    const rows = XLSX.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]], { defval: "" });
    await api("DELETE", "/api/master/parties/all");
    for (const p of rows) {
      const name = String(p.name || p.Name || p["Party Name"] || "").trim();
      if (!name) continue;
      const rawId = p["Party ID"] ?? p["party_id"] ?? p["id"] ?? p["ID"] ?? "";
      const id = parseInt(String(rawId).trim(), 10);
      if (!isNaN(id) && id > 0) {
        await api("POST", "/api/master/parties/with-id", { id, name }).catch(() => null);
      } else {
        await api("POST", "/api/master/parties", { name }).catch(() => null);
      }
    }
    await api("POST", "/api/master/parties/resetseq");
    await refreshMasters();
    toast("Parties replaced.");
  } catch (e) { toast(e.message || "Import failed"); } finally { ev.target.value = ""; }
}

async function importVehicles(ev) {
  if (!isAdmin()) { toast("Only admin can import."); return; }
  const file = ev.target.files && ev.target.files[0];
  if (!file) return;
  if (!confirm("This will REPLACE all existing vehicles. Continue?")) { ev.target.value = ""; return; }
  try {
    const wb = XLSX.read(await file.arrayBuffer(), { type: "array" });
    const rows = XLSX.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]], { defval: "" });
    await api("DELETE", "/api/master/vehicles/all");
    await Promise.all(rows.map((v) => {
      const no = String(v.no || v.No || v.vehicle || v["Vehicle No."] || "").trim();
      const oc = String(v.ownerContact || v["Owner Contact"] || "").trim();
      const on = String(v.ownerName || v["Owner Name"] || "").trim();
      return (no && oc && on) ? api("POST", "/api/master/vehicles", { no, ownerContact: oc, ownerName: on }).catch(() => null) : null;
    }).filter(Boolean));
    await refreshMasters();
    toast("Vehicles replaced.");
  } catch (e) { toast(e.message || "Import failed"); } finally { ev.target.value = ""; }
}

async function importOwners(ev) {
  if (!isAdmin()) { toast("Only admin can import."); return; }
  const file = ev.target.files && ev.target.files[0];
  if (!file) return;
  if (!confirm("This will REPLACE all existing owners. Continue?")) { ev.target.value = ""; return; }
  try {
    const wb = XLSX.read(await file.arrayBuffer(), { type: "array" });
    const rows = XLSX.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]], { defval: "" });
    await api("DELETE", "/api/master/owners/all");
    await Promise.all(rows.map((o) => {
      const contact = String(o.contact || o.Contact || o["Contact No."] || "").trim();
      const name = String(o.name || o.Name || o["Owner Name"] || "").trim();
      return (contact && name) ? api("POST", "/api/master/owners", { contact, name }).catch(() => null) : null;
    }).filter(Boolean));
    await refreshMasters();
    toast("Owners replaced.");
  } catch (e) { toast(e.message || "Import failed"); } finally { ev.target.value = ""; }
}

function toggleOwnerIsDriver(prefix) {
  const checked = document.getElementById(prefix + "-ocd").checked;
  const dcon = document.getElementById(prefix + "-dcon");
  const dname = document.getElementById(prefix + "-dname");
  if (checked) {
    if (dcon) { dcon.value = document.getElementById(prefix + "-ocon").value; dcon.readOnly = true; }
    if (dname) { dname.value = document.getElementById(prefix + "-oname").value; dname.readOnly = true; }
  } else {
    if (dcon) dcon.readOnly = false;
    if (dname) dname.readOnly = false;
  }
}

function syncDriverIfOwner(prefix) {
  const cb = document.getElementById(prefix + "-ocd");
  if (!cb || !cb.checked) return;
  const dcon = document.getElementById(prefix + "-dcon");
  const dname = document.getElementById(prefix + "-dname");
  if (dcon) dcon.value = document.getElementById(prefix + "-ocon").value;
  if (dname) dname.value = document.getElementById(prefix + "-oname").value;
}

function mlAutoOwnerName() {
  const m = masterOwner.find((o) => o.contact === document.getElementById("ml-veh-con").value.trim());
  if (m) document.getElementById("ml-veh-own").value = m.name;
}

async function mlAdd(type) {
  try {
    if (type === "party") {
      const v = document.getElementById("ml-party-in").value.trim();
      if (!v) {
        toast("Enter a name.");
        return;
      }
      if (masterParties.some((p) => p.name.toLowerCase() === v.toLowerCase())) {
        toast("Already exists.");
        return;
      }
      await api("POST", "/api/master/parties", { name: v });
      document.getElementById("ml-party-in").value = "";
    } else if (type === "vehicle") {
      const no = document.getElementById("ml-veh-no").value.trim(),
        con = document.getElementById("ml-veh-con").value.trim(),
        own = document.getElementById("ml-veh-own").value.trim();
      await api("POST", "/api/master/vehicles", { no, ownerContact: con, ownerName: own });
      document.getElementById("ml-veh-no").value = "";
      document.getElementById("ml-veh-con").value = "";
      document.getElementById("ml-veh-own").value = "";
    } else if (type === "owner") {
      const con = document.getElementById("ml-own-con").value.trim(),
        name = document.getElementById("ml-own-name").value.trim();
      await api("POST", "/api/master/owners", { contact: con, name });
      document.getElementById("ml-own-con").value = "";
      document.getElementById("ml-own-name").value = "";
    }
    await refreshMasters();
    toast("Added.");
  } catch (e) {
    toast(e.message || "Add failed");
  }
}

async function mlDel(type, rowId) {
  try {
    if (type === "party") await api("DELETE", "/api/master/parties/" + rowId);
    else if (type === "vehicle") await api("DELETE", "/api/master/vehicles/" + rowId);
    else if (type === "owner") await api("DELETE", "/api/master/owners/" + rowId);
    await refreshMasters();
  } catch (e) {
    toast(e.message || "Delete failed");
  }
}

function exportExcel(type) {
  if (!isAdmin()) {
    toast("Only admin can export.");
    return;
  }
  const src = type === "confirmed" ? records : queries;
  if (!src.length) {
    toast("No records to export.");
    return;
  }
  let data;
  if (type === "confirmed") {
    data = src.map((r) => ({
      Date: r.date,
      Vehicle: r.vehicle,
      Tonnage: r.tonnage,
      From: r.from,
      To: r.to,
      Rate: r.rate,
      "Rate Type": r.rateType === "pmt" ? "Per MT" : "Fixed",
      Margin: r.margin,
      Party: r.party,
      Advance: r.advance,
      Balance: r.balance,
      Commission: r.commission,
      "Driver Name": r.driverName,
      "Driver Contact": r.driverContact,
      "Owner Name": r.ownerName,
      "Owner Contact": r.ownerContact,
      "Recorded By": r.recordedBy ? r.recordedBy.name : "—",
      Flagged: r.flagged ? "Yes" : "No",
      "Flag Type": r.flagType || "",
      "Flag Comments": (r.flagComments || [])
        .map((c) => `[${c.userName} · ${fmtDateTime(c.postedAt)}]: ${c.text}`)
        .join(" | "),
    }));
  } else {
    data = src.map((r) => ({
      Date: r.date,
      Vehicle: r.vehicle,
      Tonnage: r.tonnage,
      "Driver Contact": r.driverContact,
      "Current Location": r.location,
      Destination: r.destination,
      "Recorded By": r.recordedBy ? r.recordedBy.name : "—",
      Status: r.status,
    }));
  }
  const ws = XLSX.utils.json_to_sheet(data);
  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, ws, type === "confirmed" ? "Confirmed Loads" : "Query Records");
  XLSX.writeFile(wb, `FleetLog_${type === "confirmed" ? "Confirmed" : "Queries"}_${new Date().toISOString().split("T")[0]}.xlsx`);
  toast("Excel exported!");
}

function toast(msg) {
  const t = document.getElementById("toast");
  t.textContent = msg;
  t.classList.add("show");
  setTimeout(() => t.classList.remove("show"), 2400);
}

(function restoreSession() {
  fetch("/api/auth/me", { credentials: "include" })
    .then((res) => (res.ok ? res.json() : null))
    .then((u) => {
      if (!u) return;
      currentUser = { uid: u.uid, name: u.name, role: u.role, color: u.color, loginId: u.loginId };
      document.getElementById("login-screen").style.display = "none";
      document.getElementById("app-shell").style.display = "block";
      document.getElementById("bar-username").textContent = u.name;
      document.getElementById("bar-avatar").textContent = initials(u.name);
      document.getElementById("bar-avatar").style.background = u.color;
      const rb = document.getElementById("bar-rolebadge");
      rb.textContent = u.role === "admin" ? "Admin" : "Employee";
      rb.className = "badge " + (u.role === "admin" ? "b-red" : "b-blue");
      document.getElementById("adminPanelBtn").style.display = isAdmin() ? "inline-block" : "none";
      document.getElementById("masterTabNav").style.display = isAdmin() ? "inline-block" : "none";
      document.getElementById("conf-export-btn").style.display = isAdmin() ? "inline-block" : "none";
      document.getElementById("qry-export-btn").style.display = isAdmin() ? "inline-block" : "none";
      const today = new Date().toISOString().split("T")[0];
      document.getElementById("c-date").value = today;
      document.getElementById("q-date").value = today;
      goTabByName("confirm");
      return refreshData();
    })
    .catch(() => {});
})();

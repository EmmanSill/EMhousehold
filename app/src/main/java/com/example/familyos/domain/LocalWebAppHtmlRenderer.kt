package com.example.familyos.domain

/**
 * Renders the self-contained standalone HTML5 + CSS + Vanilla JS browser web app served
 * over local Wi-Fi by [FamilyOSLocalWebServer].
 *
 * Security notes:
 * - Zero `innerHTML` with user/household data: every DOM node is constructed with
 *   `document.createElement` and `textContent`.
 * - Session Bearer token is stored strictly in JS memory (never `localStorage` or cookies).
 */
object LocalWebAppHtmlRenderer {

  fun renderWebAppHtml(householdTitle: String): String {
    val safeTitle = householdTitle
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .ifBlank { "FamilyOS Home" }

    return """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1" />
<title>FamilyOS Web — $safeTitle</title>
<style>
  :root {
    --bg: #f8fafc; --surface: #ffffff; --surface2: #f1f5f9; --border: #e2e8f0;
    --text: #0f172a; --muted: #64748b; --indigo: #1e1b4b; --indigo2: #312e81;
    --accent: #0f766e; --accentSoft: #ccfbf1; --danger: #dc2626; --ok: #059669;
  }
  [data-theme="dark"] {
    --bg: #0b1120; --surface: #111827; --surface2: #1e293b; --border: #334155;
    --text: #f8fafc; --muted: #94a3b8; --indigo: #1e1b4b; --indigo2: #4338ca;
    --accent: #14b8a6; --accentSoft: #134e4a; --danger: #f87171; --ok: #34d399;
  }
  * { box-sizing: border-box; }
  body { margin: 0; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; background: var(--bg); color: var(--text); }
  .lock-wrap { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px; background: linear-gradient(135deg, #1e1b4b, #312e81 55%, #0f766e); }
  .lock-card { width: 100%; max-width: 420px; background: var(--surface); border-radius: 22px; padding: 28px; box-shadow: 0 24px 60px rgba(0,0,0,0.28); }
  .brand-pill { display: inline-block; padding: 5px 12px; border-radius: 999px; background: #e0e7ff; color: #312e81; font-size: 12px; font-weight: 800; letter-spacing: .04em; }
  .pin-input { width: 100%; font-size: 28px; font-weight: 800; letter-spacing: 0.35em; text-align: center; padding: 14px; border-radius: 14px; border: 2px solid var(--border); background: var(--surface2); color: var(--text); margin: 14px 0; }
  .btn { cursor: pointer; border: none; border-radius: 12px; padding: 11px 16px; font-weight: 700; font-size: 14px; transition: opacity .15s, transform .1s; }
  .btn:hover { opacity: .92; }
  .btn:active { transform: scale(.98); }
  .btn-primary { background: #312e81; color: #fff; }
  .btn-accent { background: var(--accent); color: #fff; }
  .btn-ghost { background: var(--surface2); color: var(--text); border: 1px solid var(--border); }
  .btn-sm { padding: 7px 11px; font-size: 12px; border-radius: 9px; }
  .app-shell { display: none; min-height: 100vh; }
  .app-shell.visible { display: grid; grid-template-columns: 260px 1fr; }
  .sidebar { background: linear-gradient(180deg, #1e1b4b, #172554); color: #fff; padding: 20px 14px; display: flex; flex-direction: column; gap: 6px; position: sticky; top: 0; height: 100vh; }
  .side-title { font-size: 20px; font-weight: 900; padding: 4px 10px 2px; }
  .side-sub { font-size: 12px; opacity: .75; padding: 0 10px 14px; }
  .nav-btn { width: 100%; text-align: left; padding: 11px 14px; border-radius: 12px; border: none; background: transparent; color: #e2e8f0; font-weight: 700; font-size: 14px; cursor: pointer; display: flex; justify-content: space-between; align-items: center; }
  .nav-btn:hover { background: rgba(255,255,255,0.1); }
  .nav-btn.active { background: rgba(255,255,255,0.2); color: #fff; }
  .main { padding: 22px 28px; max-width: 1280px; width: 100%; margin: 0 auto; }
  .topbar { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; margin-bottom: 20px; }
  .search { flex: 1; min-width: 220px; max-width: 380px; padding: 10px 14px; border-radius: 12px; border: 1px solid var(--border); background: var(--surface); color: var(--text); font-size: 14px; }
  .kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 14px; margin-bottom: 20px; }
  .card { background: var(--surface); border: 1px solid var(--border); border-radius: 18px; padding: 18px; margin-bottom: 16px; }
  .kpi-label { font-size: 12px; font-weight: 700; color: var(--muted); text-transform: uppercase; letter-spacing: .04em; }
  .kpi-value { font-size: 26px; font-weight: 900; margin-top: 6px; }
  .row { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 10px 12px; border-radius: 12px; background: var(--surface2); margin-bottom: 8px; }
  .row-col { flex: 1; min-width: 0; }
  .row-title { font-weight: 700; font-size: 14px; }
  .row-sub { font-size: 12px; color: var(--muted); margin-top: 2px; }
  .done { text-decoration: line-through; opacity: .6; }
  .form-bar { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
  .input { padding: 10px 12px; border-radius: 10px; border: 1px solid var(--border); background: var(--surface2); color: var(--text); font-size: 14px; flex: 1; min-width: 160px; }
  .badge { display: inline-block; padding: 3px 9px; border-radius: 999px; font-size: 11px; font-weight: 800; background: var(--accentSoft); color: var(--accent); }
  .badge-warn { background: #fef3c7; color: #b45309; }
  .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 16px; }
  .err { color: var(--danger); font-size: 13px; font-weight: 700; margin-top: 8px; min-height: 18px; }
  @media (max-width: 820px) {
    .app-shell.visible { grid-template-columns: 1fr; }
    .sidebar { height: auto; position: static; flex-direction: row; flex-wrap: wrap; }
    .nav-btn { width: auto; }
  }
</style>
</head>
<body>

<div id="lockScreen" class="lock-wrap">
  <div class="lock-card">
    <span class="brand-pill">FAMILYOS BROWSER WEB APP</span>
    <h1 style="margin:12px 0 6px;font-size:24px;">$safeTitle</h1>
    <p style="margin:0;font-size:14px;color:var(--muted);">Enter the 6-digit Access PIN shown on your phone to unlock your live household workspace in this browser.</p>
    <input id="pinInput" class="pin-input" type="password" inputmode="numeric" maxlength="6" placeholder="••••••" autocomplete="off" />
    <button id="unlockBtn" class="btn btn-primary" style="width:100%;padding:13px;">Unlock Workspace</button>
    <div id="lockErr" class="err"></div>
  </div>
</div>

<div id="appShell" class="app-shell">
  <aside class="sidebar">
    <div>
      <div class="side-title">FamilyOS Web</div>
      <div id="sideHousehold" class="side-sub">$safeTitle</div>
    </div>
    <button class="nav-btn active" data-hub="dashboard"><span>Dashboard</span></button>
    <button class="nav-btn" data-hub="kitchen"><span>Kitchen &amp; Pantry</span></button>
    <button class="nav-btn" data-hub="chores"><span>Chores</span></button>
    <button class="nav-btn" data-hub="finance"><span>Finance &amp; Bills</span></button>
    <button class="nav-btn" data-hub="health"><span>Health &amp; Medicine</span></button>
    <button class="nav-btn" data-hub="roles"><span>Roles &amp; Parenting</span></button>
    <div style="margin-top:auto;padding-top:14px;display:flex;flex-direction:column;gap:8px;">
      <button id="exportMasterBtn" class="btn btn-accent btn-sm">Download Excel CSV</button>
      <button id="themeBtn" class="btn btn-ghost btn-sm">Toggle Dark Mode</button>
      <button id="lockBtn" class="btn btn-ghost btn-sm">Lock Session</button>
    </div>
  </aside>

  <main class="main">
    <div class="topbar">
      <h2 id="hubHeading" style="margin:0;font-size:22px;">Household Dashboard</h2>
      <input id="globalSearch" class="search" type="search" placeholder="Filter items in current hub..." />
      <button id="refreshBtn" class="btn btn-ghost">Refresh Live Data</button>
    </div>
    <div id="hubContainer"></div>
  </main>
</div>

<script>
(() => {
  let sessionToken = "";
  let activeHub = "dashboard";
  let snapshot = null;
  let searchQuery = "";

  const lockScreen = document.getElementById("lockScreen");
  const appShell = document.getElementById("appShell");
  const pinInput = document.getElementById("pinInput");
  const lockErr = document.getElementById("lockErr");
  const hubHeading = document.getElementById("hubHeading");
  const hubContainer = document.getElementById("hubContainer");
  const sideHousehold = document.getElementById("sideHousehold");
  const globalSearch = document.getElementById("globalSearch");

  function el(tag, cls, text) {
    const node = document.createElement(tag);
    if (cls) node.className = cls;
    if (text !== undefined && text !== null) node.textContent = String(text);
    return node;
  }

  async function api(path, method = "GET", body = null) {
    const headers = { "Accept": "application/json" };
    if (sessionToken) headers["Authorization"] = "Bearer " + sessionToken;
    if (body !== null) headers["Content-Type"] = "application/json";
    const res = await fetch(path, {
      method,
      headers,
      body: body !== null ? JSON.stringify(body) : undefined
    });
    if (res.status === 401) {
      sessionToken = "";
      appShell.classList.remove("visible");
      lockScreen.style.display = "flex";
      lockErr.textContent = "Session expired or PIN rotated. Please re-enter PIN.";
      throw new Error("Unauthorized");
    }
    const text = await res.text();
    let data = {};
    try { data = text ? JSON.parse(text) : {}; } catch (_) {}
    if (!res.ok) throw new Error(data.error || ("Request failed (" + res.status + ")"));
    return data;
  }

  async function unlock() {
    const pin = pinInput.value.trim();
    if (!pin) { lockErr.textContent = "Enter the 6-digit PIN from your phone."; return; }
    lockErr.textContent = "";
    try {
      const data = await api("/api/auth", "POST", { pin });
      sessionToken = data.token;
      pinInput.value = "";
      lockScreen.style.display = "none";
      appShell.classList.add("visible");
      await loadSnapshot();
    } catch (e) {
      lockErr.textContent = e.message || "Invalid PIN";
    }
  }

  async function loadSnapshot() {
    snapshot = await api("/api/snapshot");
    if (snapshot.householdName) sideHousehold.textContent = snapshot.householdName;
    renderHub();
  }

  function matches(text) {
    if (!searchQuery) return true;
    return String(text || "").toLowerCase().includes(searchQuery);
  }

  function formatMoney(cents, cur) {
    const c = Number(cents || 0);
    const neg = c < 0;
    const abs = Math.abs(c);
    return (neg ? "-" : "") + (cur || "$") + Math.floor(abs / 100) + "." + String(abs % 100).padStart(2, "0");
  }

  function clearContainer() {
    while (hubContainer.firstChild) hubContainer.removeChild(hubContainer.firstChild);
  }

  function renderHub() {
    clearContainer();
    if (!snapshot) return;
    const cur = snapshot.currencySymbol || "$";

    if (activeHub === "dashboard") {
      hubHeading.textContent = "Household Dashboard";
      const kpis = el("div", "kpi-grid");
      const neededGroceries = (snapshot.groceries || []).filter(g => !g.isPurchased).length;
      const openChores = (snapshot.chores || []).filter(c => c.status !== "COMPLETED").length;
      const unpaidBills = (snapshot.bills || []).filter(b => !b.paidThisMonth).length;
      const meds = (snapshot.healthSchedules || []).length;
      const preBirthDone = (snapshot.preBirthChecklist || []).filter(i => i.completed).length;
      const preBirthTotal = (snapshot.preBirthChecklist || []).length;

      [
        ["Shopping Needed", neededGroceries + " items"],
        ["Open Chores", openChores + " tasks"],
        ["Bills Due", unpaidBills + " unpaid"],
        ["Health Routines", meds + " active"],
        ["Pre-Birth Ready", preBirthDone + " / " + preBirthTotal]
      ].forEach(([label, val]) => {
        const c = el("div", "card");
        c.appendChild(el("div", "kpi-label", label));
        c.appendChild(el("div", "kpi-value", val));
        kpis.appendChild(c);
      });
      hubContainer.appendChild(kpis);

      const grid = el("div", "grid-2");
      const quickGroceries = el("div", "card");
      quickGroceries.appendChild(el("h3", "", "Shopping Queue"));
      (snapshot.groceries || []).filter(g => !g.isPurchased).slice(0, 6).forEach(g => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", g.name));
        col.appendChild(el("div", "row-sub", g.quantity + " " + g.unit + " • " + g.category));
        const btn = el("button", "btn btn-ghost btn-sm", "Mark Bought");
        btn.onclick = async () => { await api("/api/groceries/toggle", "POST", { id: g.id }); await loadSnapshot(); };
        r.appendChild(col); r.appendChild(btn);
        quickGroceries.appendChild(r);
      });
      grid.appendChild(quickGroceries);

      const quickMeds = el("div", "card");
      quickMeds.appendChild(el("h3", "", "Today's Medications & Supplements"));
      (snapshot.healthSchedules || []).slice(0, 6).forEach(s => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", s.name + " (" + s.memberName + ")"));
        col.appendChild(el("div", "row-sub", s.dosage + " • " + (s.reminderTimes || []).join(", ")));
        const btn = el("button", "btn btn-accent btn-sm", "Log Taken");
        btn.onclick = async () => {
          await api("/api/health/dose/log", "POST", { scheduleId: s.id, status: "TAKEN" });
          await loadSnapshot();
        };
        r.appendChild(col); r.appendChild(btn);
        quickMeds.appendChild(r);
      });
      grid.appendChild(quickMeds);
      hubContainer.appendChild(grid);
    }

    else if (activeHub === "kitchen") {
      hubHeading.textContent = "Kitchen, Shopping & Pantry";
      const addCard = el("div", "card");
      addCard.appendChild(el("h3", "", "Add Shopping Item"));
      const bar = el("div", "form-bar");
      const nameIn = el("input", "input"); nameIn.placeholder = "Item name (e.g., Fresh Spinach)";
      const qtyIn = el("input", "input"); qtyIn.type = "number"; qtyIn.value = "1"; qtyIn.style.maxWidth = "90px";
      const unitIn = el("input", "input"); unitIn.value = "pcs"; unitIn.style.maxWidth = "110px";
      const addBtn = el("button", "btn btn-primary", "Add Item");
      addBtn.onclick = async () => {
        if (!nameIn.value.trim()) return;
        await api("/api/groceries/add", "POST", { name: nameIn.value.trim(), quantity: Number(qtyIn.value || 1), unit: unitIn.value.trim() || "pcs" });
        nameIn.value = "";
        await loadSnapshot();
      };
      bar.append(nameIn, qtyIn, unitIn, addBtn);
      addCard.appendChild(bar);
      hubContainer.appendChild(addCard);

      const grid = el("div", "grid-2");
      const shopCard = el("div", "card");
      shopCard.appendChild(el("h3", "", "Shopping List"));
      (snapshot.groceries || []).filter(g => matches(g.name + " " + g.category)).forEach(g => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title" + (g.isPurchased ? " done" : ""), g.name));
        col.appendChild(el("div", "row-sub", g.quantity + " " + g.unit + " • " + g.category));
        const btn = el("button", "btn btn-ghost btn-sm", g.isPurchased ? "Uncheck" : "Purchased");
        btn.onclick = async () => { await api("/api/groceries/toggle", "POST", { id: g.id }); await loadSnapshot(); };
        r.append(col, btn);
        shopCard.appendChild(r);
      });
      grid.appendChild(shopCard);

      const pantryCard = el("div", "card");
      pantryCard.appendChild(el("h3", "", "Pantry Inventory & Recipes"));
      (snapshot.inventory || []).filter(i => matches(i.name + " " + i.location)).forEach(i => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", i.name));
        col.appendChild(el("div", "row-sub", i.quantity + " " + i.unit + " • " + i.location));
        r.appendChild(col);
        pantryCard.appendChild(r);
      });
      (snapshot.recipes || []).filter(rec => matches(rec.title)).slice(0, 8).forEach(rec => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", "Recipe: " + rec.title));
        col.appendChild(el("div", "row-sub", (rec.category || "Meal") + " • " + (rec.prepMinutes || 20) + " min"));
        r.appendChild(col);
        pantryCard.appendChild(r);
      });
      grid.appendChild(pantryCard);
      hubContainer.appendChild(grid);
    }

    else if (activeHub === "chores") {
      hubHeading.textContent = "Household Chores";
      const addCard = el("div", "card");
      addCard.appendChild(el("h3", "", "Add New Chore"));
      const bar = el("div", "form-bar");
      const titleIn = el("input", "input"); titleIn.placeholder = "Chore title (e.g., Wipe kitchen counters)";
      const memberIn = el("input", "input"); memberIn.placeholder = "Assignee (optional)";
      const ptsIn = el("input", "input"); ptsIn.type = "number"; ptsIn.value = "15"; ptsIn.style.maxWidth = "90px";
      const addBtn = el("button", "btn btn-primary", "Add Chore");
      addBtn.onclick = async () => {
        if (!titleIn.value.trim()) return;
        await api("/api/chores/add", "POST", { title: titleIn.value.trim(), assignee: memberIn.value.trim(), points: Number(ptsIn.value || 15) });
        titleIn.value = "";
        await loadSnapshot();
      };
      bar.append(titleIn, memberIn, ptsIn, addBtn);
      addCard.appendChild(bar);
      hubContainer.appendChild(addCard);

      const listCard = el("div", "card");
      listCard.appendChild(el("h3", "", "Active Chores"));
      (snapshot.chores || []).filter(c => matches(c.title + " " + c.assignedMemberName)).forEach(c => {
        const isDone = c.status === "COMPLETED";
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title" + (isDone ? " done" : ""), c.title));
        col.appendChild(el("div", "row-sub", (c.assignedMemberName || "Unassigned") + " • " + c.points + " pts • " + c.status));
        const btn = el("button", "btn btn-accent btn-sm", isDone ? "Completed" : "Mark Complete");
        btn.disabled = isDone;
        btn.onclick = async () => { await api("/api/chores/toggle", "POST", { id: c.id }); await loadSnapshot(); };
        r.append(col, btn);
        listCard.appendChild(r);
      });
      hubContainer.appendChild(listCard);
    }

    else if (activeHub === "finance") {
      hubHeading.textContent = "Finance, Accounts & Recurring Bills";
      const grid = el("div", "grid-2");

      const billsCard = el("div", "card");
      billsCard.appendChild(el("h3", "", "Recurring Bills"));
      (snapshot.bills || []).filter(b => matches(b.name + " " + b.category)).forEach(b => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title" + (b.paidThisMonth ? " done" : ""), b.name + " — " + formatMoney(b.amountCents, cur)));
        col.appendChild(el("div", "row-sub", "Due Day " + b.dueDayOfMonth + " • " + b.category));
        const btn = el("button", "btn btn-ghost btn-sm", b.paidThisMonth ? "Paid" : "Mark Paid");
        btn.onclick = async () => { await api("/api/finance/bills/toggle", "POST", { id: b.id }); await loadSnapshot(); };
        r.append(col, btn);
        billsCard.appendChild(r);
      });
      grid.appendChild(billsCard);

      const acctCard = el("div", "card");
      acctCard.appendChild(el("h3", "", "Accounts & Credit Cards"));
      (snapshot.accounts || []).filter(a => matches(a.name + " " + a.institutionName)).forEach(a => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", a.name));
        col.appendChild(el("div", "row-sub", a.institutionName + " • " + a.type));
        r.append(col, el("span", "badge", formatMoney(a.balanceCents, cur)));
        acctCard.appendChild(r);
      });
      (snapshot.creditCards || []).forEach(cc => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", cc.nickname + " (" + cc.issuer + ")"));
        col.appendChild(el("div", "row-sub", "Due Day " + cc.dueDayOfMonth + " • Limit " + formatMoney(cc.creditLimitCents, cur)));
        r.append(col, el("span", "badge badge-warn", formatMoney(cc.statementBalanceCents, cur)));
        acctCard.appendChild(r);
      });
      grid.appendChild(acctCard);
      hubContainer.appendChild(grid);
    }

    else if (activeHub === "health") {
      hubHeading.textContent = "Health, Medications & Medicine Cabinet";
      const grid = el("div", "grid-2");

      const schedCard = el("div", "card");
      schedCard.appendChild(el("h3", "", "Medication & Supplement Routines"));
      (snapshot.healthSchedules || []).filter(s => matches(s.name + " " + s.memberName)).forEach(s => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", s.name + " — " + s.memberName));
        col.appendChild(el("div", "row-sub", s.dosage + " • " + (s.reminderTimes || []).join(", ") + " • " + s.purpose));
        const btnWrap = el("div", "");
        btnWrap.style.display = "flex"; btnWrap.style.gap = "6px";
        const takeBtn = el("button", "btn btn-accent btn-sm", "Taken");
        takeBtn.onclick = async () => { await api("/api/health/dose/log", "POST", { scheduleId: s.id, status: "TAKEN" }); await loadSnapshot(); };
        const skipBtn = el("button", "btn btn-ghost btn-sm", "Skip");
        skipBtn.onclick = async () => { await api("/api/health/dose/log", "POST", { scheduleId: s.id, status: "SKIPPED" }); await loadSnapshot(); };
        btnWrap.append(takeBtn, skipBtn);
        r.append(col, btnWrap);
        schedCard.appendChild(r);
      });
      grid.appendChild(schedCard);

      const cabCard = el("div", "card");
      cabCard.appendChild(el("h3", "", "Family Medicine Cabinet Inventory"));
      (snapshot.medicineCabinet || []).filter(c => matches(c.name + " " + c.storageLocation)).forEach(c => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", c.name));
        col.appendChild(el("div", "row-sub", c.quantityOnHand + " " + c.unitLabel + " • " + c.storageLocation + (c.expiryDateIso ? " • Exp " + c.expiryDateIso : "")));
        const btnWrap = el("div", "");
        btnWrap.style.display = "flex"; btnWrap.style.gap = "6px";
        const minus = el("button", "btn btn-ghost btn-sm", "-1");
        minus.onclick = async () => { await api("/api/health/cabinet/adjust", "POST", { id: c.id, delta: -1 }); await loadSnapshot(); };
        const plus = el("button", "btn btn-ghost btn-sm", "+1");
        plus.onclick = async () => { await api("/api/health/cabinet/adjust", "POST", { id: c.id, delta: 1 }); await loadSnapshot(); };
        btnWrap.append(minus, plus);
        r.append(col, btnWrap);
        cabCard.appendChild(r);
      });
      grid.appendChild(cabCard);
      hubContainer.appendChild(grid);

      const compCard = el("div", "card");
      compCard.appendChild(el("h3", "", "Tracked Medical Complaints & Remedies"));
      (snapshot.complaints || []).filter(c => matches(c.title + " " + c.memberName)).forEach(c => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", c.title + " (" + c.memberName + ")"));
        col.appendChild(el("div", "row-sub", c.severity + " • " + c.status + " • " + c.symptoms));
        r.appendChild(col);
        compCard.appendChild(r);
      });
      hubContainer.appendChild(compCard);
    }

    else if (activeHub === "roles") {
      hubHeading.textContent = "Household Roles & Child Training";
      const grid = el("div", "grid-2");

      const charterCard = el("div", "card");
      charterCard.appendChild(el("h3", "", "Member Role Charters"));
      (snapshot.roleCharters || []).filter(ch => matches(ch.memberName + " " + ch.householdMission)).forEach(ch => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title", ch.memberName + " — " + (ch.roles || []).join(", ")));
        col.appendChild(el("div", "row-sub", ch.householdMission || "Household co-leader"));
        r.appendChild(col);
        charterCard.appendChild(r);
      });
      grid.appendChild(charterCard);

      const pbCard = el("div", "card");
      pbCard.appendChild(el("h3", "", "Pre-Birth Readiness Checklist"));
      (snapshot.preBirthChecklist || []).filter(p => matches(p.title + " " + p.phase)).forEach(p => {
        const r = el("div", "row");
        const col = el("div", "row-col");
        col.appendChild(el("div", "row-title" + (p.completed ? " done" : ""), p.title));
        col.appendChild(el("div", "row-sub", p.phase + (p.dueTarget ? " • " + p.dueTarget : "")));
        const btn = el("button", "btn btn-ghost btn-sm", p.completed ? "Done" : "Check Off");
        btn.onclick = async () => { await api("/api/roles/prebirth/toggle", "POST", { id: p.id }); await loadSnapshot(); };
        r.append(col, btn);
        pbCard.appendChild(r);
      });
      grid.appendChild(pbCard);
      hubContainer.appendChild(grid);
    }
  }

  document.getElementById("unlockBtn").onclick = unlock;
  pinInput.addEventListener("keydown", e => { if (e.key === "Enter") unlock(); });
  document.getElementById("refreshBtn").onclick = loadSnapshot;
  document.getElementById("lockBtn").onclick = () => {
    sessionToken = "";
    appShell.classList.remove("visible");
    lockScreen.style.display = "flex";
  };
  document.getElementById("themeBtn").onclick = () => {
    const cur = document.documentElement.getAttribute("data-theme");
    document.documentElement.setAttribute("data-theme", cur === "dark" ? "light" : "dark");
  };
  document.getElementById("exportMasterBtn").onclick = async () => {
    try {
      const res = await fetch("/api/export/csv?dataset=FULL_HOUSEHOLD_SUMMARY", {
        headers: { "Authorization": "Bearer " + sessionToken }
      });
      if (!res.ok) return;
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "FamilyOS_Household_Master.csv";
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch (_) {}
  };
  globalSearch.addEventListener("input", e => {
    searchQuery = (e.target.value || "").trim().toLowerCase();
    renderHub();
  });
  document.querySelectorAll(".nav-btn").forEach(btn => {
    btn.onclick = () => {
      document.querySelectorAll(".nav-btn").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      activeHub = btn.getAttribute("data-hub") || "dashboard";
      renderHub();
    };
  });
})();
</script>
</body>
</html>"""
  }
}

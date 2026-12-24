/*
 * Pantallas y acciones de la app: configuración inicial y las 4 pestañas (Hoy, Historial, Reporte,
 * Ajustes). Equivale a HorasExtraRoot.kt, HorasViewModel.kt y ui/screens de la app Android.
 * Los cálculos y textos están en core.js; las ventanas, ruedas y calendario, en components.js.
 */
(function () {
  "use strict";
  const C = HorasCore;
  const UI = HorasUI;
  const $ = (id) => document.getElementById(id);

  // --- Datos guardados (localStorage) ---
  // No cambies estos nombres ni el formato: ahí están los registros de quienes ya usan la app.
  //   horasExtra.config  = { onboarded, schedule: { "0".."6": { enabled, start, end } } }  (0 = domingo)
  //   horasExtra.records = { "2026-12-21": { entrada: "08:47", salida: "18:30", adicionales: 1 } }
  const STORAGE_CONFIG = "horasExtra.config";
  const STORAGE_RECORDS = "horasExtra.records";
  const STORAGE_REMINDER = "horasExtra.reminder"; // { enabled, delayMinutes, since }

  function read(key) {
    let raw = null;
    try {
      raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : null;
    } catch (e) {
      // Si algo dañó el texto guardado, se aparta una copia antes de que un guardado nuevo lo reemplace.
      if (raw) write(key + ".copia-danada", raw);
      return null;
    }
  }

  function write(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
      return true;
    } catch (e) {
      showToast("No se pudo guardar: el navegador bloqueó el almacenamiento");
      return false;
    }
  }

  function loadConfig() {
    const saved = read(STORAGE_CONFIG) || {};
    return Object.assign({ onboarded: false }, saved, {
      schedule: Object.assign(C.defaultSchedule(), saved.schedule)
    });
  }

  const loadRecords = () => read(STORAGE_RECORDS) || {};
  const loadReminder = () =>
    Object.assign({ enabled: false, delayMinutes: C.DEFAULT_DELAY, since: 0 }, read(STORAGE_REMINDER));

  const state = {
    config: loadConfig(),
    records: loadRecords(),
    reminder: loadReminder(),
    today: C.dateKey(new Date()),
    tab: "hoy",
    segment: 0,     // período de Historial y Reporte: 0 este mes, 1 mes anterior, 2 fechas
    range: null,
    scheduleDraft: null
  };

  /** Vuelve a leer todo, por si cambió el día o se marcó algo en otra pestaña del navegador. */
  function reload() {
    state.today = C.dateKey(new Date());
    state.config = loadConfig();
    state.records = loadRecords();
    state.reminder = loadReminder();
  }

  /** Lee, modifica y guarda el registro de un día. Devuelve el resultado, o null si no se pudo guardar. */
  function updateRecord(key, changes) {
    state.records = loadRecords();
    const updated = Object.assign({ entrada: null, salida: null, adicionales: 0 }, state.records[key], changes);
    state.records[key] = updated;
    const ok = write(STORAGE_RECORDS, state.records);
    if (!ok) state.records = loadRecords();
    render();
    return ok ? updated : null;
  }

  // --- Mensajes cortos abajo ---

  let toastTimer = null;
  function showToast(text) {
    const toast = $("toast");
    toast.textContent = text;
    toast.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toast.hidden = true; }, 4000);
  }

  // --- Marcar entrada, salida y hora adicional ---

  const nowHHMM = () => {
    const d = new Date();
    return C.pad2(d.getHours()) + ":" + C.pad2(d.getMinutes());
  };
  const yesterdayKey = () => C.addDays(state.today, -1);

  /** Jornada de ayer con entrada y sin salida (por ejemplo, un turno que cruza la medianoche). */
  function openYesterday() {
    const record = state.records[yesterdayKey()];
    return C.shouldNotify(record) ? record : null;
  }

  function markEntrada() {
    const saved = updateRecord(state.today, { entrada: nowHHMM() });
    if (saved) showToast("Entrada registrada: " + saved.entrada);
  }

  function markSalida(key, deAyer) {
    const saved = updateRecord(key, { salida: nowHHMM() });
    if (saved) showToast("Salida registrada: " + saved.salida + (deAyer ? " (jornada de ayer)" : ""));
  }

  function onMainClick() {
    reload();
    const record = state.records[state.today] || {};
    const yesterday = openYesterday();
    if (!record.entrada && yesterday) {
      const key = yesterdayKey();
      UI.confirmDialog("Tu jornada de ayer sigue abierta (entrada " + yesterday.entrada +
        "). ¿Marcar la salida ahora en esa jornada?", () => markSalida(key, true));
    } else if (!record.entrada) {
      markEntrada();
    } else if (record.salida) {
      const key = state.today;
      UI.confirmDialog("Ya marcaste salida a las " + record.salida + ". ¿Actualizar a la hora actual?",
        () => markSalida(key));
    } else {
      markSalida(state.today);
    }
  }

  function onAdicionalClick() {
    reload();
    const current = (state.records[state.today] || {}).adicionales || 0;
    const saved = updateRecord(state.today, { adicionales: current + 1 });
    if (saved) showToast("Hora adicional agregada (van " + saved.adicionales + " hoy)");
  }

  // --- Editar un día o agregar uno olvidado ---

  function openEdit(key, adding) {
    reload();
    const existing = state.records[key];
    const draft = Object.assign({ entrada: null, salida: null, adicionales: 0 }, existing);
    const day = state.config.schedule[C.weekday(key)];
    const habitual = (which) => (day && day.enabled ? day[which] : null);

    const field = (label, name, which) => UI.timeField(draft[name],
      () => ({ title: label, habitual: habitual(which), allowClear: true }),
      (value) => { draft[name] = value; });
    const extra = UI.el("input", {
      id: "edit-extra", class: "text-input", inputmode: "numeric", autocomplete: "off", value: String(draft.adicionales || 0),
      oninput: () => { extra.value = extra.value.replace(/\D/g, "").slice(0, 3); }
    });
    const title = (adding && !existing ? "Agregar " : "Editar ") + C.dateLabelCapitalized(key);

    const close = UI.openDialog([
      UI.el("h2", { class: "dialog-title" }, title),
      UI.el("span", { class: "field-label" }, "Entrada"), field("Entrada", "entrada", "start"),
      UI.el("span", { class: "field-label" }, "Salida"), field("Salida", "salida", "end"),
      UI.el("label", { class: "field-label", for: "edit-extra" }, "Horas adicionales"), extra,
      UI.el("div", { class: "dialog-actions" },
        UI.el("button", { class: "text-btn", onclick: () => close() }, "Cancelar"),
        UI.el("button", { class: "text-btn", onclick: () => {
          close();
          saveEdit(key, draft.entrada, draft.salida, parseInt(extra.value, 10) || 0);
        } }, "Guardar"))
    ], { className: "edit", label: title });
  }

  function saveEdit(key, entrada, salida, adicionales) {
    reload();
    const existed = !!state.records[key];
    if (!existed && !entrada && !salida && !adicionales) {
      showToast("No se agregó: el día quedó vacío");
      return;
    }
    if (updateRecord(key, { entrada: entrada || null, salida: salida || null, adicionales: adicionales })) {
      showToast(existed ? "Registro actualizado" : "Día agregado: " + C.dateLabel(key));
    }
  }

  function addDay() {
    reload();
    UI.openCalendar({
      title: "¿Qué día quieres agregar?", today: state.today, selected: yesterdayKey(),
      onPick: (key) => openEdit(key, true)
    });
  }

  // --- Período y reporte ---

  function period() {
    if (state.segment === 1) return C.previousMonth(state.today);
    if (state.segment === 2 && state.range) return state.range;
    return C.currentMonth(state.today);
  }

  function onSegment(index) {
    if (index !== 2) {
      state.segment = index;
      render();
      return;
    }
    UI.openCalendar({
      title: "Elige desde y hasta qué día", today: state.today, range: true,
      onPick: (from, to) => {
        state.range = C.rangePeriod(from, to);
        state.segment = 2;
        render();
      }
    });
  }

  /** Arma el Excel del período elegido, o avisa y devuelve null si no hay registros. */
  function buildReport() {
    reload();
    const p = period();
    if (!Object.keys(state.records).length) {
      showToast("Todavía no hay registros para descargar");
      return null;
    }
    if (!C.keysInPeriod(state.records, p).length) {
      showToast("No hay registros en " + C.periodLabel(p).toLowerCase());
      return null;
    }
    // null = celda vacía de verdad (igual que en Android).
    const rows = C.buildReportRows(state.records, state.config.schedule, p).map((r) => r.map((v) => v || null));
    const sheet = XLSX.utils.aoa_to_sheet(rows);
    sheet["!cols"] = C.COLUMN_WIDTHS.map((wch) => ({ wch }));
    const book = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(book, sheet, C.SHEET_NAME);
    return { book: book, name: C.reportFileName(state.today, p) };
  }

  function toFile(report) {
    const bytes = XLSX.write(report.book, { type: "array", bookType: "xlsx" });
    return new File([bytes], report.name, {
      type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    });
  }

  /** Abre el menú Compartir del teléfono. Devuelve false si el navegador no permite compartir archivos. */
  function shareFile(file, done) {
    if (!navigator.canShare || !navigator.canShare({ files: [file] })) return false;
    navigator.share({ files: [file] }).then(done, (error) => {
      if (error.name !== "AbortError") showToast("No se pudo preparar el Excel"); // AbortError = lo cerró sin elegir
    });
    return true;
  }

  function download() {
    const report = buildReport();
    if (!report) return;
    // iPhone con la app instalada: las descargas directas no son confiables; el menú trae "Guardar en Archivos".
    if (navigator.standalone && shareFile(toFile(report), () => showToast("Excel listo: " + report.name))) return;
    XLSX.writeFile(report.book, report.name);
    showToast("Excel descargado: " + report.name);
  }

  function share() {
    const report = buildReport();
    if (!report || shareFile(toFile(report))) return;
    XLSX.writeFile(report.book, report.name);
    showToast("Este navegador no permite compartir archivos. Lo descargué para que lo adjuntes.");
  }

  // --- Ajustes ---

  function saveSchedule(schedule, extra) {
    state.config = Object.assign(loadConfig(), extra, { schedule: schedule });
    // Con otro horario, los avisos se cuentan desde ahora (en Android también se reprograman).
    if (state.reminder.enabled) saveReminder({});
    return write(STORAGE_CONFIG, state.config);
  }

  function clearHistory() {
    UI.confirmDialog("Esto borrará todos los registros guardados. ¿Continuar?", () => {
      state.records = {};
      if (write(STORAGE_RECORDS, state.records)) showToast("Historial borrado");
      render();
    });
  }

  // --- Recordatorio de salida ---
  // Una web no puede despertar sola con la app cerrada (haría falta un servidor de avisos). Por eso
  // aquí se revisa cada 30 segundos mientras está abierta, y también al volver a abrirla.

  function saveReminder(changes) {
    state.reminder = Object.assign(loadReminder(), changes, { since: Date.now() });
    write(STORAGE_REMINDER, state.reminder);
  }

  function setReminder(enabled, delayMinutes) {
    saveReminder({ enabled: enabled, delayMinutes: delayMinutes });
    renderReminder();
  }

  function onReminderToggle() {
    const delay = state.reminder.delayMinutes;
    if (!$("reminder-enabled").checked) return setReminder(false, delay);
    // Sin Notification (Safari en iPhone sin instalar la app) igual sirve el mensaje dentro de la app.
    if (!("Notification" in window) || Notification.permission === "granted") return setReminder(true, delay);
    Notification.requestPermission().then((answer) => {
      setReminder(answer === "granted", delay);
      if (answer !== "granted") {
        showToast("Sin permiso de notificaciones no puedo avisarte. Puedes activarlo en los ajustes del teléfono.");
      }
    });
  }

  function checkReminder() {
    const r = state.reminder;
    if (!r.enabled || !C.dueReminder(new Date(), state.records, state.config.schedule, r.delayMinutes, r.since)) return;
    saveReminder({});
    const title = "¿Ya saliste?";
    const body = "Pasó tu hora de salida y aún no la marcas.";
    showToast(title + " " + body);
    if ("Notification" in window && Notification.permission === "granted" && "serviceWorker" in navigator) {
      navigator.serviceWorker.ready
        .then((reg) => reg.showNotification(title, { body: body, icon: "icons/icon-192.png", tag: "recordatorio-salida" }))
        .catch(() => {});
    }
  }

  // --- Dibujar las pantallas ---

  function setSigned(id, minutes, text) {
    const node = $(id);
    node.textContent = text === undefined ? C.formatSignedDuration(minutes) : text;
    node.classList.toggle("is-positive", minutes > 0);
    node.classList.toggle("is-negative", minutes < 0);
  }

  function renderToday() {
    const today = state.today;
    const schedule = state.config.schedule;
    const record = state.records[today] || {};
    const yesterday = record.entrada ? null : openYesterday();
    const now = new Date();
    const nowMinutes = now.getHours() * 60 + now.getMinutes();
    // Turno abierto desde ayer: el anillo muestra esa jornada (la hora actual es "del día siguiente").
    const p = yesterday
      ? C.todayProgress(yesterday, yesterdayKey(), schedule, nowMinutes + C.MINUTES_PER_DAY)
      : C.todayProgress(record, today, schedule, nowMinutes);

    let top = "Desde " + record.entrada;
    let bottom = "faltan " + p.minutesToEnd + " min para tu salida";
    if (yesterday) {
      top = "Desde ayer " + yesterday.entrada;
      bottom = "tu jornada de ayer sigue abierta";
    } else if (p.state === "NotStarted") {
      top = "Sin marcar entrada";
      bottom = "toca Marcar entrada";
    } else if (p.state === "Done") {
      top = record.entrada + " – " + record.salida;
      bottom = "jornada completada";
    } else if (p.state === "Overtime") {
      bottom = "llevas " + C.formatSignedDuration(p.overtimeMinutes) + " extra";
    } else if (p.minutesToEnd === null) {
      bottom = "llegó tu hora de salida";
    }

    const day = schedule[C.weekday(today)];
    $("today-date").textContent = C.dateLabelCapitalized(today) + " · " +
      (day && day.enabled ? day.start + "–" + day.end : "día libre");
    const worked = Math.floor(p.workedMinutes / 60) + ":" + C.pad2(p.workedMinutes % 60);
    $("ring-top").textContent = top;
    $("ring-worked").textContent = worked;
    $("ring-bottom").textContent = bottom;
    $("ring").setAttribute("aria-label", "Jornada: " + worked + " trabajadas. " + bottom);
    UI.drawRing($("ring-canvas"), p.fraction);

    setSigned("stat-diff", C.diffMinutes(record, today, schedule));
    $("stat-extra").textContent = C.formatSignedDuration(C.additionalMinutes(record));
    const total = C.totalDeltaMinutes(record, today, schedule);
    setSigned("stat-total", total);
    if (!total) $("stat-total").classList.add("is-positive"); // en 0, "Hoy" también va en naranja

    const [label, icon] = yesterday ? ["Cerrar jornada de ayer", "out"]
      : !record.entrada ? ["Marcar entrada", "in"]
        : record.salida ? ["Salida marcada", "check"]
          : ["Marcar salida", "out"];
    $("btn-main-label").textContent = label;
    $("btn-main-icon").setAttribute("href", "#i-" + icon);
  }

  function renderHistory() {
    const p = period();
    const schedule = state.config.schedule;
    $("history-period").textContent = C.capitalize(C.periodLabel(p));
    setSigned("history-total", C.reportTotals(state.records, schedule, p).totalMinutes);

    const rows = C.keysInPeriod(state.records, p).reverse().map((key) => {
      const record = state.records[key];
      const total = C.totalDeltaMinutes(record, key, schedule);
      const crossed = C.crossedMidnight(record);
      return UI.el("button", { class: "history-row raised" + (crossed ? " history-row--midnight" : ""), onclick: () => openEdit(key) },
        UI.el("span", {},
          UI.el("span", { class: "history-date" }, C.dateLabelCapitalized(key)),
          UI.el("span", { class: "history-detail" }, C.historyDetail(record) + (crossed ? " · cruzó medianoche" : ""))),
        UI.el("span", { class: "history-value" + (total > 0 ? " is-positive" : total < 0 ? " is-negative" : "") },
          C.formatSignedDuration(total)));
    });
    $("history-list").replaceChildren(...(rows.length
      ? rows : [UI.el("p", { class: "history-empty" }, "No hay registros en este período.")]));
  }

  function renderReport() {
    const p = period();
    const t = C.reportTotals(state.records, state.config.schedule, p);
    $("report-period").textContent = "Total a pagar · " + C.periodLabel(p);
    $("report-total").textContent = C.formatSignedDuration(t.totalMinutes);
    setSigned("report-diff", t.diffMinutes);
    $("report-extra").textContent = C.formatSignedDuration(t.additionalMinutes);
    $("report-days").textContent = String(t.days);
    $("report-file").textContent = "El archivo se llamará " + C.reportFileName(state.today, p);
  }

  function renderSegments() {
    document.querySelectorAll("[data-segments]").forEach((box) => {
      box.replaceChildren(...["Este mes", "Mes anterior", "Fechas…"].map((label, i) =>
        UI.el("button", { "aria-pressed": String(i === state.segment), onclick: () => onSegment(i) }, label)));
    });
  }

  function renderReminder() {
    const r = state.reminder;
    $("reminder-enabled").checked = r.enabled;
    $("reminder-options").hidden = !r.enabled;
    $("reminder-options").replaceChildren(...C.DELAY_OPTIONS.map((minutes) => {
      const on = minutes === r.delayMinutes;
      return UI.el("button", { class: "pill" + (on ? " pill--on" : ""), "aria-pressed": String(on), onclick: () => setReminder(true, minutes) },
        C.delayLabel(minutes));
    }));
  }

  /** Actualiza la pestaña visible. El horario de Ajustes no se toca, para no perder lo que se está editando. */
  function render() {
    if (!state.config.onboarded) return;
    if (state.tab === "hoy") renderToday();
    if (state.tab === "historial") renderHistory();
    if (state.tab === "reporte") renderReport();
    if (state.tab === "ajustes") renderReminder();
    if (state.tab === "historial" || state.tab === "reporte") renderSegments();
  }

  function showView(name) {
    document.querySelectorAll(".view").forEach((view) => { view.hidden = view.id !== "view-" + name; });
    $("navbar").hidden = name === "onboarding";
    window.scrollTo(0, 0);
  }

  function showTab(tab) {
    state.tab = tab;
    if (tab === "ajustes") state.scheduleDraft = UI.scheduleEditor($("settings-schedule"), state.config.schedule);
    document.querySelectorAll("[data-tab]").forEach((button) => {
      if (button.dataset.tab === tab) button.setAttribute("aria-current", "page");
      else button.removeAttribute("aria-current");
    });
    showView(tab);
    render();
  }

  // El botón o gesto Atrás desde otra pestaña vuelve a Hoy, como en Android. Para eso, al salir de Hoy
  // se agrega un paso al historial del navegador.
  let pushed = false;
  function selectTab(tab) {
    if (tab === state.tab) return;
    showTab(tab);
    if (tab === "hoy" && pushed) {
      pushed = false;
      history.back();
    } else if (tab !== "hoy" && !pushed) {
      history.pushState({ horas: true }, "");
      pushed = true;
    }
  }

  function onPopState() {
    if (!pushed) return;
    if (UI.closeTopDialog()) { // con una ventana abierta, Atrás solo cierra la ventana
      history.pushState({ horas: true }, "");
      return;
    }
    pushed = false;
    showTab("hoy");
  }

  function finishOnboarding() {
    if (saveSchedule(state.scheduleDraft, { onboarded: true })) showTab("hoy");
  }

  function refresh() {
    if (document.hidden) return;
    reload();
    render();
    checkReminder();
  }

  function bindEvents() {
    $("btn-finish-onboarding").addEventListener("click", finishOnboarding);
    $("btn-main").addEventListener("click", onMainClick);
    $("btn-adicional").addEventListener("click", onAdicionalClick);
    $("btn-share").addEventListener("click", share);
    $("btn-save-settings").addEventListener("click", () => {
      if (saveSchedule(state.scheduleDraft)) showToast("Configuración guardada");
      state.scheduleDraft = UI.scheduleEditor($("settings-schedule"), state.config.schedule);
    });
    $("btn-clear-history").addEventListener("click", clearHistory);
    $("reminder-enabled").addEventListener("change", onReminderToggle);
    document.querySelectorAll("[data-action='add-day']").forEach((b) => b.addEventListener("click", addDay));
    document.querySelectorAll("[data-action='download']").forEach((b) => b.addEventListener("click", download));
    document.querySelectorAll("[data-tab]").forEach((b) => b.addEventListener("click", () => selectTab(b.dataset.tab)));

    window.addEventListener("popstate", onPopState);
    document.addEventListener("visibilitychange", refresh);
    window.addEventListener("pageshow", refresh);
    window.addEventListener("storage", refresh);
    setInterval(() => { // el anillo avanza solo, y el aviso se revisa aunque la ventana esté de fondo
      reload();
      if (state.tab === "hoy") render();
      checkReminder();
    }, 30000);
  }

  function init() {
    bindEvents();
    if (state.config.onboarded) {
      showTab("hoy");
      checkReminder();
    } else {
      state.scheduleDraft = UI.scheduleEditor($("onboarding-schedule"), state.config.schedule);
      showView("onboarding");
    }
    if ("serviceWorker" in navigator) navigator.serviceWorker.register("sw.js").catch(() => {});
  }

  init();
})();

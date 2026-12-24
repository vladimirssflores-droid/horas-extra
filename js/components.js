/*
 * Piezas de la interfaz que se reutilizan: ventanas, anillo, editor de horario, calendario y
 * selector de hora con ruedas. Equivale a android/app/.../ui/components.
 */
const HorasUI = (function () {
  "use strict";
  const C = HorasCore;

  /** Crea un elemento: el("button", { class: "pill", onclick: fn }, "texto", otroElemento). */
  function el(tag, props, ...children) {
    const node = document.createElement(tag);
    Object.entries(props || {}).forEach(([name, value]) => {
      if (value === null || value === undefined || value === false) return;
      if (name.startsWith("on")) node.addEventListener(name.slice(2), value);
      else node.setAttribute(name, value === true ? "" : value);
    });
    node.append(...children.filter((c) => c !== null && c !== undefined));
    return node;
  }

  function icon(name) {
    const span = document.createElement("span");
    span.innerHTML = '<svg class="icon" aria-hidden="true"><use href="#i-' + name + '"/></svg>';
    return span.firstChild;
  }

  // --- Ventanas ---

  const openDialogs = [];

  /** Abre una ventana sobre la pantalla y devuelve la función que la cierra. Tocar afuera también cierra. */
  function openDialog(content, options) {
    const opts = options || {};
    const dialog = el("dialog", { class: opts.className, "aria-label": opts.label, tabindex: "-1" }, ...content);
    function close() {
      if (!dialog.isConnected) return;
      openDialogs.splice(openDialogs.indexOf(close), 1);
      if (dialog.open) dialog.close();
      dialog.remove();
      document.body.classList.toggle("is-locked", openDialogs.length > 0);
    }
    dialog.addEventListener("cancel", (e) => { e.preventDefault(); close(); }); // tecla Esc
    // Solo cierra si el toque empezó y terminó en el fondo (no al arrastrar desde adentro).
    let downOnBackdrop = false;
    dialog.addEventListener("pointerdown", (e) => { downOnBackdrop = isBackdrop(e); });
    dialog.addEventListener("click", (e) => { if (downOnBackdrop && isBackdrop(e)) close(); });
    function isBackdrop(e) {
      if (e.target !== dialog) return false;
      const r = dialog.getBoundingClientRect();
      return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    }
    document.body.append(dialog);
    document.body.classList.add("is-locked");
    openDialogs.push(close);
    dialog.showModal();
    dialog.focus(); // sin esto, el primer botón aparece marcado al abrir
    return close;
  }

  /** Cierra la ventana de más arriba. Devuelve false si no había ninguna. */
  function closeTopDialog() {
    if (!openDialogs.length) return false;
    openDialogs[openDialogs.length - 1]();
    return true;
  }

  function confirmDialog(text, onAccept) {
    const close = openDialog([
      el("p", { class: "dialog-text" }, text),
      el("div", { class: "dialog-actions" },
        el("button", { class: "text-btn", onclick: () => close() }, "Cancelar"),
        el("button", { class: "text-btn", onclick: () => { close(); onAccept(); } }, "Aceptar"))
    ], { label: "Confirmar" });
  }

  // --- Anillo de la jornada (WorkdayRing) ---

  function drawRing(canvas, fraction) {
    const ctx = canvas.getContext && canvas.getContext("2d");
    if (!ctx) return;
    const size = 280; // el arco va a 30 px del borde, para que el brillo no se corte
    const scale = window.devicePixelRatio || 1;
    canvas.width = canvas.height = size * scale;
    ctx.scale(scale, scale);
    const center = size / 2;
    const radius = 110;
    const start = -Math.PI / 2;
    const arc = (end, width, color, cap) => {
      ctx.beginPath();
      ctx.arc(center, center, radius, start, end);
      ctx.lineWidth = width;
      ctx.lineCap = cap;
      ctx.strokeStyle = color;
      ctx.stroke();
    };
    arc(start + Math.PI * 2, 12, "#2A2C31", "butt");
    if (fraction <= 0) return;
    const end = start + Math.PI * 2 * Math.min(1, fraction);
    // Brillo: el mismo arco varias veces, más ancho y transparente.
    for (let i = 3; i >= 1; i--) arc(end, 12 + i * 7, "rgba(255,122,69,0.10)", "round");
    const gradient = ctx.createConicGradient
      ? ctx.createConicGradient(start, center, center)
      : ctx.createLinearGradient(0, 0, 0, size); // Safari anterior a 16.1
    gradient.addColorStop(0, "#FFB347");
    gradient.addColorStop(0.5, "#FF5A36");
    gradient.addColorStop(1, "#FFB347");
    arc(end, 12, gradient, "round");
  }

  // --- Selector de hora con ruedas (TimeField.kt) ---

  const ROW = 52;
  const VISIBLE = 5;
  const HALF = 2; // filas sobre la del medio

  /** Una rueda: repite sus valores muchas veces para girar sin topes. */
  function createWheel(count, initial, label, format, onChange) {
    const laps = Math.ceil(720 / count);
    const middle = count * Math.floor(laps / 2);
    const rows = [];
    for (let i = 0; i < count * laps; i++) rows.push(el("div", { "aria-hidden": "true" }, format(i % count)));
    const node = el("div", {
      class: "wheel", tabindex: "0", role: "spinbutton", "aria-label": label,
      "aria-valuemin": "0", "aria-valuemax": String(count - 1)
    }, ...rows);

    let center = middle + initial;
    let goal = null; // fila hacia la que gira por un toque o un atajo
    let idle = null;

    function paint(next) {
      for (let i = center - 1; i <= center + 1; i++) if (rows[i]) rows[i].className = "";
      center = next;
      if (rows[center - 1]) rows[center - 1].className = "is-near";
      if (rows[center + 1]) rows[center + 1].className = "is-near";
      rows[center].className = "is-center";
      node.setAttribute("aria-valuenow", String(center % count));
      node.setAttribute("aria-valuetext", format(center % count));
    }

    function clampRow(row) { return Math.min(rows.length - 1 - HALF, Math.max(HALF, row)); }

    function onScroll() {
      const row = clampRow(Math.round(node.scrollTop / ROW) + HALF);
      if (row !== center) { paint(row); onChange(); }
      clearTimeout(idle);
      idle = setTimeout(settle, 140);
    }

    // Al detenerse vuelve a la vuelta del medio (mismo valor), así nunca se acaba la lista.
    function settle() {
      goal = null;
      const home = middle + (center % count);
      if (Math.abs(center - home) >= count * 3) {
        paint(home);
        node.scrollTop = (home - HALF) * ROW;
      }
      onChange();
    }

    function animateToRow(row) {
      goal = clampRow(row);
      const calm = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;
      node.scrollTo({ top: (goal - HALF) * ROW, behavior: calm ? "auto" : "smooth" });
      onChange();
    }

    node.addEventListener("scroll", onScroll, { passive: true });
    ["pointerdown", "wheel"].forEach((type) =>
      node.addEventListener(type, () => { goal = null; }, { passive: true }));
    node.addEventListener("click", (e) => {
      const row = rows.indexOf(e.target);
      if (row >= 0) animateToRow(row);
    });
    node.addEventListener("keydown", (e) => {
      const step = { ArrowUp: -1, ArrowDown: 1, PageUp: -HALF, PageDown: HALF }[e.key];
      if (!step) return;
      e.preventDefault();
      animateToRow((goal === null ? center : goal) + step);
    });
    paint(center);

    return {
      node,
      /** Valor elegido; si la rueda va girando por un atajo, el valor al que va a llegar. */
      value: () => (goal === null ? center : goal) % count,
      place: () => { node.scrollTop = (center - HALF) * ROW; },
      animateTo: (value) => animateToRow(C.nearestIndex(goal === null ? center : goal, count, value))
    };
  }

  /**
   * Hoja que sube desde abajo para elegir una hora.
   * opts: title, value ("HH:mm" o null), habitual, allowClear, hint(minutos) y onPick("HH:mm" o null).
   */
  function openTimeSheet(opts) {
    const now = new Date();
    const saved = C.timeToMinutes(opts.value);
    const initial = saved === null ? now.getHours() * 60 + now.getMinutes() : saved;
    const habitual = C.timeToMinutes(opts.habitual);
    const step = C.minuteStep(initial, habitual);

    const hours = createWheel(24, Math.floor(initial / 60), "Hora", C.pad2, refresh);
    const minutes = createWheel(60 / step, (initial % 60) / step, "Minutos", (i) => C.pad2(i * step), refresh);
    const total = () => hours.value() * 60 + minutes.value() * step;

    function moveTo(target) {
      const t = C.wrap(target);
      hours.animateTo(Math.floor(t / 60));
      minutes.animateTo(Math.floor((t % 60) / step));
    }

    const hint = opts.hint ? el("p", { class: "muted small" }) : null;
    const accept = el("button", {
      class: "neon-btn neon-btn--56",
      onclick: () => { const chosen = C.minutesToHHMM(total()); close(); opts.onPick(chosen); }
    });
    function refresh() {
      if (hint) hint.textContent = opts.hint(total());
      accept.textContent = "Aceptar · " + C.minutesToHHMM(total());
    }
    refresh();

    const shortcut = (text, target) => el("button", { class: "pill", onclick: () => moveTo(target()) }, text);
    const close = openDialog([
      el("div", { class: "sheet-handle" }),
      el("div", { class: "sheet-head" },
        el("h2", { class: "sheet-title" }, opts.title),
        opts.allowClear
          ? el("button", { class: "text-btn", onclick: () => { close(); opts.onPick(null); } }, "Quitar hora")
          : null),
      hint,
      el("div", { class: "wheels inset" },
        el("div", { class: "wheels-band" }),
        hours.node, el("span", { class: "wheels-colon", "aria-hidden": "true" }, ":"), minutes.node),
      el("p", { class: "muted tiny sheet-hint" }, "Desliza o toca una fila para moverte"),
      el("div", { class: "shortcuts" },
        habitual !== null ? shortcut("Habitual " + C.minutesToHHMM(habitual), () => habitual) : null,
        shortcut("−15 min", () => total() - 15),
        shortcut("+15 min", () => total() + 15)),
      el("div", { class: "sheet-actions" },
        el("button", { class: "pill", onclick: () => close() }, "Cancelar"),
        accept)
    ], { className: "sheet", label: opts.title });
    hours.place();
    minutes.place();
  }

  /** Botón que muestra "HH:mm" (o "--:--") y abre la hoja con las ruedas. opts() entrega sus opciones. */
  function timeField(value, opts, onChange) {
    let current = value || null;
    const button = el("button", { type: "button", class: "time-field inset" }, current || "--:--");
    button.addEventListener("click", () => {
      openTimeSheet(Object.assign({
        value: current,
        onPick: (picked) => {
          current = picked;
          button.textContent = picked || "--:--";
          onChange(picked);
        }
      }, opts()));
    });
    return button;
  }

  // --- Horario por día (ScheduleEditor.kt) ---

  function workdayHint(other, start, end) {
    return start === null || end === null ? "" : "Jornada " + other + ": " + C.lengthLabel(C.lengthBetween(start, end));
  }

  /** Dibuja los 7 días en container y devuelve el borrador que se va editando. */
  function scheduleEditor(container, schedule) {
    const draft = {};
    const card = el("section", { class: "schedule raised" }, el("p", { class: "muted small schedule-title" }, "Horario por día"));
    C.DAYS.forEach((d) => {
      const entry = draft[d.key] = Object.assign({}, schedule[d.key]);
      const day = d.label.toLowerCase();
      const start = timeField(entry.start, () => ({
        title: "Entrada del " + day, habitual: C.DEFAULT_START,
        hint: (m) => workdayHint("hasta " + entry.end, m, C.timeToMinutes(entry.end))
      }), (v) => { entry.start = v; });
      const end = timeField(entry.end, () => ({
        title: "Salida del " + day, habitual: C.DEFAULT_END,
        hint: (m) => workdayHint("desde " + entry.start, C.timeToMinutes(entry.start), m)
      }), (v) => { entry.end = v; });
      const toggle = el("input", { type: "checkbox", role: "switch", "aria-label": "Trabajo el " + day });
      const row = el("div", { class: "schedule-row" },
        el("span", { class: "schedule-day", "aria-hidden": "true" }, d.label.slice(0, 3)),
        el("label", { class: "switch" }, toggle, el("span", { class: "switch-track" })),
        start, end);
      const sync = () => {
        row.classList.toggle("is-off", !entry.enabled);
        start.disabled = end.disabled = !entry.enabled;
      };
      toggle.checked = !!entry.enabled;
      toggle.addEventListener("change", () => { entry.enabled = toggle.checked; sync(); });
      sync();
      card.append(row);
    });
    container.replaceChildren(card);
    return draft;
  }

  // --- Calendario (DatePickers.kt) ---

  /**
   * Calendario para elegir un día (range = false) o un rango (range = true), solo hasta hoy.
   * onPick recibe (día) o (desde, hasta).
   */
  function openCalendar(opts) {
    const today = opts.today;
    let from = opts.selected || null;
    let to = null;
    let month = (from || today).slice(0, 7);

    const headline = el("p", { class: "calendar-headline" + (opts.range ? " calendar-headline--range" : "") });
    const monthName = el("span", { "aria-live": "polite" });
    const prev = el("button", { "aria-label": "Mes anterior", onclick: () => { month = C.addMonths(month, -1); render(); } }, icon("prev"));
    const next = el("button", { "aria-label": "Mes siguiente", onclick: () => { month = C.addMonths(month, 1); render(); } }, icon("next"));
    const grid = el("div", { class: "calendar-grid" });
    const accept = el("button", {
      class: "text-btn",
      onclick: () => { close(); opts.range ? opts.onPick(from, to || from) : opts.onPick(from); }
    }, opts.range ? "Aceptar" : "Siguiente");

    function choose(key) {
      if (!opts.range || !from || to || key < from) { from = key; to = null; } else { to = key; }
      render();
      const again = grid.querySelector('[data-key="' + key + '"]');
      if (again) again.focus({ preventScroll: true });
    }

    function render() {
      headline.textContent = opts.range
        ? (from ? C.shortDate(from) : "Desde") + " – " + (to ? C.shortDate(to) : "Hasta")
        : C.shortDate(from);
      monthName.textContent = C.capitalize(C.monthLabel(month));
      next.disabled = month >= today.slice(0, 7);
      accept.disabled = !from;
      const cells = ["L", "M", "X", "J", "V", "S", "D"].map((d) => el("span", { "aria-hidden": "true" }, d));
      const lead = (C.weekday(month + "-01") + 6) % 7; // la semana parte en lunes
      for (let i = 0; i < lead; i++) cells.push(el("span"));
      for (let day = 1; day <= C.daysInMonth(month); day++) {
        const key = month + "-" + C.pad2(day);
        const selected = key === from || key === to;
        const inRange = from && to && key >= from && key <= to && from !== to;
        cells.push(el("button", {
          "data-key": key,
          class: [key === today && "is-today", selected && "is-selected", inRange && "in-range"].filter(Boolean).join(" "),
          "aria-label": C.dateLabel(key), "aria-pressed": String(selected),
          disabled: key > today, onclick: () => choose(key)
        }, String(day)));
      }
      grid.replaceChildren(...cells);
    }
    render();

    const close = openDialog([
      el("p", { class: "calendar-title" }, opts.title),
      headline,
      el("div", { class: "calendar-nav" }, prev, monthName, next),
      grid,
      el("div", { class: "dialog-actions" },
        el("button", { class: "text-btn", onclick: () => close() }, "Cancelar"),
        accept)
    ], { label: opts.title });
  }

  return { el, openDialog, closeTopDialog, confirmDialog, drawRing, timeField, scheduleEditor, openCalendar };
})();

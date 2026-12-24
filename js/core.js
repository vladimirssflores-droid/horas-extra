/*
 * Lógica de la app, sin pantalla: cálculos, textos, períodos y reporte.
 * Es la traducción a JavaScript del módulo android/core (Kotlin). Las dos versiones tienen que dar
 * siempre los mismos números: si cambias algo aquí, cámbialo también allá (y al revés).
 *
 * Las fechas se manejan como texto "aaaa-mm-dd" y las horas como "HH:mm", igual que se guardan.
 * Pruebas: node --test
 */
(function (root, factory) {
  if (typeof module === "object" && module.exports) module.exports = factory();
  else root.HorasCore = factory();
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const MINUTES_PER_DAY = 24 * 60;
  const DEFAULT_START = "09:00";
  const DEFAULT_END = "18:00";

  // key = Date.getDay(): 0 domingo … 6 sábado (así está guardado el horario en localStorage).
  const DAYS = [
    { key: 1, label: "Lunes" },
    { key: 2, label: "Martes" },
    { key: 3, label: "Miércoles" },
    { key: 4, label: "Jueves" },
    { key: 5, label: "Viernes" },
    { key: 6, label: "Sábado" },
    { key: 0, label: "Domingo" }
  ];
  const DAY_NAMES = ["domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado"];
  const MONTH_NAMES = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto",
    "septiembre", "octubre", "noviembre", "diciembre"];
  const MONTH_SHORT = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sept", "oct", "nov", "dic"];

  const pad2 = (n) => String(n).padStart(2, "0");
  const capitalize = (text) => text.charAt(0).toUpperCase() + text.slice(1);

  // --- Fechas ("aaaa-mm-dd") ---

  function parts(key) {
    const p = key.split("-").map(Number);
    return { year: p[0], month: p[1], day: p[2] };
  }

  /** Date local -> "2026-12-21". */
  function dateKey(date) {
    return date.getFullYear() + "-" + pad2(date.getMonth() + 1) + "-" + pad2(date.getDate());
  }

  /** Suma días usando UTC, para que el cambio de hora no afecte. */
  function addDays(key, days) {
    const p = parts(key);
    return new Date(Date.UTC(p.year, p.month - 1, p.day + days)).toISOString().slice(0, 10);
  }

  function weekday(key) {
    const p = parts(key);
    return new Date(Date.UTC(p.year, p.month - 1, p.day)).getUTCDay();
  }

  /** Suma meses a "aaaa-mm". */
  function addMonths(month, n) {
    const p = parts(month + "-01");
    return new Date(Date.UTC(p.year, p.month - 1 + n, 1)).toISOString().slice(0, 7);
  }

  function daysInMonth(month) {
    const p = parts(month + "-01");
    return new Date(Date.UTC(p.year, p.month, 0)).getUTCDate();
  }

  // --- Horario ---

  function defaultSchedule() {
    const schedule = {};
    DAYS.forEach((d) => {
      schedule[d.key] = { enabled: d.key >= 1 && d.key <= 5, start: DEFAULT_START, end: DEFAULT_END };
    });
    return schedule;
  }

  // --- Cálculos de la jornada (HorasCalc.kt) ---

  /** "HH:mm" -> minutos desde medianoche. Vacío o null -> null. */
  function timeToMinutes(t) {
    const m = /^\s*(\d{1,2}):(\d{1,2})/.exec(t || "");
    return m ? Number(m[1]) * 60 + Number(m[2]) : null;
  }

  /** Minutos de salida programada para la fecha, o null si ese día no se trabaja. */
  function scheduledEndMinutes(key, schedule) {
    const day = schedule[weekday(key)];
    return day && day.enabled ? timeToMinutes(day.end) : null;
  }

  /** Minutos entre entrada y salida. Si la salida es "menor", se asume que cruzó la medianoche. */
  function workedMinutes(record) {
    const start = timeToMinutes(record && record.entrada);
    const end = timeToMinutes(record && record.salida);
    if (start === null || end === null) return 0;
    return end < start ? end - start + MINUTES_PER_DAY : end - start;
  }

  function crossedMidnight(record) {
    const start = timeToMinutes(record && record.entrada);
    const end = timeToMinutes(record && record.salida);
    return start !== null && end !== null && end < start;
  }

  function additionalMinutes(record) {
    return ((record && record.adicionales) || 0) * 60;
  }

  /**
   * Diferencia = salida marcada - salida programada (la entrada no influye). En un día libre cuenta
   * toda la jornada. Si la salida es anterior a la entrada, se cuenta como del día siguiente.
   */
  function diffMinutes(record, key, schedule) {
    const entrada = timeToMinutes(record && record.entrada);
    const salida = timeToMinutes(record && record.salida);
    if (entrada === null || salida === null) return null;
    const scheduledEnd = scheduledEndMinutes(key, schedule);
    if (scheduledEnd === null) return workedMinutes(record);
    return (salida < entrada ? salida + MINUTES_PER_DAY : salida) - scheduledEnd;
  }

  /** Diferencia + horas adicionales (null si falta entrada o salida). */
  function totalDeltaMinutes(record, key, schedule) {
    const diff = diffMinutes(record, key, schedule);
    return diff === null ? null : diff + additionalMinutes(record);
  }

  // --- Textos (Formatters.kt) ---

  /** 65 -> "+1h 05m", -30 -> "-0h 30m", 0 o null -> "0h 00m". */
  function formatSignedDuration(totalMinutes) {
    const minutes = totalMinutes || 0;
    const sign = minutes > 0 ? "+" : minutes < 0 ? "-" : "";
    const abs = Math.abs(minutes);
    return sign + Math.floor(abs / 60) + "h " + pad2(abs % 60) + "m";
  }

  const minutesToHHMM = (m) => pad2(Math.floor(m / 60)) + ":" + pad2(m % 60);

  /** "lunes, 21 de diciembre". */
  function dateLabel(key) {
    const p = parts(key);
    return DAY_NAMES[weekday(key)] + ", " + p.day + " de " + MONTH_NAMES[p.month - 1];
  }

  /** "Lunes, 21 de diciembre". */
  const dateLabelCapitalized = (key) => capitalize(dateLabel(key));

  /** "lunes, 21 de diciembre de 2026" (columna Día del reporte). */
  const reportDate = (key) => dateLabel(key) + " de " + parts(key).year;

  /** "21 dic 2026". */
  function shortDate(key) {
    const p = parts(key);
    return p.day + " " + MONTH_SHORT[p.month - 1] + " " + p.year;
  }

  /** "08:30 - 18:15 · +2h adicionales" (detalle de cada día en el historial). */
  function historyDetail(record) {
    const n = record.adicionales || 0;
    const range = (record.entrada || "--:--") + " - " + (record.salida || "--:--");
    return range + (n !== 0 ? " · +" + n + "h adicional" + (n > 1 ? "es" : "") : "");
  }

  // --- Anillo de la pestaña Hoy (TodayProgress.kt) ---

  const DAY_OFF_REFERENCE = 8 * 60; // día libre: el anillo se llena con 8 horas
  const clamp01 = (x) => Math.min(1, Math.max(0, x));

  /**
   * Avance de la jornada. nowMinutes = minutos desde la medianoche de key (puede pasar de 1440 si ya
   * es el día siguiente). state: "NotStarted", "Working", "Overtime" o "Done".
   */
  function todayProgress(record, key, schedule, nowMinutes) {
    const entrada = timeToMinutes(record && record.entrada);
    if (entrada === null) {
      return { fraction: 0, workedMinutes: 0, minutesToEnd: null, overtimeMinutes: 0, state: "NotStarted" };
    }
    let salida = timeToMinutes(record.salida);
    if (salida !== null && salida < entrada) salida += MINUTES_PER_DAY;
    const end = salida !== null ? salida : Math.max(nowMinutes, entrada);
    const worked = end - entrada;
    const scheduledEnd = scheduledEndMinutes(key, schedule);

    if (scheduledEnd === null) {
      return {
        fraction: clamp01(worked / DAY_OFF_REFERENCE), workedMinutes: worked, minutesToEnd: null,
        overtimeMinutes: worked, state: salida !== null ? "Done" : "Overtime"
      };
    }
    const overtime = Math.max(0, end - scheduledEnd);
    return {
      fraction: clamp01(worked / Math.max(1, scheduledEnd - entrada)),
      workedMinutes: worked,
      minutesToEnd: scheduledEnd > end ? scheduledEnd - end : null,
      overtimeMinutes: overtime,
      state: salida !== null ? "Done" : overtime > 0 ? "Overtime" : "Working"
    };
  }

  // --- Períodos (ReportPeriod.kt): {type:"all"}, {type:"month", month} o {type:"range", from, to} ---

  const allPeriod = () => ({ type: "all" });
  const monthPeriod = (month) => ({ type: "month", month: month });
  const currentMonth = (today) => monthPeriod(today.slice(0, 7));
  const previousMonth = (today) => monthPeriod(addMonths(today.slice(0, 7), -1));

  /** Rango de fechas, ambos extremos incluidos (el orden no importa). */
  const rangePeriod = (a, b) => ({ type: "range", from: a < b ? a : b, to: a < b ? b : a });

  function periodContains(period, key) {
    if (period.type === "month") return key.slice(0, 7) === period.month;
    if (period.type === "range") return key >= period.from && key <= period.to;
    return true;
  }

  /** "2026-12" -> "diciembre 2026". */
  function monthLabel(month) {
    const p = parts(month + "-01");
    return MONTH_NAMES[p.month - 1] + " " + p.year;
  }

  function periodLabel(period) {
    if (period.type === "month") return monthLabel(period.month);
    if (period.type === "range") return shortDate(period.from) + " al " + shortDate(period.to);
    return "Todo el historial";
  }

  // --- Reporte (Report.kt) ---

  const SHEET_NAME = "Horas extra";
  const REPORT_HEADER = ["Día", "Entrada", "Salida", "Salida programada", "Diferencia", "Horas adicionales", "Total horas"];
  const COLUMN_WIDTHS = [20, 9, 9, 16, 12, 16, 12];

  function reportFileName(today, period) {
    if (period.type === "month") return "horas-extra-" + period.month + ".xlsx";
    if (period.type === "range") return "horas-extra-" + period.from + "_a_" + period.to + ".xlsx";
    return "horas-extra-" + today + ".xlsx";
  }

  /** Fechas con registro dentro del período, de la más antigua a la más nueva. */
  const keysInPeriod = (records, period) =>
    Object.keys(records).filter((key) => periodContains(period, key)).sort();

  /** Totales de un período, en minutos (lo mismo que la fila TOTAL A PAGAR). */
  function reportTotals(records, schedule, period) {
    const keys = keysInPeriod(records, period);
    let diff = 0;
    let additional = 0;
    keys.forEach((key) => {
      diff += diffMinutes(records[key], key, schedule) || 0;
      additional += additionalMinutes(records[key]);
    });
    return { diffMinutes: diff, additionalMinutes: additional, totalMinutes: diff + additional, days: keys.length };
  }

  function buildReportRows(records, schedule, period) {
    const rows = [REPORT_HEADER.slice()];
    keysInPeriod(records, period).forEach((key) => {
      const record = records[key];
      const scheduledEnd = scheduledEndMinutes(key, schedule);
      const diff = diffMinutes(record, key, schedule);
      const total = totalDeltaMinutes(record, key, schedule);
      rows.push([
        reportDate(key),
        record.entrada || "",
        record.salida || "",
        scheduledEnd === null ? "" : minutesToHHMM(scheduledEnd),
        diff === null ? "" : formatSignedDuration(diff),
        formatSignedDuration(additionalMinutes(record)),
        total === null ? "" : formatSignedDuration(total)
      ]);
    });
    const t = reportTotals(records, schedule, period);
    rows.push(["TOTAL A PAGAR", "", "", "", formatSignedDuration(t.diffMinutes),
      formatSignedDuration(t.additionalMinutes), formatSignedDuration(t.totalMinutes)]);
    return rows;
  }

  // --- Recordatorio de salida (Reminders.kt) ---

  const DELAY_OPTIONS = [0, 15, 30, 60];
  const DEFAULT_DELAY = 15;

  /** Hora del aviso de un día (Date local): salida programada + delay. null si ese día no se trabaja. */
  function reminderAt(key, schedule, delayMinutes) {
    const end = scheduledEndMinutes(key, schedule);
    if (end === null) return null;
    const p = parts(key);
    return new Date(p.year, p.month - 1, p.day, 0, end + delayMinutes);
  }

  /** Próximo aviso, en el primer día laboral que aún no haya pasado: { forDate, at } o null. */
  function nextReminder(now, schedule, delayMinutes) {
    for (let offset = -1; offset <= 7; offset++) { // -1: un aviso de ayer que cae pasada la medianoche
      const key = addDays(dateKey(now), offset);
      const at = reminderAt(key, schedule, delayMinutes);
      if (at && at > now) return { forDate: key, at: at };
    }
    return null;
  }

  /** Hay que avisar si ese día se marcó entrada y todavía no salida. */
  const shouldNotify = (record) => !!(record && record.entrada && !record.salida);

  /**
   * Solo web: día (ayer u hoy) cuyo aviso ya venció y no se ha mostrado, o null.
   * since = momento (ms) desde el que corren los avisos: los anteriores a esa hora no cuentan.
   */
  function dueReminder(now, records, schedule, delayMinutes, since) {
    const today = dateKey(now);
    for (const key of [today, addDays(today, -1)]) {
      const at = reminderAt(key, schedule, delayMinutes);
      if (!at || at > now || at.getTime() <= since || !shouldNotify(records[key])) continue;
      // Si la entrada se marcó después de la hora del aviso, en Android tampoco habría aviso.
      if (timeToMinutes(records[key].entrada) >= scheduledEndMinutes(key, schedule) + delayMinutes) continue;
      return key;
    }
    return null;
  }

  function delayLabel(minutes) {
    return minutes === 0 ? "A la hora" : minutes === 60 ? "+1 h" : "+" + minutes + " min";
  }

  // --- Selector de hora con ruedas (TimeWheel.kt) ---

  /** Lleva cualquier cantidad de minutos al rango 00:00–23:59. */
  const wrap = (minutes) => ((minutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY;

  /** De 5 en 5, salvo que alguna hora no calce (p. ej. 08:47): ahí de 1 en 1, para no cambiarla sin aviso. */
  const minuteStep = (...times) => (times.every((t) => t === null || t === undefined || t % 5 === 0) ? 5 : 1);

  /** Posición más cercana a center que muestra value: la rueda gira por el camino más corto. */
  function nearestIndex(center, count, value) {
    let d = (((value - (center % count)) % count) + count) % count;
    if (d > Math.floor(count / 2)) d -= count;
    return center + d;
  }

  /** Duración de una jornada; si la salida es menor, cuenta como el día siguiente. */
  const lengthBetween = (start, end) => (end - start <= 0 ? end - start + MINUTES_PER_DAY : end - start);

  /** 540 -> "9h 00m". */
  const lengthLabel = (minutes) => Math.floor(minutes / 60) + "h " + pad2(minutes % 60) + "m";

  return {
    MINUTES_PER_DAY, DEFAULT_START, DEFAULT_END, DAYS, MONTH_NAMES, pad2, capitalize,
    dateKey, addDays, weekday, addMonths, daysInMonth, defaultSchedule,
    timeToMinutes, scheduledEndMinutes, workedMinutes, crossedMidnight, additionalMinutes, diffMinutes, totalDeltaMinutes,
    formatSignedDuration, minutesToHHMM, dateLabel, dateLabelCapitalized, reportDate, shortDate, historyDetail,
    todayProgress,
    allPeriod, monthPeriod, currentMonth, previousMonth, rangePeriod, periodContains, monthLabel, periodLabel,
    SHEET_NAME, REPORT_HEADER, COLUMN_WIDTHS, reportFileName, keysInPeriod, reportTotals, buildReportRows,
    DELAY_OPTIONS, DEFAULT_DELAY, nextReminder, shouldNotify, dueReminder, delayLabel,
    wrap, minuteStep, nearestIndex, lengthBetween, lengthLabel
  };
});

// Los mismos casos que android/core/src/test, para comprobar que la web y Android calculan igual.
// Ejecutar desde la raíz del repo:  node --test
const test = require("node:test");
const assert = require("node:assert/strict");
const C = require("../js/core.js");

const schedule = C.defaultSchedule(); // lunes a viernes 09:00-18:00
const monday = "2026-12-21";
const saturday = "2026-12-19";
const rec = (entrada = null, salida = null, adicionales = 0) => ({ entrada, salida, adicionales });
const at = (h, m) => h * 60 + m;

test("HorasCalc: timeToMinutes", () => {
  assert.equal(C.timeToMinutes("00:00"), 0);
  assert.equal(C.timeToMinutes("18:00"), 1080);
  assert.equal(C.timeToMinutes("08:30"), 510);
  assert.equal(C.timeToMinutes(null), null);
  assert.equal(C.timeToMinutes(""), null);
});

test("HorasCalc: diferencia es salida menos salida programada, sin importar la entrada", () => {
  assert.equal(C.diffMinutes(rec("10:45", "19:15"), monday, schedule), 75);
  assert.equal(C.diffMinutes(rec("08:00", "17:30"), monday, schedule), -30);
  assert.equal(C.diffMinutes(rec("09:00", "17:00"), monday, schedule), -60);
});

test("HorasCalc: día libre cuenta toda la jornada, también si cruza medianoche", () => {
  assert.equal(C.diffMinutes(rec("10:00", "14:00"), saturday, schedule), 240);
  assert.equal(C.workedMinutes(rec("22:00", "02:00")), 240);
  assert.equal(C.diffMinutes(rec("22:00", "02:00"), saturday, schedule), 240);
});

test("HorasCalc: sin entrada o sin salida no hay diferencia ni total", () => {
  assert.equal(C.diffMinutes(rec("09:00"), monday, schedule), null);
  assert.equal(C.diffMinutes(rec(null, "18:00"), monday, schedule), null);
  assert.equal(C.totalDeltaMinutes(rec("09:00", null, 2), monday, schedule), null);
  assert.equal(C.diffMinutes(null, monday, schedule), null);
  assert.equal(C.diffMinutes(undefined, monday, schedule), null);
});

test("HorasCalc: total suma una hora fija por cada adicional", () => {
  const r = rec("09:00", "19:15", 2);
  assert.equal(C.additionalMinutes(r), 120);
  assert.equal(C.totalDeltaMinutes(r, monday, schedule), 195);
});

test("HorasCalc: día deshabilitado no tiene salida programada", () => {
  assert.equal(C.scheduledEndMinutes(saturday, schedule), null);
  assert.equal(C.scheduledEndMinutes(monday, schedule), 1080);
  const custom = { ...schedule, 1: { enabled: true, start: "08:00", end: "17:00" } };
  assert.equal(C.scheduledEndMinutes(monday, custom), 1020);
});

test("HorasCalc: salir pasada la medianoche en día laboral suma horas extra", () => {
  assert.equal(C.diffMinutes(rec("09:00", "01:00"), monday, schedule), 7 * 60);
  assert.equal(C.totalDeltaMinutes(rec("09:00", "01:00", 1), monday, schedule), 8 * 60);
});

test("Formatters: duraciones y horas", () => {
  assert.equal(C.formatSignedDuration(65), "+1h 05m");
  assert.equal(C.formatSignedDuration(-30), "-0h 30m");
  assert.equal(C.formatSignedDuration(0), "0h 00m");
  assert.equal(C.formatSignedDuration(null), "0h 00m");
  assert.equal(C.formatSignedDuration(720), "+12h 00m");
  assert.equal(C.minutesToHHMM(1080), "18:00");
  assert.equal(C.minutesToHHMM(485), "08:05");
});

test("Formatters: fechas en español", () => {
  assert.equal(C.dateKey(new Date(2026, 11, 21, 23, 59)), "2026-12-21");
  assert.equal(C.dateLabel(monday), "lunes, 21 de diciembre");
  assert.equal(C.dateLabelCapitalized(monday), "Lunes, 21 de diciembre");
  assert.equal(C.reportDate(monday), "lunes, 21 de diciembre de 2026");
  assert.equal(C.dateLabel("2026-09-02"), "miércoles, 2 de septiembre");
  assert.equal(C.shortDate(monday), "21 dic 2026");
});

test("Formatters: detalle del historial", () => {
  assert.equal(C.historyDetail(rec()), "--:-- - --:--");
  assert.equal(C.historyDetail(rec("08:30", "18:10", 1)), "08:30 - 18:10 · +1h adicional");
  assert.equal(C.historyDetail(rec("08:30", null, 3)), "08:30 - --:-- · +3h adicionales");
});

test("Reminders: próximo aviso", () => {
  let next = C.nextReminder(new Date(2026, 11, 21, 10, 0), schedule, 15);
  assert.equal(next.forDate, "2026-12-21");
  assert.deepEqual(next.at, new Date(2026, 11, 21, 18, 15));

  next = C.nextReminder(new Date(2026, 11, 25, 19, 0), schedule, 0);
  assert.deepEqual(next.at, new Date(2026, 11, 28, 18, 0));

  const late = { ...schedule, 1: { enabled: true, start: "15:00", end: "23:30" } };
  next = C.nextReminder(new Date(2026, 11, 22, 0, 10), late, 60);
  assert.equal(next.forDate, "2026-12-21");
  assert.deepEqual(next.at, new Date(2026, 11, 22, 0, 30));

  const none = {};
  C.DAYS.forEach((d) => { none[d.key] = { enabled: false, start: "09:00", end: "18:00" }; });
  assert.equal(C.nextReminder(new Date(2026, 11, 21, 10, 0), none, 15), null);
});

test("Reminders: solo avisa con entrada y sin salida", () => {
  assert.equal(C.shouldNotify(rec("09:00")), true);
  assert.equal(C.shouldNotify(rec("09:00", "18:00")), false);
  assert.equal(C.shouldNotify(rec()), false);
  assert.equal(C.shouldNotify(null), false);
  assert.deepEqual([0, 15, 30, 60].map(C.delayLabel), ["A la hora", "+15 min", "+30 min", "+1 h"]);
});

test("Recordatorio web: aviso vencido", () => {
  const records = { [monday]: rec("09:00") };
  const since = new Date(2026, 11, 21, 8, 0).getTime();
  const due = (h, m, s = since, r = records) => C.dueReminder(new Date(2026, 11, 21, h, m), r, schedule, 15, s);
  assert.equal(due(18, 14), null);
  assert.equal(due(18, 15), monday);
  assert.equal(due(18, 30, new Date(2026, 11, 21, 18, 20).getTime()), null); // ya avisado o recién activado
  assert.equal(due(18, 30, since, { [monday]: rec("09:00", "18:05") }), null);
  assert.equal(due(20, 0, since, { [monday]: rec("19:00") }), null); // entró después del aviso
  assert.equal(C.dueReminder(new Date(2026, 11, 22, 7, 0), records, schedule, 15, since), monday); // al día siguiente
});

const monthRecords = {
  "2026-11-30": rec("09:00", "19:00"),
  "2026-12-01": rec("09:00", "18:30"),
  "2026-12-21": rec("09:00", "20:00")
};

test("ReportPeriod: mes actual, anterior y rango", () => {
  assert.deepEqual(C.currentMonth(monday), C.monthPeriod("2026-12"));
  assert.deepEqual(C.previousMonth(monday), C.monthPeriod("2026-11"));
  assert.deepEqual(C.previousMonth("2026-01-05"), C.monthPeriod("2025-12"));
  const range = C.rangePeriod("2026-12-01", "2026-11-30");
  assert.equal(C.periodContains(range, "2026-11-30"), true);
  assert.equal(C.periodContains(range, "2026-12-01"), true);
  assert.equal(C.periodContains(range, "2026-12-02"), false);
  assert.equal(C.keysInPeriod(monthRecords, range).length, 2);
});

test("ReportPeriod: un mes solo incluye ese mes y su total", () => {
  const rows = C.buildReportRows(monthRecords, schedule, C.monthPeriod("2026-12"));
  assert.equal(rows.length, 4);
  assert.deepEqual(rows.at(-1), ["TOTAL A PAGAR", "", "", "", "+2h 30m", "0h 00m", "+2h 30m"]);
});

test("ReportPeriod: nombres de archivo y etiquetas", () => {
  assert.equal(C.reportFileName(monday, C.allPeriod()), "horas-extra-2026-12-21.xlsx");
  assert.equal(C.reportFileName(monday, C.monthPeriod("2026-12")), "horas-extra-2026-12.xlsx");
  assert.equal(C.reportFileName(monday, C.rangePeriod("2026-12-15", "2026-12-01")), "horas-extra-2026-12-01_a_2026-12-15.xlsx");
  assert.equal(C.periodLabel(C.monthPeriod("2026-12")), "diciembre 2026");
  assert.equal(C.periodLabel(C.rangePeriod("2026-12-01", "2026-12-15")), "1 dic 2026 al 15 dic 2026");
});

test("Report: filas ordenadas por fecha con total a pagar", () => {
  const rows = C.buildReportRows({
    "2026-12-21": rec("08:30", "19:15", 1),
    "2026-12-19": rec("10:00", "14:00", 0),
    "2026-12-22": rec("09:00", null, 2)
  }, schedule, C.allPeriod());
  assert.deepEqual(rows, [
    C.REPORT_HEADER,
    ["sábado, 19 de diciembre de 2026", "10:00", "14:00", "", "+4h 00m", "0h 00m", "+4h 00m"],
    ["lunes, 21 de diciembre de 2026", "08:30", "19:15", "18:00", "+1h 15m", "+1h 00m", "+2h 15m"],
    ["martes, 22 de diciembre de 2026", "09:00", "", "18:00", "", "+2h 00m", ""],
    ["TOTAL A PAGAR", "", "", "", "+5h 15m", "+3h 00m", "+8h 15m"]
  ]);
});

test("Report: totales de un período", () => {
  const t = C.reportTotals({
    "2026-12-18": rec("08:47", "19:30", 1),
    "2026-12-17": rec("08:55", "17:40"),
    "2026-11-30": rec("09:00", "20:00")
  }, schedule, C.monthPeriod("2026-12"));
  assert.deepEqual(t, { diffMinutes: 70, additionalMinutes: 60, totalMinutes: 130, days: 2 });
});

test("TodayProgress", () => {
  let p = C.todayProgress(null, monday, schedule, at(10, 0));
  assert.equal(p.state, "NotStarted");
  assert.equal(p.fraction, 0);

  p = C.todayProgress(rec("08:52"), monday, schedule, at(17, 48));
  assert.equal(p.state, "Working");
  assert.equal(p.workedMinutes, 536);
  assert.equal(p.minutesToEnd, 12);
  assert.ok(Math.abs(p.fraction - 536 / 548) < 0.001);

  p = C.todayProgress(rec("08:52"), monday, schedule, at(18, 25));
  assert.equal(p.state, "Overtime");
  assert.equal(p.overtimeMinutes, 25);
  assert.equal(p.minutesToEnd, null);
  assert.equal(p.fraction, 1);

  p = C.todayProgress(rec("09:00", "01:00"), monday, schedule, at(2, 0));
  assert.equal(p.state, "Done");
  assert.equal(p.workedMinutes, 16 * 60);
  assert.equal(p.overtimeMinutes, 7 * 60);

  p = C.todayProgress(rec("10:00"), saturday, schedule, at(14, 0));
  assert.equal(p.state, "Overtime");
  assert.equal(p.overtimeMinutes, 240);
  assert.equal(p.fraction, 0.5);
});

test("TimeWheel", () => {
  assert.equal(C.wrap(10 - 15), 23 * 60 + 55);
  assert.equal(C.wrap(23 * 60 + 50 + 15), 5);
  assert.equal(C.wrap(540), 540);
  assert.equal(C.minuteStep(540, 1080), 5);
  assert.equal(C.minuteStep(null, 545), 5);
  assert.equal(C.minuteStep(8 * 60 + 47, 540), 1);
  const center = 24 * 500 + 23;
  assert.equal(C.nearestIndex(center, 24, 0), center + 1);
  assert.equal(C.nearestIndex(center, 24, 21), center - 2);
  assert.equal(C.nearestIndex(center, 24, 23), center);
  assert.equal(C.nearestIndex(center, 24, 9) % 24, 9);
  assert.equal(C.lengthBetween(540, 1080), 540);
  assert.equal(C.lengthBetween(22 * 60, 6 * 60), 8 * 60);
  assert.equal(C.lengthLabel(540), "9h 00m");
  assert.equal(C.lengthLabel(425), "7h 05m");
});

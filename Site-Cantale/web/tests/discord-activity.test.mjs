import assert from "node:assert/strict";
import test from "node:test";
import { datesForPeriod, aggregateActivity, ranking } from "../src/lib/discord-activity.ts";

test("Paris change de jour et d’heure sans sauter de date", () => {
  assert.deepEqual(datesForPeriod(3, new Date("2026-03-29T22:01:00Z")), [
    "2026-03-28",
    "2026-03-29",
    "2026-03-30",
  ]);
});
test("Un membre sorti, un bot et les jours hors période ne gonflent pas le classement", () => {
  const row = {
    member_id: "1",
    day: "2026-12-30",
    messages: "2",
    voice_ms: 500,
    attempts: "3",
    correct: 1,
  };
  const rows = [
    row,
    { ...row, member_id: "bot" },
    { ...row, member_id: "ancien" },
    { ...row, day: "2026-12-28" },
    { ...row, member_id: "2" },
    { ...row, member_id: "3", messages: 1, correct: 0 },
    { ...row, member_id: "3", day: "2026-12-31", messages: 0, correct: 0 },
  ];
  const stats = aggregateActivity(rows, new Set(["1", "2", "3"]), ["2026-12-30", "2026-12-31"]);
  assert.deepEqual(stats.totals, { messages: 5, voice: 2000, attempts: 12, correct: 2, days: 4 });
  assert.equal(stats.series.get("2026-12-31").days, 1);
  assert.deepEqual(
    ranking(stats.members, "messages").map((r) => r.rank),
    [1, 1, 3],
  );
  assert.equal(ranking(stats.members, "correct").length, 2);
  assert.equal(ranking(stats.members, "days")[0].id, "3");
});

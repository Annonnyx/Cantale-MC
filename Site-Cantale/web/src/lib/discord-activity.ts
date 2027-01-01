export type Activity = {
  messages: number;
  voice: number;
  attempts: number;
  correct: number;
  days: number;
};
export type Score = keyof Activity;
export type DailyRow = {
  member_id: string;
  day: string;
  messages: number | string;
  voice_ms: number | string;
  attempts: number | string;
  correct: number | string;
};

export const emptyActivity = (): Activity => ({
  messages: 0,
  voice: 0,
  attempts: 0,
  correct: 0,
  days: 0,
});

const paris = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Paris" });
export const parisDay = (date: Date) => paris.format(date);

export function datesForPeriod(length: number, now: Date) {
  // Les dates civiles restent contiguës, y compris les jours de 23 h ou de 25 h.
  const day = Date.parse(parisDay(now));
  return Array.from({ length }, (_, i) =>
    new Date(day - (length - 1 - i) * 86400000).toISOString().slice(0, 10),
  );
}

export function aggregateActivity(rows: DailyRow[], memberIds: Set<string>, dates: string[]) {
  const members = new Map<string, Activity>();
  const series = new Map(dates.map((day) => [day, emptyActivity()]));
  const totals = emptyActivity();
  for (const row of rows) {
    const date = series.get(row.day);
    if (!date || !memberIds.has(row.member_id)) continue;
    const member = members.get(row.member_id) ?? emptyActivity();
    // Une ligne par jour et par compte, y compris pour un quiz sans bonne réponse.
    for (const target of [member, date, totals]) {
      target.messages += Number(row.messages);
      target.voice += Number(row.voice_ms);
      target.attempts += Number(row.attempts);
      target.correct += Number(row.correct);
      target.days++;
    }
    members.set(row.member_id, member);
  }
  return { members, series, totals };
}

export function ranking(members: Map<string, Activity>, metric: Score) {
  const ordered = [...members]
    .filter(([, values]) => values[metric] > 0)
    .sort(([a, x], [b, y]) => y[metric] - x[metric] || a.localeCompare(b));
  let rank = 0;
  return ordered.map(([id, values], index) => {
    if (!index || ordered[index - 1][1][metric] !== values[metric]) rank = index + 1;
    return { id, rank, values };
  });
}

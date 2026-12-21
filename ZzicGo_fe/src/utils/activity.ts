import type { ActivityDays } from '../types/activity';

export function koreaDateKey(date = new Date()) {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts(date);
  const part = (type: string) => parts.find(item => item.type === type)!.value;
  return `${part('year')}-${part('month')}-${part('day')}`;
}

export function shiftDay(day: string, offset: number) {
  const date = new Date(`${day}T12:00:00Z`);
  date.setUTCDate(date.getUTCDate() + offset);
  return date.toISOString().slice(0, 10);
}

export function activitySummary(days: ActivityDays, today = koreaDateKey()) {
  const active = (day: string) => Boolean(days[day]?.length);
  // Keep yesterday's streak alive until today's first activity is completed.
  let cursor = active(today) ? today : shiftDay(today, -1);
  let streak = 0;
  while (active(cursor)) {
    streak += 1;
    cursor = shiftDay(cursor, -1);
  }
  const weekday = new Date(`${today}T12:00:00Z`).getUTCDay();
  const monday = shiftDay(today, -((weekday + 6) % 7));
  return {
    streak,
    completed: days[today] ?? [],
    week: ['월', '화', '수', '목', '금', '토', '일'].map((label, index) => {
      const date = shiftDay(monday, index);
      return { label, date, count: Math.min(new Set(days[date] ?? []).size, 3), done: active(date), today: date === today };
    }),
  };
}

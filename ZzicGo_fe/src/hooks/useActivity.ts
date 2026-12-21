import { useEffect, useState } from 'react';
import { syncChallengeActivity } from '../api/challengeActivity';
import { getCsProgress, type DailyCsProgress } from '../api/dailyCsProgress';
import { getAccessToken } from '../utils/authStorage';
import type { ActivityDays } from '../types/activity';
import { activitySummary, koreaDateKey, shiftDay } from '../utils/activity';

const readActivity = () => window.ZzicGoActivity?.read() ?? {};

export function useActivity() {
  const token = getAccessToken();
  const [localDays, setDays] = useState(readActivity);
  const [server, setServer] = useState<{ token: string; rows: DailyCsProgress[] } | null>(null);
  useEffect(() => {
    let disposed = false;
    let version = 0;
    const refresh = async () => {
      setDays(readActivity());
      if (!token || !navigator.onLine) return;
      const request = ++version;
      const today = koreaDateKey();
      void syncChallengeActivity(today).then(completed => {
        if (disposed || request !== version || getAccessToken() !== token) return;
        if (completed) window.ZzicGoActivity?.complete('challenge', today);
        else window.ZzicGoActivity?.remove('challenge', today);
      }).catch(() => { /* Keep the last known state when the server cannot be reached. */ });
      try {
        const rows = await getCsProgress(shiftDay(today, -365), today);
        if (!disposed && request === version && getAccessToken() === token) setServer({ token, rows });
      } catch {
        // Never fall back to anonymous CS records for a signed-in member.
      }
    };
    void refresh();
    window.addEventListener('storage', refresh);
    window.addEventListener('zzicgo:activity', refresh);
    window.addEventListener('zzicgo:cs-progress', refresh);
    window.addEventListener('focus', refresh);
    window.addEventListener('online', refresh);
    document.addEventListener('visibilitychange', refresh);
    const timer = window.setInterval(refresh, 60_000);
    return () => {
      disposed = true;
      window.removeEventListener('storage', refresh);
      window.removeEventListener('zzicgo:activity', refresh);
      window.removeEventListener('zzicgo:cs-progress', refresh);
      window.removeEventListener('focus', refresh);
      window.removeEventListener('online', refresh);
      document.removeEventListener('visibilitychange', refresh);
      window.clearInterval(timer);
    };
  }, [token]);
  const days: ActivityDays = Object.fromEntries(Object.entries(localDays).map(([date, kinds]) =>
    [date, token ? kinds.filter(kind => kind !== 'cs') : [...kinds]]));
  const rows = token && server?.token === token ? server.rows : [];
  rows.filter(row => row.completed && row.completedAt).forEach(row => {
    const date = row.completedAt!.slice(0, 10);
    days[date] = [...new Set([...(days[date] ?? []), 'cs' as const])];
  });
  const summary = activitySummary(days);
  if (token) {
    // Solving an older day counts as activity, but not as today's CS assignment.
    summary.completed = summary.completed.filter(kind => kind !== 'cs');
    if (rows.some(row => row.date === koreaDateKey() && row.completed)) summary.completed.push('cs');
  }
  const today = summary.week.find(day => day.today);
  if (today) {
    today.count = new Set(summary.completed).size;
    today.done = today.count > 0;
  }
  return { days, summary };
}

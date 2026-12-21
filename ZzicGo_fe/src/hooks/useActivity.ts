import { useEffect, useState } from 'react';
import { activitySummary } from '../utils/activity';

const readActivity = () => window.ZzicGoActivity?.read() ?? {};

export function useActivity() {
  const [days, setDays] = useState(readActivity);
  useEffect(() => {
    const refresh = () => setDays(readActivity());
    window.addEventListener('storage', refresh);
    window.addEventListener('zzicgo:activity', refresh);
    window.addEventListener('focus', refresh);
    document.addEventListener('visibilitychange', refresh);
    const timer = window.setInterval(refresh, 60_000);
    return () => {
      window.removeEventListener('storage', refresh);
      window.removeEventListener('zzicgo:activity', refresh);
      window.removeEventListener('focus', refresh);
      document.removeEventListener('visibilitychange', refresh);
      window.clearInterval(timer);
    };
  }, []);
  return { days, summary: activitySummary(days) };
}

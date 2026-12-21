/* Shared by the React app and the standalone learning pages. Browser-local only. */
(() => {
  const guestKey = 'zzicgo:activity:v1';
  function scope() {
    try {
      const token = localStorage.getItem('accessToken');
      if (!token) return 'guest';
      const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const claims = JSON.parse(atob(payload));
      if (/^[1-9]\d*$/.test(String(claims.sub))) return `user:${claims.sub}`;
    } catch { /* An unreadable token cannot select a member record. */ }
    return 'unknown-session';
  }
  function storageKey() {
    const owner = scope();
    return owner === 'guest' ? guestKey : `${guestKey}:${owner}`;
  }
  const kinds = ['cs', 'interview', 'challenge'];
  const memory = new Map();
  const dateKey = (date = new Date()) => {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit',
    }).formatToParts(date);
    const part = type => parts.find(item => item.type === type).value;
    return `${part('year')}-${part('month')}-${part('day')}`;
  };
  function read(key = storageKey()) {
    try {
      const value = JSON.parse(localStorage.getItem(key) || '{}');
      if (!value || typeof value !== 'object' || Array.isArray(value)) return {};
      return Object.fromEntries(Object.entries(value).filter(([date, activities]) =>
        /^\d{4}-\d{2}-\d{2}$/.test(date) && Array.isArray(activities)
      ).map(([date, activities]) => [date, activities.filter(kind => kinds.includes(kind))]));
    } catch { return memory.get(key) ?? {}; }
  }
  function complete(kind, date = dateKey()) {
    if (!kinds.includes(kind)) return;
    const key = storageKey();
    if (key.endsWith(':unknown-session')) return;
    const data = read(key);
    if (data[date]?.includes(kind)) return;
    data[date] = [...new Set([...(data[date] || []), kind])];
    memory.set(key, data);
    try { localStorage.setItem(key, JSON.stringify(data)); } catch { /* Session memory fallback. */ }
    window.dispatchEvent(new Event('zzicgo:activity'));
  }
  function remove(kind, date = dateKey()) {
    const key = storageKey();
    if (key.endsWith(':unknown-session')) return;
    const data = read(key);
    if (!data[date]?.includes(kind)) return;
    data[date] = data[date].filter(item => item !== kind);
    if (!data[date].length) delete data[date];
    memory.set(key, data);
    try { localStorage.setItem(key, JSON.stringify(data)); } catch { /* Session memory fallback. */ }
    window.dispatchEvent(new Event('zzicgo:activity'));
  }
  window.ZzicGoActivity = { read, complete, remove, dateKey, scope };
})();

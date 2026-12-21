/* Shared by the React app and the standalone learning pages. Browser-local only. */
(() => {
  const key = 'zzicgo:activity:v1';
  const kinds = ['cs', 'interview', 'challenge'];
  let memory = {};
  const dateKey = (date = new Date()) => {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit',
    }).formatToParts(date);
    const part = type => parts.find(item => item.type === type).value;
    return `${part('year')}-${part('month')}-${part('day')}`;
  };
  function read() {
    try {
      const value = JSON.parse(localStorage.getItem(key) || '{}');
      if (!value || typeof value !== 'object' || Array.isArray(value)) return {};
      return Object.fromEntries(Object.entries(value).filter(([date, activities]) =>
        /^\d{4}-\d{2}-\d{2}$/.test(date) && Array.isArray(activities)
      ).map(([date, activities]) => [date, activities.filter(kind => kinds.includes(kind))]));
    } catch { return memory; }
  }
  function complete(kind) {
    if (!kinds.includes(kind)) return;
    const date = dateKey();
    const data = read();
    data[date] = [...new Set([...(data[date] || []), kind])];
    memory = data;
    try { localStorage.setItem(key, JSON.stringify(data)); } catch { /* Session memory fallback. */ }
    window.dispatchEvent(new Event('zzicgo:activity'));
  }
  window.ZzicGoActivity = { read, complete, dateKey };
})();

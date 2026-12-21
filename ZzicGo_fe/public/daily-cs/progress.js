/* Authenticated requests go through the host app's existing API client and refresh flow.
   Tokens are never sent over postMessage; anonymous records remain browser-local. */
(() => {
  let sequence = 0;
  const pending = new Map();
  function isMember() {
    try { return Boolean(localStorage.getItem('accessToken')); } catch { return false; }
  }
  function request(action, date, questionId, completed) {
    return new Promise((resolve, reject) => {
      if (window.parent === window) { reject(new Error('홈에서 CS 화면을 다시 열어 주세요.')); return; }
      const requestId = `cs-${Date.now()}-${++sequence}`;
      const timer = setTimeout(() => {
        pending.delete(requestId);
        reject(new Error('풀이 기록 요청 시간이 초과됐어요. 다시 시도해 주세요.'));
      }, 20000);
      pending.set(requestId, { resolve, reject, timer });
      window.parent.postMessage({ type: 'zzicgo:cs-progress-request', requestId, action, date, questionId, completed }, location.origin);
    });
  }
  window.addEventListener('message', event => {
    if (event.origin !== location.origin || event.source !== window.parent || event.data?.type !== 'zzicgo:cs-progress-response') return;
    const task = pending.get(event.data.requestId);
    if (!task) return;
    clearTimeout(task.timer);
    pending.delete(event.data.requestId);
    if (event.data.error) task.reject(new Error(event.data.error));
    else task.resolve(event.data.result);
  });
  window.DailyCsProgress = { isMember,
    read: date => request('read', date),
    set: (date, questionId, completed) => request('set', date, questionId, completed),
  };
})();

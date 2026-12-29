import apiClient from '../api/apiClient';
import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';
import { getCsDayProgress, setCsCompletion } from '../api/dailyCsProgress';
import { getAccessToken } from '../utils/authStorage';

export default function LearningFrame({ title, source }: { title: string; source: string }) {
  const { search } = useLocation();
  const frame = useRef<HTMLIFrameElement>(null);
  useEffect(() => {
    if (source === '/interview/index.html') {
      // The iframe may open a question and immediately reset. Preserve click order.
      let pending = Promise.resolve();
      const record = (event: MessageEvent) => {
        if (event.origin !== location.origin || event.source !== frame.current?.contentWindow) return;
        const { data, ports } = event;
        const reply = ports[0];
        if (data?.type !== 'zzicgo:interview-practice' || !reply) return;
        const validQuestion = Number.isSafeInteger(data.questionId) && data.questionId > 0;
        if (data.action !== 'reset' && (data.action !== 'open' || !validQuestion)) return;
        pending = pending.then(async () => {
          try {
            if (!getAccessToken() || data.scope !== window.ZzicGoActivity?.scope()) throw new Error('Session changed');
            if (data.action === 'reset') await apiClient.delete('/api/z1/interview/me/today');
            else await apiClient.put(`/api/z1/interview/me/questions/${data.questionId}`);
            reply.postMessage({ ok: true });
          } catch {
            reply.postMessage({ ok: false });
          } finally {
            reply.close();
          }
        });
      };
      window.addEventListener('message', record);
      return () => window.removeEventListener('message', record);
    }
    if (source !== '/daily-cs/index.html') return;
    const receive = async (event: MessageEvent) => {
      if (event.origin !== location.origin || event.source !== frame.current?.contentWindow) return;
      const data = event.data;
      if (data?.type !== 'zzicgo:cs-progress-request' || typeof data.requestId !== 'string'
        || !['read', 'set'].includes(data.action) || !/^\d{4}-\d{2}-\d{2}$/.test(data.date)
        || (data.action === 'set' && (!Number.isSafeInteger(data.questionId) || data.questionId <= 0 || typeof data.completed !== 'boolean'))) return;
      const target = frame.current.contentWindow;
      try {
        if (!getAccessToken()) throw new Error('로그인 상태가 변경됐어요. 페이지를 새로고침해 주세요.');
        const result = data.action === 'read' ? await getCsDayProgress(data.date)
          : await setCsCompletion(data.questionId, data.date, data.completed);
        target?.postMessage({ type: 'zzicgo:cs-progress-response', requestId: data.requestId, result }, location.origin);
        if (data.action === 'set') window.dispatchEvent(new Event('zzicgo:cs-progress'));
      } catch {
        target?.postMessage({ type: 'zzicgo:cs-progress-response', requestId: data.requestId,
          error: '풀이 기록을 저장하거나 불러오지 못했어요. 로그인 상태와 연결을 확인한 뒤 다시 시도해 주세요.' }, location.origin);
      }
    };
    window.addEventListener('message', receive);
    return () => window.removeEventListener('message', receive);
  }, [source]);
  const params = new URLSearchParams(search);
  params.set('embedded', '1');
  return <iframe ref={frame} className="learning-frame" title={title} src={`${source}?${params}`} />;
}

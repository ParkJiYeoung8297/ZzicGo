import apiClient from './apiClient';
import type { MyChallenge } from '../hooks/useMyChallenges';
import { koreaDateKey } from '../utils/activity';

// Reconcile only after all requests succeed; connection failures are not empty records.
export async function syncChallengeActivity(date = koreaDateKey()) {
  const response = await apiClient.get('/api/z1/challenges/me');
  const challenges: MyChallenge[] = response.data.result;
  const results = await Promise.all(challenges.map(async challenge => {
    let cursor: string | null = null;
    const visited = new Set<string>();
    while (true) {
      const res = await apiClient.get(`/api/z1/challenges/${challenge.challengeId}/histories`, {
        params: { visibility: 'PRIVATE', cursor: cursor ?? '', size: 100 },
      });
      const result = res.data.result as { histories: { createdAt: string; images: string[] }[]; hasMore: boolean; nextCursor: string | null };
      if (result.histories.some(history => history.createdAt.slice(0, 10) === date && history.images.length > 0)) return true;
      const oldest = result.histories.at(-1);
      if (!oldest || oldest.createdAt.slice(0, 10) < date || !result.hasMore) return false;
      if (!result.nextCursor || visited.has(result.nextCursor)) throw new Error('인증 기록 페이지를 확인할 수 없습니다.');
      cursor = result.nextCursor;
      visited.add(cursor);
    }
  }));
  return results.some(Boolean);
}

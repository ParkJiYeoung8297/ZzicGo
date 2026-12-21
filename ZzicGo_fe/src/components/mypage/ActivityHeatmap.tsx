import type { ActivityDays } from '../../types/activity';
import { koreaDateKey, shiftDay } from '../../utils/activity';

export default function ActivityHeatmap({ days }: { days: ActivityDays }) {
  const today = koreaDateKey();
  // Twelve complete week columns, Monday first, ending in the current week.
  const weekday = new Date(`${today}T12:00:00Z`).getUTCDay();
  const monday = shiftDay(today, -((weekday + 6) % 7));
  const start = shiftDay(monday, -11 * 7);
  const dates = Array.from({ length: 84 }, (_, index) => shiftDay(start, index));
  return <section className="activity-heatmap" aria-label="최근 12주 활동 달력">
    <h2>활동 스트릭 <span>최근 12주</span></h2>
    <div className="activity-grid" role="list" aria-label="날짜별 완료한 활동 수">
      {dates.map(date => {
        const count = Math.min(days[date]?.length ?? 0, 3);
        const future = date > today;
        return <span key={date} role="listitem" className={`activity-cell level-${count}${future ? ' is-future' : ''}`} title={`${date} · ${future ? '예정' : `${count}개 활동 완료`}`} aria-label={`${date} ${future ? '예정' : `${count}개 활동 완료`}`} />;
      })}
    </div>
    <div className="activity-legend"><span>적음</span>{[0, 1, 2, 3].map(level => <i key={level} className={`activity-cell level-${level}`} />)}<span>많음</span></div>
  </section>;
}

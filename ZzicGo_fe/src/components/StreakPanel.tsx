import { FiCheck } from 'react-icons/fi';
import type { activitySummary } from '../utils/activity';

export default function StreakPanel({ summary }: { summary: ReturnType<typeof activitySummary> }) {
  const monday = summary.week[0].date;
  const month = Number(monday.slice(5, 7));
  const weekNumber = Math.ceil(Number(monday.slice(8, 10)) / 7);
  const completedActivities = summary.week.reduce((total, day) => total + day.count, 0);
  return <section className="weekly-streak" aria-label="이번 주 활동 스트릭">
    <div className="weekly-streak-header">
      <h2>{month}월 {weekNumber}주</h2>
      <span className="weekly-streak-count"><FiCheck aria-hidden="true" />완료 {completedActivities}개</span>
    </div>
    <ol className="weekly-streak-days">
      {summary.week.map(day => <li key={day.date} className={`level-${day.count} ${day.done ? 'is-done' : ''} ${day.today ? 'is-today' : ''}`} aria-label={`${day.date} 활동 ${day.count}개 완료`} aria-current={day.today ? 'date' : undefined}>
        <span className="weekly-streak-weekday">{day.label}</span>
        <span className="weekly-streak-dot">{day.count === 3 ? <FiCheck aria-hidden="true" /> : day.count > 0 ? day.count : null}</span>
        <span className="weekly-streak-date">{Number(day.date.slice(8, 10))}</span>
      </li>)}
    </ol>
  </section>;
}

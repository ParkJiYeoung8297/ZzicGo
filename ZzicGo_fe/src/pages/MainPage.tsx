import { Link } from 'react-router-dom';
import { FiArrowRight, FiBookOpen, FiCamera, FiCheck, FiMic } from 'react-icons/fi';
import { PATH } from '../constants/paths';
import { useActivity } from '../hooks/useActivity';
import StreakPanel from '../components/StreakPanel';

export default function MainPage() {
  const { summary } = useActivity();

  const cards = [
        { kind: 'challenge', title: '챌린지 인증하기', description: '오늘의 도전을 사진으로 남겨요', href: PATH.Z1_MY_CHALLENGES, icon: FiCamera },
    { kind: 'cs', title: '매일 CS 풀기', description: '오늘의 질문 3개', href: '/cs', icon: FiBookOpen },
    { kind: 'interview', title: '인터뷰 질문 뽑기', description: '질문 하나로 면접 연습', href: '/learn/interview', icon: FiMic },
  ] as const;

  return (
    <div className="growth-home">
      <StreakPanel summary={summary} />
      <section aria-labelledby="growth-heading" className="growth-activities">
        <h1 id="growth-heading">개발자로 성장하기</h1>
        <div className="growth-cards">
          {cards.map(card => {
            const Icon = card.icon;
            const done = summary.completed.includes(card.kind);
            const content = <>
              <span className="growth-card-icon"><Icon aria-hidden="true" /></span>
              <div className="growth-card-copy"><h2>{card.title}</h2><p>{card.description}</p></div>
              {done
                ? <span className="growth-complete"><FiCheck aria-hidden="true" />완료</span>
                : <FiArrowRight className="growth-card-arrow" aria-hidden="true" />}
            </>;
            return <Link key={card.kind} to={card.href} className={`growth-card${done ? " is-complete" : ""}`}>{content}</Link>;
          })}
        </div>
      </section>
    </div>
  );
}

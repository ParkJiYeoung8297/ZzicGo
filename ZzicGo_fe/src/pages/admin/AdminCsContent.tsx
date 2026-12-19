import { HiOutlineChevronDown } from "react-icons/hi2";
import type { AdminDailyCsDetail } from "../../api/adminDailyCs";

function MarkdownSource({ text }: { text: string | null }) {
  if (!text?.trim()) return <p className="admin-cs-empty">등록된 내용이 없어요.</p>;
  return <pre className="admin-answer-source">{text}</pre>;
}

export default function AdminCsContent({ introduction, questions, review }: Pick<AdminDailyCsDetail, "introduction" | "questions" | "review">) {
  return (
    <>
      <details className="admin-card admin-cs-content-card admin-cs-section-toggle">
        <summary className="admin-card-heading"><h2>머리글</h2><HiOutlineChevronDown aria-hidden="true" /></summary>
        <div className="admin-cs-content-body"><MarkdownSource text={introduction} /></div>
      </details>
      <section className="admin-card admin-cs-content-card">
        <div className="admin-card-heading"><h2>질문 <span className="admin-result-count">{questions.length}개</span></h2></div>
        {questions.length === 0 ? <p className="admin-detail-note">등록된 문항이 없어요.</p> : (
          <ol className="admin-cs-question-list">
            {questions.map(({ id, question, answer }, index) => {
              const title = question.split(/\r?\n/).find(line => line.trim())?.trim().replace(/^#{1,6}\s+/, "") || "제목 없음";
              const source = [question, answer].filter(Boolean).join("\n\n");
              return (
                <li key={id}>
                  <details>
                    <summary>
                      <span className="admin-cs-question-number">{index + 1}</span>
                      <span className="admin-cs-question-title">{title}</span>
                      <HiOutlineChevronDown aria-hidden="true" />
                    </summary>
                    <div className="admin-cs-question-body"><MarkdownSource text={source} /></div>
                  </details>
                </li>
              );
            })}
          </ol>
        )}
      </section>
      <details className="admin-card admin-cs-content-card admin-cs-section-toggle">
        <summary className="admin-card-heading"><h2>바닥글</h2><HiOutlineChevronDown aria-hidden="true" /></summary>
        <div className="admin-cs-content-body"><MarkdownSource text={review} /></div>
      </details>
    </>
  );
}

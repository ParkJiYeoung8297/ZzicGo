import { HiOutlineChevronDown } from "react-icons/hi2";
import type { AdminDailyCsDetail, AdminDailyCsMarkdownUpdate } from "../../api/adminDailyCs";

function MarkdownSource({ text }: { text: string | null }) {
  if (!text?.trim()) return <p className="admin-cs-empty">등록된 내용이 없어요.</p>;
  return <pre className="admin-answer-source">{text}</pre>;
}

function MarkdownEditor({ label, text, onChange, disabled }: {
  label: string;
  text: string | null;
  onChange: (value: string) => void;
  disabled: boolean;
}) {
  return (
    <label className="admin-cs-editor">
      <span>{label}</span>
      <textarea className="admin-answer-source" rows={8} maxLength={100_000}
        value={text ?? ""} onChange={(event) => onChange(event.target.value)} disabled={disabled} spellCheck={false} />
    </label>
  );
}

type Editor = {
  draft: AdminDailyCsMarkdownUpdate;
  onChange: (update: AdminDailyCsMarkdownUpdate) => void;
  pending: boolean;
};

export default function AdminCsContent({ introduction, questions, review, editor }:
  Pick<AdminDailyCsDetail, "introduction" | "questions" | "review"> & { editor?: Editor }) {
  function editQuestion(id: number, field: "question" | "answer", value: string) {
    if (!editor) return;
    const edits = editor.draft.questions ?? [];
    const current = edits.find((edit) => edit.id === id);
    const next = { ...current, id, [field]: value };
    editor.onChange({ questions: current ? edits.map((edit) => edit.id === id ? next : edit) : [...edits, next] });
  }

  return (
    <>
      <details className="admin-card admin-cs-content-card admin-cs-section-toggle" open={editor ? true : undefined}>
        <summary className="admin-card-heading"><h2>머리글</h2><HiOutlineChevronDown aria-hidden="true" /></summary>
        <div className="admin-cs-content-body">
          {editor ? <MarkdownEditor label="머리글 Markdown" text={editor.draft.introduction ?? introduction}
            onChange={(value) => editor.onChange({ introduction: value })} disabled={editor.pending} />
            : <MarkdownSource text={introduction} />}
        </div>
      </details>
      <section className="admin-card admin-cs-content-card">
        <div className="admin-card-heading"><h2>질문 <span className="admin-result-count">{questions.length}개</span></h2></div>
        {questions.length === 0 ? <p className="admin-detail-note">등록된 문항이 없어요.</p> : (
          <ol className="admin-cs-question-list">
            {questions.map(({ id, question, answer }, index) => {
              const title = question.split(/\r?\n/).find(line => line.trim())?.trim().replace(/^#{1,6}\s+/, "") || "제목 없음";
              const source = [question, answer].filter(Boolean).join("\n\n");
              const edit = editor?.draft.questions?.find((item) => item.id === id);
              return (
                <li key={id}>
                  <details open={editor ? true : undefined}>
                    <summary>
                      <span className="admin-cs-question-number">{index + 1}</span>
                      <span className="admin-cs-question-title">{title}</span>
                      <HiOutlineChevronDown aria-hidden="true" />
                    </summary>
                    <div className="admin-cs-question-body">
                      {editor ? <>
                        <MarkdownEditor label={`문항 ${index + 1} 질문 Markdown`} text={edit?.question ?? question}
                          onChange={(value) => editQuestion(id, "question", value)} disabled={editor.pending} />
                        <MarkdownEditor label={`문항 ${index + 1} 답변 Markdown`} text={edit?.answer ?? answer}
                          onChange={(value) => editQuestion(id, "answer", value)} disabled={editor.pending} />
                      </> : <MarkdownSource text={source} />}
                    </div>
                  </details>
                </li>
              );
            })}
          </ol>
        )}
      </section>
      <details className="admin-card admin-cs-content-card admin-cs-section-toggle" open={editor ? true : undefined}>
        <summary className="admin-card-heading"><h2>바닥글</h2><HiOutlineChevronDown aria-hidden="true" /></summary>
        <div className="admin-cs-content-body">
          {editor ? <MarkdownEditor label="바닥글 Markdown" text={editor.draft.review ?? review}
            onChange={(value) => editor.onChange({ review: value })} disabled={editor.pending} />
            : <MarkdownSource text={review} />}
        </div>
      </details>
    </>
  );
}

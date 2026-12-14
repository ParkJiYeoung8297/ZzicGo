import { useEffect, useRef, useState, type MouseEvent, type ReactNode } from "react";
import { HiOutlineArrowLeft, HiOutlineExclamationTriangle, HiOutlineEye, HiOutlineXMark } from "react-icons/hi2";
import { Link, useLocation, useNavigate, useOutletContext, useParams, type To } from "react-router-dom";
import { PATH } from "../../constants/paths";
import type { AdminOutlet } from "./AdminLayout";
import type { AdminMember } from "./adminMembers";
import { csDays, getMockQuestions } from "./adminMockData";

function DetailHeading({ backTo, backLabel, title, action }: {
  backTo: To;
  backLabel: string;
  title: string;
  action?: ReactNode;
}) {
  return (
    <header className="admin-page-heading admin-detail-heading">
      <div>
        <Link className="admin-text-link" to={backTo}><HiOutlineArrowLeft aria-hidden="true" /> {backLabel}</Link>
        <h1>{title}</h1>
      </div>
      {action}
    </header>
  );
}

function DetailFields({ entries }: { entries: readonly (readonly [string, ReactNode])[] }) {
  return (
    <dl className="admin-detail-fields">
      {entries.map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}
    </dl>
  );
}

export function AdminMemberDetailPage() {
  const { memberId } = useParams();
  const { members, withdrawMember } = useOutletContext<AdminOutlet>();
  const navigate = useNavigate();
  const member = members.find(({ id }) => String(id) === memberId);
  const close = () => navigate(PATH.ADMIN_MEMBERS, { replace: true });

  if (!member) {
    return <DetailHeading backTo={PATH.ADMIN_MEMBERS} backLabel="회원 목록" title="회원을 찾을 수 없어요" />;
  }

  return <AdminMemberModal member={member} onClose={close} onWithdraw={async () => { await withdrawMember(member.id); close(); }} />;
}

export function AdminMemberModal({ member, onClose, onWithdraw }: {
  member: AdminMember;
  onClose: () => void;
  onWithdraw: () => Promise<void>;
}) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [confirming, setConfirming] = useState(false);
  const [withdrawing, setWithdrawing] = useState(false);

  useEffect(() => {
    const dialog = dialogRef.current;
    dialog?.showModal();
    return () => dialog?.close();
  }, []);

  return (
    <dialog
      ref={dialogRef}
      className="admin-member-modal"
      aria-labelledby="admin-member-detail-title"
      onCancel={(event) => { event.preventDefault(); onClose(); }}
    >
      <div className="admin-modal-heading">
        <h2 id="admin-member-detail-title">{member.name}</h2>
        <button type="button" className="admin-modal-close" aria-label="회원 상세 닫기" onClick={onClose}>
          <HiOutlineXMark aria-hidden="true" />
        </button>
      </div>
      <DetailFields entries={[
        ["회원 ID", member.id],
        ["이메일", member.email],
        ["가입 방식", member.provider],
        ["가입일", member.date],
        ["최근 로그인", member.lastLogin ? <time dateTime={`${member.lastLogin}+09:00`}>{member.lastLogin.replace("T", " ")}</time> : "기록 없음"],
        ["상태", <span className="admin-status" data-status={member.status}>{member.status}</span>],
      ]} />
      {member.studies && (
        <section className="admin-modal-studies">
          <h3>가입 스터디 <span className="admin-result-count">{member.studies.length}개</span></h3>
          {member.studies.length > 0 ? (
            <ul className="admin-detail-list">{member.studies.map((study) => <li key={study}>{study}</li>)}</ul>
          ) : <p className="admin-detail-note">가입한 스터디가 없어요.</p>}
        </section>
      )}
      <div className="admin-modal-actions">
        <button type="button" className="admin-secondary-button" onClick={onClose}>닫기</button>
        <button type="button" className="admin-danger-button" onClick={() => setConfirming(true)}>회원 탈퇴</button>
      </div>
      {confirming && <WithdrawMemberDialog pending={withdrawing} onCancel={() => setConfirming(false)} onConfirm={async () => {
        setWithdrawing(true);
        try {
          await onWithdraw();
        } finally {
          setWithdrawing(false);
        }
      }} />}
    </dialog>
  );
}

function WithdrawMemberDialog({ pending, onCancel, onConfirm }: {
  pending: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const cancelRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    dialog?.showModal();
    cancelRef.current?.focus();
    return () => dialog?.close();
  }, []);

  return (
    <dialog
      ref={dialogRef}
      className="admin-withdraw-dialog"
      role="alertdialog"
      aria-labelledby="admin-withdraw-title"
      aria-describedby="admin-withdraw-warning"
      onCancel={(event) => {
        event.preventDefault();
        event.stopPropagation();
        onCancel();
      }}
    >
      <HiOutlineExclamationTriangle className="admin-withdraw-icon" aria-hidden="true" />
      <h2 id="admin-withdraw-title">회원 탈퇴 확인</h2>
      <p id="admin-withdraw-warning">회원 탈퇴를 하면 해당 사용자의 모든 데이터가 삭제됩니다. 정말 탈퇴하시겠습니까?</p>
      <div className="admin-modal-actions">
        <button ref={cancelRef} type="button" className="admin-secondary-button" onClick={onCancel} disabled={pending}>취소</button>
        <button type="button" className="admin-danger-button" onClick={onConfirm} disabled={pending}>{pending ? "탈퇴 처리 중" : "탈퇴 확인"}</button>
      </div>
    </dialog>
  );
}

function openPreviewWindow(event: MouseEvent<HTMLAnchorElement>) {
  if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;

  const { availWidth, availHeight } = window.screen;
  const previewWindow = window.open("", "_blank", `popup,width=${availWidth},height=${availHeight},left=0,top=0`);
  if (!previewWindow) return;

  event.preventDefault();
  previewWindow.opener = null;
  previewWindow.location.replace(event.currentTarget.href);
}

export function AdminDataDetailPage() {
  const { dayId } = useParams();
  const { state } = useLocation();
  const backTo = { pathname: PATH.ADMIN_DATA, search: state?.listSearch ?? "" };
  const day = csDays.find(({ day }) => String(day) === dayId);

  if (!day) {
    return <DetailHeading backTo={PATH.ADMIN_DATA} backLabel="데이터 목록" title="회차를 찾을 수 없어요" />;
  }

  const questions = getMockQuestions(day);
  return (
    <>
      <DetailHeading backTo={backTo} backLabel="데이터 목록" title={`Daily CS · Day ${day.day}`}
        action={
          <Link className="admin-primary-button" to={`${PATH.ADMIN_DATA}/${day.day}/preview`} target="_blank" rel="noopener" onClick={openPreviewWindow}>
            <HiOutlineEye aria-hidden="true" /> 미리보기 <span className="sr-only">(새 창)</span>
          </Link>
        } />
      <div className="admin-detail-stack">
        <section className="admin-card">
          <div className="admin-card-heading"><h2>회차 정보</h2></div>
          <DetailFields entries={[
            ["공개 예정일", <time dateTime={day.date}>{day.date}</time>],
            ["문항 수", `${questions.length}개`],
            ["상태", <span className="admin-status" data-status={day.status}>{day.status}</span>],
          ]} />
        </section>
        <section className="admin-card">
          <div className="admin-card-heading"><h2>문항 및 답변</h2></div>
          <ol className="admin-detail-list">
            {questions.map(({ id, title, answer }, index) => (
              <li key={id}>
                <details><summary>{index + 1}. {title}</summary><pre className="admin-answer-source">{answer}</pre></details>
              </li>
            ))}
          </ol>
        </section>
      </div>
    </>
  );
}

export function AdminDataPreviewPage() {
  const { dayId } = useParams();
  const day = csDays.find(({ day }) => String(day) === dayId);

  if (!day) {
    return <DetailHeading backTo={PATH.ADMIN_DATA} backLabel="데이터 목록" title="회차를 찾을 수 없어요" />;
  }

  return (
    <main className="admin-full-preview">
      <iframe
        key={day.day}
        className="admin-cs-preview"
        title={`Daily CS Day ${day.day} 미리보기`}
        src="/daily-cs/index.html?preview=1"
        onLoad={({ currentTarget }) => currentTarget.contentWindow?.postMessage({
          type: "zzicgo:daily-cs-preview",
          date: day.date,
          day: day.day,
          questions: getMockQuestions(day),
        }, window.location.origin)}
      />
    </main>
  );
}

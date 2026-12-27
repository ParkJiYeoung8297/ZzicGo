import { useEffect, useRef, useState, type MouseEvent, type ReactNode } from "react";
import { HiOutlineArrowLeft, HiOutlineCheck, HiOutlineExclamationTriangle, HiOutlineEye, HiOutlinePencilSquare, HiOutlineXMark } from "react-icons/hi2";
import { Link, useLocation, useNavigate, useOutletContext, useParams, type To } from "react-router-dom";
import { PATH } from "../../constants/paths";
import type { AdminOutlet } from "./AdminLayout";
import type { AdminMember } from "./adminMembers";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { AdminSessionExpiredError } from "../../api/adminAuth";
import AdminCsContent from "./AdminCsContent";
import {
  AdminDailyCsNotFoundError, adminDailyCsStatusLabels, fetchAdminDailyCsDay, updateAdminDailyCsMarkdown,
  type AdminDailyCsDetail, type AdminDailyCsMarkdownUpdate,
} from "../../api/adminDailyCs";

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
  const studies = member.studies ?? [];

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
      <section className="admin-modal-studies">
        <h3>가입 스터디 <span className="admin-result-count">{studies.length}개</span></h3>
        {studies.length > 0 ? (
          <ul className="admin-detail-list">{studies.map((study) => <li key={study}>{study}</li>)}</ul>
        ) : <p className="admin-detail-note">참여 중인 스터디가 없어요.</p>}
      </section>
      <div className="admin-modal-actions">
        <button type="button" className="admin-secondary-button" onClick={onClose}>닫기</button>
        <button type="button" className="admin-danger-button" onClick={() => setConfirming(true)}>회원 삭제</button>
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
      <h2 id="admin-withdraw-title">회원을 삭제할까요?</h2>
      <p id="admin-withdraw-warning">회원을 삭제하면 탈퇴 처리와 함께 해당 사용자의 모든 데이터가 삭제되며, 되돌릴 수 없습니다. 정말 삭제하시겠습니까?</p>
      <div className="admin-modal-actions">
        <button ref={cancelRef} type="button" className="admin-secondary-button" onClick={onCancel} disabled={pending}>취소</button>
        <button type="button" className="admin-danger-button" onClick={onConfirm} disabled={pending}>{pending ? "삭제 중" : "삭제"}</button>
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

function useAdminDataDetail() {
  const { dayId } = useParams();
  const navigate = useNavigate();
  const id = Number(dayId);
  const validId = Number.isSafeInteger(id) && id > 0;
  const query = useQuery({
    queryKey: adminDataDetailKey(id),
    queryFn: ({ signal }) => fetchAdminDailyCsDay(id, signal),
    enabled: validId,
    retry: false,
    gcTime: 0,
  });
  useEffect(() => {
    if (query.error instanceof AdminSessionExpiredError) navigate(PATH.ADMIN_LOGIN, { replace: true });
  }, [query.error, navigate]);
  return { ...query, validId };
}

function adminDataDetailKey(id: number) {
  return ["admin-daily-cs-detail", id] as const;
}

function DataDetailStatus({ query, backTo }: { query: ReturnType<typeof useAdminDataDetail>; backTo: To }) {
  if (!query.validId || query.error instanceof AdminDailyCsNotFoundError) {
    return <DetailHeading backTo={backTo} backLabel="데이터 목록" title="회차를 찾을 수 없어요" />;
  }
  return (
    <>
      <DetailHeading backTo={backTo} backLabel="데이터 목록" title="Daily CS" />
      {query.error ? <div className="admin-result-note" role="alert">
        <p>데이터를 불러오지 못했어요.</p>
        <button type="button" className="admin-secondary-button" onClick={() => void query.refetch()} disabled={query.isFetching}>다시 시도</button>
      </div> : <p className="admin-result-note" role="status">데이터를 불러오는 중이에요.</p>}
    </>
  );
}

export function AdminDataDetailPage() {
  const { state } = useLocation();
  const backTo = { pathname: PATH.ADMIN_DATA, search: state?.listSearch ?? "" };
  const query = useAdminDataDetail();
  if (!query.validId || !query.data) return <DataDetailStatus query={query} backTo={backTo} />;
  return <AdminDataDetail key={query.data.summary.id} data={query.data} backTo={backTo} />;
}

function AdminDataDetail({ data, backTo }: { data: AdminDailyCsDetail; backTo: To }) {
  const { summary: day, introduction, questions, review } = data;
  const title = day.day === null ? "Daily CS · 회차 미등록" : `Daily CS · Day ${day.day}`;
  const status = adminDailyCsStatusLabels[day.status];
  const queryClient = useQueryClient();
  const [draft, setDraft] = useState<AdminDailyCsMarkdownUpdate | null>(null);
  const save = useMutation({
    mutationFn: (update: AdminDailyCsMarkdownUpdate) => updateAdminDailyCsMarkdown(day.id, update),
    onSuccess: async (updated) => {
      const detailKey = adminDataDetailKey(day.id);
      await queryClient.cancelQueries({ queryKey: detailKey });
      queryClient.setQueryData(detailKey, updated);
      void queryClient.invalidateQueries({ queryKey: ["admin-daily-cs-days"] });
      setDraft(null);
    },
  });

  function editOrSave() {
    if (!draft) {
      save.reset();
      setDraft({});
    } else if (Object.keys(draft).length === 0) {
      setDraft(null);
    } else {
      save.mutate(draft);
    }
  }

  return (
    <>
      <DetailHeading backTo={backTo} backLabel="데이터 목록" title={title}
        action={
          <div className="admin-cs-detail-actions">
            <Link className="admin-primary-button" to={`${PATH.ADMIN_DATA}/${day.id}/preview`} target="_blank" rel="noopener" onClick={openPreviewWindow}>
              <HiOutlineEye aria-hidden="true" /> 미리보기 <span className="sr-only">(새 창)</span>
            </Link>
            <button type="button" className={draft ? "admin-save-button" : "admin-secondary-button"}
              disabled={save.isPending} onClick={editOrSave}>
              {draft ? <HiOutlineCheck aria-hidden="true" /> : <HiOutlinePencilSquare aria-hidden="true" />}
              {save.isPending ? "저장 중…" : draft ? "수정 완료" : "수정하기"}
            </button>
          </div>
        } />
      {save.isError && <p className="admin-cs-save-error" role="alert">
        {save.error instanceof AdminSessionExpiredError ? "관리자 세션이 만료됐어요. 다시 로그인해 주세요." : save.error.message}
      </p>}
      <div className="admin-detail-stack">
        <section className="admin-card">
          <div className="admin-card-heading"><h2>회차 정보</h2></div>
          <DetailFields entries={[
            ["주제", day.topics.length > 0 ? (
              <ul className="admin-data-topics" aria-label="주제">
                {day.topics.map((topic, index) => <li key={`${index}-${topic}`} className="admin-data-topic">{topic}</li>)}
              </ul>
            ) : <span className="admin-detail-note">주제 미등록</span>],
            ["공개 예정일", <time dateTime={day.scheduledAt.slice(0, 10)}>{day.scheduledAt.slice(0, 10)}</time>],
            ["문항 수", `${questions.length}개`],
            ["상태", <span className="admin-status" data-status={status}>{status}</span>],
          ]} />
        </section>
        <AdminCsContent introduction={introduction} questions={questions} review={review}
          editor={draft ? {
            draft,
            pending: save.isPending,
            onChange: (update) => setDraft((current) => current ? { ...current, ...update } : current),
          } : undefined} />
      </div>
    </>
  );
}

export function AdminDataPreviewPage() {
  const query = useAdminDataDetail();
  if (!query.validId || !query.data || query.error) return <DataDetailStatus query={query} backTo={PATH.ADMIN_DATA} />;
  const { summary: day } = query.data;
  return (
    <main className="admin-full-preview">
      <iframe
        key={day.id}
        className="admin-cs-preview"
        title={`Daily CS ${day.day === null ? day.date : `Day ${day.day}`} 미리보기`}
        src="/daily-cs/index.html?preview=1"
        onLoad={({ currentTarget }) => currentTarget.contentWindow?.postMessage({
          type: "zzicgo:daily-cs-preview",
          date: day.date,
          day: day.day,
          introduction: query.data.introduction,
          review: query.data.review,
          questions: query.data.questions,
        }, window.location.origin)}
      />
    </main>
  );
}

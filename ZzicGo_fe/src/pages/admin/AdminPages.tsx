import { useEffect, useState, type ReactNode } from "react";
import {
  HiOutlineArrowRight, HiOutlineCalendarDays, HiOutlineChartBar,
  HiOutlineDocumentText, HiOutlineMagnifyingGlass, HiOutlineUsers,
} from "react-icons/hi2";
import { Link, useNavigate, useOutletContext, useSearchParams } from "react-router-dom";
import { PATH } from "../../constants/paths";
import { csDays } from "./adminMockData";
import { useQuery } from "@tanstack/react-query";
import { AdminSessionExpiredError } from "../../api/adminAuth";
import { adminDailyCsStatusLabels, fetchAdminDailyCsDays, isAdminDailyCsStatus } from "../../api/adminDailyCs";
import { shiftDate, todayInSeoul, type AdminMember } from "./adminMembers";
import type { AdminOutlet } from "./AdminLayout";
import { AdminMemberModal } from "./AdminDetailPages";

function PageHeading({ title, description, detail }: { title: string; description: string; detail?: ReactNode }) {
  return (
    <header className="admin-page-heading">
      <div><h1>{title}</h1><p>{description}</p></div>
      {detail}
    </header>
  );
}

function Status({ value }: { value: string }) {
  return <span className="admin-status" data-status={value}>{value}</span>;
}

const pageSize = 10;

function paginate<T>(rows: readonly T[], requested: number) {
  const pageCount = Math.max(1, Math.ceil(rows.length / pageSize));
  const page = Number.isInteger(requested) ? Math.max(1, Math.min(requested, pageCount)) : 1;
  const offset = (page - 1) * pageSize;
  return { page, pageCount, visibleRows: rows.slice(offset, offset + pageSize) };
}

function Pagination({ page, pageCount, onPageChange, label }: {
  page: number;
  pageCount: number;
  onPageChange: (page: number) => void;
  label: string;
}) {
  if (pageCount <= 1) return null;
  const firstPage = Math.max(1, Math.min(page - 3, pageCount - 6));
  const pageNumbers = Array.from({ length: Math.min(7, pageCount) }, (_, index) => firstPage + index);

  return (
    <nav className="admin-pagination" aria-label={label}>
      <button type="button" disabled={page === 1} onClick={() => onPageChange(page - 1)}>이전</button>
      {pageNumbers.map((number) => (
        <button type="button" key={number} aria-label={`${number}페이지`} aria-current={number === page ? "page" : undefined}
          onClick={() => onPageChange(number)}>{number}</button>
      ))}
      <button type="button" disabled={page === pageCount} onClick={() => onPageChange(page + 1)}>다음</button>
    </nav>
  );
}

function MemberTable({ rows, showLastLogin = false }: { rows: readonly AdminMember[]; showLastLogin?: boolean }) {
  const { withdrawMember } = useOutletContext<AdminOutlet>();
  const [selected, setSelected] = useState<AdminMember>();
  return (
    <>
      <div className="admin-table-scroll">
        <table className="admin-table">
          <thead><tr><th scope="col">회원</th><th scope="col">가입 방식</th><th scope="col">가입일</th>{showLastLogin && <th scope="col">최근 로그인</th>}<th scope="col">상태</th></tr></thead>
          <tbody>
            {rows.map((member) => (
              <tr key={member.id} className="admin-clickable-row" onClick={(event) => {
                if (!(event.target instanceof Element) || !event.target.closest("button")) setSelected(member);
              }}>
                <th scope="row">
                  <div className="admin-member">
                    <span aria-hidden="true" className="admin-avatar" data-color={member.color}>{member.name.slice(0, 1)}</span>
                    <span>
                      <button type="button" className="admin-row-link" aria-haspopup="dialog" onClick={() => setSelected(member)}>{member.name}</button>
                      <small>{member.email}</small>
                    </span>
                  </div>
                </th>
                <td>{member.provider}</td>
                <td>{member.date}</td>
                {showLastLogin && <td>{member.lastLogin ? <time dateTime={`${member.lastLogin}+09:00`}>{member.lastLogin.replace("T", " ")}</time> : "기록 없음"}</td>}
                <td><Status value={member.status} /></td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td className="admin-empty" colSpan={showLastLogin ? 5 : 4}>조건에 맞는 회원이 없어요.</td></tr>}
          </tbody>
        </table>
      </div>
      {selected && (
        <AdminMemberModal key={selected.id} member={selected} onClose={() => setSelected(undefined)} onWithdraw={async () => {
          await withdrawMember(selected.id);
          setSelected(undefined);
        }} />
      )}
    </>
  );
}

function RegistrationChart({ members, today }: { members: readonly AdminMember[]; today: string }) {
  const days = Array.from({ length: 7 }, (_, index) => {
    const date = shiftDate(today, index - 6);
    return { date, count: members.filter((member) => member.date === date).length };
  });
  const chartMax = Math.max(1, ...days.map(({ count }) => count));

  return (
    <ol className="admin-chart" aria-label="최근 7일 날짜별 신규 가입 수">
      {days.map(({ date, count }) => (
        <li key={date}>
          <div className="admin-bar-track" aria-label={`${date}, ${count}명`}>
            <span className="admin-bar" data-latest={date === today} style={{ height: `${(count / chartMax) * 100}%` }}>
              <span>{count}</span>
            </span>
          </div>
          <time dateTime={date}>{date.slice(5).replace("-", ".")}</time>
        </li>
      ))}
    </ol>
  );
}

export function AdminDashboardPage() {
  const { members, totalMembers } = useOutletContext<AdminOutlet>();
  const today = todayInSeoul();
  const [year, month, day] = today.split("-").map(Number);
  const stats = [
    { label: "전체 회원", value: totalMembers, unit: "명", icon: HiOutlineUsers, color: "blue" },
    { label: "오늘 가입", value: members.filter(({ date }) => date === today).length, unit: "명", icon: HiOutlineChartBar, color: "green" },
    { label: "공개 Daily CS", value: csDays.filter(({ status }) => status === "공개").length, unit: "일", icon: HiOutlineDocumentText, color: "violet" },
  ];

  return (
    <>
      <PageHeading title="운영 현황" description="회원과 Daily CS 운영 현황을 한곳에서 확인하세요."
        detail={<span className="admin-date"><HiOutlineCalendarDays aria-hidden="true" /> {year}년 {month}월 {day}일</span>} />

      <div className="admin-stats">
        {stats.map(({ label, value, unit, icon: Icon, color }) => (
          <section className="admin-stat admin-card" key={label}>
            <span className="admin-stat-icon" data-color={color}><Icon aria-hidden="true" /></span>
            <div><h2>{label}</h2><p>{value}<small>{unit}</small></p></div>
          </section>
        ))}
      </div>

      <div className="admin-dashboard-grid">
        <section className="admin-card admin-chart-card">
          <div className="admin-card-heading"><div><h2>신규 가입 추이</h2><p>최근 7일</p></div></div>
          <RegistrationChart members={members} today={today} />
        </section>
        <section className="admin-card admin-upcoming">
          <div className="admin-card-heading"><div><h2>Daily CS</h2><p>문항 공개 일정</p></div></div>
          <ul>
            {csDays.slice(0, 3).map((day) => (
              <li key={day.day}>
                <div><strong>Day {day.day}</strong><time dateTime={day.date}>{day.date}</time></div>
                <Status value={day.status} />
              </li>
            ))}
          </ul>
          <Link className="admin-text-link" to={PATH.ADMIN_DATA}>데이터 관리 <HiOutlineArrowRight aria-hidden="true" /></Link>
        </section>
      </div>

      <section className="admin-card">
        <div className="admin-card-heading">
          <div><h2>최근 가입 회원</h2><p>가장 최근에 가입한 회원 {Math.min(members.length, 4)}명</p></div>
          <Link className="admin-text-link" to={PATH.ADMIN_MEMBERS}>전체 보기 <HiOutlineArrowRight aria-hidden="true" /></Link>
        </div>
        <MemberTable rows={members.slice(0, 4)} />
      </section>
    </>
  );
}

export function AdminMembersPage() {
  const { members, totalMembers, withdrawnName } = useOutletContext<AdminOutlet>();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("");
  const [requestedPage, setRequestedPage] = useState(1);
  const query = search.trim().toLowerCase();
  const rows = members.filter((member) =>
    (!status || member.status === status) && `${member.name} ${member.email}`.toLowerCase().includes(query),
  );
  const { page, pageCount, visibleRows } = paginate(rows, requestedPage);

  return (
    <>
      <PageHeading title="회원 관리" description="가입 회원과 계정 상태를 확인하세요." />
      <section className="admin-card">
        <div className="admin-card-heading admin-list-heading">
          <h2>회원 목록 <span className="admin-result-count" aria-live="polite">{rows.length}명</span></h2>
          <div className="admin-filters">
            <label className="admin-search">
              <HiOutlineMagnifyingGlass aria-hidden="true" />
              <input type="search" aria-label="회원 검색" placeholder="닉네임 또는 이메일" value={search} onChange={(event) => { setSearch(event.target.value); setRequestedPage(1); }} />
            </label>
            <select aria-label="회원 상태" value={status} onChange={(event) => { setStatus(event.target.value); setRequestedPage(1); }}>
              <option value="">전체 상태</option><option>활동 중</option><option>비활성</option>
            </select>
          </div>
        </div>
        {withdrawnName && <p className="admin-result-note" role="status">{withdrawnName} 회원을 삭제했어요.</p>}
        {totalMembers > members.length && <p className="admin-result-note" role="status">최근 가입한 {members.length}명까지만 표시하고 있어요.</p>}
        <MemberTable rows={visibleRows} showLastLogin />
        <Pagination page={page} pageCount={pageCount} onPageChange={setRequestedPage} label="회원 목록 페이지" />
      </section>
    </>
  );
}

export function AdminDataPage() {
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const detailState = { listSearch: params.toString() };
  const statusParam = params.get("status") ?? "";
  const status = isAdminDailyCsStatus(statusParam) ? statusParam : undefined;
  const requestedPage = Number(params.get("page") ?? 1);
  const page = Number.isSafeInteger(requestedPage) && requestedPage > 0 && requestedPage <= 2147483647 ? requestedPage : 1;
  const { data, error, isPending, isFetching, refetch } = useQuery({
    queryKey: ["admin-daily-cs-days", page, status],
    queryFn: ({ signal }) => fetchAdminDailyCsDays(page - 1, pageSize, status, signal),
    retry: false,
    gcTime: 0,
  });

  useEffect(() => {
    if (error instanceof AdminSessionExpiredError) navigate(PATH.ADMIN_LOGIN, { replace: true });
  }, [error, navigate]);

  useEffect(() => {
    if (data && page > Math.max(1, data.totalPages)) {
      const nextParams = new URLSearchParams(params);
      nextParams.set("page", String(Math.max(1, data.totalPages)));
      setParams(nextParams, { replace: true });
    }
  }, [data, page, params, setParams]);

  return (
    <>
      <PageHeading title="데이터 관리" description="Daily CS 문항과 공개 일정을 확인하세요." />
      <section className="admin-card" aria-busy={isFetching}>
        <div className="admin-card-heading admin-list-heading">
          <h2>Daily CS {data && !error && <span className="admin-result-count" aria-live="polite">{data.totalElements}일</span>}</h2>
          <div className="admin-filters">
            <select aria-label="Daily CS 공개 상태" value={status ?? ""} onChange={(event) => setParams(event.target.value ? { status: event.target.value } : {})}>
              <option value="">전체 상태</option>
              <option value="PUBLISHED">공개</option><option value="SCHEDULED">예약</option><option value="DRAFT">작성 중</option>
            </select>
          </div>
        </div>
        {isPending ? <p className="admin-result-note" role="status">데이터를 불러오는 중이에요.</p> : error ? (
          <div className="admin-result-note" role="alert">
            <p>{error instanceof AdminSessionExpiredError ? "관리자 로그인이 필요해요." : "데이터 목록을 불러오지 못했어요."}</p>
            {!(error instanceof AdminSessionExpiredError) && <button type="button" className="admin-secondary-button" onClick={() => void refetch()} disabled={isFetching}>다시 시도</button>}
          </div>
        ) : data && (
          <>
            <div className="admin-table-scroll">
              <table className="admin-table">
                <thead><tr><th scope="col">회차</th><th scope="col">주제</th><th scope="col" aria-sort="descending">공개 예정일 <span aria-hidden="true">↓</span></th><th scope="col">문항 수</th><th scope="col">상태</th></tr></thead>
                <tbody>
                  {data.days.map((day) => (
                    <tr key={day.id} className="admin-clickable-row" onClick={(event) => {
                      if (!(event.target instanceof Element) || !event.target.closest("a")) navigate(`${PATH.ADMIN_DATA}/${day.id}`, { state: detailState });
                    }}>
                      <th scope="row"><Link className="admin-row-link" to={`${PATH.ADMIN_DATA}/${day.id}`} state={detailState}>{day.day === null ? "회차 미등록" : `Day ${day.day}`}</Link></th>
                      <td>{day.topics.length > 0 ? (
                        <ul className="admin-data-topics" aria-label="주제">
                          {day.topics.map((topic, index) => <li key={`${index}-${topic}`} className="admin-data-topic">{topic}</li>)}
                        </ul>
                      ) : <span className="admin-detail-note">주제 미등록</span>}</td>
                      <td><time dateTime={day.scheduledAt.slice(0, 10)}>{day.scheduledAt.slice(0, 10)}</time></td>
                      <td>{day.questionCount}개</td><td><Status value={adminDailyCsStatusLabels[day.status]} /></td>
                    </tr>
                  ))}
                  {data.days.length === 0 && <tr><td className="admin-empty" colSpan={5}>조건에 맞는 데이터가 없어요.</td></tr>}
                </tbody>
              </table>
            </div>
            <Pagination page={data.page + 1} pageCount={data.totalPages} label="Daily CS 목록 페이지" onPageChange={(next) => {
              const nextParams = new URLSearchParams(params);
              nextParams.set("page", String(next));
              setParams(nextParams);
            }} />
          </>
        )}
      </section>
    </>
  );
}

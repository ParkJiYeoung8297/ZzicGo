import { useState, useEffect, useLayoutEffect, useMemo, useRef } from "react";
import { useParams, useLocation, useNavigate } from "react-router-dom";
import { HiArrowDown } from "react-icons/hi2";
import { useChallengeHistoryInfinite } from "../hooks/useChallengeHistoryInfinite";
import HistoryCard from "../components/history/HistoryCard";
import BackButton from "../components/BackButton";
import VisibilityDropdown from "../components/history/VisibilityDropdown";
import { formatDate } from "../utils/formatDate";
import { getMyUserId } from "../utils/auth";
import { PATH } from "../constants/paths";
import type { HistoryItem } from "../api/chat";

export default function ChallengeHistoryRoomPage() {
  const { challengeId } = useParams();
  const location = useLocation();
  const title = location.state?.title ?? "인증방";
  const [visibility, setVisibility] = useState<"PUBLIC" | "PRIVATE">("PUBLIC");
  const [entry, setEntry] = useState(0);
  const myUserId = getMyUserId();

  return (
    <div className="history-room bg-[#F6E5B1] h-dvh flex flex-col overflow-hidden">
      <div className="p-4 flex shrink-0 justify-between items-center">
        <div className="flex min-w-0 items-center gap-2"><BackButton fallback={PATH.Z1_MY_CHALLENGES} /><h1 className="truncate text-lg font-bold">{title}</h1></div>
        <VisibilityDropdown visibility={visibility} setVisibility={setVisibility} />
      </div>
      <HistoryTimeline
        key={`${challengeId}:${myUserId}:${visibility}:${entry}`}
        challengeId={Number(challengeId)} title={title} visibility={visibility}
        onLatest={() => setEntry(value => value + 1)}
      />
    </div>
  );
}

function HistoryTimeline({ challengeId, title, visibility, onLatest }: {
  challengeId: number;
  title: string;
  visibility: "PUBLIC" | "PRIVATE";
  onLatest: () => void;
}) {
  const navigate = useNavigate();
  const myUserId = getMyUserId();
  const query = useChallengeHistoryInfinite(challengeId, visibility);
  const { data, fetchNextPage, hasNextPage, isFetching, isPending, isError, isFetchNextPageError } = query;
  const scrollRef = useRef<HTMLDivElement>(null);
  const contentRef = useRef<HTMLDivElement>(null);
  const initialized = useRef(false);
  const adjusting = useRef(false);
  const fetching = useRef(false);
  const anchor = useRef<{ id: string; offset: number } | null>(null);
  const pinned = useRef(false);

  const histories = useMemo(() => {
    const unique = new Map<number, HistoryItem>();
    data?.pages.forEach(page => page.histories.forEach(history => unique.set(history.historyId, history)));
    return [...unique.values()].sort((a, b) => a.createdAt.localeCompare(b.createdAt) || a.historyId - b.historyId);
  }, [data]);

  useLayoutEffect(() => {
    const el = scrollRef.current;
    if (!el || !data) return;

    adjusting.current = true;
    if (!initialized.current) {
      el.scrollTop = el.scrollHeight;
      initialized.current = true;
    } else if (anchor.current) {
      const node = el.querySelector<HTMLElement>(`[data-history-id="${anchor.current.id}"]`);
      if (node) {
        el.scrollTop += node.getBoundingClientRect().top - el.getBoundingClientRect().top - anchor.current.offset;
      }
      anchor.current = null;
    }
    pinned.current = el.scrollHeight - el.clientHeight - el.scrollTop < 40;
    const frame = requestAnimationFrame(() => { adjusting.current = false; });
    return () => cancelAnimationFrame(frame);
  }, [data]);

  useEffect(() => {
    const el = scrollRef.current;
    const content = contentRef.current;
    if (!el || !content) return;

    // Keep the latest card in view while images/fonts or the viewport change size.
    const observer = new ResizeObserver(() => {
      if (initialized.current && pinned.current && !anchor.current && !fetching.current) {
        el.scrollTop = el.scrollHeight;
      }
    });
    observer.observe(content);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const loadOlder = async () => {
    const el = scrollRef.current;
    if (!el || fetching.current || isFetching || !hasNextPage || !initialized.current) return;

    const top = el.getBoundingClientRect().top;
    const first = [...el.querySelectorAll<HTMLElement>("[data-history-id]")]
      .find(node => node.getBoundingClientRect().bottom > top);
    if (first) {
      anchor.current = { id: first.dataset.historyId!, offset: first.getBoundingClientRect().top - top };
    }
    pinned.current = false;
    fetching.current = true;
    try {
      const result = await fetchNextPage();
      if (result.isError) anchor.current = null;
    } finally {
      fetching.current = false;
    }
  };

  const handleScroll = () => {
    const el = scrollRef.current;
    if (!el || adjusting.current || !initialized.current) return;

    pinned.current = el.scrollHeight - el.clientHeight - el.scrollTop < 40;
    if (el.scrollTop <= 80 && !isFetchNextPageError) void loadOlder();
  };

  const handleEdit = (history: HistoryItem) => navigate(PATH.GO_HISTORY_EDIT(history.historyId), {
    state: { history, challengeId, title },
  });

  return (
    <>
      <div className="flex min-h-6 justify-between items-center px-4 pb-2 text-sm shrink-0">
        <span role="status">
          {isFetching ? "불러오는 중..." : isFetchNextPageError ? (
            <button type="button" onClick={() => void loadOlder()} className="underline">이전 인증 다시 불러오기</button>
          ) : ""}
        </span>
      </div>
      <div className="relative min-h-0 flex-1">
        <div ref={scrollRef} onScroll={handleScroll}
          className="h-full overflow-x-hidden overflow-y-auto px-4 pb-20 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
          style={{ overflowAnchor: "none" }}>
          <div ref={contentRef} className="flex flex-col gap-4">
            {isPending && <p className="text-center">인증을 불러오는 중...</p>}
            {isError && !data && <div role="alert" className="text-center">
              인증을 불러오지 못했습니다. <button onClick={() => void query.refetch()} className="underline">다시 시도</button>
            </div>}
            {!isPending && !isError && histories.length === 0 && <p className="text-center">아직 인증이 없습니다.</p>}
            {histories.map((history, index) => {
              const isMine = Number(history.userId) === myUserId;
              const currentDate = formatDate(history.createdAt);
              const showDate = index === 0 || currentDate !== formatDate(histories[index - 1].createdAt);
              return <div key={history.historyId} data-history-id={history.historyId}>
                {showDate && <div className="text-center text-gray-600 text-sm my-4">{currentDate}</div>}
                <div className={`flex ${isMine ? "justify-end" : "justify-start"}`}>
                  <HistoryCard item={history} isMine={isMine} visibility={history.visibility} onEdit={isMine ? handleEdit : undefined} />
                </div>
              </div>;
            })}
          </div>
        </div>
        <button
          type="button"
          onClick={onLatest}
          aria-label="최신 인증으로 이동"
          title="최신 인증으로 이동"
          disabled={isPending}
          className="absolute bottom-5 right-5 z-10 flex h-12 w-12 items-center justify-center rounded-full border border-gray-200 bg-white text-gray-700 shadow-lg transition-colors hover:bg-gray-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-gray-500 disabled:opacity-50"
        >
          <HiArrowDown className="h-6 w-6" aria-hidden="true" />
        </button>
      </div>
    </>
  );
}

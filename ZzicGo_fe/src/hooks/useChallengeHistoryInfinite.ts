import { useId } from "react";
import { useInfiniteQuery } from "@tanstack/react-query";
import type { InfiniteData } from "@tanstack/react-query";
import { fetchChatMessages } from "../api/chat";
import type { HistoryResponse } from "../api/chat";
import { getMyUserId } from "../utils/auth";

export function useChallengeHistoryInfinite(
  challengeId: number,
  visibility: "PUBLIC" | "PRIVATE"
) {
  // Re-entering the room starts with a fresh latest page.
  const session = useId();

  return useInfiniteQuery<HistoryResponse, Error, InfiniteData<HistoryResponse>,
    [string, number, string, number | null, string], string | null>({
    queryKey: ["challengeHistory", challengeId, visibility, getMyUserId(), session],
    initialPageParam: null,
    queryFn: ({ pageParam, signal }) => fetchChatMessages({
      roomId: challengeId,
      visibility,
      cursor: pageParam,
      signal,
    }),
    getNextPageParam: (lastPage) => lastPage.hasMore ? lastPage.nextCursor : null,
    enabled: Number.isFinite(challengeId) && challengeId > 0,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
    gcTime: 0,
  });
}

import { adminFetch } from "./adminAuth";

export type AdminDailyCsStatus = "PUBLISHED" | "SCHEDULED" | "DRAFT";

export const adminDailyCsStatusLabels: Record<AdminDailyCsStatus, string> = {
  PUBLISHED: "공개",
  SCHEDULED: "예약",
  DRAFT: "작성 중",
};

export function isAdminDailyCsStatus(value: string): value is AdminDailyCsStatus {
  return value === "PUBLISHED" || value === "SCHEDULED" || value === "DRAFT";
}

export type AdminDailyCsDay = {
  id: number;
  day: number | null;
  topics: string[];
  date: string;
  scheduledAt: string;
  generationCompleted: boolean;
  questionCount: number;
  status: AdminDailyCsStatus;
};

export type AdminDailyCsPage = {
  days: AdminDailyCsDay[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export async function fetchAdminDailyCsDays(
  page: number,
  size: number,
  status?: AdminDailyCsStatus,
  signal?: AbortSignal,
): Promise<AdminDailyCsPage> {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) params.set("status", status);
  const response = await adminFetch(`/cs/days?${params}`, { signal });
  if (!response.ok) throw new Error("Admin Daily CS list failed");
  const body = await response.json();
  if (!body.isSuccess || !body.result) throw new Error("Admin Daily CS list unavailable");
  return body.result;
}

export type AdminDailyCsQuestion = {
  id: number;
  question: string;
  answer: string;
  publishedAt: string;
  published: boolean;
};

export type AdminDailyCsDetail = {
  summary: AdminDailyCsDay;
  introduction: string | null;
  review: string | null;
  questions: AdminDailyCsQuestion[];
};

export type AdminDailyCsMarkdownUpdate = {
  introduction?: string;
  review?: string;
  questions?: Array<{ id: number; question?: string; answer?: string }>;
};

export class AdminDailyCsNotFoundError extends Error {}

export async function fetchAdminDailyCsDay(id: number, signal?: AbortSignal): Promise<AdminDailyCsDetail> {
  const response = await adminFetch(`/cs/days/${id}`, { signal });
  if (response.status === 404) throw new AdminDailyCsNotFoundError();
  if (!response.ok) throw new Error("Admin Daily CS detail failed");
  const body = await response.json();
  if (!body.isSuccess || !body.result) throw new Error("Admin Daily CS detail unavailable");
  return body.result;
}

export async function updateAdminDailyCsMarkdown(id: number, update: AdminDailyCsMarkdownUpdate): Promise<AdminDailyCsDetail> {
  const response = await adminFetch(`/cs/days/${id}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(update),
  });
  if (response.status === 400) throw new Error("질문과 답변을 입력하고, 각 항목이 10만 자 이하인지 확인해 주세요.");
  if (response.status === 404) throw new Error("회차를 찾을 수 없어요.");
  if (response.status === 403) throw new Error("저장 권한을 확인할 수 없어요. 관리자 로그인 상태를 확인해 주세요.");
  if (!response.ok) throw new Error("저장하지 못했어요. 다시 시도해 주세요.");
  const body = await response.json();
  if (!body.isSuccess || !body.result) throw new Error("저장 결과를 확인하지 못했어요. 다시 시도해 주세요.");
  return body.result;
}

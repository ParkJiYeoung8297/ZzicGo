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

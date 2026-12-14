import { redirect, type LoaderFunctionArgs } from "react-router-dom";
import { PATH } from "../constants/paths";
import { AdminSessionExpiredError, adminFetch, requireAdminSession } from "./adminAuth";

export type AdminUserProvider = "NAVER" | "KAKAO" | "GOOGLE";
export type AdminUserStatus = "ACTIVE" | "INACTIVE" | "DELETED";

export type AdminUser = {
  id: number;
  nickname: string;
  email: string;
  provider: AdminUserProvider;
  status: AdminUserStatus;
  createdAt: string;
  lastLoginAt: string | null;
};

export type AdminUserPage = {
  users: AdminUser[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export const ADMIN_MEMBER_LIMIT = 100;

export async function fetchAdminUsers(page: number, size: number, signal?: AbortSignal): Promise<AdminUserPage> {
  const response = await adminFetch(`/users?page=${page}&size=${size}`, { signal });
  if (!response.ok) throw new Error("Admin user list failed");
  const body = await response.json();
  return body.result;
}

export async function withdrawAdminUser(userId: number) {
  const response = await adminFetch(`/users/${userId}`, { method: "DELETE" });
  if (!response.ok) throw new Error("Admin user withdrawal failed");
}

export async function loadAdminMembers({ request }: LoaderFunctionArgs): Promise<AdminUserPage | null | Response> {
  const guard = requireAdminSession();
  if (guard) return guard;

  try {
    return await fetchAdminUsers(0, ADMIN_MEMBER_LIMIT, request.signal);
  } catch (error) {
    if (error instanceof AdminSessionExpiredError) return redirect(PATH.ADMIN_LOGIN);
    if (request.signal.aborted) throw error;
    return null;
  }
}

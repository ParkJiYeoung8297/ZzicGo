import { redirect, type LoaderFunctionArgs } from "react-router-dom";
import { PATH } from "../constants/paths";

export const adminApi = `${(import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "")}/api/z1/admin`;
export const adminGoogleLoginUrl = `${adminApi}/oauth2/authorization/google`;

export type AdminSession = {
  approved: boolean;
  csrfHeaderName: string;
  csrfToken: string;
};

const adminSessionKey = "zzicgo-admin-csrf";

export async function finishAdminGoogleLogin({ request }: LoaderFunctionArgs) {
  if (new URL(request.url).searchParams.get("google") !== "verified") return null;

  let errorCode: string | undefined;
  try {
    const response = await requestAdminLogin(request);
    if (response.ok) {
      const body = await response.json();
      const session: AdminSession = body.result;
      if (!body.isSuccess || !session?.approved
        || typeof session.csrfHeaderName !== "string" || typeof session.csrfToken !== "string") {
        return redirect(`${PATH.ADMIN_LOGIN}?error=unavailable`);
      }
      sessionStorage.setItem(adminSessionKey, JSON.stringify(session));
      return redirect(PATH.ADMIN);
    }

    if (response.status === 401) return redirect(`${PATH.ADMIN_LOGIN}?error=oauth`);
    errorCode = (await response.json()).code;
  } catch (error) {
    if (request.signal.aborted) throw error;
  }

  const errors = new Map([
    ["ADMIN_APPROVAL_REQUIRED", "approval_required"],
    ["ADMIN_EMAIL_VERIFICATION_REQUIRED", "email_verification_required"],
  ]);
  return redirect(`${PATH.ADMIN_LOGIN}?error=${errors.get(errorCode ?? "") ?? "unavailable"}`);
}

export class AdminSessionExpiredError extends Error {}

export function requireAdminSession() {
  return sessionStorage.getItem(adminSessionKey) ? null : redirect(PATH.ADMIN_LOGIN);
}

function requestAdminLogin(request: Request) {
  return fetch(`${adminApi}/login`, {
    method: "POST",
    credentials: "include",
    headers: { "X-Admin-Login": "true" },
    cache: "no-store",
    signal: request.signal,
  });
}

function readAdminSession(): AdminSession | null {
  const storedSession = sessionStorage.getItem(adminSessionKey);
  return storedSession ? JSON.parse(storedSession) : null;
}

export async function adminFetch(path: string, init: RequestInit = {}) {
  const session = readAdminSession();
  const headers = new Headers(init.headers);
  if (session && init.method && init.method !== "GET") headers.set(session.csrfHeaderName, session.csrfToken);
  const response = await fetch(`${adminApi}${path}`, { ...init, headers, credentials: "include", cache: "no-store" });
  if (response.status === 401) {
    sessionStorage.removeItem(adminSessionKey);
    throw new AdminSessionExpiredError();
  }
  return response;
}

export async function logoutAdmin() {
  const session = readAdminSession();
  if (!session) throw new Error("Admin CSRF token unavailable");
  const response = await fetch(`${adminApi}/logout`, {
    method: "POST",
    credentials: "include",
    headers: { [session.csrfHeaderName]: session.csrfToken },
  });
  if (!response.ok) throw new Error("Admin logout failed");
  sessionStorage.removeItem(adminSessionKey);
}

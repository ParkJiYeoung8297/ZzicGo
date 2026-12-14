import type { AdminUser } from "../../api/adminUsers";

export type AdminMember = {
  id: number;
  name: string;
  email: string;
  provider: string;
  date: string;
  status: string;
  color: string;
  lastLogin: string | null;
  studies?: readonly string[];
};

const providerLabels: Record<AdminUser["provider"], string> = { NAVER: "네이버", KAKAO: "카카오", GOOGLE: "구글" };
const statusLabels: Record<AdminUser["status"], string> = { ACTIVE: "활동 중", INACTIVE: "비활성", DELETED: "탈퇴" };
const avatarColors = ["blue", "violet", "green", "orange"] as const;

export function toAdminMember(user: AdminUser): AdminMember {
  return {
    id: user.id,
    name: user.nickname,
    email: user.email,
    provider: providerLabels[user.provider] ?? user.provider,
    date: user.createdAt.slice(0, 10),
    status: statusLabels[user.status] ?? user.status,
    color: avatarColors[user.id % avatarColors.length],
    lastLogin: user.lastLoginAt ? user.lastLoginAt.slice(0, 16) : null,
  };
}

export function todayInSeoul() {
  return new Date().toLocaleDateString("sv-SE", { timeZone: "Asia/Seoul" });
}

export function shiftDate(date: string, days: number) {
  const shifted = new Date(`${date}T00:00:00Z`);
  shifted.setUTCDate(shifted.getUTCDate() + days);
  return shifted.toISOString().slice(0, 10);
}

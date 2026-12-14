import { useState } from "react";
import { HiOutlineCircleStack, HiOutlineSquares2X2, HiOutlineUsers } from "react-icons/hi2";
import { Link, NavLink, Outlet, useLoaderData, useNavigate } from "react-router-dom";
import { AdminSessionExpiredError, logoutAdmin } from "../../api/adminAuth";
import { withdrawAdminUser, type loadAdminMembers } from "../../api/adminUsers";
import { PATH } from "../../constants/paths";
import { toAdminMember, type AdminMember } from "./adminMembers";
import "./admin.css";

const navigation = [
  { to: PATH.ADMIN, label: "운영 현황", icon: HiOutlineSquares2X2 },
  { to: PATH.ADMIN_MEMBERS, label: "회원 관리", icon: HiOutlineUsers },
  { to: PATH.ADMIN_DATA, label: "데이터 관리", icon: HiOutlineCircleStack },
];

export type AdminOutlet = {
  members: readonly AdminMember[];
  totalMembers: number;
  withdrawMember: (id: number) => Promise<void>;
  withdrawnName: string;
};

export default function AdminLayout() {
  const navigate = useNavigate();
  const memberPage = useLoaderData<typeof loadAdminMembers>();
  const [signingOut, setSigningOut] = useState(false);
  const [logoutError, setLogoutError] = useState(false);
  const [members, setMembers] = useState<readonly AdminMember[]>(() => memberPage?.users.map(toAdminMember) ?? []);
  const [totalMembers, setTotalMembers] = useState(memberPage?.totalElements ?? 0);
  const [withdrawnName, setWithdrawnName] = useState("");
  const [withdrawError, setWithdrawError] = useState(false);

  async function withdrawMember(id: number) {
    setWithdrawError(false);
    try {
      await withdrawAdminUser(id);
    } catch (error) {
      if (error instanceof AdminSessionExpiredError) {
        navigate(PATH.ADMIN_LOGIN, { replace: true });
      } else {
        setWithdrawError(true);
      }
      return;
    }
    setWithdrawnName(members.find((member) => member.id === id)?.name ?? "");
    setMembers((current) => current.filter((member) => member.id !== id));
    setTotalMembers((current) => Math.max(0, current - 1));
  }

  async function signOut() {
    setSigningOut(true);
    setLogoutError(false);
    try {
      await logoutAdmin();
      navigate(PATH.ADMIN_LOGIN, { replace: true });
    } catch (error) {
      if (error instanceof AdminSessionExpiredError) navigate(PATH.ADMIN_LOGIN, { replace: true });
      else setLogoutError(true);
    } finally {
      setSigningOut(false);
    }
  }

  const context: AdminOutlet = { members, totalMembers, withdrawMember, withdrawnName };
  return (
    <div className="admin-shell">
      <aside className="admin-sidebar">
        <Link className="admin-brand" to={PATH.ADMIN}>
          <img src="/logo.png" alt="" width="40" height="40" />
          <span><strong>ZzicGo</strong><small>관리자 콘솔</small></span>
        </Link>

        <nav className="admin-nav" aria-label="관리자 메뉴">
          {navigation.map(({ to, label, icon: Icon }) => (
            <NavLink end={to === PATH.ADMIN} key={to} to={to} className="admin-nav-link">
              <Icon aria-hidden="true" /> {label}
            </NavLink>
          ))}
        </nav>
      </aside>

      <div className="admin-workspace">
        <div className="admin-topbar">
          <span>ZzicGo 관리자</span>
          <div className="flex items-center gap-3">
            <span className="admin-preview">샘플 데이터</span>
            <button type="button" className="admin-secondary-button" onClick={signOut} disabled={signingOut}>
              {signingOut ? "로그아웃 중" : "로그아웃"}
            </button>
          </div>
        </div>
        <main className="admin-content">
          {logoutError && <p className="admin-result-note" role="alert">로그아웃하지 못했어요. 다시 시도해 주세요.</p>}
          {!memberPage && <p className="admin-result-note" role="alert">회원 정보를 불러오지 못했어요. 잠시 후 다시 시도해 주세요.</p>}
          {withdrawError && <p className="admin-result-note" role="alert">회원을 탈퇴 처리하지 못했어요. 다시 시도해 주세요.</p>}
          <Outlet context={context} />
        </main>
      </div>
    </div>
  );
}

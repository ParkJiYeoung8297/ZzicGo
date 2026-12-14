import { useState } from "react";
import { HiOutlineCircleStack, HiOutlineSquares2X2, HiOutlineUsers } from "react-icons/hi2";
import { Link, NavLink, Outlet } from "react-router-dom";
import { PATH } from "../../constants/paths";
import { members as mockMembers, type AdminMember } from "./adminMockData";
import "./admin.css";

const navigation = [
  { to: PATH.ADMIN, label: "운영 현황", icon: HiOutlineSquares2X2 },
  { to: PATH.ADMIN_MEMBERS, label: "회원 관리", icon: HiOutlineUsers },
  { to: PATH.ADMIN_DATA, label: "데이터 관리", icon: HiOutlineCircleStack },
];

export type AdminOutlet = {
  members: readonly AdminMember[];
  withdrawMember: (id: number) => void;
  withdrawnName: string;
};

export default function AdminLayout() {
  const [members, setMembers] = useState<readonly AdminMember[]>(mockMembers);
  const [withdrawnName, setWithdrawnName] = useState("");

  function withdrawMember(id: number) {
    setWithdrawnName(members.find((member) => member.id === id)?.name ?? "");
    setMembers((current) => current.filter((member) => member.id !== id));
  }

  const context: AdminOutlet = { members, withdrawMember, withdrawnName };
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
            <Link className="admin-text-link" to={PATH.ADMIN_LOGIN}>관리자 로그인</Link>
          </div>
        </div>
        <main className="admin-content">
          <Outlet context={context} />
        </main>
      </div>
    </div>
  );
}

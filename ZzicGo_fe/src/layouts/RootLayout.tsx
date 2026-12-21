import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import { FiBookOpen, FiCamera, FiHome, FiMenu, FiMic, FiUser, FiX } from 'react-icons/fi';
import { IoIosNotificationsOutline } from 'react-icons/io';
import { usePageTracking } from '../hooks/usePageTracking';
import { useUserInfo } from '../hooks/useUserInfo';
import { PATH } from '../constants/paths';
import { getAccessToken } from '../utils/authStorage';
import BackButton from '../components/BackButton';
import LoginRequired from '../components/auth/LoginRequired';
import './appShell.css';

export default function RootLayout({ publicPage = false }: { publicPage?: boolean }) {
  usePageTracking();
  const { pathname } = useLocation();
  const signedIn = Boolean(getAccessToken());
  const { user } = useUserInfo(!publicPage && signedIn);
  const isHome = pathname.replace(/\/$/, "") === PATH.Z1_MAIN;
  const needsLogin = !publicPage && !isHome && !signedIn;
  const isHistoryRoom = /^\/z1\/challenge\/[^/]+\/history\/?$/.test(pathname);
  const [menuOpen, setMenuOpen] = useState(() => {
    try { return localStorage.getItem('zzicgo:desktop-menu') !== 'closed'; } catch { return true; }
  });
  const [isDesktop, setIsDesktop] = useState(() => window.matchMedia('(min-width: 1024px)').matches);
  const navOpen = isDesktop && menuOpen;
  const menuButton = useRef<HTMLButtonElement>(null);
  const closeButton = useRef<HTMLButtonElement>(null);
  useEffect(() => {
    const media = window.matchMedia('(min-width: 1024px)');
    const change = () => setIsDesktop(media.matches);
    media.addEventListener('change', change);
    return () => media.removeEventListener('change', change);
  }, []);
  const toggleMenu = () => {
    const next = !navOpen;
    setMenuOpen(next);
    try { localStorage.setItem('zzicgo:desktop-menu', next ? 'open' : 'closed'); } catch { /* Keep in memory. */ }
    requestAnimationFrame(() => next ? closeButton.current?.focus() : menuButton.current?.focus());
  };
  return (
    <div className={`app-shell${isDesktop && menuOpen ? ' menu-is-open' : ''}${isHistoryRoom ? ' is-history-room' : ''}${publicPage ? ' is-public-learning' : ''}`}>
      <a className="app-skip" href="#app-content">본문으로 건너뛰기</a>
      <aside id="app-navigation" className="app-sidebar" aria-label="주 메뉴" hidden={!navOpen} onKeyDown={event => {
        if (event.key === 'Escape') toggleMenu();
      }}>
        <div className="app-sidebar-brand"><Link className="app-wordmark" to={PATH.Z1_MAIN}>ZzicGo</Link>
          <button ref={closeButton} className="app-icon-button" onClick={toggleMenu} aria-label="메뉴 접기" aria-controls="app-navigation" aria-expanded={navOpen}><FiX /></button>
        </div>
        <nav className="app-nav">
          <NavLink end to={PATH.Z1_MAIN}><FiHome />홈</NavLink>
          <NavLink to={PATH.Z1_MY_CHALLENGES} className={pathname === '/z1/challenges' ? 'active' : undefined}><FiCamera />챌린지 인증하기</NavLink>
          <div className="app-nav-divider" />
          <NavLink to="/cs"><FiBookOpen />매일 CS</NavLink>
          <NavLink to="/learn/interview"><FiMic />인터뷰 질문</NavLink>
          <NavLink className="app-nav-profile" to="/z1/mypage"><FiUser />마이페이지</NavLink>
        </nav>
      </aside>
      <div className="app-body">
        {!isHistoryRoom && <header className="app-header">
          <div className="app-header-brand">
            {!isDesktop && !isHome && <BackButton fallback={PATH.Z1_MAIN} />}
            {isDesktop && !navOpen && <button ref={menuButton} className="app-icon-button app-menu-toggle" onClick={toggleMenu} aria-label="메뉴 펼치기" aria-controls="app-navigation" aria-expanded={navOpen}><FiMenu /></button>}
            <Link className="app-wordmark" to={PATH.Z1_MAIN}>ZzicGo</Link>
          </div>
          <div className="app-header-actions">
            <span className="app-notification" title="알림"><IoIosNotificationsOutline aria-label="알림" /></span>
            {signedIn ? <Link to="/z1/mypage" className="app-profile" aria-label="마이페이지">
              <img src={user.profileImageUrl || '/profile_cheetah.png'} alt="" />
            </Link> : <Link className="app-login" to={PATH.LOGIN}>로그인</Link>}
          </div>
        </header>}
        {isHistoryRoom && isDesktop && !navOpen && <button ref={menuButton} className="app-icon-button app-room-menu" onClick={toggleMenu} aria-label="메뉴 펼치기" aria-controls="app-navigation" aria-expanded={false}><FiMenu /></button>}
        <main id="app-content" className="app-content" tabIndex={-1}>{needsLogin ? <LoginRequired /> : <Outlet />}</main>
        {!isHistoryRoom && !publicPage && <footer className="app-footer">
          <span>ZzicGo</span>
          <a href="https://iodized-chartreuse-9ca.notion.site/2ae0b06a074280f48f79fe33d68040d7" target="_blank" rel="noopener noreferrer">이용약관</a>
          <a href="https://iodized-chartreuse-9ca.notion.site/2ae0b06a0742809a9fa9e1b1fffa7469" target="_blank" rel="noopener noreferrer">개인정보처리방침</a>
        </footer>}
      </div>
    </div>
  );
}

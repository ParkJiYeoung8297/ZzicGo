import { FcGoogle } from "react-icons/fc";
import { HiOutlineShieldCheck } from "react-icons/hi2";
import { useSearchParams } from "react-router-dom";
import { adminGoogleLoginUrl } from "../../api/adminAuth";
import "./adminLogin.css";

const loginErrors = new Map([
  ["approval_required", "관리자 승인이 필요합니다."],
  ["email_verification_required", "이메일 인증을 완료한 Google 계정으로 로그인해 주세요."],
  ["oauth", "Google 로그인을 완료하지 못했어요. 다시 시도해 주세요."],
  ["unavailable", "관리자 로그인 서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요."],
]);

export default function AdminLoginPage() {
  const [params] = useSearchParams();
  const error = loginErrors.get(params.get("error") ?? "");
  return (
    <main className="admin-login">
      <section className="admin-login-brand">
        <div className="admin-login-wordmark">
          <img src="/logo.png" alt="ZzicGo" width="105" height="105" />
          <span>관리자 콘솔</span>
        </div>

        <div className="admin-login-intro">
          <div>
            <h2>회원과 콘텐츠를<br />한곳에서 관리해요.</h2>
            <p>회원 현황부터 Daily CS 공개 일정까지 살펴보세요.</p>
          </div>

          <div className="admin-login-art" aria-hidden="true">
            <span className="admin-login-orbit" />
            <span className="admin-login-art-dot" />
            <div className="admin-login-logo-tile">
              <img src="/logo.png" alt="" width="180" height="180" />
            </div>
          </div>
        </div>
      </section>

      <section className="admin-login-panel" aria-labelledby="admin-login-title">
        <div className="admin-login-form">
          <h1 id="admin-login-title">관리자 로그인</h1>
          <p className="admin-login-description">ZzicGo 관리자 콘솔에 오신 것을 환영해요.</p>

          <a href={adminGoogleLoginUrl} className="admin-google-button">
            <FcGoogle aria-hidden="true" />
            Google 계정으로 로그인
          </a>
          {error && <p className="admin-login-error" role="alert">{error}</p>}

          <div id="admin-login-status" className="admin-login-note">
            <HiOutlineShieldCheck aria-hidden="true" />
            <div>
              <strong>관리자 계정 안내</strong>
              <p>등록된 Google 계정으로 관리자 콘솔을 이용할 수 있어요.</p>
            </div>
          </div>
        </div>
      </section>
    </main>
  );
}

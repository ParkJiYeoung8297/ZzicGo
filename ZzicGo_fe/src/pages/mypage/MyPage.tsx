// src/pages/MyPage.tsx
import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { Link, useNavigate } from "react-router-dom";
import UserAvatar from "../../components/mypage/UserAvatar";
import InfoRow from "../../components/mypage/InfoRow";
import ActivityHeatmap from "../../components/mypage/ActivityHeatmap";
import { useUserInfo } from "../../hooks/useUserInfo";
import apiClient from "../../api/apiClient";
import { PATH } from "../../constants/paths";
import { clearTokens } from "../../utils/authStorage";

export default function MyPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user } = useUserInfo();
  const [isWithdrawing, setIsWithdrawing] = useState(false);
  const [withdrawalError, setWithdrawalError] = useState("");

  const handleLogout = () => {
    clearTokens();
    delete apiClient.defaults.headers.common["Authorization"];
    navigate(PATH.LOGIN, { replace: true });
  };

  const handleWithdrawal = async () => {
    if (!user.id || isWithdrawing) return;
    if (!window.confirm("탈퇴하면 계정과 활동 기록이 즉시 삭제되며 복구할 수 없습니다. 탈퇴하시겠어요?")) return;

    setWithdrawalError("");
    setIsWithdrawing(true);
    try {
      await apiClient.delete(`/api/z1/users/${user.id}`);
      queryClient.clear();
      handleLogout();
    } catch {
      setWithdrawalError("회원 탈퇴를 완료하지 못했어요. 다시 시도해 주세요.");
      setIsWithdrawing(false);
    }
  };

  return (
    <div className="bg-[#F7E7C4] min-h-screen flex justify-center">
      <div className="w-full max-w-md">

        {/* 🔥 1. 헤더 */}
        <div className="p-5 pb-3">
          <div
            className="flex items-center gap-2 cursor-pointer"
            onClick={() => navigate(-1)}
          >
            <span className="text-2xl">←</span>
            <span className="text-lg font-semibold">마이페이지</span>
          </div>
        </div>

        {/* 🔥 2. 프로필카드 */}
        <div className="px-5 mt-2">
          <div className="bg-white p-6 rounded-3xl shadow-md">
            <div className="flex items-center justify-between">

            <div className="flex items-center gap-4">
              {/* 프로필 이미지 */}
              <UserAvatar size={100} imageUrl={user.profileImageUrl} />

              {/* 오른쪽 영역 → 세로 배치 */}
              <div className="flex flex-col">
                <div className="text-xl font-semibold break-words">
                  {user.nickname}
                </div>

                <button
                  className="bg-[#F7C954] text-gray-800 px-4 py-2 rounded-full text-sm shadow-sm mt-2 w-fit"
                  onClick={() => navigate(PATH.Z1_MY_PROFILE_PAGE)}
                >
                  내 정보 수정 →
                </button>
              </div>
            </div>


            </div>
          </div>
        </div>

        {/* 🔥 3+4. 연타/활동일 + 히트맵 */}
        <div className="relative px-5 mt-4">
          <div className="opacity-40 pointer-events-none">

            {/* 연타/총 활동일 */}
            <div className="grid grid-cols-2 gap-4 mb-4">
              <div className="bg-white p-5 rounded-2xl shadow text-center">
                <div className="text-sm text-gray-600">연타</div>
                <div className="text-xl font-bold">60일 🔥</div>
              </div>

              <div className="bg-white p-5 rounded-2xl shadow text-center">
                <div className="text-sm text-gray-600">총 활동일</div>
                <div className="text-xl font-bold">65일</div>
              </div>
            </div>

            <ActivityHeatmap />
          </div>

          {/* 🔒 준비중 */}
          <div className="absolute inset-0 flex items-center justify-center">
            <div className="bg-gray-300 text-gray-700 px-4 py-2 rounded-full shadow font-medium -translate-y-14">
              ⏳ 준비중인 기능입니다
            </div>
          </div>
        </div>

          <Link
            to="/cs"
            className="mx-5 mt-6 flex items-center justify-between rounded-xl bg-blue-50 px-4 py-4 font-semibold text-blue-600 transition hover:bg-blue-100 hover:text-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-blue-500"
          >
            <span>매일 CS 풀기</span>
            <span aria-hidden="true">→</span>
          </Link>

          <a
            href="/interview"
            className="mx-5 mt-3 flex items-center justify-between rounded-xl bg-indigo-50 px-4 py-4 font-semibold text-indigo-600 transition hover:bg-indigo-100 hover:text-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-500"
          >
            <span>인터뷰 질문 뽑기</span>
            <span aria-hidden="true">→</span>
          </a>

        {/* 🔥 5. 설정 */}
        <div className="mx-5 bg-white mt-6 rounded-xl shadow px-4 py-2">

          <InfoRow
            title="서비스 이용약관"
            onClick={() =>
              window.open(
                "https://iodized-chartreuse-9ca.notion.site/2ae0b06a074280f48f79fe33d68040d7",
                "_blank"
              )
            }
          />
          <InfoRow
            title="개인정보 처리방침"
            onClick={() =>
              window.open(
                "https://iodized-chartreuse-9ca.notion.site/2ae0b06a0742809a9fa9e1b1fffa7469",
                "_blank"
              )
            }
          />
        </div>

        {/* 🔥 6. 로그아웃 */}
        <div className="text-center text-sm mt-6 mb-10 text-gray-400">
          <button type="button" disabled={isWithdrawing} onClick={handleLogout}>
            로그아웃
          </button>
          {" | "}
          <button
            type="button"
            className="disabled:opacity-50"
            disabled={!user.id || isWithdrawing}
            onClick={handleWithdrawal}
          >
            {isWithdrawing ? "탈퇴 처리 중…" : "회원 탈퇴"}
          </button>
          {withdrawalError && (
            <p role="alert" className="mt-2 text-red-700">{withdrawalError}</p>
          )}
        </div>

      </div>
    </div>
  );
}

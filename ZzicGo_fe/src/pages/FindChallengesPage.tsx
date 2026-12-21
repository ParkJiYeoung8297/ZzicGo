import ChallengeCard from "../components/challenge/ChallengeCard";
import { useChallenges } from "../hooks/useChallenges";
import { useMyChallenges } from "../hooks/useMyChallenges";
import { useMemo, useState } from "react";
import apiClient from "../api/apiClient";
import { isAxiosError } from "axios";
import GenericModal from "../components/GeneralModal";
import ChallengeJoinContent from "../components/challenge/ChallengeJoinContent";
import { useNavigate } from "react-router-dom";
import { PATH } from "../constants/paths";

type ParticipationCheck = {
  participated: boolean;
  participationId: number | null;
};


export default function FindChallengesPage() {
  const navigate = useNavigate();
  const { challenges, loading, error, retry } = useChallenges();
  const { myChallenges } = useMyChallenges();

  const [openModal, setOpenModal] = useState(false);
  const [selectedChallenge, setSelectedChallenge] = useState<{
    id: number;
    name: string;
  } | null>(null);

  const participationMap = useMemo<Record<number, ParticipationCheck>>(
    () =>
      Object.fromEntries(
        myChallenges.map((challenge) => [
          challenge.challengeId,
          {
            participated: true,
            participationId: challenge.participationId,
          },
        ])
      ),
    [myChallenges]
  );


  //👇 Challenge 선택 시 팝업 열기
  const handleSelectChallenge = (id: number, name: string) => {
    if (participationMap[id]?.participated) {
      alert("이미 참여 중인 챌린지입니다.");
      return;
    }

    setSelectedChallenge({ id, name });
    setOpenModal(true);
  };

  //👇 참여하기 API 요청
  const handleJoin = async () => {
    const token = localStorage.getItem("accessToken");

    if (!selectedChallenge) return;

    if (!token) {
        alert("로그인이 필요합니다.");
        navigate("/login");
        return;
    }


    try {
      await apiClient.post(`/api/z1/challenges/${selectedChallenge.id}/me`);
      // alert("참여가 완료되었습니다!");
      navigate(PATH.Z1_MY_CHALLENGES);
      setOpenModal(false);
    } catch (err: unknown) {
      alert(
        (isAxiosError(err) && err.response?.data?.message) ||
          "오류가 발생했습니다."
      );
    }
  };

  return (
    <div className="min-h-screen bg-[#F5F5F5] pb-10">
      {/* 헤더 */}
      <div className="px-4 pt-12 bg-white pb-4 shadow-sm">
        <div className="flex items-center gap-2">
          <p className="text-lg font-bold">챌린지 찾아보기</p>
        </div>

        {/* 모달창 */}
          <GenericModal open={openModal} onClose={() => setOpenModal(false)}>
            <ChallengeJoinContent
                challengeName={selectedChallenge?.name || ""}
                onClose={() => setOpenModal(false)}
                onConfirm={handleJoin}
            />
        </GenericModal>

      </div>

      {/* 목록 */}
      <div className="px-4 mt-4">
        {loading && <p role="status">로딩중...</p>}
        {!loading && error && (
          <div role="alert" className="rounded-xl bg-white p-4 text-center">
            <p className="text-gray-700">{error}</p>
            <button
              type="button"
              onClick={retry}
              className="mt-3 rounded-xl app-primary-button bg-[#2563EB] px-4 py-2"
            >
              다시 시도
            </button>
          </div>
        )}
        {!loading && !error && challenges.length === 0 && (
          <p className="py-8 text-center text-gray-500">
            현재 참여할 수 있는 챌린지가 없습니다.
          </p>
        )}

        {challenges.map((item) => (
          <ChallengeCard
            key={item.challengeId}
            challengeId={item.challengeId}
            name={item.name}
            description={item.description}
            participated={participationMap[item.challengeId]?.participated}
            onClick={() => handleSelectChallenge(item.challengeId, item.name)}
          />
        ))}
      </div>
    </div>
  );
}

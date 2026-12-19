import { useEffect, useState } from "react";
import apiClient from "../api/apiClient";

export interface Challenge {
  challengeId: number;
  name: string;
  description: string;
}

export function useChallenges() {
  const [challenges, setChallenges] = useState<Challenge[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let active = true;

    apiClient
      .get("/api/z1/challenges/")
      .then((res) => {
        if (res.data?.isSuccess === false || !Array.isArray(res.data?.result)) {
          throw new Error("Invalid challenge list response");
        }
        if (active) setChallenges(res.data.result);
      })
      .catch(() => {
        if (active) setError("챌린지 목록을 불러오지 못했습니다.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [attempt]);

  const retry = () => {
    setError(null);
    setLoading(true);
    setAttempt((previous) => previous + 1);
  };

  return { challenges, loading, error, retry };
}

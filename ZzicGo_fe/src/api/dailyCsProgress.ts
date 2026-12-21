import apiClient from './apiClient';

export interface DailyCsProgress {
  date: string;
  completedQuestionIds: number[];
  completed: boolean;
  completedAt: string | null;
}

export async function getCsDayProgress(date: string): Promise<DailyCsProgress> {
  const response = await apiClient.get(`/api/z1/cs/me/days/${date}`);
  return response.data.result;
}

export async function getCsProgress(from: string, to: string): Promise<DailyCsProgress[]> {
  const response = await apiClient.get('/api/z1/cs/me/progress', { params: { from, to } });
  return response.data.result;
}

export async function setCsCompletion(questionId: number, date: string, completed: boolean): Promise<DailyCsProgress> {
  if (completed) {
    const response = await apiClient.put(`/api/z1/cs/me/questions/${questionId}`);
    return response.data.result;
  }
  await apiClient.delete(`/api/z1/cs/me/questions/${questionId}`);
  return getCsDayProgress(date);
}

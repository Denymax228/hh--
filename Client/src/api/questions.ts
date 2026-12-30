import { apiGet, apiSend } from "./client.ts";
import type { QuestionRanking } from "./companies.ts";

export type Question = {
  id: string;
  canonicalText: string;
  phrasings: string[];
  occurrenceCount: number;
  createdAt: string;
};

export type QuestionCompanyStat = {
  companyId: string;
  companyName: string;
  occurrenceCount: number;
};

export type QuestionCompanyStats = {
  questionId: string;
  companies: QuestionCompanyStat[];
};

export function getQuestion(id: string, signal?: AbortSignal) {
  return apiGet<Question>(`/api/v1/questions/${id}`, signal);
}

export function listQuestions(from: string, to: string, page: number, signal?: AbortSignal) {
  const params = new URLSearchParams({ from, to, page: String(page), size: "12" });
  return apiGet<QuestionRanking>(`/api/v1/stats/questions?${params}`, signal);
}

export function getQuestionCompanies(id: string, from: string, to: string, signal?: AbortSignal) {
  const params = new URLSearchParams({ from, to });
  return apiGet<QuestionCompanyStats>(`/api/v1/stats/questions/${id}/companies?${params}`, signal);
}

export type ModeratedQuestion = {
  id: string;
  canonicalText: string;
  occurrenceCount: number;
};

export type ModeratedQuestionPage = {
  content: ModeratedQuestion[];
  page: number;
  size: number;
  totalElements: number;
};

export function listModerationQuestions(query: string, page: number, signal?: AbortSignal) {
  const params = new URLSearchParams({ page: String(page), size: "12" });
  if (query.trim()) {
    params.set("query", query.trim());
  }
  return apiGet<ModeratedQuestionPage>(`/api/v1/moderation/questions?${params}`, signal);
}

export function updateModerationQuestion(id: string, canonicalText: string) {
  return apiSend<Question>("PATCH", `/api/v1/moderation/questions/${id}`, { canonicalText });
}

export function deleteModerationQuestion(id: string) {
  return apiSend<void>("DELETE", `/api/v1/moderation/questions/${id}`);
}

export function deleteModerationQuestions(questionIds: string[]) {
  return apiSend<void>("POST", "/api/v1/moderation/questions/delete", { questionIds });
}

import { apiGet } from "./client.ts";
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

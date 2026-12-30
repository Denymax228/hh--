import { apiGet } from "./client.ts";

export type Company = {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  createdAt: string;
  updatedAt: string;
  similarity: number | null;
};

export type CompanyPage = {
  content: Company[];
  page: number;
  size: number;
  totalElements: number;
};

export type CompanyStats = {
  companyId: string;
  from: string;
  to: string;
  questionCount: number;
  occurrenceCount: number;
};

export type RankedQuestion = {
  questionId: string;
  canonicalText: string;
  occurrenceCount: number;
};

export type QuestionRanking = {
  content: RankedQuestion[];
  page: number;
  size: number;
  totalElements: number;
};

export function listCompanies(query: string, page: number, signal?: AbortSignal) {
  const params = new URLSearchParams({ page: String(page), size: "12" });
  if (query.trim()) {
    params.set("query", query.trim());
  }
  return apiGet<CompanyPage>(`/api/v1/companies?${params}`, signal);
}

export function getCompany(id: string, signal?: AbortSignal) {
  return apiGet<Company>(`/api/v1/companies/${id}`, signal);
}

export function period() {
  const to = new Date();
  const from = new Date(to);
  from.setFullYear(to.getFullYear() - 1);
  return { from: isoDate(from), to: isoDate(to) };
}

export function getCompanyStats(id: string, from: string, to: string, signal?: AbortSignal) {
  const params = new URLSearchParams({ from, to });
  return apiGet<CompanyStats>(`/api/v1/companies/${id}/stats?${params}`, signal);
}

export function getCompanyQuestions(id: string, from: string, to: string, signal?: AbortSignal, page = 0) {
  const params = new URLSearchParams({ from, to, page: String(page), size: "20" });
  return apiGet<QuestionRanking>(`/api/v1/companies/${id}/questions?${params}`, signal);
}

function isoDate(date: Date) {
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

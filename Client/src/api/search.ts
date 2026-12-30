import { apiGet } from "./client.ts";

export type SearchHit = {
  type: "company" | "question" | "technology" | "track";
  id: string;
  title: string;
  companyId: string | null;
  questionId: string | null;
};

export type SearchPage = {
  content: SearchHit[];
};

export function searchSuggestions(query: string, signal?: AbortSignal, type?: SearchHit["type"]) {
  const params = new URLSearchParams({ query, limit: "8" });
  if (type) {
    params.set("type", type);
  }
  return apiGet<SearchPage>(`/api/v1/search?${params.toString()}`, signal);
}

import { apiGet } from "./client.ts";

export type TextCorrection = {
  suggestion: string | null;
};

export function correctText(text: string, signal?: AbortSignal) {
  const params = new URLSearchParams({ text });
  return apiGet<TextCorrection>(`/api/v1/text-corrections?${params.toString()}`, signal);
}

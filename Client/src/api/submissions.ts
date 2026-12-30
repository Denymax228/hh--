import { apiGet, apiSend } from "./client.ts";

export type QuestionMatch = {
  questionId: string;
  canonicalText: string;
  score: number;
  matchType: string;
  confidence: string;
};

export type SubmissionQuestion = {
  id: string;
  position: number;
  rawText: string;
  normalizedText: string;
  resolution: string | null;
  resolvedQuestionId: string | null;
  linkedExistingQuestion: boolean;
  matches: QuestionMatch[];
};

export type SimilarSubmission = {
  id: string;
  status: string;
  overlap: number;
  approved: boolean;
};

export type Submission = {
  id: string;
  authorId: string;
  status: string;
  requestedCompanyId: string | null;
  proposedCompanyName: string | null;
  resolvedCompanyId: string | null;
  interviewDate: string;
  track: string | null;
  grade: string | null;
  technologies: string[];
  moderatorId: string | null;
  moderationComment: string | null;
  decidedAt: string | null;
  createdAt: string;
  questions: SubmissionQuestion[];
  similarSubmissions: SimilarSubmission[];
};

export type SubmissionPage = {
  content: Submission[];
  page: number;
  size: number;
  totalElements: number;
};

export type QuestionDecision = {
  submissionQuestionId: string;
  action: "LINK" | "CREATE";
  questionId?: string;
};

export type CreateSubmissionInput = {
  companyId?: string;
  proposedCompanyName?: string;
  interviewDate: string;
  track: string;
  grade: string;
  technologies: string[];
  questions: string[];
};

export const tracks = [
  { id: "BACKEND", label: "Бэкенд", placeholder: "Например: Java, Spring" },
  { id: "FRONTEND", label: "Фронтенд", placeholder: "Например: React, TypeScript" },
  { id: "MOBILE", label: "Мобайл", placeholder: "Например: Kotlin, Swift" },
  { id: "QA", label: "QA", placeholder: "Например: Selenium, Postman" },
  { id: "DEVOPS", label: "DevOps", placeholder: "Например: Docker, Kubernetes" },
  { id: "DATA", label: "Data Science", placeholder: "Например: Python, Pandas" },
  { id: "ANALYTICS", label: "Аналитика", placeholder: "Например: SQL, Python" },
  { id: "FULLSTACK", label: "Фулстек", placeholder: "Например: Java, React" },
] as const;

export const grades = [
  { id: "TRAINEE", label: "Стажёр" },
  { id: "JUNIOR", label: "Джуниор" },
  { id: "MIDDLE", label: "Мидл" },
  { id: "SENIOR", label: "Сеньор" },
] as const;

export function technologyPlaceholder(track: string | null) {
  return tracks.find((item) => item.id === track)?.placeholder ?? "Например: Java, Spring";
}

export function vacancyLabel(submission: { track?: string | null; grade?: string | null; technologies?: string[] }) {
  const track = tracks.find((item) => item.id === submission.track)?.label ?? submission.track;
  const grade = grades.find((item) => item.id === submission.grade)?.label;
  const stack = (submission.technologies ?? []).join(", ");
  return [track, stack, grade].filter(Boolean).join(" · ");
}

export function statusLabel(status: string) {
  if (status === "PENDING") {
    return "На модерации";
  }
  if (status === "APPROVED") {
    return "Опубликован";
  }
  if (status === "REJECTED") {
    return "Отклонён";
  }
  return "Статус неизвестен";
}

export function statusExplanation(status: string) {
  if (status === "PENDING") {
    return "Отзыв на проверке. После публикации вопросы попадут в каталог и статистику компании.";
  }
  if (status === "APPROVED") {
    return "Отзыв опубликован. Вопросы уже учитываются в каталоге.";
  }
  if (status === "REJECTED") {
    return "Отзыв отклонён и в каталог не попал.";
  }
  return null;
}

export function companyLabel(submission: Pick<Submission, "proposedCompanyName" | "requestedCompanyId">) {
  if (submission.proposedCompanyName) {
    return submission.proposedCompanyName;
  }
  if (submission.requestedCompanyId) {
    return "Компания из каталога";
  }
  return "Компания не указана";
}

export function listMySubmissions(page: number, signal?: AbortSignal) {
  const params = new URLSearchParams({ page: String(page), size: "12" });
  return apiGet<SubmissionPage>(`/api/v1/submissions?${params}`, signal);
}

export function getSubmission(id: string, signal?: AbortSignal) {
  return apiGet<Submission>(`/api/v1/submissions/${id}`, signal);
}

export function createSubmission(input: CreateSubmissionInput, signal?: AbortSignal) {
  return apiSend<Submission>("POST", "/api/v1/submissions", input, signal);
}

export function listModeration(status: string, page: number, signal?: AbortSignal) {
  const params = new URLSearchParams({ page: String(page), size: "12" });
  if (status) {
    params.set("status", status);
  }
  return apiGet<SubmissionPage>(`/api/v1/moderation/submissions?${params}`, signal);
}

export function getModerationSubmission(id: string, signal?: AbortSignal) {
  return apiGet<Submission>(`/api/v1/moderation/submissions/${id}`, signal);
}

export function approveSubmission(
  id: string,
  body: {
    existingCompanyId?: string;
    create?: { name: string; description?: string };
    rememberProposedNameAsAlias: boolean;
    questions: QuestionDecision[];
    comment?: string;
  },
) {
  return apiSend<Submission>("POST", `/api/v1/moderation/submissions/${id}/approve`, body);
}

export function rejectSubmission(id: string, comment: string) {
  return apiSend<Submission>("POST", `/api/v1/moderation/submissions/${id}/reject`, { comment });
}

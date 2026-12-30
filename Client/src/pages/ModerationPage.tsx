import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { companyLabel, listModeration, vacancyLabel, type SubmissionPage } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { AuthPrompt } from "../components/AuthPrompt.tsx";
import { ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { Pager } from "../components/Pager.tsx";
import { Chip } from "../components/Chip.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { StatusBadge } from "../components/StatusBadge.tsx";
import { formatIsoDate } from "../format.ts";
import { ModerationQuestionsPanel } from "./ModerationQuestionsPanel.tsx";
import { useDocumentTitle } from "../useDocumentTitle.ts";

const moderationPageCache = new Map<string, SubmissionPage>();

function moderationCacheKey(status: string, page: number) {
  return `${status}\0${page}`;
}

const filters = [
  { id: "PENDING", label: "На модерации" },
  { id: "APPROVED", label: "Опубликованные" },
  { id: "REJECTED", label: "Отклонённые" },
  { id: "QUESTIONS", label: "Вопросы" },
] as const;

export function ModerationPage() {
  const auth = useAuth();
  const [params, setParams] = useSearchParams();
  const status = filters.some((filter) => filter.id === params.get("status")) ? (params.get("status") as string) : "PENDING";
  const questionsTab = status === "QUESTIONS";
  const page = parsePage(params.get("page"));
  const cached = questionsTab ? null : (moderationPageCache.get(moderationCacheKey(status, page)) ?? null);
  const [result, setResult] = useState<SubmissionPage | null>(cached);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!cached);
  const [reloadToken, setReloadToken] = useState(0);
  useDocumentTitle("Модерация");

  useEffect(() => {
    if (!auth.ready || !auth.moderator || questionsTab) {
      setLoading(false);
      return;
    }
    const controller = new AbortController();
    const key = moderationCacheKey(status, page);
    const cachedPage = moderationPageCache.get(key) ?? null;
    if (cachedPage) {
      setResult(cachedPage);
    }
    setLoading(true);
    setError(null);
    listModeration(status, page, controller.signal)
      .then((data) => {
        moderationPageCache.set(key, data);
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось загрузить очередь. Попробуйте ещё раз."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [auth.moderator, auth.ready, page, questionsTab, reloadToken, status]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;
  const pageMissing = Boolean(result && result.content.length === 0 && page > 0 && result.totalElements > 0);

  return (
    <PageMain width="catalog">
      <div className="flex flex-col gap-section">
        <div className="space-y-3">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Модерация</h1>
          <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
            {questionsTab
              ? "Исправьте формулировку или полностью удалите вопрос из каталога, статистики и автодополнения."
              : "Проверьте отзывы кандидатов перед публикацией в каталоге."}
          </p>
        </div>
        {!auth.ready ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Проверяем вход…
          </p>
        ) : null}
        {auth.ready && !auth.authenticated ? (
          <AuthPrompt
            allowRegister={false}
            description="Войдите как модератор, чтобы открыть очередь отзывов. Если вы кандидат, каталог компаний и вопросов открыт без этой страницы."
          />
        ) : null}
        {auth.ready && auth.authenticated && !auth.moderator ? (
          <EmptyState
            kind="lock"
            title="Нет доступа к очереди модерации"
            description="Эта страница доступна только модераторам. Если вы кандидат, откройте свои отзывы или каталог компаний."
            actions={
              <>
                <ButtonLink to="/reviews" variant="primary">
                  Мои отзывы
                </ButtonLink>
                <ButtonLink to="/companies" variant="outline">
                  Открыть компании
                </ButtonLink>
              </>
            }
          />
        ) : null}
        {auth.moderator ? (
          <div className="flex flex-wrap gap-2">
            {filters.map((filter) => (
              <Chip
                key={filter.id}
                aria-pressed={status === filter.id}
                onClick={() => setFilter(setParams, filter.id)}
              >
                {filter.label}
              </Chip>
            ))}
          </div>
        ) : null}
        {auth.moderator && questionsTab ? (
          <ModerationQuestionsPanel page={page} onPageChange={(next) => setFilter(setParams, status, next)} />
        ) : null}
        {!questionsTab ? (
          <>
            <p className="sr-only" aria-live="polite">
              {loading && auth.moderator ? "Загружаем отзывы…" : ""}
            </p>
            {loading && auth.moderator && !result ? (
              <p className="text-sm text-muted md:text-base">Загружаем отзывы…</p>
            ) : null}
            {error ? (
              <LoadError
                message={error}
                onRetry={() => setReloadToken((value) => value + 1)}
                onLogin={error.startsWith("Сессия") ? () => void auth.login() : undefined}
              />
            ) : null}
            {pageMissing ? (
              <EmptyState
                kind="queue"
                title="Такой страницы нет"
                description="Откройте первую страницу очереди."
                actions={
                  <ButtonLink to={status === "PENDING" ? "/moderation" : `/moderation?status=${status}`} variant="outline">
                    К первой странице
                  </ButtonLink>
                }
              />
            ) : null}
            {auth.moderator && result && result.content.length === 0 && !pageMissing ? (
              <EmptyState
                kind="queue"
                title={status === "PENDING" ? "Очередь пуста" : "В этом статусе отзывов нет"}
                description={
                  status === "PENDING"
                    ? "Новых отзывов на проверке нет. Можно открыть опубликованные или отклонённые."
                    : "Проверьте другие фильтры: на модерации, опубликованные и отклонённые."
                }
              />
            ) : null}
            {result && result.content.length > 0 ? (
              <div aria-busy={loading}>
                {result.content.map((submission) => (
                  <CatalogLink key={submission.id} to={`/moderation/${submission.id}`}>
                    <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
                      <h2 className="min-w-0 break-words text-lg font-semibold tracking-tight text-graphite">
                        {companyLabel(submission)}
                      </h2>
                      <StatusBadge status={submission.status} />
                    </div>
                    <p className="mt-1 text-sm text-soft">Собеседование {formatIsoDate(submission.interviewDate)}</p>
                    {vacancyLabel(submission) ? (
                      <p className="mt-1 break-words text-sm text-soft">{vacancyLabel(submission)}</p>
                    ) : null}
                  </CatalogLink>
                ))}
              </div>
            ) : null}
            {result ? (
              <Pager
                page={page}
                totalPages={totalPages}
                onPrevious={() => setFilter(setParams, status, page - 1)}
                onNext={() => setFilter(setParams, status, page + 1)}
              />
            ) : null}
          </>
        ) : null}
      </div>
    </PageMain>
  );
}

function parsePage(value: string | null) {
  const page = Number(value ?? "0");
  return Number.isInteger(page) && page > 0 ? page : 0;
}

function setFilter(setParams: ReturnType<typeof useSearchParams>[1], status: string, page = 0) {
  const next = new URLSearchParams();
  if (status !== "PENDING") {
    next.set("status", status);
  }
  if (page > 0) {
    next.set("page", String(page));
  }
  setParams(next);
}

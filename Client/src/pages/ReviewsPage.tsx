import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { companyLabel, listMySubmissions, vacancyLabel, type SubmissionPage } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { AuthPrompt } from "../components/AuthPrompt.tsx";
import { Button, ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { Pager } from "../components/Pager.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { StatusBadge } from "../components/StatusBadge.tsx";
import { formatIsoDate, questionCount } from "../format.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

const reviewsPageCache = new Map<string, SubmissionPage>();

function reviewsCacheKey(userId: string, page: number) {
  return `${userId}\0${page}`;
}

export function ReviewsPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const page = parsePage(params.get("page"));
  const cached = auth.userId ? (reviewsPageCache.get(reviewsCacheKey(auth.userId, page)) ?? null) : null;
  const [result, setResult] = useState<SubmissionPage | null>(cached);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!cached);
  const [reloadToken, setReloadToken] = useState(0);
  useDocumentTitle("Мои отзывы");

  useEffect(() => {
    if (!auth.ready) {
      return;
    }
    if (!auth.authenticated) {
      setLoading(false);
      setResult(null);
      return;
    }
    const controller = new AbortController();
    const key = reviewsCacheKey(auth.userId ?? "", page);
    const cachedPage = reviewsPageCache.get(key) ?? null;
    if (cachedPage) {
      setResult(cachedPage);
    }
    setLoading(true);
    setError(null);
    listMySubmissions(page, controller.signal)
      .then((data) => {
        reviewsPageCache.set(key, data);
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось загрузить отзывы. Попробуйте ещё раз."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [auth.authenticated, auth.ready, auth.userId, page, reloadToken]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;
  const pageMissing = Boolean(result && result.content.length === 0 && page > 0 && result.totalElements > 0);

  return (
    <PageMain width="catalog">
      <div className="flex flex-col gap-section">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
          <div className="space-y-3">
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Мои отзывы</h1>
            <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
              Статус модерации ваших отзывов. Полный текст другим посетителям не показывается.
            </p>
          </div>
          {auth.authenticated && result && result.content.length > 0 ? (
            <Button variant="primary" className="w-full shrink-0 sm:w-auto" onClick={() => navigate("/reviews/new")}>
              Рассказать о собеседовании
            </Button>
          ) : null}
        </div>
        {!auth.ready ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Проверяем вход…
          </p>
        ) : null}
        {auth.ready && !auth.authenticated ? (
          <AuthPrompt description="Войдите, чтобы видеть статусы своих отзывов и отправить новый." />
        ) : null}
        <p className="sr-only" aria-live="polite">
          {loading && auth.authenticated ? "Загружаем отзывы…" : ""}
        </p>
        {loading && auth.authenticated && !result ? (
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
            kind="review"
            title="Такой страницы нет"
            description="Откройте первую страницу списка отзывов."
            actions={
              <ButtonLink to="/reviews" variant="outline">
                К первой странице
              </ButtonLink>
            }
          />
        ) : null}
        {result && result.content.length === 0 && !pageMissing ? (
          <EmptyState
            kind="review"
            title="Отзывов пока нет"
            description="Укажите компанию и вопросы, которые вам задавали. Сначала отзыв проверит модератор."
            actions={
              <Button variant="primary" onClick={() => navigate("/reviews/new")}>
                Рассказать о собеседовании
              </Button>
            }
          />
        ) : null}
        {result && result.content.length > 0 ? (
          <div aria-busy={loading}>
            {result.content.map((submission) => (
              <CatalogLink key={submission.id} to={`/reviews/${submission.id}`}>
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
                <p className="mt-1 text-sm text-muted tabular-nums">{questionCount(submission.questions.length)}</p>
              </CatalogLink>
            ))}
          </div>
        ) : null}
        {result ? (
          <Pager
            page={page}
            totalPages={totalPages}
            onPrevious={() => setPage(setParams, page - 1)}
            onNext={() => setPage(setParams, page + 1)}
          />
        ) : null}
      </div>
    </PageMain>
  );
}

function parsePage(value: string | null) {
  const page = Number(value ?? "0");
  return Number.isInteger(page) && page > 0 ? page : 0;
}

function setPage(setParams: ReturnType<typeof useSearchParams>[1], page: number) {
  const next = new URLSearchParams();
  if (page > 0) {
    next.set("page", String(page));
  }
  setParams(next);
}

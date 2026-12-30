import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import {
  getCompany,
  getCompanyQuestions,
  getCompanyStats,
  period,
  type Company,
  type CompanyStats,
  type QuestionRanking,
} from "../api/companies.ts";
import { BackLink } from "../components/BackLink.tsx";
import { Button, ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { formatNumber, mentionCount } from "../format.ts";
import { isUsableQuestionText } from "../questionQuality.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

export function CompanyPage() {
  const { id = "" } = useParams();
  const [company, setCompany] = useState<Company | null>(null);
  const [stats, setStats] = useState<CompanyStats | null>(null);
  const [questions, setQuestions] = useState<QuestionRanking | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);
  const [reloadToken, setReloadToken] = useState(0);
  const [loadingMore, setLoadingMore] = useState(false);
  useDocumentTitle(status === "missing" ? "Компания не найдена" : (company?.name ?? "Компания"));

  useEffect(() => {
    const controller = new AbortController();
    const range = period();
    setStatus("loading");
    setError(null);
    Promise.all([
      getCompany(id, controller.signal),
      getCompanyStats(id, range.from, range.to, controller.signal),
      getCompanyQuestions(id, range.from, range.to, controller.signal),
    ])
      .then(([nextCompany, nextStats, nextQuestions]) => {
        setCompany(nextCompany);
        setStats(nextStats);
        setQuestions({
          ...nextQuestions,
          content: nextQuestions.content.filter((question) => isUsableQuestionText(question.canonicalText)),
        });
        setStatus("ready");
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        if (caught instanceof ApiError && caught.status === 404) {
          setStatus("missing");
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось открыть компанию. Попробуйте ещё раз."));
        setStatus("error");
      });
    return () => controller.abort();
  }, [id, reloadToken]);

  async function loadMore() {
    if (!questions || loadingMore) {
      return;
    }
    const nextPage = questions.page + 1;
    if (nextPage * questions.size >= questions.totalElements && questions.content.length >= questions.totalElements) {
      return;
    }
    setLoadingMore(true);
    const range = period();
    try {
      const next = await getCompanyQuestions(id, range.from, range.to, undefined, nextPage);
      const usable = next.content.filter((question) => isUsableQuestionText(question.canonicalText));
      setQuestions((current) =>
        current
          ? {
              ...next,
              content: [...current.content, ...usable],
            }
          : { ...next, content: usable },
      );
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось загрузить остальные вопросы. Попробуйте ещё раз."));
    } finally {
      setLoadingMore(false);
    }
  }

  const hasMore = Boolean(questions && questions.content.length < questions.totalElements);

  return (
    <PageMain>
      <div className="flex flex-col gap-section">
        <BackLink to="/companies">К каталогу компаний</BackLink>
        {status === "loading" ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Загружаем компанию…
          </p>
        ) : null}
        {status === "missing" ? (
          <EmptyState
            heading="h1"
            kind="search"
            title="Компания не найдена"
            description="Возможно, ссылка устарела или компания ещё не опубликована. Откройте каталог и найдите компанию по названию."
            actions={
              <ButtonLink to="/companies" variant="primary">
                Открыть каталог компаний
              </ButtonLink>
            }
          />
        ) : null}
        {status === "error" ? (
          <LoadError
            message={error ?? "Не удалось открыть компанию. Попробуйте ещё раз."}
            onRetry={() => setReloadToken((value) => value + 1)}
          />
        ) : null}
        {status === "ready" && company && stats && questions ? (
          <>
            <div className="space-y-3">
              <h1 className="break-words text-3xl font-bold tracking-tight text-graphite md:text-4xl">{company.name}</h1>
              {company.description ? (
                <p className="break-words text-sm leading-relaxed text-soft md:text-base">{company.description}</p>
              ) : null}
            </div>
            <div>
              <p className="text-sm text-muted">За последние 12 месяцев</p>
              <dl className="mt-3 flex flex-wrap gap-x-10 gap-y-4">
                <div>
                  <dt className="text-sm text-soft">Уникальных вопросов</dt>
                  <dd className="mt-1 text-2xl font-bold tracking-tight text-graphite tabular-nums">{formatNumber(stats.questionCount)}</dd>
                </div>
                <div>
                  <dt className="text-sm text-soft">Всего упоминаний</dt>
                  <dd className="mt-1 text-2xl font-bold tracking-tight text-graphite tabular-nums">{formatNumber(stats.occurrenceCount)}</dd>
                </div>
              </dl>
            </div>
            <section className="space-y-3">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Частые вопросы</h2>
              {questions.content.length === 0 ? (
                <EmptyState
                  kind="catalog"
                  title="За год опубликованных вопросов нет"
                  description="По этой компании за последние 12 месяцев нет вопросов в каталоге. Можно открыть общий список вопросов или рассказать о своём собеседовании."
                  actions={
                    <>
                      <ButtonLink to="/questions" variant="primary">
                        Открыть вопросы
                      </ButtonLink>
                      <ButtonLink to="/reviews/new" variant="outline">
                        Рассказать о собеседовании
                      </ButtonLink>
                    </>
                  }
                />
              ) : (
                <div>
                  {questions.content.map((question) => (
                    <CatalogLink key={question.questionId} to={`/questions/${question.questionId}`}>
                      <h3 className="break-words text-lg font-semibold tracking-tight text-graphite">{question.canonicalText}</h3>
                      <p className="mt-1 text-sm text-muted tabular-nums">{mentionCount(question.occurrenceCount)}</p>
                    </CatalogLink>
                  ))}
                </div>
              )}
              {hasMore ? (
                <Button variant="outline" disabled={loadingMore} onClick={() => void loadMore()}>
                  {loadingMore ? "Загружаем вопросы…" : "Показать ещё вопросы"}
                </Button>
              ) : null}
              {error && status === "ready" ? (
                <LoadError message={error} onRetry={() => void loadMore()} />
              ) : null}
            </section>
          </>
        ) : null}
      </div>
    </PageMain>
  );
}

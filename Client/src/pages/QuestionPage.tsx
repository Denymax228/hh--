import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import { period } from "../api/companies.ts";
import { getQuestion, getQuestionCompanies, type Question, type QuestionCompanyStats } from "../api/questions.ts";
import { BackLink } from "../components/BackLink.tsx";
import { ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { mentionCount, timesCount } from "../format.ts";
import { isUsableQuestionText } from "../questionQuality.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

export function QuestionPage() {
  const { id = "" } = useParams();
  const [question, setQuestion] = useState<Question | null>(null);
  const [companies, setCompanies] = useState<QuestionCompanyStats | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);
  const [reloadToken, setReloadToken] = useState(0);
  useDocumentTitle(status === "missing" ? "Вопрос не найден" : (question?.canonicalText ?? "Вопрос"));

  useEffect(() => {
    const controller = new AbortController();
    const range = period();
    setStatus("loading");
    setError(null);
    Promise.all([getQuestion(id, controller.signal), getQuestionCompanies(id, range.from, range.to, controller.signal)])
      .then(([nextQuestion, nextCompanies]) => {
        setQuestion(nextQuestion);
        setCompanies(nextCompanies);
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
        setError(apiErrorMessage(caught, "Не удалось открыть вопрос. Попробуйте ещё раз."));
        setStatus("error");
      });
    return () => controller.abort();
  }, [id, reloadToken]);

  return (
    <PageMain>
      <div className="flex flex-col gap-section">
        <BackLink to="/questions">К списку вопросов</BackLink>
        {status === "loading" ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Загружаем вопрос…
          </p>
        ) : null}
        {status === "missing" ? (
          <EmptyState
            heading="h1"
            kind="search"
            title="Вопрос не найден"
            description="Возможно, ссылка устарела или вопрос ещё не опубликован. Откройте список вопросов и выберите формулировку из каталога."
            actions={
              <ButtonLink to="/questions" variant="primary">
                Открыть список вопросов
              </ButtonLink>
            }
          />
        ) : null}
        {status === "error" ? (
          <LoadError
            message={error ?? "Не удалось открыть вопрос. Попробуйте ещё раз."}
            onRetry={() => setReloadToken((value) => value + 1)}
          />
        ) : null}
        {status === "ready" && question && companies ? (
          <>
            <div className="space-y-3">
              <h1 className="break-words text-3xl font-bold tracking-tight text-graphite md:text-4xl">{question.canonicalText}</h1>
              <p className="text-sm text-muted">Встречался в опубликованных отзывах {timesCount(question.occurrenceCount)}</p>
            </div>
            {question.phrasings.filter((phrasing) => isUsableQuestionText(phrasing)).length > 0 ? (
              <section className="space-y-3">
                <h2 className="text-lg font-semibold tracking-tight text-graphite">Как формулировали кандидаты</h2>
                <ul className="space-y-2">
                  {question.phrasings
                    .filter((phrasing) => isUsableQuestionText(phrasing))
                    .map((phrasing) => (
                      <li key={phrasing} className="break-words text-sm leading-relaxed text-soft md:text-base">
                        {phrasing}
                      </li>
                    ))}
                </ul>
              </section>
            ) : null}
            <section className="space-y-3">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Компании за последние 12 месяцев</h2>
              {companies.companies.length === 0 ? (
                <EmptyState
                  kind="catalog"
                  title="За год компаний с этим вопросом нет"
                  description="Вопрос есть в каталоге, но за последние 12 месяцев он не встречался в опубликованных отзывах. Можно открыть каталог компаний или список вопросов."
                  actions={
                    <>
                      <ButtonLink to="/companies" variant="primary">
                        Открыть компании
                      </ButtonLink>
                      <ButtonLink to="/questions" variant="outline">
                        Открыть вопросы
                      </ButtonLink>
                    </>
                  }
                />
              ) : (
                <div>
                  {companies.companies.map((company) => (
                    <CatalogLink key={company.companyId} to={`/companies/${company.companyId}`}>
                      <h3 className="break-words text-lg font-semibold tracking-tight text-graphite">{company.companyName}</h3>
                      <p className="mt-1 text-sm text-muted tabular-nums">{mentionCount(company.occurrenceCount)}</p>
                    </CatalogLink>
                  ))}
                </div>
              )}
            </section>
          </>
        ) : null}
      </div>
    </PageMain>
  );
}

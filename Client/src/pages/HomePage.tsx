import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { listCompanies, period, type Company, type RankedQuestion } from "../api/companies.ts";
import { listQuestions } from "../api/questions.ts";
import { Button, ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { SearchBar } from "../components/SearchBar.tsx";
import { mentionCount } from "../format.ts";
import { isUsableQuestionText } from "../questionQuality.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

let homeCatalogCache: { companies: Company[]; questions: RankedQuestion[] } | null = null;

export function HomePage() {
  const [companies, setCompanies] = useState<Company[] | null>(homeCatalogCache?.companies ?? null);
  const [questions, setQuestions] = useState<RankedQuestion[] | null>(homeCatalogCache?.questions ?? null);
  const [catalogFailed, setCatalogFailed] = useState(false);
  const [reloadToken, setReloadToken] = useState(0);
  useDocumentTitle();

  useEffect(() => {
    const controller = new AbortController();
    const range = period();
    Promise.all([
      listCompanies("", 0, controller.signal),
      listQuestions(range.from, range.to, 0, controller.signal),
    ])
      .then(([companyPage, questionPage]) => {
        const nextCompanies = companyPage.content;
        const nextQuestions = questionPage.content.filter((question) => isUsableQuestionText(question.canonicalText));
        homeCatalogCache = { companies: nextCompanies, questions: nextQuestions };
        setCompanies(nextCompanies);
        setQuestions(nextQuestions);
        setCatalogFailed(false);
      })
      .catch(() => {
        if (controller.signal.aborted) {
          return;
        }
        if (!homeCatalogCache) {
          setCompanies([]);
          setQuestions([]);
          setCatalogFailed(true);
        }
      });
    return () => controller.abort();
  }, [reloadToken]);

  const previewCompanies = companies?.slice(0, 6) ?? [];
  const previewQuestions = questions?.slice(0, 5) ?? [];
  const catalogReady = companies !== null && questions !== null;
  const catalogEmpty = catalogReady && !catalogFailed && previewCompanies.length === 0 && previewQuestions.length === 0;

  return (
    <PageMain width="catalog">
      <div className="flex flex-col gap-section short:gap-4 md:gap-section-lg">
        <div className="mx-auto flex max-w-4xl flex-col gap-4 text-center short:gap-3 md:gap-6">
          <div className="space-y-2 md:space-y-3">
            <h1 className="text-2xl font-bold tracking-tight text-balance text-graphite short:text-xl md:text-4xl short:md:text-2xl">
              Подготовьтесь к собеседованию по вопросам, которые уже задавали кандидатам
            </h1>
            <p className="mx-auto max-w-2xl text-sm leading-relaxed text-muted short:hidden md:text-base">
              Найдите компанию и откройте частые вопросы.
            </p>
          </div>
          <SearchBar />
        </div>

        <p className="sr-only" aria-live="polite">
          {!catalogReady ? "Загружаем каталог…" : ""}
        </p>
        {!catalogReady ? (
          <p className="text-sm text-muted md:text-base">Загружаем каталог…</p>
        ) : null}

        {catalogFailed ? (
          <EmptyState
            title="Каталог сейчас не открылся"
            description="Не удалось загрузить компании и вопросы. Попробуйте ещё раз или откройте список компаний."
            actions={
              <>
                <Button
                  variant="primary"
                  onClick={() => {
                    setCompanies(null);
                    setQuestions(null);
                    setReloadToken((value) => value + 1);
                  }}
                >
                  Попробовать ещё раз
                </Button>
                <ButtonLink to="/companies" variant="outline">
                  Открыть компании
                </ButtonLink>
              </>
            }
          />
        ) : null}

        {catalogEmpty ? (
          <EmptyState
            title="В каталоге пока нет опубликованных вопросов"
            description="Компании и вопросы появятся здесь после модерации отзывов."
            actions={
              <ButtonLink to="/reviews/new" variant="primary">
                Рассказать о собеседовании
              </ButtonLink>
            }
          />
        ) : null}

        {catalogReady && !catalogFailed && !catalogEmpty ? (
          <div className="grid gap-8 md:grid-cols-2">
            <section className="space-y-3">
              <div className="flex flex-wrap items-end justify-between gap-3">
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Компании</h2>
                <Link
                  to="/companies"
                  className="inline-flex min-h-11 items-center text-sm font-medium text-primary-action focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                >
                  Все компании
                </Link>
              </div>
              {previewCompanies.length > 0 ? (
                <div>
                  {previewCompanies.map((company) => (
                    <CatalogLink key={company.id} to={`/companies/${company.id}`}>
                      <h3 className="break-words text-lg font-semibold tracking-tight text-graphite">{company.name}</h3>
                    </CatalogLink>
                  ))}
                </div>
              ) : (
                <EmptyState title="Компаний пока нет" description="Они появятся после публикации отзывов." />
              )}
            </section>
            <section className="space-y-3">
              <div className="flex flex-wrap items-end justify-between gap-3">
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Частые вопросы за год</h2>
                <Link
                  to="/questions"
                  className="inline-flex min-h-11 items-center text-sm font-medium text-primary-action focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                >
                  Все вопросы
                </Link>
              </div>
              {previewQuestions.length > 0 ? (
                <div>
                  {previewQuestions.map((question) => (
                    <CatalogLink key={question.questionId} to={`/questions/${question.questionId}`}>
                      <h3 className="break-words text-lg font-semibold tracking-tight text-graphite">
                        {question.canonicalText}
                      </h3>
                      <p className="mt-1 text-sm text-muted tabular-nums">{mentionCount(question.occurrenceCount)}</p>
                    </CatalogLink>
                  ))}
                </div>
              ) : (
                <EmptyState
                  title="Вопросов за год пока нет"
                  description="Откройте список вопросов и выберите более широкий период."
                  actions={
                    <ButtonLink to="/questions" variant="outline">
                      Открыть вопросы
                    </ButtonLink>
                  }
                />
              )}
            </section>
          </div>
        ) : null}

        <section className="flex flex-col gap-4 border-t border-line pt-8 short:gap-3 short:pt-4 md:flex-row md:items-center md:justify-between">
          <div className="space-y-2">
            <h2 className="text-xl font-semibold tracking-tight text-graphite">Только что прошли собеседование?</h2>
            <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
              Запишите компанию и вопросы, которые вам задавали.
            </p>
          </div>
          <ButtonLink to="/reviews/new" variant="outline" className="w-full shrink-0 md:w-auto">
            Рассказать о собеседовании
          </ButtonLink>
        </section>
      </div>
    </PageMain>
  );
}

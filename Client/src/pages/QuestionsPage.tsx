import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { period, type QuestionRanking } from "../api/companies.ts";
import { listQuestions } from "../api/questions.ts";
import { Button, ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { Pager } from "../components/Pager.tsx";
import { Chip } from "../components/Chip.tsx";
import { DatePicker } from "../components/DatePicker.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { SearchBar } from "../components/SearchBar.tsx";
import { formatIsoDate, isIsoDate, mentionCount } from "../format.ts";
import { isUsableQuestionText } from "../questionQuality.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

const questionsPageCache = new Map<string, QuestionRanking>();

function questionsCacheKey(from: string, to: string, page: number) {
  return `${from}\0${to}\0${page}`;
}

const ranges = [
  { id: "30", label: "30 дней", days: 30 },
  { id: "90", label: "90 дней", days: 90 },
  { id: "365", label: "Год", days: 365 },
  { id: "all", label: "Всё время", days: null },
] as const;

export function QuestionsPage() {
  const [params, setParams] = useSearchParams();
  const initial = period();
  const fromParam = params.get("from");
  const toParam = params.get("to");
  const from = isIsoDate(fromParam) ? fromParam : initial.from;
  const to = isIsoDate(toParam) ? toParam : initial.to;
  const invalidDates = Boolean((fromParam && !isIsoDate(fromParam)) || (toParam && !isIsoDate(toParam)));
  const page = parsePage(params.get("page"));
  const cached = questionsPageCache.get(questionsCacheKey(from, to, page)) ?? null;
  const [result, setResult] = useState<QuestionRanking | null>(cached);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!cached);
  const [reloadToken, setReloadToken] = useState(0);
  const [datesOpen, setDatesOpen] = useState(false);
  const rangeError = from > to;
  const activeRange = ranges.find((range) => sameRange(range.days, from, to))?.id;
  useDocumentTitle("Вопросы");

  useEffect(() => {
    if (invalidDates) {
      setLoading(false);
      setResult(null);
      setError("В ссылке указан некорректный период. Выберите даты ещё раз.");
      return;
    }
    if (rangeError) {
      setLoading(false);
      setResult(null);
      setError("Начало периода должно быть не позже конца периода.");
      return;
    }
    const controller = new AbortController();
    const key = questionsCacheKey(from, to, page);
    const cachedPage = questionsPageCache.get(key) ?? null;
    if (cachedPage) {
      setResult(cachedPage);
    }
    setLoading(true);
    setError(null);
    listQuestions(from, to, page, controller.signal)
      .then((data) => {
        const next = {
          ...data,
          content: data.content.filter((question) => isUsableQuestionText(question.canonicalText)),
        };
        questionsPageCache.set(key, next);
        setResult(next);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось загрузить вопросы. Попробуйте ещё раз."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [from, invalidDates, page, rangeError, reloadToken, to]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;
  const pageMissing = Boolean(result && result.content.length === 0 && page > 0 && result.totalElements > 0);

  function applyRange(days: number | null) {
    const nextTo = today();
    const nextFrom = days == null ? "2000-01-01" : shiftDays(nextTo, days);
    setDatesOpen(false);
    setRange(setParams, nextFrom, nextTo, 0);
  }

  const showDates = datesOpen;

  return (
    <PageMain width="catalog">
      <div className="flex flex-col gap-section">
        <div className="flex flex-col gap-4">
          <div className="space-y-3">
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Вопросы</h1>
            <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
              {activeRange === "all"
                ? "Сначала вопросы, которые встречались чаще. Период: всё время."
                : `Сначала вопросы, которые встречались чаще. Период: ${formatIsoDate(from)} — ${formatIsoDate(to)}.`}
            </p>
          </div>
          <SearchBar />
          <div className="space-y-4">
            <div className="flex flex-wrap items-center gap-2">
              {ranges.map((range) => (
                <Chip
                  key={range.id}
                  aria-pressed={activeRange === range.id}
                  onClick={() => applyRange(range.days)}
                >
                  {range.label}
                </Chip>
              ))}
              <button
                type="button"
                className="inline-flex min-h-11 items-center text-sm font-medium text-primary-action focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                aria-expanded={showDates}
                onClick={() => setDatesOpen((open) => !open)}
              >
                {showDates ? "Скрыть даты" : "Указать даты"}
              </button>
            </div>
            {showDates ? (
              <div className="grid gap-4 md:grid-cols-2">
                <div className="block space-y-2">
                  <span id="period-from-label" className="text-sm font-medium text-soft">
                    Начало периода
                  </span>
                  <DatePicker
                    labelledBy="period-from-label"
                    value={fromParam && !isIsoDate(fromParam) ? fromParam : from}
                    max={to}
                    clearLabel="Сбросить период"
                    onChange={(next) => {
                      setDatesOpen(true);
                      setRange(setParams, next || period().from, to, 0);
                    }}
                  />
                </div>
                <div className="block space-y-2">
                  <span id="period-to-label" className="text-sm font-medium text-soft">
                    Конец периода
                  </span>
                  <DatePicker
                    labelledBy="period-to-label"
                    value={toParam && !isIsoDate(toParam) ? toParam : to}
                    min={from}
                    clearLabel="Сбросить период"
                    onChange={(next) => {
                      setDatesOpen(true);
                      setRange(setParams, from, next || period().to, 0);
                    }}
                  />
                </div>
              </div>
            ) : null}
          </div>
        </div>
        <p className="sr-only" aria-live="polite">
          {loading && !invalidDates && !rangeError ? "Загружаем вопросы…" : ""}
        </p>
        {loading && !result && !invalidDates && !rangeError ? (
          <p className="text-sm text-muted md:text-base">Загружаем вопросы…</p>
        ) : null}
        {error ? (
          <LoadError
            message={error}
            onRetry={invalidDates || rangeError ? undefined : () => setReloadToken((value) => value + 1)}
          />
        ) : null}
        {invalidDates || rangeError ? (
          <Button variant="outline" onClick={() => setRange(setParams, initial.from, initial.to, 0)}>
            Вернуть период по умолчанию
          </Button>
        ) : null}
        {pageMissing ? (
          <EmptyState
            kind="search"
            title="Такой страницы нет"
            description="В этом периоде меньше страниц. Откройте первую страницу списка."
            actions={
              <ButtonLink
                to={`/questions?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`}
                variant="outline"
              >
                К первой странице
              </ButtonLink>
            }
          />
        ) : null}
        {result && result.content.length === 0 && !pageMissing ? (
          <EmptyState
            kind="catalog"
            title={activeRange === "all" ? "Опубликованных вопросов пока нет" : "За этот период вопросов нет"}
            description={
              activeRange === "all"
                ? "Вопросы появятся после модерации отзывов. Пока можно открыть каталог компаний или рассказать о своём собеседовании."
                : "Выберите другой период или покажите вопросы за всё время."
            }
            actions={
              activeRange === "all" ? (
                <>
                  <ButtonLink to="/companies" variant="primary">
                    Открыть компании
                  </ButtonLink>
                  <ButtonLink to="/reviews/new" variant="outline">
                    Рассказать о собеседовании
                  </ButtonLink>
                </>
              ) : (
                <>
                  <Button variant="primary" onClick={() => applyRange(null)}>
                    Показать за всё время
                  </Button>
                  <ButtonLink to="/companies" variant="outline">
                    Открыть компании
                  </ButtonLink>
                </>
              )
            }
          />
        ) : null}
        {result && result.content.length > 0 ? (
          <div aria-busy={loading}>
            {result.content.map((question) => (
              <CatalogLink key={question.questionId} to={`/questions/${question.questionId}`}>
                <h2 className="break-words text-lg font-semibold tracking-tight text-graphite">
                  {question.canonicalText}
                </h2>
                <p className="mt-1 text-sm text-muted tabular-nums">{mentionCount(question.occurrenceCount)}</p>
              </CatalogLink>
            ))}
          </div>
        ) : null}
        {result ? (
          <Pager
            page={page}
            totalPages={totalPages}
            onPrevious={() => setRange(setParams, from, to, page - 1)}
            onNext={() => setRange(setParams, from, to, page + 1)}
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

function setRange(setParams: ReturnType<typeof useSearchParams>[1], from: string, to: string, page: number) {
  const next = new URLSearchParams();
  next.set("from", from);
  next.set("to", to);
  if (page > 0) {
    next.set("page", String(page));
  }
  setParams(next);
}

function sameRange(days: number | null, from: string, to: string) {
  if (to !== today()) {
    return false;
  }
  if (days == null) {
    return from === "2000-01-01";
  }
  return from === shiftDays(to, days);
}

function today() {
  return isoDate(new Date());
}

function shiftDays(iso: string, days: number) {
  const date = new Date(`${iso}T00:00:00`);
  date.setDate(date.getDate() - days);
  return isoDate(date);
}

function isoDate(date: Date) {
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

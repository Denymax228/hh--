import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { period, type QuestionRanking } from "../api/companies.ts";
import { listQuestions } from "../api/questions.ts";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";
import { Chip } from "../components/Chip.tsx";
import { DatePicker } from "../components/DatePicker.tsx";

const ranges = [
  { id: "30", label: "30 дней", days: 30 },
  { id: "90", label: "90 дней", days: 90 },
  { id: "365", label: "Год", days: 365 },
  { id: "all", label: "Всё время", days: null },
] as const;

export function QuestionsPage() {
  const [params, setParams] = useSearchParams();
  const initial = period();
  const from = params.get("from") ?? initial.from;
  const to = params.get("to") ?? initial.to;
  const page = parsePage(params.get("page"));
  const [result, setResult] = useState<QuestionRanking | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const rangeError = from > to;

  useEffect(() => {
    if (rangeError) {
      setLoading(false);
      setResult(null);
      setError("Дата начала должна быть не позже даты окончания.");
      return;
    }
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    listQuestions(from, to, page, controller.signal)
      .then((data) => {
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setResult(null);
        setError(apiErrorMessage(caught, "Не удалось загрузить вопросы."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [from, page, rangeError, to]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;
  const activeRange = ranges.find((range) => sameRange(range.days, from, to))?.id;

  function applyRange(days: number | null) {
    const nextTo = today();
    const nextFrom = days == null ? "2000-01-01" : shiftDays(nextTo, days);
    setRange(setParams, nextFrom, nextTo, 0);
  }

  return (
    <main className="relative z-10 mx-auto w-full max-w-7xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <div className="space-y-3">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Вопросы</h1>
          <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
            Все вопросы, которые уже встречались на собеседованиях. Сначала самые частые.
          </p>
        </div>
        <Card className="space-y-6">
          <div className="flex flex-wrap gap-2">
            {ranges.map((range) => (
              <Chip
                key={range.id}
                aria-pressed={activeRange === range.id}
                className={activeRange === range.id ? "ring-2 ring-primary-action" : ""}
                onClick={() => applyRange(range.days)}
              >
                {range.label}
              </Chip>
            ))}
          </div>
          <div className="grid gap-4 md:grid-cols-2">
            <label className="block space-y-2">
              <span className="text-sm font-medium text-soft">С</span>
              <DatePicker value={from} max={to} onChange={(next) => setRange(setParams, next || period().from, to, 0)} />
            </label>
            <label className="block space-y-2">
              <span className="text-sm font-medium text-soft">По</span>
              <DatePicker value={to} min={from} onChange={(next) => setRange(setParams, from, next || period().to, 0)} />
            </label>
          </div>
        </Card>
        {loading ? <p className="text-sm text-muted md:text-base">Загружаем вопросы…</p> : null}
        {error ? (
          <Card>
            <p className="text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {!loading && result && result.content.length === 0 ? (
          <Card>
            <h2 className="text-xl font-semibold tracking-tight text-graphite">За этот период вопросов нет</h2>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">
              Вопросы появляются здесь после публикации отзывов.
            </p>
          </Card>
        ) : null}
        {result && result.content.length > 0 ? (
          <div className="space-y-6">
            {result.content.map((question, index) => (
              <Link
                key={question.questionId}
                to={`/questions/${question.questionId}`}
                className="block rounded-2xl focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
              >
                <Card>
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <h2 className="text-xl font-semibold tracking-tight text-graphite">{question.canonicalText}</h2>
                    <span className="text-sm text-muted">{page * result.size + index + 1}</span>
                  </div>
                  <p className="mt-2 text-sm text-soft">{mentionCount(question.occurrenceCount)}</p>
                </Card>
              </Link>
            ))}
          </div>
        ) : null}
        {result && totalPages > 1 ? (
          <div className="flex items-center gap-3">
            <Button variant="outline" disabled={page <= 0} onClick={() => setRange(setParams, from, to, page - 1)}>
              Назад
            </Button>
            <span className="text-sm text-muted">
              {page + 1} из {totalPages}
            </span>
            <Button variant="outline" disabled={page + 1 >= totalPages} onClick={() => setRange(setParams, from, to, page + 1)}>
              Дальше
            </Button>
          </div>
        ) : null}
      </div>
    </main>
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

function mentionCount(count: number) {
  const mod10 = count % 10;
  const mod100 = count % 100;
  const word =
    mod10 === 1 && mod100 !== 11 ? "упоминание" : mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14) ? "упоминания" : "упоминаний";
  return `${count} ${word}`;
}

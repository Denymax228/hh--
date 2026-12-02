import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { companyLabel, listModeration, statusLabel, vacancyLabel, type SubmissionPage } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";
import { Chip } from "../components/Chip.tsx";

const filters = [
  { id: "PENDING", label: "На модерации" },
  { id: "APPROVED", label: "Опубликованные" },
  { id: "REJECTED", label: "Отклонённые" },
] as const;

export function ModerationPage() {
  const auth = useAuth();
  const [params, setParams] = useSearchParams();
  const status = filters.some((filter) => filter.id === params.get("status")) ? (params.get("status") as string) : "PENDING";
  const page = parsePage(params.get("page"));
  const [result, setResult] = useState<SubmissionPage | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!auth.ready || !auth.moderator) {
      setLoading(false);
      return;
    }
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    listModeration(status, page, controller.signal)
      .then((data) => {
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setResult(null);
        setError(apiErrorMessage(caught, "Не удалось загрузить очередь."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [auth.moderator, auth.ready, page, status]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <div className="space-y-3">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Модерация</h1>
          <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
            Заявки кандидатов. Опубликованный отзыв один раз попадает в статистику вопросов.
          </p>
        </div>
        {auth.ready && !auth.moderator ? (
          <Card>
            <p className="text-sm leading-relaxed text-soft md:text-base">Эта очередь доступна только модераторам.</p>
          </Card>
        ) : null}
        {auth.moderator ? (
          <div className="flex flex-wrap gap-2">
            {filters.map((filter) => (
              <Chip
                key={filter.id}
                className={status === filter.id ? "ring-2 ring-primary-action" : ""}
                onClick={() => setFilter(setParams, filter.id)}
              >
                {filter.label}
              </Chip>
            ))}
          </div>
        ) : null}
        {loading && auth.moderator ? <p className="text-sm text-muted md:text-base">Загружаем заявки…</p> : null}
        {error ? (
          <Card>
            <p className="text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {!loading && auth.moderator && result && result.content.length === 0 ? (
          <Card>
            <h2 className="text-xl font-semibold tracking-tight text-graphite">Очередь пуста</h2>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">В этом разделе заявок нет.</p>
          </Card>
        ) : null}
        {result && result.content.length > 0 ? (
          <div className="space-y-6">
            {result.content.map((submission) => (
              <Link
                key={submission.id}
                to={`/moderation/${submission.id}`}
                className="block rounded-2xl focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
              >
                <Card>
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <h2 className="text-xl font-semibold tracking-tight text-graphite">{companyLabel(submission)}</h2>
                    <span className="text-sm text-muted">{statusLabel(submission.status)}</span>
                  </div>
                  <p className="mt-2 text-sm text-soft">Собеседование {formatDate(submission.interviewDate)}</p>
                  {vacancyLabel(submission) ? <p className="mt-2 text-sm text-soft">{vacancyLabel(submission)}</p> : null}
                </Card>
              </Link>
            ))}
          </div>
        ) : null}
        {result && totalPages > 1 ? (
          <div className="flex items-center gap-3">
            <Button variant="outline" disabled={page <= 0} onClick={() => setFilter(setParams, status, page - 1)}>
              Назад
            </Button>
            <span className="text-sm text-muted">
              {page + 1} из {totalPages}
            </span>
            <Button variant="outline" disabled={page + 1 >= totalPages} onClick={() => setFilter(setParams, status, page + 1)}>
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

function formatDate(value: string) {
  const [year, month, day] = value.split("-");
  if (!year || !month || !day) {
    return value;
  }
  return `${day}.${month}.${year}`;
}

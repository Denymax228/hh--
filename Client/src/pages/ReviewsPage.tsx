import { useEffect, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { companyLabel, listMySubmissions, statusLabel, vacancyLabel, type SubmissionPage } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";
import { GoogleButton } from "../components/GoogleButton.tsx";

export function ReviewsPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const page = parsePage(params.get("page"));
  const [result, setResult] = useState<SubmissionPage | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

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
    setLoading(true);
    setError(null);
    listMySubmissions(page, controller.signal)
      .then((data) => {
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setResult(null);
        setError(apiErrorMessage(caught, "Не удалось загрузить отзывы."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [auth.authenticated, auth.ready, page]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div className="space-y-3">
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Отзывы</h1>
            <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
              Ваши рассказы о собеседованиях. После проверки они попадают в статистику компаний.
            </p>
          </div>
          {auth.authenticated ? (
            <Button variant="primary" onClick={() => navigate("/reviews/new")}>
              Рассказать о собеседовании
            </Button>
          ) : null}
        </div>
        {auth.ready && !auth.authenticated ? (
          <Card className="space-y-6">
            <p className="text-sm leading-relaxed text-soft md:text-base">Войдите, чтобы видеть свои отзывы и отправить новый.</p>
            <div className="flex flex-col items-start gap-3">
              <Button variant="primary" onClick={() => void auth.login()}>
                Войти
              </Button>
              <GoogleButton onClick={() => void auth.loginWithGoogle()} disabled={!auth.ready || auth.failed} />
            </div>
          </Card>
        ) : null}
        {loading && auth.authenticated ? <p className="text-sm text-muted md:text-base">Загружаем отзывы…</p> : null}
        {error ? (
          <Card>
            <p className="text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {!loading && result && result.content.length === 0 ? (
          <Card>
            <h2 className="text-xl font-semibold tracking-tight text-graphite">Отзывов пока нет</h2>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">
              Расскажите, какие вопросы вам задавали. Заявка сначала попадёт на модерацию.
            </p>
          </Card>
        ) : null}
        {result && result.content.length > 0 ? (
          <div className="space-y-6">
            {result.content.map((submission) => (
              <Link
                key={submission.id}
                to={`/reviews/${submission.id}`}
                className="block rounded-2xl focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
              >
                <Card>
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <h2 className="text-xl font-semibold tracking-tight text-graphite">{companyLabel(submission)}</h2>
                    <span className="text-sm text-muted">{statusLabel(submission.status)}</span>
                  </div>
                  <p className="mt-2 text-sm text-soft">Собеседование {formatDate(submission.interviewDate)}</p>
                  {vacancyLabel(submission) ? <p className="mt-2 text-sm text-soft">{vacancyLabel(submission)}</p> : null}
                  <p className="mt-2 text-sm text-muted">{questionCount(submission.questions.length)}</p>
                </Card>
              </Link>
            ))}
          </div>
        ) : null}
        {result && totalPages > 1 ? (
          <div className="flex items-center gap-3">
            <Button variant="outline" disabled={page <= 0} onClick={() => setPage(setParams, page - 1)}>
              Назад
            </Button>
            <span className="text-sm text-muted">
              {page + 1} из {totalPages}
            </span>
            <Button variant="outline" disabled={page + 1 >= totalPages} onClick={() => setPage(setParams, page + 1)}>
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

function setPage(setParams: ReturnType<typeof useSearchParams>[1], page: number) {
  const next = new URLSearchParams();
  if (page > 0) {
    next.set("page", String(page));
  }
  setParams(next);
}

function questionCount(count: number) {
  const mod10 = count % 10;
  const mod100 = count % 100;
  const word =
    mod10 === 1 && mod100 !== 11 ? "вопрос" : mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14) ? "вопроса" : "вопросов";
  return `${count} ${word}`;
}

function formatDate(value: string) {
  const [year, month, day] = value.split("-");
  if (!year || !month || !day) {
    return value;
  }
  return `${day}.${month}.${year}`;
}

import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import { getCompany } from "../api/companies.ts";
import { companyLabel, getSubmission, statusLabel, vacancyLabel, type Submission } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";

export function ReviewPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const auth = useAuth();
  const [submission, setSubmission] = useState<Submission | null>(null);
  const [companyName, setCompanyName] = useState<string | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!auth.ready) {
      return;
    }
    if (!auth.authenticated) {
      setStatus("error");
      setError("Войдите, чтобы открыть отзыв.");
      return;
    }
    const controller = new AbortController();
    setStatus("loading");
    getSubmission(id, controller.signal)
      .then(async (data) => {
        setSubmission(data);
        const companyId = data.resolvedCompanyId ?? data.requestedCompanyId;
        if (companyId && !data.proposedCompanyName) {
          try {
            const company = await getCompany(companyId, controller.signal);
            setCompanyName(company.name);
          } catch {
            setCompanyName(null);
          }
        }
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
        setError(apiErrorMessage(caught, "Не удалось открыть отзыв."));
        setStatus("error");
      });
    return () => controller.abort();
  }, [auth.authenticated, auth.ready, id]);

  const title = companyName ?? (submission ? companyLabel(submission) : "");

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <Button variant="outline" onClick={() => navigate("/reviews")}>
          Назад
        </Button>
        {status === "loading" ? <p className="text-sm text-muted md:text-base">Загружаем отзыв…</p> : null}
        {status === "missing" ? (
          <Card>
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Отзыв не найден</h1>
          </Card>
        ) : null}
        {status === "error" ? (
          <Card>
            <h1 className="text-xl font-semibold tracking-tight text-graphite">Не удалось открыть отзыв</h1>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {status === "ready" && submission ? (
          <>
            <div className="space-y-3">
              <p className="text-sm text-muted">{statusLabel(submission.status)}</p>
              <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">{title}</h1>
              <p className="text-sm text-soft md:text-base">Собеседование {formatDate(submission.interviewDate)}</p>
              {vacancyLabel(submission) ? <p className="text-sm text-soft md:text-base">{vacancyLabel(submission)}</p> : null}
            </div>
            {submission.moderationComment ? (
              <Card>
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Комментарий модератора</h2>
                <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">{submission.moderationComment}</p>
              </Card>
            ) : null}
            <section className="space-y-6">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Вопросы</h2>
              {submission.questions.map((question) => (
                <Card key={question.id}>
                  <p className="text-sm leading-relaxed text-graphite md:text-base">{question.rawText}</p>
                  {question.resolvedQuestionId ? (
                    <Link
                      to={`/questions/${question.resolvedQuestionId}`}
                      className="mt-3 inline-block text-sm font-medium text-primary-action"
                    >
                      Открыть вопрос в базе
                    </Link>
                  ) : null}
                </Card>
              ))}
            </section>
          </>
        ) : null}
      </div>
    </main>
  );
}

function formatDate(value: string) {
  const [year, month, day] = value.split("-");
  if (!year || !month || !day) {
    return value;
  }
  return `${day}.${month}.${year}`;
}

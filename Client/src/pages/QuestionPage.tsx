import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import { period } from "../api/companies.ts";
import { getQuestion, getQuestionCompanies, type Question, type QuestionCompanyStats } from "../api/questions.ts";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";

export function QuestionPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const [question, setQuestion] = useState<Question | null>(null);
  const [companies, setCompanies] = useState<QuestionCompanyStats | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    const range = period();
    setStatus("loading");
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
        setError(apiErrorMessage(caught, "Не удалось открыть вопрос."));
        setStatus("error");
      });
    return () => controller.abort();
  }, [id]);

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <Button variant="outline" onClick={() => navigate(-1)}>
          Назад
        </Button>
        {status === "loading" ? <p className="text-sm text-muted md:text-base">Загружаем вопрос…</p> : null}
        {status === "missing" ? (
          <Card>
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Вопрос не найден</h1>
          </Card>
        ) : null}
        {status === "error" ? (
          <Card>
            <h1 className="text-xl font-semibold tracking-tight text-graphite">Не удалось открыть вопрос</h1>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {status === "ready" && question && companies ? (
          <>
            <div className="space-y-3">
              <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">{question.canonicalText}</h1>
              <p className="text-sm text-muted">Упоминаний: {question.occurrenceCount}</p>
            </div>
            {question.phrasings.length > 0 ? (
              <Card>
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Как спрашивали</h2>
                <ul className="mt-4 space-y-3">
                  {question.phrasings.map((phrasing) => (
                    <li key={phrasing} className="text-sm leading-relaxed text-soft md:text-base">
                      {phrasing}
                    </li>
                  ))}
                </ul>
              </Card>
            ) : null}
            <section className="space-y-6">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Компании за 12 месяцев</h2>
              {companies.companies.length === 0 ? (
                <Card>
                  <p className="text-sm leading-relaxed text-soft md:text-base">За этот период упоминаний нет.</p>
                </Card>
              ) : (
                companies.companies.map((company) => (
                  <Link
                    key={company.companyId}
                    to={`/companies/${company.companyId}`}
                    className="block rounded-2xl focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                  >
                    <Card>
                      <h3 className="text-xl font-semibold tracking-tight text-graphite">{company.companyName}</h3>
                      <p className="mt-2 text-sm text-muted">Упоминаний: {company.occurrenceCount}</p>
                    </Card>
                  </Link>
                ))
              )}
            </section>
          </>
        ) : null}
      </div>
    </main>
  );
}

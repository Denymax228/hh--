import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ApiError } from "../api/client.ts";
import {
  getCompany,
  getCompanyQuestions,
  getCompanyStats,
  period,
  type Company,
  type CompanyStats,
  type QuestionRanking,
} from "../api/companies.ts";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";

export function CompanyPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const [company, setCompany] = useState<Company | null>(null);
  const [stats, setStats] = useState<CompanyStats | null>(null);
  const [questions, setQuestions] = useState<QuestionRanking | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");

  useEffect(() => {
    const controller = new AbortController();
    const range = period();
    setStatus("loading");
    Promise.all([
      getCompany(id, controller.signal),
      getCompanyStats(id, range.from, range.to, controller.signal),
      getCompanyQuestions(id, range.from, range.to, controller.signal),
    ])
      .then(([nextCompany, nextStats, nextQuestions]) => {
        setCompany(nextCompany);
        setStats(nextStats);
        setQuestions(nextQuestions);
        setStatus("ready");
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setStatus(caught instanceof ApiError && caught.status === 404 ? "missing" : "error");
      });
    return () => controller.abort();
  }, [id]);

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <Button variant="outline" onClick={() => navigate("/companies")}>
          Назад
        </Button>
        {status === "loading" ? <p className="text-sm text-muted md:text-base">Загружаем компанию…</p> : null}
        {status === "missing" ? (
          <Card>
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Компания не найдена</h1>
          </Card>
        ) : null}
        {status === "error" ? (
          <Card>
            <h1 className="text-xl font-semibold tracking-tight text-graphite">Не удалось открыть компанию</h1>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">Повторите попытку чуть позже.</p>
          </Card>
        ) : null}
        {status === "ready" && company && stats && questions ? (
          <>
            <div className="space-y-4">
              <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">{company.name}</h1>
              {company.description ? (
                <p className="text-sm leading-relaxed text-soft md:text-base">{company.description}</p>
              ) : null}
              <p className="text-sm text-muted">Статистика за последние 12 месяцев</p>
            </div>
            <div className="grid gap-6 md:grid-cols-2">
              <Card>
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Вопросы</h2>
                <p className="mt-2 text-3xl font-bold tracking-tight text-graphite">{stats.questionCount}</p>
              </Card>
              <Card>
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Упоминания</h2>
                <p className="mt-2 text-3xl font-bold tracking-tight text-graphite">{stats.occurrenceCount}</p>
              </Card>
            </div>
            <section className="space-y-6">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Частые вопросы</h2>
              {questions.content.length === 0 ? (
                <Card>
                  <p className="text-sm leading-relaxed text-soft md:text-base">За этот период вопросов ещё нет.</p>
                </Card>
              ) : (
                questions.content.map((question) => (
                  <Link
                    key={question.questionId}
                    to={`/questions/${question.questionId}`}
                    className="block rounded-2xl focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                  >
                    <Card>
                      <h3 className="text-xl font-semibold tracking-tight text-graphite">{question.canonicalText}</h3>
                      <p className="mt-2 text-sm text-muted">Упоминаний: {question.occurrenceCount}</p>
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

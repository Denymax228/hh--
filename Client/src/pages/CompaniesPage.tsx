import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ApiError } from "../api/client.ts";
import { listCompanies, type CompanyPage } from "../api/companies.ts";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";
import { SearchBar } from "../components/SearchBar.tsx";

export function CompaniesPage() {
  const [params, setParams] = useSearchParams();
  const query = params.get("query") ?? "";
  const page = parsePage(params.get("page"));
  const [result, setResult] = useState<CompanyPage | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    listCompanies(query, page, controller.signal)
      .then((data) => {
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setResult(null);
        setError(caught instanceof ApiError ? "Сервис не ответил на запрос компаний." : "Не удалось загрузить компании.");
        setLoading(false);
      });
    return () => controller.abort();
  }, [query, page]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;

  return (
    <main className="relative z-10 mx-auto w-full max-w-7xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <div className="space-y-4">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Компании</h1>
          <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
            {query ? `Результаты по запросу «${query}».` : "Каталог компаний, о которых уже есть опыт кандидатов."}
          </p>
        </div>
        <SearchBar initialQuery={query} />
        {loading ? <p className="text-sm text-muted md:text-base">Загружаем компании…</p> : null}
        {error ? (
          <Card>
            <p className="text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {!loading && result && result.content.length === 0 ? (
          <Card>
            <h2 className="text-xl font-semibold tracking-tight text-graphite">Ничего не нашлось</h2>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">
              {query
                ? "Попробуйте другое название или откройте весь каталог."
                : "В каталоге пока нет компаний."}
            </p>
          </Card>
        ) : null}
        {result && result.content.length > 0 ? (
          <div className="grid gap-6 md:grid-cols-2">
            {result.content.map((company) => (
              <Link
                key={company.id}
                to={`/companies/${company.id}`}
                className="block rounded-2xl focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
              >
                <Card className="h-full">
                  <h2 className="text-xl font-semibold tracking-tight text-graphite">{company.name}</h2>
                  {company.description ? (
                    <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">{company.description}</p>
                  ) : null}
                  {company.similarity != null ? (
                    <p className="mt-4 text-sm text-muted">Похожесть {Math.round(company.similarity * 100)}%</p>
                  ) : null}
                </Card>
              </Link>
            ))}
          </div>
        ) : null}
        {result && totalPages > 1 ? (
          <div className="flex items-center gap-3">
            <Button variant="outline" disabled={page <= 0} onClick={() => setPage(setParams, query, page - 1)}>
              Назад
            </Button>
            <span className="text-sm text-muted">
              {page + 1} из {totalPages}
            </span>
            <Button
              variant="outline"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage(setParams, query, page + 1)}
            >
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

function setPage(setParams: ReturnType<typeof useSearchParams>[1], query: string, page: number) {
  const next = new URLSearchParams();
  if (query) {
    next.set("query", query);
  }
  if (page > 0) {
    next.set("page", String(page));
  }
  setParams(next);
}

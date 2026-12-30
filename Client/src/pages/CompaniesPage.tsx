import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { listCompanies, type CompanyPage } from "../api/companies.ts";
import { ButtonLink } from "../components/Button.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { Pager } from "../components/Pager.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { SearchBar } from "../components/SearchBar.tsx";
import { useDocumentTitle } from "../useDocumentTitle.ts";

const companiesPageCache = new Map<string, CompanyPage>();

function companiesCacheKey(query: string, page: number) {
  return `${query}\0${page}`;
}

export function CompaniesPage() {
  const [params, setParams] = useSearchParams();
  const query = params.get("query") ?? "";
  const page = parsePage(params.get("page"));
  const cached = companiesPageCache.get(companiesCacheKey(query, page)) ?? null;
  const [result, setResult] = useState<CompanyPage | null>(cached);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!cached);
  const [reloadToken, setReloadToken] = useState(0);
  useDocumentTitle("Компании");

  useEffect(() => {
    const controller = new AbortController();
    const key = companiesCacheKey(query, page);
    const cachedPage = companiesPageCache.get(key) ?? null;
    if (cachedPage) {
      setResult(cachedPage);
    }
    setLoading(true);
    setError(null);
    listCompanies(query, page, controller.signal)
      .then((data) => {
        companiesPageCache.set(key, data);
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось загрузить компании. Попробуйте ещё раз."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [query, page, reloadToken]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;
  const pageMissing = Boolean(result && result.content.length === 0 && page > 0 && result.totalElements > 0);

  return (
    <PageMain width="catalog">
      <div className="flex flex-col gap-section">
        <div className="flex flex-col gap-4">
          <div className="space-y-3">
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Компании</h1>
            <p className="max-w-2xl break-words text-sm leading-relaxed text-soft md:text-base">
              {query ? `Компании по запросу «${query}».` : "Компании с опубликованными вопросами с собеседований."}
            </p>
          </div>
          <SearchBar initialQuery={query} />
        </div>
        <p className="sr-only" aria-live="polite">
          {loading ? "Загружаем компании…" : ""}
        </p>
        {loading && !result ? (
          <p className="text-sm text-muted md:text-base">Загружаем компании…</p>
        ) : null}
        {error ? <LoadError message={error} onRetry={() => setReloadToken((value) => value + 1)} /> : null}
        {pageMissing ? (
          <EmptyState
            title="Такой страницы нет"
            description="В каталоге меньше страниц. Откройте первую страницу списка."
            actions={
              <ButtonLink to={query ? `/companies?query=${encodeURIComponent(query)}` : "/companies"} variant="outline">
                К первой странице
              </ButtonLink>
            }
          />
        ) : null}
        {result && result.content.length === 0 && !pageMissing ? (
          <EmptyState
            title={query ? "Компании по этому запросу не найдены" : "В каталоге пока нет компаний"}
            description={
              query
                ? "Проверьте написание или откройте весь каталог."
                : "Компании появятся здесь после публикации отзывов."
            }
            actions={
              query ? (
                <ButtonLink to="/companies" variant="primary">
                  Открыть весь каталог
                </ButtonLink>
              ) : (
                <ButtonLink to="/reviews/new" variant="primary">
                  Рассказать о собеседовании
                </ButtonLink>
              )
            }
          />
        ) : null}
        {result && result.content.length > 0 ? (
          <div aria-busy={loading}>
            {result.content.map((company) => (
              <CatalogLink key={company.id} to={`/companies/${company.id}`}>
                <h2 className="break-words text-lg font-semibold tracking-tight text-graphite">{company.name}</h2>
                {company.description ? (
                  <p className="mt-2 break-words text-sm leading-relaxed text-soft">{company.description}</p>
                ) : null}
                {company.similarity != null ? (
                  <p className="mt-2 text-sm text-muted">
                    Название похоже на запрос на {Math.round(company.similarity * 100)}%
                  </p>
                ) : null}
              </CatalogLink>
            ))}
          </div>
        ) : null}
        {result ? (
          <Pager
            page={page}
            totalPages={totalPages}
            onPrevious={() => setPage(setParams, query, page - 1)}
            onNext={() => setPage(setParams, query, page + 1)}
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

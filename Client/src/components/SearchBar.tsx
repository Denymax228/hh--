import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { searchSuggestions, type SearchHit } from "../api/search.ts";
import { Button } from "./Button.tsx";
import { TextCorrectionHint } from "./TextCorrectionHint.tsx";
import { useListCursor, useTextSuggestion } from "./useTextSuggestion.ts";

type SearchBarProps = {
  initialQuery?: string;
};

const labels: Record<SearchHit["type"], string> = {
  company: "Компания",
  question: "Вопрос",
  technology: "Технология",
  track: "Направление",
};

export function SearchBar({ initialQuery = "" }: SearchBarProps) {
  const navigate = useNavigate();
  const [query, setQuery] = useState(initialQuery);
  const [suggestions, setSuggestions] = useState<SearchHit[]>([]);
  const [open, setOpen] = useState(false);
  const correction = useTextSuggestion(query);
  const visibleCorrection = open ? correction : null;
  const rowCount = (visibleCorrection ? 1 : 0) + (open ? suggestions.length : 0);
  const cursor = useListCursor(rowCount);

  useEffect(() => {
    setQuery(initialQuery);
  }, [initialQuery]);

  const lookup = (correction ?? query).trim();

  useEffect(() => {
    if (lookup.length < 2) {
      setSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(lookup, controller.signal)
        .then((page) => {
          if (!controller.signal.aborted) {
            setSuggestions(page.content);
            setOpen(true);
          }
        })
        .catch((error: unknown) => {
          if (error instanceof DOMException && error.name === "AbortError") {
            return;
          }
          if (!controller.signal.aborted) {
            setSuggestions([]);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [lookup]);

  function goTo(hit: SearchHit) {
    setOpen(false);
    setSuggestions([]);
    if (hit.type === "company" && hit.companyId) {
      navigate(`/companies/${hit.companyId}`);
      return;
    }
    if (hit.type === "question" && hit.questionId) {
      navigate(`/questions/${hit.questionId}`);
      return;
    }
    if (hit.type === "track") {
      navigate(`/companies?query=${encodeURIComponent(hit.title)}`);
      return;
    }
    navigate(`/companies?query=${encodeURIComponent(hit.title)}`);
  }

  function applyCorrection() {
    if (correction) {
      setQuery(correction);
    }
  }

  function chooseRow(index: number) {
    if (visibleCorrection && index === 0) {
      applyCorrection();
      return;
    }
    const hit = suggestions[visibleCorrection ? index - 1 : index];
    if (hit) {
      goTo(hit);
    }
  }

  const listOpen = open && (suggestions.length > 0 || Boolean(visibleCorrection));

  return (
    <div className="relative">
      <form
        className="flex flex-col gap-3 md:h-14 md:flex-row md:items-center md:rounded-xl md:border md:border-line md:bg-white md:ps-4 md:pe-1.5 md:shadow-card md:focus-within:border-blue md:focus-within:ring-2 md:focus-within:ring-blue/40"
        onSubmit={(event) => {
          event.preventDefault();
          setOpen(false);
          const next = query.trim();
          navigate(next ? `/companies?query=${encodeURIComponent(next)}` : "/companies");
        }}
      >
        <label className="flex h-14 flex-1 items-center gap-3 rounded-xl border border-line bg-white px-4 shadow-card focus-within:border-blue focus-within:ring-2 focus-within:ring-blue/40 md:h-auto md:rounded-none md:border-0 md:bg-transparent md:px-0 md:shadow-none md:focus-within:ring-0">
          <SearchMark />
          <input
            type="search"
            name="query"
            value={query}
            placeholder="Введите название компании или должность..."
            className="w-full bg-transparent text-sm text-graphite outline-none placeholder:text-muted md:text-base"
            role="combobox"
            aria-expanded={listOpen}
            aria-autocomplete="list"
            onChange={(event) => setQuery(event.target.value)}
            onFocus={() => setOpen(true)}
            onBlur={() => setOpen(false)}
            onKeyDown={(event) => cursor.onKeyDown(event, chooseRow, () => setOpen(false))}
          />
        </label>
        <Button variant="primary" type="submit" className="h-12 w-full md:h-10 md:w-auto">
          Найти компанию
        </Button>
      </form>
      {listOpen && (
        <ul
          className="absolute z-20 mt-2 w-full overflow-hidden rounded-xl border border-line bg-white shadow-card"
          role="listbox"
        >
          {visibleCorrection ? (
            <li>
              <TextCorrectionHint embedded suggestion={visibleCorrection} active={cursor.active === 0} onApply={applyCorrection} />
            </li>
          ) : null}
          {suggestions.map((hit, index) => {
            const row = (visibleCorrection ? 1 : 0) + index;
            return (
              <li key={hit.id}>
                <button
                  type="button"
                  className={`flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-chip ${cursor.active === row ? "bg-chip" : ""}`}
                  onMouseDown={(event) => event.preventDefault()}
                  onClick={() => goTo(hit)}
                >
                  <span className="truncate text-sm text-graphite">{hit.title}</span>
                  <span className="shrink-0 text-xs text-muted">{labels[hit.type] ?? hit.type}</span>
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}

function SearchMark() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5 shrink-0 text-muted">
      <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" strokeWidth="1.8" />
      <path d="M16 16.5 20 20.5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
}

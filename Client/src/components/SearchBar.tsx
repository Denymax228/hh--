import { useEffect, useId, useState } from "react";
import { useNavigate } from "react-router-dom";
import { searchSuggestions, type SearchHit } from "../api/search.ts";
import { isUsableQuestionText } from "../questionQuality.ts";
import { Button } from "./Button.tsx";
import { TextCorrectionHint } from "./TextCorrectionHint.tsx";
import { useListCursor, useTextSuggestion } from "./useTextSuggestion.ts";

type SearchBarProps = {
  initialQuery?: string;
};

const labels: Record<SearchHit["type"], string> = {
  company: "Открыть компанию",
  question: "Открыть вопрос",
  technology: "Найти компании",
  track: "Найти компании",
};

export function SearchBar({ initialQuery = "" }: SearchBarProps) {
  const navigate = useNavigate();
  const listId = useId();
  const [query, setQuery] = useState(initialQuery);
  const [suggestions, setSuggestions] = useState<SearchHit[]>([]);
  const [open, setOpen] = useState(false);
  const [suggestError, setSuggestError] = useState<string | null>(null);
  const correction = useTextSuggestion(query);
  const visibleCorrection = open ? correction : null;
  const rowCount = (visibleCorrection ? 1 : 0) + (open ? suggestions.length : 0);
  const cursor = useListCursor(rowCount);

  useEffect(() => {
    setQuery(initialQuery);
  }, [initialQuery]);

  const lookup = query.trim();

  useEffect(() => {
    if (lookup.length < 2) {
      setSuggestions([]);
      setSuggestError(null);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(lookup, controller.signal)
        .then((page) => {
          if (!controller.signal.aborted) {
            setSuggestions(page.content.filter((hit) => hit.type !== "question" || isUsableQuestionText(hit.title)));
            setSuggestError(null);
            setOpen(true);
          }
        })
        .catch((error: unknown) => {
          if (error instanceof DOMException && error.name === "AbortError") {
            return;
          }
          if (!controller.signal.aborted) {
            setSuggestions([]);
            setSuggestError("Подсказки сейчас недоступны. Поиск по компаниям по-прежнему работает.");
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
    navigate(`/companies?query=${encodeURIComponent(hit.title)}`);
  }

  function submitSearch() {
    setOpen(false);
    const next = query.trim();
    if (!next) {
      navigate("/companies");
      return;
    }
    const normalized = next.toLowerCase();
    const exactQuestion = suggestions.find(
      (hit) => hit.type === "question" && hit.questionId && hit.title.trim().toLowerCase() === normalized,
    );
    if (exactQuestion) {
      goTo(exactQuestion);
      return;
    }
    const exactCompany = suggestions.find(
      (hit) => hit.type === "company" && hit.companyId && hit.title.trim().toLowerCase() === normalized,
    );
    if (exactCompany) {
      goTo(exactCompany);
      return;
    }
    const companyHits = suggestions.filter((hit) => hit.type === "company" && hit.companyId);
    const questionHits = suggestions.filter((hit) => hit.type === "question" && hit.questionId);
    const looksLikeQuestion = /[?？]/.test(next) || next.split(/\s+/).length >= 3;
    const questionHit = questionHits[0];
    if (looksLikeQuestion && questionHit && companyHits.length === 0) {
      goTo(questionHit);
      return;
    }
    navigate(`/companies?query=${encodeURIComponent(next)}`);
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
    <div>
      <div
        className="relative"
        onBlur={(event) => {
          if (!event.currentTarget.contains(event.relatedTarget as Node | null)) {
            setOpen(false);
          }
        }}
      >
      <form
        className="flex flex-col gap-3 md:h-14 md:flex-row md:items-center md:rounded-xl md:border md:border-control md:bg-white md:ps-4 md:pe-1.5 md:shadow-card md:focus-within:border-primary-action md:focus-within:ring-2 md:focus-within:ring-primary-action/40"
        onSubmit={(event) => {
          event.preventDefault();
          submitSearch();
        }}
      >
        <label className="flex h-14 w-full shrink-0 items-center gap-3 rounded-xl border border-control bg-white px-4 shadow-card focus-within:border-primary-action focus-within:ring-2 focus-within:ring-primary-action/40 md:h-auto md:min-w-0 md:flex-1 md:shrink md:rounded-none md:border-0 md:bg-transparent md:px-0 md:shadow-none md:focus-within:ring-0">
          <SearchMark />
          <span className="sr-only">Поиск по каталогу</span>
          <input
            type="search"
            name="query"
            value={query}
            maxLength={200}
            placeholder="Компания или вопрос"
            className="w-full bg-transparent text-base text-graphite outline-none placeholder:text-muted"
            role="combobox"
            aria-expanded={listOpen}
            aria-autocomplete="list"
            aria-controls={listOpen ? listId : undefined}
            aria-activedescendant={listOpen && cursor.active >= 0 ? `${listId}-opt-${cursor.active}` : undefined}
            onChange={(event) => setQuery(event.target.value)}
            onFocus={() => setOpen(true)}
            onKeyDown={(event) => cursor.onKeyDown(event, chooseRow, () => setOpen(false))}
          />
        </label>
        <Button variant="primary" type="submit" className="h-12 w-full md:h-10 md:w-auto">
          Найти
        </Button>
      </form>
      {listOpen && (
        <ul
          id={listId}
          className="absolute z-40 mt-2 max-h-[min(18rem,50dvh)] w-full overflow-y-auto rounded-xl border border-line bg-white shadow-card short:max-h-[min(12rem,42dvh)]"
          role="listbox"
        >
          {visibleCorrection ? (
            <li role="presentation">
              <TextCorrectionHint
                embedded
                id={`${listId}-opt-0`}
                suggestion={visibleCorrection}
                active={cursor.active === 0}
                onApply={applyCorrection}
              />
            </li>
          ) : null}
          {suggestions.map((hit, index) => {
            const row = (visibleCorrection ? 1 : 0) + index;
            return (
              <li key={hit.id} role="presentation">
                <button
                  type="button"
                  id={`${listId}-opt-${row}`}
                  role="option"
                  aria-selected={cursor.active === row}
                  aria-label={`${hit.title}. ${labels[hit.type] ?? "Открыть"}`}
                  className={`flex min-h-11 w-full items-start justify-between gap-3 px-4 py-3 text-left hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${cursor.active === row ? "bg-chip" : ""}`}
                  onMouseDown={(event) => event.preventDefault()}
                  onClick={() => goTo(hit)}
                >
                  <span className="min-w-0 break-words text-sm text-graphite">{hit.title}</span>
                  <span className="shrink-0 text-xs text-muted">{labels[hit.type] ?? "Открыть"}</span>
                </button>
              </li>
            );
          })}
        </ul>
      )}
      </div>
      {suggestError ? (
        <p className="mt-2 text-sm text-muted" role="status">
          {suggestError}
        </p>
      ) : null}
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

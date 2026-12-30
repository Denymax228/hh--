import { TextCorrectionHint } from "./TextCorrectionHint.tsx";

export type CompanyHint = {
  id: string;
  name: string;
  companyId: string | null;
};

type CompanySuggestionsProps = {
  companies: CompanyHint[];
  open: boolean;
  onPick: (company: CompanyHint) => void;
  correction?: string | null;
  activeIndex?: number;
  onCorrect?: () => void;
  listId?: string;
};

export function CompanySuggestions({
  companies,
  open,
  onPick,
  correction = null,
  activeIndex = -1,
  onCorrect,
  listId,
}: CompanySuggestionsProps) {
  if (!open || (companies.length === 0 && !correction)) {
    return null;
  }
  const offset = correction ? 1 : 0;
  return (
    <ul
      id={listId}
      className="absolute z-40 mt-2 max-h-[min(18rem,50dvh)] w-full overflow-y-auto rounded-xl border border-line bg-white shadow-card short:max-h-[min(12rem,42dvh)]"
      role="listbox"
    >
      {correction && onCorrect ? (
        <li role="presentation">
          <TextCorrectionHint
            embedded
            id={listId ? `${listId}-opt-0` : undefined}
            suggestion={correction}
            active={activeIndex === 0}
            onApply={onCorrect}
          />
        </li>
      ) : null}
      {companies.map((company, index) => (
        <li key={company.id} role="presentation">
          <button
            type="button"
            id={listId ? `${listId}-opt-${offset + index}` : undefined}
            role="option"
            aria-selected={activeIndex === offset + index}
            className={`flex min-h-11 w-full items-start justify-between gap-3 px-4 py-3 text-left hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${activeIndex === offset + index ? "bg-chip" : ""}`}
            onMouseDown={(event) => event.preventDefault()}
            onClick={() => onPick(company)}
          >
            <span className="min-w-0 break-words text-sm text-graphite">{company.name}</span>
            <span className="shrink-0 text-xs text-muted">Компания</span>
          </button>
        </li>
      ))}
    </ul>
  );
}

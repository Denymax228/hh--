import type { Company } from "../api/companies.ts";
import { TextCorrectionHint } from "./TextCorrectionHint.tsx";

type CompanySuggestionsProps = {
  companies: Company[];
  open: boolean;
  onPick: (company: Company) => void;
  correction?: string | null;
  activeIndex?: number;
  onCorrect?: () => void;
};

export function CompanySuggestions({
  companies,
  open,
  onPick,
  correction = null,
  activeIndex = -1,
  onCorrect,
}: CompanySuggestionsProps) {
  if (!open || (companies.length === 0 && !correction)) {
    return null;
  }
  const offset = correction ? 1 : 0;
  return (
    <ul
      className="absolute z-20 mt-2 w-full overflow-hidden rounded-xl border border-line bg-white shadow-card"
      role="listbox"
    >
      {correction && onCorrect ? (
        <li>
          <TextCorrectionHint embedded suggestion={correction} active={activeIndex === 0} onApply={onCorrect} />
        </li>
      ) : null}
      {companies.map((company, index) => (
        <li key={company.id}>
          <button
            type="button"
            className={`flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-chip ${activeIndex === offset + index ? "bg-chip" : ""}`}
            onMouseDown={(event) => event.preventDefault()}
            onClick={() => onPick(company)}
          >
            <span className="truncate text-sm text-graphite">{company.name}</span>
            <span className="shrink-0 text-xs text-muted">Компания</span>
          </button>
        </li>
      ))}
    </ul>
  );
}

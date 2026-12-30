type TextCorrectionHintProps = {
  suggestion: string;
  onApply: () => void;
  active?: boolean;
  embedded?: boolean;
  id?: string;
};

export function TextCorrectionHint({
  suggestion,
  onApply,
  active = false,
  embedded = false,
  id,
}: TextCorrectionHintProps) {
  const className = embedded
    ? `flex min-h-11 w-full items-start justify-between gap-3 px-4 py-3 text-left hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${active ? "bg-chip" : ""}`
    : `mt-2 flex min-h-11 w-full items-start justify-between gap-3 rounded-xl border border-line bg-white px-4 py-3 text-left shadow-card hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${active ? "bg-chip" : ""}`;
  return (
    <button
      type="button"
      id={id}
      role={embedded ? "option" : undefined}
      className={className}
      aria-selected={embedded ? active : undefined}
      onMouseDown={(event) => event.preventDefault()}
      onClick={onApply}
    >
      <span className="min-w-0 break-words text-sm text-soft">
        Возможно, вы имели в виду: <span className="font-medium text-graphite">{suggestion}</span>
      </span>
      <span className="shrink-0 text-sm font-medium text-primary-action">Заменить</span>
    </button>
  );
}

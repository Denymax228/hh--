type TextCorrectionHintProps = {
  suggestion: string;
  onApply: () => void;
  active?: boolean;
  embedded?: boolean;
};

export function TextCorrectionHint({ suggestion, onApply, active = false, embedded = false }: TextCorrectionHintProps) {
  const className = embedded
    ? `flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-chip ${active ? "bg-chip" : ""}`
    : `mt-2 flex w-full items-center justify-between gap-3 rounded-xl border border-line bg-white px-4 py-3 text-left shadow-card hover:bg-chip ${active ? "bg-chip" : ""}`;
  return (
    <button
      type="button"
      className={className}
      aria-selected={active}
      onMouseDown={(event) => event.preventDefault()}
      onClick={onApply}
    >
      <span className="min-w-0 text-sm text-soft">
        Возможно, вы имели в виду: <span className="font-medium text-graphite">{suggestion}</span>
      </span>
      <span className="shrink-0 text-sm text-blue">Заменить</span>
    </button>
  );
}

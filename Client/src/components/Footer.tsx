export function Footer() {
  return (
    <footer className="relative z-10 mt-auto border-t border-line bg-footer">
      <div className="mx-auto flex w-full max-w-7xl flex-col gap-1 px-page-x py-6 short:py-3 sm:px-page-x-sm">
        <p className="text-sm font-semibold text-graphite">© 2026 InterviewPulse</p>
        <p className="text-sm text-[color-mix(in_srgb,var(--color-graphite)_74%,var(--color-blue))]">
          Вопросы с собеседований, которые уже задавали кандидатам
        </p>
      </div>
    </footer>
  );
}

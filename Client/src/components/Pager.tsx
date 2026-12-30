import { Button } from "./Button.tsx";

type PagerProps = {
  page: number;
  totalPages: number;
  onPrevious: () => void;
  onNext: () => void;
};

export function Pager({ page, totalPages, onPrevious, onNext }: PagerProps) {
  if (totalPages <= 1) {
    return null;
  }

  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-center">
      <Button variant="outline" className="w-full sm:w-auto" disabled={page <= 0} onClick={onPrevious}>
        Предыдущая страница
      </Button>
      <span className="text-center text-sm text-muted tabular-nums sm:text-start">
        Страница {page + 1} из {totalPages}
      </span>
      <Button variant="outline" className="w-full sm:w-auto" disabled={page + 1 >= totalPages} onClick={onNext}>
        Следующая страница
      </Button>
    </div>
  );
}

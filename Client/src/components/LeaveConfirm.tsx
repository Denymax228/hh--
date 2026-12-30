import { useEffect } from "react";
import { actionRowClass, Button } from "./Button.tsx";
import { Card } from "./Card.tsx";

type LeaveConfirmProps = {
  onStay: () => void;
  onLeave: () => void;
};

export function LeaveConfirm({ onStay, onLeave }: LeaveConfirmProps) {
  useEffect(() => {
    document.getElementById("leave-stay")?.focus();
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        event.preventDefault();
        onStay();
      }
    }
    document.addEventListener("keydown", onKeyDown);
    return () => document.removeEventListener("keydown", onKeyDown);
  }, [onStay]);

  return (
    <div className="fixed inset-0 z-[70] flex items-end justify-center bg-graphite/40 p-4 pb-[calc(5rem+env(safe-area-inset-bottom))] short:items-center short:p-3 short:pb-3 sm:items-center sm:pb-4">
      <Card className="max-h-[min(100dvh-1.5rem,32rem)] w-full max-w-lg space-y-4 overflow-y-auto" role="dialog" aria-modal="true" aria-labelledby="leave-confirm-title">
        <h2 id="leave-confirm-title" className="text-xl font-semibold tracking-tight text-graphite">
          Уйти со страницы отзыва?
        </h2>
        <p className="text-sm leading-relaxed text-soft md:text-base">
          Черновик сохранится в этом браузере. Можно вернуться к форме позже.
        </p>
        <div className={actionRowClass}>
          <Button id="leave-stay" variant="primary" onClick={onStay}>
            Остаться в форме
          </Button>
          <Button variant="outline" onClick={onLeave}>
            Уйти со страницы
          </Button>
        </div>
      </Card>
    </div>
  );
}

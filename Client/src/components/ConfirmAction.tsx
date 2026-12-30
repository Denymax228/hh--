import { useEffect } from "react";
import { actionRowClass, Button } from "./Button.tsx";
import { Card } from "./Card.tsx";

type ConfirmActionProps = {
  title: string;
  description: string;
  confirmLabel: string;
  cancelLabel?: string;
  busy?: boolean;
  onCancel: () => void;
  onConfirm: () => void;
};

export function ConfirmAction({
  title,
  description,
  confirmLabel,
  cancelLabel = "Отмена",
  busy = false,
  onCancel,
  onConfirm,
}: ConfirmActionProps) {
  useEffect(() => {
    document.getElementById("confirm-cancel")?.focus();
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape" && !busy) {
        event.preventDefault();
        onCancel();
      }
    }
    document.addEventListener("keydown", onKeyDown);
    return () => document.removeEventListener("keydown", onKeyDown);
  }, [busy, onCancel]);

  return (
    <div className="fixed inset-0 z-[70] flex items-end justify-center bg-graphite/40 p-4 pb-[calc(5rem+env(safe-area-inset-bottom))] short:items-center short:p-3 short:pb-3 sm:items-center sm:pb-4">
      <Card
        className="max-h-[min(100dvh-1.5rem,32rem)] w-full max-w-lg space-y-4 overflow-y-auto"
        role="dialog"
        aria-modal="true"
        aria-labelledby="confirm-action-title"
      >
        <h2 id="confirm-action-title" className="text-xl font-semibold tracking-tight text-graphite">
          {title}
        </h2>
        <p className="text-sm leading-relaxed text-soft md:text-base">{description}</p>
        <div className={actionRowClass}>
          <Button id="confirm-cancel" variant="outline" onClick={onCancel} disabled={busy}>
            {cancelLabel}
          </Button>
          <Button variant="danger" onClick={onConfirm} disabled={busy}>
            {busy ? "Удаляем…" : confirmLabel}
          </Button>
        </div>
      </Card>
    </div>
  );
}

import { statusLabel } from "../api/submissions.ts";

const tones: Record<string, string> = {
  PENDING: "bg-[color-mix(in_srgb,var(--color-sky)_62%,white)]",
  APPROVED: "bg-[color-mix(in_srgb,var(--color-mint)_78%,white)]",
  REJECTED: "bg-[color-mix(in_srgb,var(--color-peach)_82%,white)]",
};

export function StatusBadge({ status }: { status: string }) {
  return (
    <span
      className={`inline-flex min-h-7 items-center rounded-lg px-2.5 text-sm font-medium text-graphite ${tones[status] ?? "bg-chip"}`}
    >
      {statusLabel(status)}
    </span>
  );
}

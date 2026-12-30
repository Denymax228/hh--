import type { ReactNode } from "react";
import { actionRowClass } from "./Button.tsx";

type EmptyStateProps = {
  title: string;
  description: string;
  kind?: "search" | "catalog" | "review" | "queue" | "lock";
  heading?: "h1" | "h2";
  actions?: ReactNode;
};

export function EmptyState({ title, description, heading = "h2", actions }: EmptyStateProps) {
  const Heading = heading;

  return (
    <div className="space-y-3">
      <Heading
        className={
          heading === "h1"
            ? "text-3xl font-bold tracking-tight text-graphite md:text-4xl"
            : "text-xl font-semibold tracking-tight text-graphite"
        }
      >
        {title}
      </Heading>
      <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">{description}</p>
      {actions ? <div className={actionRowClass}>{actions}</div> : null}
    </div>
  );
}

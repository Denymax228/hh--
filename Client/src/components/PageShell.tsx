import type { ReactNode } from "react";

type PageShellProps = {
  children: ReactNode;
};

export function PageShell({ children }: PageShellProps) {
  return <div className="relative flex h-dvh flex-col overflow-hidden bg-white text-graphite">{children}</div>;
}

import type { ReactNode } from "react";

type PageShellProps = {
  children: ReactNode;
};

export function PageShell({ children }: PageShellProps) {
  return (
    <div className="relative flex min-h-screen flex-col bg-white text-graphite">
      <div aria-hidden="true" className="pointer-events-none fixed inset-0">
        <div className="absolute -left-24 top-16 size-72 rounded-full bg-sky opacity-35 blur-[110px]" />
        <div className="absolute top-10 right-0 size-80 rounded-full bg-mint opacity-35 blur-[110px]" />
        <div className="absolute bottom-24 left-1/3 size-72 rounded-full bg-lavender opacity-35 blur-[110px]" />
        <div className="absolute right-1/4 bottom-10 size-64 rounded-full bg-peach opacity-35 blur-[110px]" />
      </div>
      {children}
    </div>
  );
}

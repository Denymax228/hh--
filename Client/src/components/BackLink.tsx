import type { ReactNode } from "react";
import { Link } from "react-router-dom";

type BackLinkProps = {
  to: string;
  children: ReactNode;
};

export function BackLink({ to, children }: BackLinkProps) {
  return (
    <Link
      to={to}
      className="inline-flex min-h-11 w-fit items-center text-sm font-medium text-primary-action focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
    >
      {children}
    </Link>
  );
}

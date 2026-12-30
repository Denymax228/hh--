import type { ReactNode } from "react";
import { Link } from "react-router-dom";

type CatalogLinkProps = {
  to: string;
  children: ReactNode;
};

export function CatalogLink({ to, children }: CatalogLinkProps) {
  return (
    <Link
      to={to}
      className="block min-w-0 rounded-lg border-b border-line px-3 py-4 -mx-3 last:border-b-0 hover:bg-chip focus-visible:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
    >
      {children}
    </Link>
  );
}

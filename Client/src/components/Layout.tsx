import { useEffect, useRef } from "react";
import { Outlet, useLocation } from "react-router-dom";
import { UnsavedChangesProvider } from "../unsavedChanges.tsx";
import { ErrorBoundary } from "./ErrorBoundary.tsx";
import { Footer } from "./Footer.tsx";
import { BottomNav, Header } from "./Header.tsx";
import { PageShell } from "./PageShell.tsx";

export function Layout() {
  const location = useLocation();
  const scrollerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    scrollerRef.current?.scrollTo(0, 0);
  }, [location.pathname, location.search]);

  return (
    <PageShell>
      <UnsavedChangesProvider>
        <a
          href="#content"
          className="sr-only focus:not-sr-only focus:fixed focus:start-4 focus:top-[calc(0.75rem+env(safe-area-inset-top))] focus:z-[60] focus:inline-flex focus:h-11 focus:items-center focus:rounded-lg focus:bg-white focus:px-3 focus:text-sm focus:font-medium focus:text-graphite focus:ring-2 focus:ring-primary-action focus:outline-none"
        >
          К содержимому
        </a>
        <Header />
        <div
          ref={scrollerRef}
          className="flex min-h-0 flex-1 flex-col overflow-y-auto [scrollbar-gutter:stable]"
        >
          <ErrorBoundary>
            <Outlet />
          </ErrorBoundary>
        </div>
        <div className="shrink-0 pb-[calc(4.75rem+env(safe-area-inset-bottom))] short:pb-[calc(3.75rem+env(safe-area-inset-bottom))] lg:pb-0">
          <Footer />
        </div>
        <BottomNav />
      </UnsavedChangesProvider>
    </PageShell>
  );
}

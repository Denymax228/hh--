import { useEffect, useId, useState } from "react";
import { Link, NavLink, useLocation } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider.tsx";
import { useUnsavedChanges } from "../unsavedChanges.tsx";
import { Button } from "./Button.tsx";

const links = [
  { to: "/companies", label: "Компании" },
  { to: "/questions", label: "Вопросы" },
  { to: "/reviews", label: "Мои отзывы" },
] as const;

export function Header() {
  const auth = useAuth();
  const unsaved = useUnsavedChanges();
  const location = useLocation();
  const menuId = useId();
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    setMenuOpen(false);
  }, [location.pathname, location.search]);

  useEffect(() => {
    if (!menuOpen) {
      return;
    }
    const main = document.getElementById("content");
    const footer = document.querySelector("footer");
    const bottomNav = document.querySelector('nav[aria-label="Основные разделы"]');
    main?.setAttribute("inert", "");
    footer?.setAttribute("inert", "");
    bottomNav?.setAttribute("inert", "");
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setMenuOpen(false);
      }
    }
    document.addEventListener("keydown", onKeyDown);
    return () => {
      main?.removeAttribute("inert");
      footer?.removeAttribute("inert");
      bottomNav?.removeAttribute("inert");
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [menuOpen]);

  async function leaveThen(action: () => Promise<void>) {
    if (!(await unsaved.confirmLeave())) {
      return;
    }
    try {
      await action();
    } catch {
      // Keycloak redirects on success; a cancelled or failed redirect stays on the page.
    }
  }

  return (
    <>
      <header className="sticky top-0 z-50 border-b border-line bg-white pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex min-h-14 w-full max-w-7xl items-center gap-3 px-page-x short:min-h-11 sm:px-page-x-sm lg:grid lg:min-h-16 lg:grid-cols-[auto_minmax(0,1fr)_auto] lg:gap-x-6">
          <Link
            to="/"
            className="flex min-h-11 items-center gap-2 rounded-sm text-graphite focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
          >
            <PulseMark />
            <span className="text-base font-semibold tracking-tight">InterviewPulse</span>
          </Link>
          <nav
            aria-label="Разделы"
            className="hidden items-center justify-center gap-x-5 text-sm font-medium lg:flex"
          >
            {links.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={({ isActive }) =>
                  `inline-flex min-h-11 shrink-0 items-center rounded-sm focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${isActive ? "text-graphite underline decoration-2 underline-offset-4" : "text-graphite hover:text-soft"}`
                }
              >
                {link.label}
              </NavLink>
            ))}
            {auth.moderator ? (
              <NavLink
                to="/moderation"
                className={({ isActive }) =>
                  `inline-flex min-h-11 shrink-0 items-center rounded-sm focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${isActive ? "text-graphite underline decoration-2 underline-offset-4" : "text-graphite hover:text-soft"}`
                }
              >
                Модерация
              </NavLink>
            ) : null}
          </nav>
          <div className="ms-auto flex shrink-0 items-center gap-2 lg:ms-0 lg:justify-self-end lg:gap-3">
            {!auth.ready ? (
              <span className="hidden text-sm text-muted sm:inline" aria-live="polite">
                Проверяем вход…
              </span>
            ) : null}
            {auth.failed ? <span className="hidden text-sm text-muted sm:inline">Вход временно недоступен</span> : null}
            {auth.ready && !auth.failed && auth.authenticated ? (
              <Link
                to="/profile"
                aria-label={auth.name ? `Профиль: ${auth.name}` : "Профиль"}
                className="inline-flex min-h-11 items-center gap-2 rounded-sm text-sm font-medium text-graphite focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
              >
                <span className="inline-flex size-11 items-center justify-center rounded-full bg-chip text-graphite lg:size-8">
                  <UserMark />
                </span>
                <span className="hidden max-w-32 truncate sm:inline" title={auth.name ?? "Профиль"}>
                  {auth.name ?? "Профиль"}
                </span>
              </Link>
            ) : null}
            {auth.ready && !auth.failed && auth.authenticated ? (
              <span className="hidden lg:contents">
                <Button variant="outline" onClick={() => void leaveThen(() => auth.logout())}>
                  Выйти
                </Button>
              </span>
            ) : null}
            {auth.ready && !auth.failed && !auth.authenticated ? (
              <>
                <span className="hidden lg:contents">
                  <Button variant="outline" onClick={() => void auth.login().catch(() => undefined)}>
                    Войти
                  </Button>
                  <Button variant="primary" onClick={() => void auth.register().catch(() => undefined)}>
                    Зарегистрироваться
                  </Button>
                </span>
                <span className="contents lg:hidden">
                  <Button variant="primary" onClick={() => void auth.login().catch(() => undefined)}>
                    Войти
                  </Button>
                </span>
              </>
            ) : null}
            <button
              type="button"
              className="inline-flex size-11 items-center justify-center rounded-lg text-graphite hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none lg:hidden"
              aria-expanded={menuOpen}
              aria-controls={menuId}
              aria-label={menuOpen ? "Закрыть меню" : "Меню"}
              onClick={() => setMenuOpen((open) => !open)}
            >
              {menuOpen ? <CloseMark /> : <MenuMark />}
            </button>
          </div>
        </div>
      </header>
      {menuOpen ? (
        <div className="fixed inset-0 z-40 lg:hidden">
          <button
            type="button"
            className="absolute inset-0 bg-graphite/30"
            aria-label="Закрыть меню"
            onClick={() => setMenuOpen(false)}
          />
          <div
            id={menuId}
            className="absolute inset-x-0 top-[calc(3.5rem+env(safe-area-inset-top))] max-h-[calc(100dvh-3.5rem-env(safe-area-inset-top))] overflow-y-auto border-b border-line bg-white px-page-x py-3 shadow-card short:top-[calc(2.75rem+env(safe-area-inset-top))] short:max-h-[calc(100dvh-2.75rem-env(safe-area-inset-top))] sm:px-page-x-sm"
          >
            <nav aria-label="Меню разделов" className="mx-auto flex max-w-7xl flex-col">
              <NavLink
                to="/"
                className={({ isActive }) =>
                  `inline-flex min-h-11 items-center rounded-lg px-3 text-base font-medium focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${isActive ? "bg-chip text-graphite" : "text-graphite"}`
                }
              >
                Главная
              </NavLink>
              {auth.authenticated ? (
                <NavLink
                  to="/profile"
                  className={({ isActive }) =>
                    `inline-flex min-h-11 items-center rounded-lg px-3 text-base font-medium focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${isActive ? "bg-chip text-graphite" : "text-graphite"}`
                  }
                >
                  Профиль
                </NavLink>
              ) : null}
              {auth.failed ? <p className="px-3 py-3 text-sm text-muted">Вход временно недоступен</p> : null}
              {auth.ready && !auth.failed && auth.authenticated ? (
                <button
                  type="button"
                  className="inline-flex min-h-11 items-center rounded-lg px-3 text-left text-base font-medium text-graphite focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                  onClick={() => void leaveThen(() => auth.logout())}
                >
                  Выйти
                </button>
              ) : null}
              {auth.ready && !auth.failed && !auth.authenticated ? (
                <button
                  type="button"
                  className="inline-flex min-h-11 items-center rounded-lg px-3 text-left text-base font-medium text-graphite focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                  onClick={() => void auth.register().catch(() => undefined)}
                >
                  Зарегистрироваться
                </button>
              ) : null}
            </nav>
          </div>
        </div>
      ) : null}
    </>
  );
}

const primaryTabs = [
  { to: "/companies", label: "Компании", name: "Компании", icon: "companies" },
  { to: "/questions", label: "Вопросы", name: "Вопросы", icon: "questions" },
  { to: "/reviews", label: "Мои отзывы", name: "Мои отзывы", icon: "reviews" },
] as const;

export function BottomNav() {
  const auth = useAuth();
  const tabs = auth.moderator
    ? [...primaryTabs, { to: "/moderation", label: "Модерация", name: "Модерация", icon: "moderation" as const }]
    : primaryTabs;

  return (
    <nav
      aria-label="Основные разделы"
      className="fixed inset-x-0 bottom-0 z-30 border-t border-line bg-white pb-[env(safe-area-inset-bottom)] lg:hidden"
    >
      <div
        className="mx-auto grid h-16 max-w-lg short:h-12"
        style={{ gridTemplateColumns: `repeat(${tabs.length}, minmax(0, 1fr))` }}
      >
        {tabs.map((tab) => (
          <NavLink
            key={tab.to}
            to={tab.to}
            aria-label={tab.name}
            className={({ isActive }) =>
              `flex min-h-11 flex-col items-center justify-center gap-0.5 px-1 text-center text-xs font-medium focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-primary-action focus-visible:outline-none short:min-h-12 short:gap-0 short:text-[11px] narrow:px-0.5 narrow:text-[11px] ${isActive ? "text-primary-action" : "text-muted"}`
            }
          >
            <TabMark name={tab.icon} />
            <span>{tab.label}</span>
          </NavLink>
        ))}
      </div>
    </nav>
  );
}

function TabMark({ name }: { name: "companies" | "questions" | "reviews" | "moderation" }) {
  if (name === "companies") {
    return (
      <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5">
        <path
          d="M5 19V8.5L12 5l7 3.5V19"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinejoin="round"
        />
        <path d="M9 19v-5h6v5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
      </svg>
    );
  }
  if (name === "questions") {
    return (
      <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5">
        <path
          d="M7 5.5h10A1.5 1.5 0 0 1 18.5 7v7A1.5 1.5 0 0 1 17 15.5H11L7.5 18.5V15.5H7A1.5 1.5 0 0 1 5.5 14V7A1.5 1.5 0 0 1 7 5.5Z"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinejoin="round"
        />
      </svg>
    );
  }
  if (name === "reviews") {
    return (
      <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5">
        <path
          d="M7 5.5h10A1.5 1.5 0 0 1 18.5 7v10A1.5 1.5 0 0 1 17 18.5H7A1.5 1.5 0 0 1 5.5 17V7A1.5 1.5 0 0 1 7 5.5Z"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.8"
        />
        <path d="M8.5 9.5h7M8.5 12.5h7M8.5 15.5h4" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5">
      <path d="M5 7.5h14v9H5z" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
      <path d="M8 11h8M8 14h5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
}

function MenuMark() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5">
      <path d="M5 7h14M5 12h14M5 17h14" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
}

function CloseMark() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="size-5">
      <path d="M7 7l10 10M17 7 7 17" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
}

function UserMark() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="size-4">
      <path
        d="M12 12a3.2 3.2 0 1 0 0-6.4 3.2 3.2 0 0 0 0 6.4Zm-6 6.2a6 6 0 0 1 12 0"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
    </svg>
  );
}

function PulseMark() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true" className="size-6 text-blue">
      <path
        d="M3 12h4l2.2-5.5L12 17l2.4-5H21"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

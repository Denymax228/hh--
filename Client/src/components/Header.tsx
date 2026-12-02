import { Link, NavLink } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "./Button.tsx";

const links = [
  { kind: "route", to: "/companies", label: "Компании" },
  { kind: "route", to: "/questions", label: "Вопросы" },
  { kind: "route", to: "/reviews", label: "Отзывы" },
  { kind: "soon", href: "#platform", label: "О платформе" },
  { kind: "soon", href: "#contacts", label: "Контакты" },
] as const;

export function Header() {
  const auth = useAuth();

  return (
    <header className="relative z-10 border-b border-line bg-white">
      <div className="mx-auto flex min-h-20 w-full max-w-7xl flex-wrap items-center gap-x-8 gap-y-3 px-6 md:grid md:grid-cols-[1fr_auto_1fr]">
        <Link
          to="/"
          className="flex items-center gap-2 rounded-sm text-graphite focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
        >
          <PulseMark />
          <span className="text-base font-semibold tracking-tight">InterviewPulse</span>
        </Link>
        <nav className="order-last flex w-full flex-wrap items-center gap-8 text-sm font-medium md:order-none md:w-auto md:justify-center">
          {links.map((link) =>
            link.kind === "route" ? (
              <NavLink
                key={link.to}
                to={link.to}
                className={({ isActive }) =>
                  `rounded-sm focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${isActive ? "text-graphite underline decoration-2 underline-offset-4" : "text-graphite hover:text-soft"}`
                }
              >
                {link.label}
              </NavLink>
            ) : (
              <a
                key={link.href}
                href={link.href}
                className="rounded-sm text-graphite hover:text-soft focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                onClick={(event) => event.preventDefault()}
              >
                {link.label}
              </a>
            ),
          )}
          {auth.moderator ? (
            <NavLink
              to="/moderation"
              className={({ isActive }) =>
                `rounded-sm focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${isActive ? "text-graphite underline decoration-2 underline-offset-4" : "text-graphite hover:text-soft"}`
              }
            >
              Модерация
            </NavLink>
          ) : null}
        </nav>
        <div className="ms-auto flex flex-wrap items-center gap-3 md:ms-0 md:justify-self-end">
          {auth.failed ? <span className="text-sm text-muted">Keycloak недоступен</span> : null}
          {auth.ready && !auth.failed && auth.authenticated ? (
            <>
              <Link
                to="/profile"
                className="inline-flex items-center gap-2 rounded-sm text-sm font-medium text-graphite focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
              >
                <span className="inline-flex size-8 items-center justify-center rounded-full bg-chip text-graphite">
                  <UserMark />
                </span>
                {auth.name ?? "Личный кабинет"}
                <ChevronMark />
              </Link>
              <Button variant="danger" onClick={() => void auth.logout()}>
                Выйти
              </Button>
            </>
          ) : null}
          {auth.ready && !auth.failed && !auth.authenticated ? (
            <>
              <Button variant="outline" onClick={() => void auth.login()}>
                Войти
              </Button>
              <Button variant="primary" onClick={() => void auth.register()}>
                Регистрация
              </Button>
            </>
          ) : null}
        </div>
      </div>
    </header>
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

function ChevronMark() {
  return (
    <svg viewBox="0 0 20 20" aria-hidden="true" className="size-4 text-muted">
      <path
        d="M5 8l5 5 5-5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
        strokeLinejoin="round"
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

import { Link } from "react-router-dom";

const links = [
  { kind: "soon", href: "#platform", label: "О платформе" },
  { kind: "route", to: "/companies", label: "Компании" },
  { kind: "soon", href: "#contacts", label: "Контакты" },
] as const;

export function Footer() {
  return (
    <footer className="relative z-10 mt-auto bg-graphite text-white">
      <div className="mx-auto flex w-full max-w-7xl flex-col gap-6 px-6 py-10">
        <div>
          <p className="text-lg font-semibold">InterviewPulse</p>
          <p className="mt-2 max-w-xl text-sm leading-6">
            Подготовься к собеседованию на основе реального опыта кандидатов
          </p>
        </div>
        <nav className="flex flex-wrap gap-x-6 gap-y-2 text-sm">
          {links.map((link) =>
            link.kind === "route" ? (
              <Link
                key={link.to}
                to={link.to}
                className="rounded-sm hover:text-sky focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white"
              >
                {link.label}
              </Link>
            ) : (
              <a
                key={link.href}
                href={link.href}
                className="rounded-sm hover:text-sky focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white"
                onClick={(event) => event.preventDefault()}
              >
                {link.label}
              </a>
            ),
          )}
        </nav>
        <p className="text-sm">© InterviewPulse</p>
      </div>
    </footer>
  );
}

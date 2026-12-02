import { useEffect, useId, useLayoutEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";

type DatePickerProps = {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  min?: string;
  max?: string;
  id?: string;
  disabled?: boolean;
};

type ViewMode = "days" | "months" | "years";

const weekdays = ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"];
const months = [
  "Январь",
  "Февраль",
  "Март",
  "Апрель",
  "Май",
  "Июнь",
  "Июль",
  "Август",
  "Сентябрь",
  "Октябрь",
  "Ноябрь",
  "Декабрь",
];

export function DatePicker({
  value,
  onChange,
  placeholder = "Выберите дату",
  min,
  max,
  id,
  disabled = false,
}: DatePickerProps) {
  const reactId = useId();
  const triggerRef = useRef<HTMLButtonElement>(null);
  const popoverRef = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [mode, setMode] = useState<ViewMode>("days");
  const [cursor, setCursor] = useState(() => startOfMonth(parseIso(value) ?? new Date()));
  const [position, setPosition] = useState({ top: 0, left: 0 });

  useEffect(() => {
    if (!open) {
      return;
    }
    setCursor(startOfMonth(parseIso(value) ?? new Date()));
    setMode("days");
  }, [open, value]);

  useLayoutEffect(() => {
    if (!open) {
      return;
    }
    function place() {
      const trigger = triggerRef.current;
      if (!trigger) {
        return;
      }
      const rect = trigger.getBoundingClientRect();
      const width = 288;
      const left = Math.min(Math.max(8, rect.left), window.innerWidth - width - 8);
      setPosition({ top: rect.bottom + 8, left });
    }
    place();
    window.addEventListener("resize", place);
    window.addEventListener("scroll", place, true);
    return () => {
      window.removeEventListener("resize", place);
      window.removeEventListener("scroll", place, true);
    };
  }, [open]);

  useEffect(() => {
    if (!open) {
      return;
    }
    function onPointerDown(event: PointerEvent) {
      const target = event.target as Node;
      if (triggerRef.current?.contains(target) || popoverRef.current?.contains(target)) {
        return;
      }
      setOpen(false);
    }
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setOpen(false);
      }
    }
    document.addEventListener("pointerdown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      document.removeEventListener("pointerdown", onPointerDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  function choose(date: Date) {
    const iso = toIso(date);
    if (!allowed(iso, min, max)) {
      return;
    }
    onChange(iso);
    setOpen(false);
  }

  function shift(direction: -1 | 1) {
    if (mode === "days") {
      setCursor((current) => new Date(current.getFullYear(), current.getMonth() + direction, 1));
      return;
    }
    if (mode === "months") {
      setCursor((current) => new Date(current.getFullYear() + direction, current.getMonth(), 1));
      return;
    }
    setCursor((current) => new Date(current.getFullYear() + direction * 12, current.getMonth(), 1));
  }

  const selected = parseIso(value);
  const today = new Date();
  const title =
    mode === "days"
      ? `${months[cursor.getMonth()]} ${cursor.getFullYear()}`
      : mode === "months"
        ? String(cursor.getFullYear())
        : `${yearPageStart(cursor.getFullYear())} – ${yearPageStart(cursor.getFullYear()) + 11}`;

  const popover = open
    ? createPortal(
        <div
          ref={popoverRef}
          id={`${reactId}-calendar`}
          role="dialog"
          aria-label="Календарь"
          style={{ top: position.top, left: position.left }}
          className="fixed z-50 w-72 rounded-2xl border border-line bg-white p-4 shadow-card"
        >
          <div className="mb-3 flex items-center justify-between gap-2">
            <button type="button" className="rounded-lg p-1.5 text-graphite hover:bg-graphite/5" aria-label="Назад" onClick={() => shift(-1)}>
              <Chevron direction="left" />
            </button>
            <button
              type="button"
              className="rounded-lg px-2 py-1 text-sm font-semibold text-graphite hover:bg-chip"
              onClick={() => setMode((current) => (current === "days" ? "months" : current === "months" ? "years" : "days"))}
            >
              {title}
            </button>
            <button type="button" className="rounded-lg p-1.5 text-graphite hover:bg-graphite/5" aria-label="Вперёд" onClick={() => shift(1)}>
              <Chevron direction="right" />
            </button>
          </div>
          {mode === "days" ? (
            <div className="grid grid-cols-7 gap-1 text-center">
              {weekdays.map((day) => (
                <span key={day} className="py-1 text-xs font-medium text-[color:color-mix(in_srgb,var(--color-graphite)_60%,white)]">
                  {day}
                </span>
              ))}
              {monthGrid(cursor).map((date) => {
                const iso = toIso(date);
                const isSelected = selected !== null && sameDay(date, selected);
                const isToday = sameDay(date, today);
                const enabled = allowed(iso, min, max);
                return (
                  <button
                    key={iso}
                    type="button"
                    disabled={!enabled}
                    aria-pressed={isSelected}
                    aria-label={formatAria(date)}
                    className={`flex h-9 w-9 cursor-pointer items-center justify-center rounded-lg text-sm ${
                      isSelected
                        ? "bg-blue font-medium text-white shadow-[0_6px_16px_color-mix(in_srgb,var(--color-blue)_32%,transparent)]"
                        : isToday
                          ? "text-graphite ring-1 ring-blue ring-inset hover:bg-chip"
                          : "text-graphite hover:bg-chip"
                    } disabled:cursor-default disabled:opacity-40 disabled:hover:bg-transparent`}
                    onClick={() => choose(date)}
                  >
                    {date.getDate()}
                  </button>
                );
              })}
            </div>
          ) : null}
          {mode === "months" ? (
            <div className="grid grid-cols-3 gap-2">
              {months.map((month, index) => (
                <button
                  key={month}
                  type="button"
                  className={`rounded-lg px-2 py-2 text-sm text-graphite hover:bg-chip ${
                    cursor.getMonth() === index ? "bg-blue font-medium text-white" : ""
                  }`}
                  onClick={() => {
                    setCursor(new Date(cursor.getFullYear(), index, 1));
                    setMode("days");
                  }}
                >
                  {month}
                </button>
              ))}
            </div>
          ) : null}
          {mode === "years" ? (
            <div className="grid grid-cols-3 gap-2">
              {Array.from({ length: 12 }, (_, index) => yearPageStart(cursor.getFullYear()) + index).map((year) => (
                <button
                  key={year}
                  type="button"
                  className={`rounded-lg px-2 py-2 text-sm text-graphite hover:bg-chip ${
                    cursor.getFullYear() === year ? "bg-blue font-medium text-white" : ""
                  }`}
                  onClick={() => {
                    setCursor(new Date(year, cursor.getMonth(), 1));
                    setMode("months");
                  }}
                >
                  {year}
                </button>
              ))}
            </div>
          ) : null}
          <div className="mt-3 flex items-center justify-between border-t border-line pt-3">
            <button
              type="button"
              className="rounded-lg px-2 py-1 text-sm font-semibold text-primary-action hover:bg-chip"
              onClick={() => choose(new Date())}
            >
              Сегодня
            </button>
            <button
              type="button"
              className="rounded-lg px-2 py-1 text-sm font-semibold text-muted hover:bg-chip"
              onClick={() => {
                onChange("");
                setOpen(false);
              }}
            >
              Очистить
            </button>
          </div>
        </div>,
        document.body,
      )
    : null;

  return (
    <>
      <button
        ref={triggerRef}
        id={id}
        type="button"
        disabled={disabled}
        aria-haspopup="dialog"
        aria-expanded={open}
        aria-controls={open ? `${reactId}-calendar` : undefined}
        className={`flex h-12 w-full items-center justify-between gap-3 rounded-xl border border-line bg-white px-4 text-left text-sm outline-none focus-visible:border-blue focus-visible:ring-2 focus-visible:ring-blue/40 disabled:opacity-60 md:text-base ${
          open ? "border-blue ring-2 ring-blue/40" : ""
        }`}
        onClick={() => setOpen((current) => !current)}
      >
        <span className={value ? "text-graphite" : "text-muted"}>{value ? formatDisplay(value) : placeholder}</span>
        <CalendarIcon />
      </button>
      {popover}
    </>
  );
}

function CalendarIcon() {
  return (
    <svg width="18" height="18" viewBox="0 0 18 18" fill="none" aria-hidden="true" className="shrink-0 text-muted">
      <rect x="2.25" y="3.25" width="13.5" height="12.5" rx="2" stroke="currentColor" strokeWidth="1.5" />
      <path d="M2.25 7.25h13.5M6 2.25v2.5M12 2.25v2.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
    </svg>
  );
}

function Chevron({ direction }: { direction: "left" | "right" }) {
  return (
    <svg width="16" height="16" viewBox="0 0 16 16" fill="none" aria-hidden="true">
      <path
        d={direction === "left" ? "M10 3.5 5.5 8 10 12.5" : "M6 3.5 10.5 8 6 12.5"}
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

function monthGrid(cursor: Date) {
  const first = new Date(cursor.getFullYear(), cursor.getMonth(), 1);
  const offset = (first.getDay() + 6) % 7;
  const start = new Date(cursor.getFullYear(), cursor.getMonth(), 1 - offset);
  return Array.from({ length: 42 }, (_, index) => new Date(start.getFullYear(), start.getMonth(), start.getDate() + index));
}

function yearPageStart(year: number) {
  return Math.floor(year / 12) * 12;
}

function parseIso(value: string) {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!match) {
    return null;
  }
  const date = new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
  if (date.getFullYear() !== Number(match[1]) || date.getMonth() !== Number(match[2]) - 1 || date.getDate() !== Number(match[3])) {
    return null;
  }
  return date;
}

function toIso(date: Date) {
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

const monthsGenitive = [
  "января",
  "февраля",
  "марта",
  "апреля",
  "мая",
  "июня",
  "июля",
  "августа",
  "сентября",
  "октября",
  "ноября",
  "декабря",
];

function formatAria(date: Date) {
  return `${date.getDate()} ${monthsGenitive[date.getMonth()]} ${date.getFullYear()}`;
}

function formatDisplay(value: string) {
  const date = parseIso(value);
  if (!date) {
    return value;
  }
  const day = String(date.getDate()).padStart(2, "0");
  const month = String(date.getMonth() + 1).padStart(2, "0");
  return `${day}.${month}.${date.getFullYear()}`;
}

function startOfMonth(date: Date) {
  return new Date(date.getFullYear(), date.getMonth(), 1);
}

function sameDay(left: Date, right: Date) {
  return left.getFullYear() === right.getFullYear() && left.getMonth() === right.getMonth() && left.getDate() === right.getDate();
}

function allowed(iso: string, min?: string, max?: string) {
  if (min && iso < min) {
    return false;
  }
  if (max && iso > max) {
    return false;
  }
  return true;
}

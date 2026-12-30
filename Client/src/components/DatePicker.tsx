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
  clearLabel?: string;
  labelledBy?: string;
  describedBy?: string;
  invalid?: boolean;
  allowClear?: boolean;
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
  clearLabel = "Очистить",
  labelledBy,
  describedBy,
  invalid = false,
  allowClear = true,
}: DatePickerProps) {
  const reactId = useId();
  const valueId = `${reactId}-value`;
  const triggerRef = useRef<HTMLButtonElement>(null);
  const popoverRef = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [sheet, setSheet] = useState(false);
  const [shortViewport, setShortViewport] = useState(false);
  const [mode, setMode] = useState<ViewMode>("days");
  const [cursor, setCursor] = useState(() => startOfMonth(parseIso(value) ?? new Date()));
  const [position, setPosition] = useState({ top: 0, left: 0 });

  useEffect(() => {
    const sheetMedia = window.matchMedia("(max-width: 1023px)");
    const shortMedia = window.matchMedia("(max-height: 32rem)");
    const update = () => {
      setSheet(sheetMedia.matches);
      setShortViewport(shortMedia.matches);
    };
    update();
    sheetMedia.addEventListener("change", update);
    shortMedia.addEventListener("change", update);
    return () => {
      sheetMedia.removeEventListener("change", update);
      shortMedia.removeEventListener("change", update);
    };
  }, []);

  useEffect(() => {
    if (!open) {
      return;
    }
    setCursor(startOfMonth(parseIso(value) ?? new Date()));
    setMode("days");
  }, [open, value]);

  useEffect(() => {
    if (!open || !sheet) {
      return;
    }
    const previous = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = previous;
    };
  }, [open, sheet]);

  useLayoutEffect(() => {
    if (!open || sheet) {
      return;
    }
    function place() {
      const trigger = triggerRef.current;
      if (!trigger) {
        return;
      }
      const rect = trigger.getBoundingClientRect();
      const width = 320;
      const height = popoverRef.current?.offsetHeight ?? 360;
      const left = Math.min(Math.max(8, rect.left), window.innerWidth - width - 8);
      const below = rect.bottom + 8;
      const above = rect.top - height - 8;
      const preferred = below + height > window.innerHeight - 8 && above >= 8 ? above : below;
      const maxTop = Math.max(8, window.innerHeight - height - 8);
      const top = Math.min(Math.max(8, preferred), maxTop);
      setPosition({ top, left });
    }
    place();
    window.addEventListener("resize", place);
    window.addEventListener("scroll", place, true);
    return () => {
      window.removeEventListener("resize", place);
      window.removeEventListener("scroll", place, true);
    };
  }, [open, sheet]);

  useEffect(() => {
    if (!open) {
      return;
    }
    const root = document.getElementById("root");
    root?.setAttribute("inert", "");
    const frame = window.requestAnimationFrame(() => {
      const dialog = popoverRef.current;
      if (!dialog) {
        return;
      }
      const selectedDay = dialog.querySelector<HTMLElement>('[aria-pressed="true"]');
      const first = selectedDay ?? dialog.querySelector<HTMLElement>("button:not([disabled])");
      (first ?? dialog).focus();
    });
    function onPointerDown(event: PointerEvent) {
      const target = event.target as Node;
      if (triggerRef.current?.contains(target) || popoverRef.current?.contains(target)) {
        return;
      }
      root?.removeAttribute("inert");
      setOpen(false);
      triggerRef.current?.focus();
    }
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        event.preventDefault();
        root?.removeAttribute("inert");
        setOpen(false);
        triggerRef.current?.focus();
        return;
      }
      if (event.key !== "Tab" || !popoverRef.current) {
        return;
      }
      const focusable = [
        ...popoverRef.current.querySelectorAll<HTMLElement>("button:not([disabled])"),
      ];
      if (focusable.length === 0) {
        return;
      }
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    }
    document.addEventListener("pointerdown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      window.cancelAnimationFrame(frame);
      root?.removeAttribute("inert");
      document.removeEventListener("pointerdown", onPointerDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  function closeCalendar() {
    document.getElementById("root")?.removeAttribute("inert");
    setOpen(false);
    triggerRef.current?.focus();
  }

  function choose(date: Date) {
    const iso = toIso(date);
    if (!allowed(iso, min, max)) {
      return;
    }
    onChange(iso);
    closeCalendar();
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

  const compactSheet = sheet && shortViewport;
  const dayCell = sheet ? "h-11 w-full" : "size-11";
  const popover = open
    ? createPortal(
        <>
          {sheet ? (
            <button
              type="button"
              className="fixed inset-0 z-40 bg-graphite/40"
              aria-label="Закрыть календарь"
              onClick={() => closeCalendar()}
            />
          ) : null}
          <div
            ref={popoverRef}
            id={`${reactId}-calendar`}
            role="dialog"
            aria-modal="true"
            aria-label="Календарь"
            tabIndex={-1}
            style={sheet ? undefined : { top: position.top, left: position.left }}
            className={
              sheet
                ? `fixed inset-x-0 bottom-0 z-50 flex max-h-[100dvh] flex-col overflow-hidden rounded-t-2xl border border-line bg-white shadow-card ${
                    compactSheet ? "px-3 pt-2 pb-[max(0.5rem,env(safe-area-inset-bottom))]" : "p-4 pb-[max(1rem,env(safe-area-inset-bottom))]"
                  }`
                : "fixed z-50 w-80 rounded-2xl border border-line bg-white p-4 shadow-card"
            }
          >
            <div className={`mx-auto flex w-full flex-col ${sheet ? "max-w-md min-h-0 flex-1" : ""}`}>
            <div className={`flex items-center justify-between gap-2 ${compactSheet ? "mb-1" : "mb-3"}`}>
              <button
                type="button"
                className="inline-flex size-11 items-center justify-center rounded-lg text-graphite hover:bg-graphite/5 focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                aria-label={shiftLabel(mode, -1)}
                onClick={() => shift(-1)}
              >
                <Chevron direction="left" />
              </button>
              <button
                type="button"
                className={`rounded-lg px-2 text-sm font-semibold text-graphite hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${sheet ? "min-h-11" : "py-1"}`}
                aria-label={
                  mode === "days"
                    ? `Выбрать месяц, сейчас ${title}`
                    : mode === "months"
                      ? `Выбрать год, сейчас ${title}`
                      : `Вернуться к дням, сейчас ${title}`
                }
                onClick={() => setMode((current) => (current === "days" ? "months" : current === "months" ? "years" : "days"))}
              >
                {title}
              </button>
              <div className="flex items-center">
              <button
                type="button"
                className="inline-flex size-11 items-center justify-center rounded-lg text-graphite hover:bg-graphite/5 focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                aria-label={shiftLabel(mode, 1)}
                onClick={() => shift(1)}
              >
                <Chevron direction="right" />
              </button>
              {sheet ? (
                <button
                  type="button"
                  className="inline-flex size-11 items-center justify-center rounded-lg text-graphite hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                  aria-label="Закрыть календарь"
                  onClick={() => closeCalendar()}
                >
                  <CloseMark />
                </button>
              ) : null}
              </div>
            </div>
            <div className={sheet ? "min-h-0 flex-1 overflow-y-auto overscroll-contain" : undefined}>
            {mode === "days" ? (
              <div className={`grid grid-cols-7 text-center ${sheet ? "gap-0.5" : "gap-1"}`}>
                {weekdays.map((day) => (
                  <span key={day} className="py-1 text-xs font-medium text-muted">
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
                      className={`flex cursor-pointer items-center justify-center rounded-lg text-sm focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${dayCell} ${
                        isSelected
                          ? "bg-primary-action font-medium text-white"
                          : isToday
                            ? "text-graphite ring-1 ring-primary-action ring-inset hover:bg-chip"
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
                    className={`rounded-lg px-2 text-sm text-graphite hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${sheet ? "min-h-11" : "py-2"} ${
                      cursor.getMonth() === index ? "bg-primary-action font-medium text-white" : ""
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
                    className={`rounded-lg px-2 text-sm text-graphite hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${sheet ? "min-h-11" : "py-2"} ${
                      cursor.getFullYear() === year ? "bg-primary-action font-medium text-white" : ""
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
            </div>
            <div className={`flex items-center justify-between border-t border-line ${compactSheet ? "mt-1 pt-1" : "mt-3 pt-3"}`}>
              <button
                type="button"
                disabled={!allowed(toIso(new Date()), min, max)}
                className={`rounded-lg px-2 text-sm font-semibold text-primary-action hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none disabled:cursor-default disabled:text-muted ${sheet ? "min-h-11" : "py-1"}`}
                onClick={() => choose(new Date())}
              >
                Сегодня
              </button>
              {allowClear ? (
                <button
                  type="button"
                  className={`rounded-lg px-2 text-sm font-semibold text-muted hover:bg-chip focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${sheet ? "min-h-11" : "py-1"}`}
                  onClick={() => {
                    onChange("");
                    closeCalendar();
                  }}
                >
                  {clearLabel}
                </button>
              ) : (
                <span />
              )}
            </div>
            </div>
          </div>
        </>,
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
        aria-labelledby={labelledBy ? `${labelledBy} ${valueId}` : undefined}
        aria-describedby={describedBy}
        aria-invalid={invalid || undefined}
        className={`flex h-12 w-full items-center justify-between gap-3 rounded-xl border border-control bg-white px-4 text-left text-sm outline-none focus-visible:border-primary-action focus-visible:ring-2 focus-visible:ring-primary-action/40 disabled:opacity-60 md:text-base ${
          open ? "border-primary-action ring-2 ring-primary-action/40" : ""
        } ${invalid ? "border-danger-action" : ""}`}
        onClick={() => setOpen((current) => !current)}
      >
        <span id={valueId} className={parseIso(value) ? "text-graphite" : "text-muted"}>
          {parseIso(value) ? formatDisplay(value) : value ? "Некорректная дата" : placeholder}
        </span>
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

function CloseMark() {
  return (
    <svg width="16" height="16" viewBox="0 0 16 16" fill="none" aria-hidden="true">
      <path d="M4 4l8 8M12 4 4 12" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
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

function shiftLabel(mode: ViewMode, direction: -1 | 1) {
  if (mode === "days") {
    return direction < 0 ? "Предыдущий месяц" : "Следующий месяц";
  }
  if (mode === "months") {
    return direction < 0 ? "Предыдущий год" : "Следующий год";
  }
  return direction < 0 ? "Предыдущие годы" : "Следующие годы";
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

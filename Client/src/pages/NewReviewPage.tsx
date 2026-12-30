import { useEffect, useId, useState } from "react";
import { useBlocker, useNavigate } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { type Company } from "../api/companies.ts";
import { searchSuggestions, type SearchHit } from "../api/search.ts";
import { createSubmission, grades, technologyPlaceholder, tracks } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { AuthPrompt } from "../components/AuthPrompt.tsx";
import { actionRowClass, Button } from "../components/Button.tsx";
import { CompanySuggestions, type CompanyHint } from "../components/CompanySuggestions.tsx";
import { TextCorrectionHint } from "../components/TextCorrectionHint.tsx";
import { useListCursor, useTextSuggestion } from "../components/useTextSuggestion.ts";
import { Card } from "../components/Card.tsx";
import { Chip } from "../components/Chip.tsx";
import { DatePicker } from "../components/DatePicker.tsx";
import { Input, Textarea } from "../components/Fields.tsx";
import { LeaveConfirm } from "../components/LeaveConfirm.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { isUsableQuestionText } from "../questionQuality.ts";
import { useUnsavedChanges } from "../unsavedChanges.tsx";
import { useDocumentTitle } from "../useDocumentTitle.ts";

const draftKey = "interviewpulse.review-draft";

type FieldErrors = {
  company?: string;
  date?: string;
  track?: string;
  grade?: string;
  technologies?: string;
  questions?: string;
};

type ReviewDraft = {
  companyQuery: string;
  selected: Company | null;
  interviewDate: string;
  track: string | null;
  trackQuery: string;
  grade: string | null;
  technologies: string[];
  questions: string[];
};

export function NewReviewPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const unsaved = useUnsavedChanges();
  const companyListId = useId();
  const trackListId = useId();
  const technologyListId = useId();
  const questionListId = useId();
  const [companyQuery, setCompanyQuery] = useState("");
  const [selected, setSelected] = useState<Company | null>(null);
  const [suggestions, setSuggestions] = useState<CompanyHint[]>([]);
  const [companyFocused, setCompanyFocused] = useState(false);
  const [interviewDate, setInterviewDate] = useState(today());
  const [track, setTrack] = useState<string | null>(null);
  const [trackQuery, setTrackQuery] = useState("");
  const [trackFocused, setTrackFocused] = useState(false);
  const [trackSuggestions, setTrackSuggestions] = useState<SearchHit[]>([]);
  const [grade, setGrade] = useState<string | null>(null);
  const [technologies, setTechnologies] = useState<string[]>([]);
  const [technologyDraft, setTechnologyDraft] = useState("");
  const [technologyFocused, setTechnologyFocused] = useState(false);
  const [technologySuggestions, setTechnologySuggestions] = useState<SearchHit[]>([]);
  const [questions, setQuestions] = useState([""]);
  const [questionFocus, setQuestionFocus] = useState<number | null>(null);
  const [questionPinned, setQuestionPinned] = useState<string | null>(null);
  const [questionSuggestions, setQuestionSuggestions] = useState<SearchHit[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [sending, setSending] = useState(false);
  const [draftReady, setDraftReady] = useState(false);
  const companyCorrection = useTextSuggestion(companyQuery);
  const trackCorrection = useTextSuggestion(trackQuery);
  const technologyCorrection = useTextSuggestion(technologyDraft);
  const focusedQuestion = questionFocus === null ? "" : (questions[questionFocus] ?? "");
  const questionCorrection = useTextSuggestion(focusedQuestion);
  const companyRows = (companyCorrection ? 1 : 0) + suggestions.length;
  const trackRows = (trackCorrection ? 1 : 0) + trackSuggestions.length;
  const technologyRows = (technologyCorrection ? 1 : 0) + technologySuggestions.length;
  const questionRows = (questionCorrection ? 1 : 0) + questionSuggestions.length;
  const companyCursor = useListCursor(companyFocused ? companyRows : 0);
  const trackCursor = useListCursor(trackFocused ? trackRows : 0);
  const technologyCursor = useListCursor(technologyFocused ? technologyRows : 0);
  const questionCursor = useListCursor(questionFocus === null ? 0 : questionRows);
  useDocumentTitle("Новый отзыв");

  const dirty =
    companyQuery.trim() !== "" ||
    track !== null ||
    trackQuery.trim() !== "" ||
    grade !== null ||
    technologies.length > 0 ||
    technologyDraft.trim() !== "" ||
    questions.some((question) => question.trim() !== "");
  const blocker = useBlocker(dirty && !sending);

  useEffect(() => {
    unsaved.setDirty(dirty && !sending);
    return () => unsaved.setDirty(false);
  }, [dirty, sending, unsaved.setDirty]);

  useEffect(() => {
    if (!auth.ready || !auth.authenticated || draftReady) {
      return;
    }
    const draft = readDraft();
    if (draft) {
      setCompanyQuery(draft.companyQuery);
      setSelected(draft.selected);
      setInterviewDate(draft.interviewDate || today());
      setTrack(draft.track);
      setTrackQuery(draft.trackQuery);
      setGrade(draft.grade);
      setTechnologies(draft.technologies);
      setQuestions(draft.questions.length > 0 ? draft.questions : [""]);
    }
    setDraftReady(true);
  }, [auth.authenticated, auth.ready, draftReady]);

  useEffect(() => {
    if (!draftReady || !auth.authenticated) {
      return;
    }
    const timer = window.setTimeout(() => {
      writeDraft({
        companyQuery,
        selected,
        interviewDate,
        track,
        trackQuery,
        grade,
        technologies,
        questions,
      });
    }, 400);
    return () => window.clearTimeout(timer);
  }, [auth.authenticated, companyQuery, draftReady, grade, interviewDate, questions, selected, technologies, track, trackQuery]);

  useEffect(() => {
    function onBeforeUnload(event: BeforeUnloadEvent) {
      if (!dirty || sending) {
        return;
      }
      event.preventDefault();
      event.returnValue = "";
    }
    window.addEventListener("beforeunload", onBeforeUnload);
    return () => window.removeEventListener("beforeunload", onBeforeUnload);
  }, [dirty, sending]);

  useEffect(() => {
    if (selected && companyQuery.trim() === selected.name) {
      setSuggestions([]);
      return;
    }
    const query = companyQuery.trim();
    if (query.length < 2) {
      setSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(query, controller.signal, "company")
        .then((page) =>
          setSuggestions(
            page.content
              .filter((hit) => hit.type === "company")
              .slice(0, 8)
              .map((hit) => ({ id: hit.id, name: hit.title, companyId: hit.companyId })),
          ),
        )
        .catch(() => {
          if (!controller.signal.aborted) {
            setSuggestions([]);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [companyQuery, selected]);

  const trackLookup = trackQuery.trim();

  useEffect(() => {
    if (trackLookup.length < 2) {
      setTrackSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(trackLookup, controller.signal, "track")
        .then((page) => {
          if (!controller.signal.aborted) {
            setTrackSuggestions(page.content.filter((hit) => hit.type === "track").slice(0, 8));
          }
        })
        .catch(() => {
          if (!controller.signal.aborted) {
            setTrackSuggestions([]);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [trackLookup]);

  const technologyLookup = technologyDraft.trim();

  useEffect(() => {
    if (technologyLookup.length < 2) {
      setTechnologySuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(technologyLookup, controller.signal, "technology")
        .then((page) => {
          if (controller.signal.aborted) {
            return;
          }
          const taken = new Set(technologies.map((item) => item.toLowerCase()));
          setTechnologySuggestions(
            page.content
              .filter((hit) => hit.type === "technology" && !taken.has(hit.title.toLowerCase()))
              .slice(0, 8),
          );
        })
        .catch(() => {
          if (!controller.signal.aborted) {
            setTechnologySuggestions([]);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [technologyLookup, technologies]);

  useEffect(() => {
    const typed = questionFocus === null ? "" : (questions[questionFocus] ?? "").trim();
    const query = (questionCorrection ?? typed).trim();
    if (typed.length < 2 || typed === questionPinned) {
      setQuestionSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(query, controller.signal, "question")
        .then((page) => {
          if (controller.signal.aborted) {
            return;
          }
          const current = query.toLowerCase();
          const taken = new Set(
            questions
              .map((item, index) => (index === questionFocus ? "" : item.trim().toLowerCase()))
              .filter(Boolean),
          );
          setQuestionSuggestions(
            page.content
              .filter(
                (hit) =>
                  hit.type === "question" &&
                  hit.title.toLowerCase() !== current &&
                  !taken.has(hit.title.toLowerCase()),
              )
              .slice(0, 8),
          );
        })
        .catch(() => {
          if (!controller.signal.aborted) {
            setQuestionSuggestions([]);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [questions, questionFocus, questionPinned, questionCorrection]);

  function pickCompany(company: CompanyHint) {
    setCompanyQuery(company.name);
    setSelected(company.companyId ? catalogCompany(company.companyId, company.name) : null);
    setSuggestions([]);
  }

  function pickTrack(hit: SearchHit) {
    const code = hit.id.startsWith("track_") ? hit.id.slice("track_".length) : hit.title;
    if (tracks.some((item) => item.id === code)) {
      setTrack(code);
      setTrackQuery("");
    } else {
      setTrack(hit.title);
      setTrackQuery(hit.title);
    }
    setTrackSuggestions([]);
  }

  function pickTechnology(hit: SearchHit) {
    if (addTechnologies([hit.title])) {
      setTechnologyDraft("");
    }
    setTechnologySuggestions([]);
  }

  function pickQuestion(hit: SearchHit) {
    setQuestions((current) => current.map((item, index) => (index === questionFocus ? hit.title : item)));
    setQuestionPinned(hit.title);
    setQuestionSuggestions([]);
  }

  function applyCompanyCorrection() {
    if (companyCorrection) {
      setCompanyQuery(companyCorrection);
    }
  }

  function applyTrackCorrection() {
    if (!trackCorrection) {
      return;
    }
    const known = tracks.find((item) => item.label.toLowerCase() === trackCorrection.toLowerCase());
    if (known) {
      setTrack(known.id);
      setTrackQuery("");
    } else {
      setTrack(trackCorrection);
      setTrackQuery(trackCorrection);
    }
    setTrackSuggestions([]);
  }

  function applyTechnologyCorrection() {
    if (technologyCorrection) {
      setTechnologyDraft(technologyCorrection);
    }
  }

  function applyQuestionCorrection() {
    if (!questionCorrection || questionFocus === null) {
      return;
    }
    const next = questionCorrection;
    setQuestions((current) => current.map((item, index) => (index === questionFocus ? next : item)));
    setQuestionPinned(null);
  }

  function addTechnologies(rawValues: string[]) {
    const next = [...technologies];
    const seen = new Set(next.map((item) => item.toLowerCase()));
    for (const raw of rawValues) {
      const name = raw.trim().replace(/\s+/g, " ");
      if (!name) {
        continue;
      }
      if (name.length > 40) {
        setFieldErrors((current) => ({ ...current, technologies: "Название технологии должно быть короче 40 символов." }));
        return false;
      }
      if (seen.has(name.toLowerCase())) {
        continue;
      }
      if (next.length >= 12) {
        setFieldErrors((current) => ({ ...current, technologies: "Можно указать не больше 12 технологий." }));
        return false;
      }
      seen.add(name.toLowerCase());
      next.push(name);
    }
    setTechnologies(next);
    setFieldErrors((current) => ({ ...current, technologies: undefined }));
    setError(null);
    return true;
  }

  async function submit() {
    const name = companyQuery.trim();
    const texts = questions.map((question) => question.trim()).filter(Boolean);
    const stack = [...technologies];
    const pendingTechnology = technologyDraft.trim().replace(/\s+/g, " ");
    if (pendingTechnology && !stack.some((item) => item.toLowerCase() === pendingTechnology.toLowerCase())) {
      stack.push(pendingTechnology);
    }
    const nextErrors: FieldErrors = {};
    if (!name) {
      nextErrors.company = "Укажите компанию.";
    } else if (name.length > 300) {
      nextErrors.company = "Название компании должно быть короче 300 символов.";
    }
    if (!interviewDate) {
      nextErrors.date = "Укажите дату собеседования.";
    } else if (interviewDate > today()) {
      nextErrors.date = "Дата собеседования не может быть позже сегодняшнего дня.";
    }
    const direction = (track ?? trackQuery).trim();
    if (!direction) {
      nextErrors.track = "Укажите направление.";
    } else if (direction.length > 80) {
      nextErrors.track = "Название направления должно быть короче 80 символов.";
    }
    if (!grade) {
      nextErrors.grade = "Выберите грейд.";
    }
    if (stack.length === 0 || stack.length > 12 || stack.some((item) => item.length > 40)) {
      nextErrors.technologies = "Добавьте от 1 до 12 технологий, каждую короче 40 символов.";
    }
    if (texts.length === 0) {
      nextErrors.questions = "Запишите хотя бы один вопрос.";
    } else if (texts.length > 30) {
      nextErrors.questions = "Можно указать не больше 30 вопросов.";
    } else if (texts.some((text) => text.length > 2000)) {
      nextErrors.questions = "Каждый вопрос должен быть короче 2000 символов.";
    } else if (texts.some((text) => !isUsableQuestionText(text))) {
      nextErrors.questions = "Запишите вопрос словами, как его задавали. Случайный набор букв отправить нельзя.";
    } else if (new Set(texts.map((text) => text.toLowerCase())).size !== texts.length) {
      nextErrors.questions = "Один и тот же вопрос указан дважды. Оставьте одну формулировку.";
    }
    if (Object.keys(nextErrors).length > 0 || !grade) {
      setFieldErrors(nextErrors);
      setError("Проверьте отмеченные поля и отправьте форму ещё раз.");
      focusFirstError(nextErrors);
      return;
    }
    setSending(true);
    setFieldErrors({});
    setError(null);
    try {
      const created = await createSubmission({
        companyId: selected && selected.name === name ? selected.id : undefined,
        proposedCompanyName: selected && selected.name === name ? undefined : name,
        interviewDate,
        track: direction,
        grade,
        technologies: stack,
        questions: texts,
      });
      clearDraft();
      unsaved.setDirty(false);
      navigate(`/reviews/${created.id}`);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось отправить отзыв. Проверьте поля и попробуйте ещё раз."));
      setSending(false);
    }
  }

  function leaveForm() {
    navigate("/reviews");
  }

  if (!auth.ready) {
    return (
      <PageMain>
        <p className="text-sm text-muted md:text-base" aria-live="polite">
          Проверяем вход…
        </p>
      </PageMain>
    );
  }

  if (!auth.authenticated) {
    return (
      <PageMain>
        <div className="flex flex-col gap-section">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Новый отзыв</h1>
          <AuthPrompt description="Войдите, чтобы отправить отзыв." />
        </div>
      </PageMain>
    );
  }

  return (
    <PageMain>
      <form
        className="flex flex-col gap-section"
        onSubmit={(event) => {
          event.preventDefault();
          void submit();
        }}
      >
        <fieldset disabled={sending} className="flex flex-col gap-section">
        <div className="space-y-3">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Новый отзыв</h1>
          <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
            Все поля обязательны. Черновик сохраняется в этом браузере.
          </p>
        </div>
        <Card className="space-y-6">
          <div
            className="relative"
            onBlur={(event) => {
              if (!event.currentTarget.contains(event.relatedTarget as Node | null)) {
                setCompanyFocused(false);
              }
            }}
          >
            <label className="block space-y-2">
              <span className="text-sm font-medium text-soft">Компания</span>
              <Input
                id="company"
                aria-describedby={fieldErrors.company ? "company-error" : "company-hint"}
                aria-invalid={Boolean(fieldErrors.company)}
                aria-required="true"
                maxLength={300}
                value={companyQuery}
                onChange={(event) => {
                  setCompanyQuery(event.target.value);
                  setFieldErrors((current) => ({ ...current, company: undefined }));
                }}
                onFocus={() => setCompanyFocused(true)}
                onKeyDown={(event) =>
                  companyCursor.onKeyDown(
                    event,
                    (index) => {
                      if (companyCorrection && index === 0) {
                        applyCompanyCorrection();
                        return;
                      }
                      const company = suggestions[companyCorrection ? index - 1 : index];
                      if (company) {
                        pickCompany(company);
                      }
                    },
                    () => setCompanyFocused(false),
                  )
                }
                placeholder="Название компании"
                autoComplete="off"
                role="combobox"
                aria-expanded={companyFocused && (suggestions.length > 0 || Boolean(companyCorrection))}
                aria-autocomplete="list"
                aria-controls={companyFocused && (suggestions.length > 0 || Boolean(companyCorrection)) ? companyListId : undefined}
                aria-activedescendant={
                  companyFocused && companyCursor.active >= 0 ? `${companyListId}-opt-${companyCursor.active}` : undefined
                }
              />
            </label>
            <p id="company-hint" className="text-sm leading-relaxed text-muted">
              Выберите компанию из подсказок или напишите название.
            </p>
            {fieldErrors.company ? (
              <p id="company-error" className="text-sm text-danger-action" role="alert">
                {fieldErrors.company}
              </p>
            ) : null}
            <CompanySuggestions
              listId={companyListId}
              companies={suggestions}
              open={companyFocused}
              correction={companyCorrection}
              activeIndex={companyCursor.active}
              onCorrect={applyCompanyCorrection}
              onPick={pickCompany}
            />
          </div>
          <div className="block space-y-2">
            <span id="interview-date-label" className="text-sm font-medium text-soft">
              Дата собеседования
            </span>
            <DatePicker
              id="interview-date"
              labelledBy="interview-date-label"
              describedBy={fieldErrors.date ? "interview-date-error" : undefined}
              invalid={Boolean(fieldErrors.date)}
              value={interviewDate}
              max={today()}
              allowClear={false}
              onChange={(next) => {
                setInterviewDate(next || today());
                setFieldErrors((current) => ({ ...current, date: undefined }));
              }}
            />
            {fieldErrors.date ? (
              <p id="interview-date-error" className="text-sm text-danger-action" role="alert">
                {fieldErrors.date}
              </p>
            ) : null}
          </div>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium text-soft">Направление</legend>
            <p className="text-sm leading-relaxed text-muted">
              Если нужного нет, укажите своё.
            </p>
            <div className="flex flex-wrap gap-2">
              {tracks.map((item) => (
                <Chip
                  key={item.id}
                  aria-pressed={track === item.id}
                  onClick={() => {
                    setTrack(item.id);
                    setTrackQuery("");
                    setTrackSuggestions([]);
                    setFieldErrors((current) => ({ ...current, track: undefined }));
                  }}
                >
                  {item.label}
                </Chip>
              ))}
            </div>
            <div className="relative">
              <label className="mb-2 block text-sm font-medium text-soft" htmlFor="track-other">
                Другое направление
              </label>
              <Input
                value={trackQuery}
                maxLength={80}
                placeholder="Например: Embedded"
                id="track-other"
                aria-invalid={Boolean(fieldErrors.track)}
                autoComplete="off"
                role="combobox"
                aria-expanded={trackFocused && (trackSuggestions.length > 0 || Boolean(trackCorrection))}
                aria-autocomplete="list"
                aria-controls={trackFocused && (trackSuggestions.length > 0 || Boolean(trackCorrection)) ? trackListId : undefined}
                aria-activedescendant={
                  trackFocused && trackCursor.active >= 0 ? `${trackListId}-opt-${trackCursor.active}` : undefined
                }
                onFocus={() => setTrackFocused(true)}
                onBlur={() => setTrackFocused(false)}
                onKeyDown={(event) =>
                  trackCursor.onKeyDown(
                    event,
                    (index) => {
                      if (trackCorrection && index === 0) {
                        applyTrackCorrection();
                        return;
                      }
                      const hit = trackSuggestions[trackCorrection ? index - 1 : index];
                      if (hit) {
                        pickTrack(hit);
                      }
                    },
                    () => setTrackFocused(false),
                  )
                }
                onChange={(event) => {
                  setTrackQuery(event.target.value);
                  setTrack(null);
                  setFieldErrors((current) => ({ ...current, track: undefined }));
                }}
              />
              {fieldErrors.track ? (
                <p className="mt-2 text-sm text-danger-action" role="alert">
                  {fieldErrors.track}
                </p>
              ) : null}
              {trackFocused && (trackSuggestions.length > 0 || trackCorrection) ? (
                <ul
                  id={trackListId}
                  className="absolute z-40 mt-2 max-h-[min(18rem,50dvh)] w-full overflow-y-auto rounded-xl border border-line bg-white shadow-card short:max-h-[min(12rem,42dvh)]"
                  role="listbox"
                >
                  {trackCorrection ? (
                    <li role="presentation">
                      <TextCorrectionHint
                        embedded
                        id={`${trackListId}-opt-0`}
                        suggestion={trackCorrection}
                        active={trackCursor.active === 0}
                        onApply={applyTrackCorrection}
                      />
                    </li>
                  ) : null}
                  {trackSuggestions.map((hit, index) => (
                    <li key={hit.id} role="presentation">
                      <button
                        type="button"
                        id={`${trackListId}-opt-${(trackCorrection ? 1 : 0) + index}`}
                        role="option"
                        aria-selected={trackCursor.active === (trackCorrection ? 1 : 0) + index}
                        className={`flex min-h-11 w-full items-start justify-between gap-3 px-4 py-3 text-left hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${trackCursor.active === (trackCorrection ? 1 : 0) + index ? "bg-chip" : ""}`}
                        onMouseDown={(event) => event.preventDefault()}
                        onClick={() => pickTrack(hit)}
                      >
                        <span className="min-w-0 break-words text-sm text-graphite">{hit.title}</span>
                        <span className="shrink-0 text-xs text-muted">Направление</span>
                      </button>
                    </li>
                  ))}
                </ul>
              ) : null}
            </div>
          </fieldset>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium text-soft">Грейд</legend>
            <div className="flex flex-wrap gap-2">
              {grades.map((item) => (
                <Chip
                  key={item.id}
                  aria-pressed={grade === item.id}
                  onClick={() => {
                    setGrade(item.id);
                    setFieldErrors((current) => ({ ...current, grade: undefined }));
                  }}
                >
                  {item.label}
                </Chip>
              ))}
            </div>
            {fieldErrors.grade ? (
              <p className="text-sm text-danger-action" role="alert">
                {fieldErrors.grade}
              </p>
            ) : null}
          </fieldset>
          <div className="space-y-2">
            <label className="block space-y-2" htmlFor="technologies">
              <span className="text-sm font-medium text-soft">Технологии</span>
            </label>
            <p className="text-sm leading-relaxed text-muted">
              Добавьте от 1 до 12 технологий. Нажмите Enter или поставьте запятую после названия.
            </p>
            <div className="relative">
              <div className="flex min-h-12 flex-wrap items-center gap-2 rounded-xl border border-control bg-white px-3 py-2 focus-within:border-primary-action focus-within:ring-2 focus-within:ring-primary-action/40">
                {technologies.map((item) => (
                  <button
                    key={item}
                    type="button"
                    className="inline-flex min-h-10 max-w-full items-center break-words rounded-lg bg-chip px-3 py-2 text-sm font-medium text-chip hover:bg-chip-hover max-lg:min-h-11 pointer-coarse:min-h-11"
                    aria-label={`Удалить ${item}`}
                    onClick={() => setTechnologies((current) => current.filter((value) => value !== item))}
                  >
                    <span className="min-w-0">{item}</span>
                    <RemoveMark />
                  </button>
                ))}
                <input
                  id="technologies"
                  value={technologyDraft}
                  maxLength={40}
                  aria-invalid={Boolean(fieldErrors.technologies)}
                  placeholder={technologies.length === 0 ? technologyPlaceholder(track) : ""}
                  autoComplete="off"
                  role="combobox"
                  aria-expanded={technologyFocused && (technologySuggestions.length > 0 || Boolean(technologyCorrection))}
                  aria-autocomplete="list"
                  aria-controls={
                    technologyFocused && (technologySuggestions.length > 0 || Boolean(technologyCorrection))
                      ? technologyListId
                      : undefined
                  }
                  aria-activedescendant={
                    technologyFocused && technologyCursor.active >= 0
                      ? `${technologyListId}-opt-${technologyCursor.active}`
                      : undefined
                  }
                  className="min-w-40 flex-1 bg-transparent text-base text-graphite outline-none placeholder:text-muted"
                  onFocus={() => setTechnologyFocused(true)}
                  onBlur={() => setTechnologyFocused(false)}
                  onKeyDown={(event) => {
                    const handled = technologyCursor.onKeyDown(
                      event,
                      (index) => {
                        if (technologyCorrection && index === 0) {
                          applyTechnologyCorrection();
                          return;
                        }
                        const hit = technologySuggestions[technologyCorrection ? index - 1 : index];
                        if (hit) {
                          pickTechnology(hit);
                        }
                      },
                      () => setTechnologyFocused(false),
                    );
                    if (handled) {
                      return;
                    }
                    if (event.key === "Enter") {
                      event.preventDefault();
                      if (addTechnologies([technologyDraft])) {
                        setTechnologyDraft("");
                      }
                    }
                    if (event.key === "Backspace" && technologyDraft === "") {
                      setTechnologies((current) => current.slice(0, -1));
                    }
                  }}
                  onChange={(event) => {
                    const value = event.target.value;
                    if (!value.includes(",")) {
                      setTechnologyDraft(value);
                      return;
                    }
                    const parts = value.split(",");
                    const rest = (parts.pop() ?? "").replace(/^\s+/, "");
                    if (addTechnologies(parts)) {
                      setTechnologyDraft(rest);
                    }
                  }}
                />
              </div>
              {fieldErrors.technologies ? (
                <p className="mt-2 text-sm text-danger-action" role="alert">
                  {fieldErrors.technologies}
                </p>
              ) : null}
              {technologyFocused && (technologySuggestions.length > 0 || technologyCorrection) ? (
                <ul
                  id={technologyListId}
                  className="absolute z-40 mt-2 max-h-[min(18rem,50dvh)] w-full overflow-y-auto rounded-xl border border-line bg-white shadow-card short:max-h-[min(12rem,42dvh)]"
                  role="listbox"
                >
                  {technologyCorrection ? (
                    <li role="presentation">
                      <TextCorrectionHint
                        embedded
                        id={`${technologyListId}-opt-0`}
                        suggestion={technologyCorrection}
                        active={technologyCursor.active === 0}
                        onApply={applyTechnologyCorrection}
                      />
                    </li>
                  ) : null}
                  {technologySuggestions.map((hit, index) => (
                    <li key={hit.id} role="presentation">
                      <button
                        type="button"
                        id={`${technologyListId}-opt-${(technologyCorrection ? 1 : 0) + index}`}
                        role="option"
                        aria-selected={technologyCursor.active === (technologyCorrection ? 1 : 0) + index}
                        className={`flex min-h-11 w-full items-start justify-between gap-3 px-4 py-3 text-left hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${technologyCursor.active === (technologyCorrection ? 1 : 0) + index ? "bg-chip" : ""}`}
                        onMouseDown={(event) => event.preventDefault()}
                        onClick={() => pickTechnology(hit)}
                      >
                        <span className="min-w-0 break-words text-sm text-graphite">{hit.title}</span>
                        <span className="shrink-0 text-xs text-muted">Технология</span>
                      </button>
                    </li>
                  ))}
                </ul>
              ) : null}
            </div>
          </div>
          <div className="space-y-4">
            <p className="text-sm font-medium text-soft">Вопросы</p>
            <p className="text-sm leading-relaxed text-muted">
              Запишите хотя бы один вопрос так, как его задавали.
            </p>
            {questions.map((question, index) => (
              <div key={index} className="space-y-2">
                <div className="relative">
                  <label className="mb-2 block text-sm font-medium text-soft" htmlFor={`question-${index}`}>
                    Вопрос {index + 1}
                  </label>
                  <Textarea
                    id={`question-${index}`}
                    value={question}
                    maxLength={2000}
                    aria-invalid={Boolean(fieldErrors.questions)}
                    placeholder="Например: чем отличается процесс от потока"
                    autoComplete="off"
                    role="combobox"
                    aria-expanded={questionFocus === index && (questionSuggestions.length > 0 || Boolean(questionCorrection))}
                    aria-autocomplete="list"
                    aria-controls={
                      questionFocus === index && (questionSuggestions.length > 0 || Boolean(questionCorrection))
                        ? questionListId
                        : undefined
                    }
                    aria-activedescendant={
                      questionFocus === index && questionCursor.active >= 0
                        ? `${questionListId}-opt-${questionCursor.active}`
                        : undefined
                    }
                    onFocus={() => setQuestionFocus(index)}
                    onBlur={() => setQuestionFocus((current) => (current === index ? null : current))}
                    onKeyDown={(event) =>
                      questionCursor.onKeyDown(
                        event,
                        (row) => {
                          if (questionCorrection && row === 0) {
                            applyQuestionCorrection();
                            return;
                          }
                          const hit = questionSuggestions[questionCorrection ? row - 1 : row];
                          if (hit) {
                            pickQuestion(hit);
                          }
                        },
                        () => setQuestionFocus(null),
                      )
                    }
                    onChange={(event) => {
                      setQuestions((current) => current.map((item, itemIndex) => (itemIndex === index ? event.target.value : item)));
                      setFieldErrors((current) => ({ ...current, questions: undefined }));
                    }}
                  />
                  {questionFocus === index && (questionSuggestions.length > 0 || questionCorrection) ? (
                    <ul
                      id={questionListId}
                      className="absolute z-40 mt-2 max-h-[min(18rem,50dvh)] w-full overflow-y-auto rounded-xl border border-line bg-white shadow-card short:max-h-[min(12rem,42dvh)]"
                      role="listbox"
                    >
                      {questionCorrection ? (
                        <li role="presentation">
                          <TextCorrectionHint
                            embedded
                            id={`${questionListId}-opt-0`}
                            suggestion={questionCorrection}
                            active={questionCursor.active === 0}
                            onApply={applyQuestionCorrection}
                          />
                        </li>
                      ) : null}
                      {questionSuggestions.map((hit, hitIndex) => (
                        <li key={hit.id} role="presentation">
                          <button
                            type="button"
                            id={`${questionListId}-opt-${(questionCorrection ? 1 : 0) + hitIndex}`}
                            role="option"
                            aria-selected={questionCursor.active === (questionCorrection ? 1 : 0) + hitIndex}
                            className={`flex min-h-11 w-full items-start justify-between gap-3 px-4 py-3 text-left hover:bg-chip focus-visible:bg-chip focus-visible:outline-none ${questionCursor.active === (questionCorrection ? 1 : 0) + hitIndex ? "bg-chip" : ""}`}
                            onMouseDown={(event) => event.preventDefault()}
                            onClick={() => pickQuestion(hit)}
                          >
                            <span className="min-w-0 break-words text-sm text-graphite">{hit.title}</span>
                            <span className="shrink-0 text-xs text-muted">Вопрос</span>
                          </button>
                        </li>
                      ))}
                    </ul>
                  ) : null}
                </div>
                {questions.length > 1 ? (
                  <Button
                    variant="outline"
                    type="button"
                    onClick={() => setQuestions((current) => current.filter((_, itemIndex) => itemIndex !== index))}
                  >
                    Убрать вопрос
                  </Button>
                ) : null}
              </div>
            ))}
            {questions.length < 30 ? (
              <Button variant="outline" type="button" onClick={() => setQuestions((current) => [...current, ""])}>
                Добавить вопрос
              </Button>
            ) : null}
            {fieldErrors.questions ? (
              <p className="text-sm text-danger-action" role="alert">
                {fieldErrors.questions}
              </p>
            ) : null}
          </div>
          {error ? (
            <p className="text-sm text-danger-action" role="alert">
              {error}
            </p>
          ) : null}
          <div className={actionRowClass}>
            <Button variant="primary" type="submit" disabled={sending || !auth.ready}>
              {sending ? "Отправляем отзыв…" : "Отправить на модерацию"}
            </Button>
            <Button variant="outline" type="button" onClick={leaveForm}>
              Вернуться к отзывам
            </Button>
          </div>
        </Card>
        </fieldset>
      </form>
      {blocker.state === "blocked" ? (
        <LeaveConfirm onStay={() => blocker.reset()} onLeave={() => blocker.proceed()} />
      ) : null}
    </PageMain>
  );
}

function focusFirstError(errors: FieldErrors) {
  const target =
    (errors.company && "company") ||
    (errors.date && "interview-date") ||
    (errors.track && "track-other") ||
    (errors.technologies && "technologies") ||
    (errors.questions && "question-0") ||
    null;
  window.requestAnimationFrame(() => {
    const node = target ? document.getElementById(target) : document.querySelector<HTMLElement>("[aria-pressed]");
    node?.focus();
    node?.scrollIntoView({ block: "center", behavior: "smooth" });
  });
}

function catalogCompany(id: string, name: string): Company {
  return {
    id,
    name,
    slug: "",
    description: null,
    createdAt: "",
    updatedAt: "",
    similarity: null,
  };
}

function today() {
  const date = new Date();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

function readDraft(): ReviewDraft | null {
  try {
    const raw = sessionStorage.getItem(draftKey);
    if (!raw) {
      return null;
    }
    const parsed = JSON.parse(raw) as Partial<ReviewDraft>;
    if (!parsed || typeof parsed !== "object") {
      return null;
    }
    return {
      companyQuery: typeof parsed.companyQuery === "string" ? parsed.companyQuery : "",
      selected:
        parsed.selected && typeof parsed.selected.id === "string" && typeof parsed.selected.name === "string"
          ? parsed.selected
          : null,
      interviewDate: typeof parsed.interviewDate === "string" ? parsed.interviewDate : today(),
      track: typeof parsed.track === "string" ? parsed.track : null,
      trackQuery: typeof parsed.trackQuery === "string" ? parsed.trackQuery : "",
      grade: typeof parsed.grade === "string" ? parsed.grade : null,
      technologies: Array.isArray(parsed.technologies)
        ? parsed.technologies.filter((item): item is string => typeof item === "string").slice(0, 12)
        : [],
      questions: Array.isArray(parsed.questions)
        ? parsed.questions.filter((item): item is string => typeof item === "string").slice(0, 30)
        : [""],
    };
  } catch {
    return null;
  }
}

function writeDraft(draft: ReviewDraft) {
  try {
    sessionStorage.setItem(draftKey, JSON.stringify(draft));
  } catch {
    // Private mode or a full quota should not block the form.
  }
}

function clearDraft() {
  try {
    sessionStorage.removeItem(draftKey);
  } catch {
    // Ignore storage failures after a successful submit.
  }
}

function RemoveMark() {
  return (
    <svg viewBox="0 0 16 16" aria-hidden="true" className="ms-2 size-3.5 shrink-0">
      <path d="M4 4l8 8M12 4 4 12" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
    </svg>
  );
}

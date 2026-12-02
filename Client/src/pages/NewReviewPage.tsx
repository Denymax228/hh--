import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import { listCompanies, type Company } from "../api/companies.ts";
import { searchSuggestions, type SearchHit } from "../api/search.ts";
import { createSubmission, grades, technologyPlaceholder, tracks } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "../components/Button.tsx";
import { CompanySuggestions } from "../components/CompanySuggestions.tsx";
import { TextCorrectionHint } from "../components/TextCorrectionHint.tsx";
import { useListCursor, useTextSuggestion } from "../components/useTextSuggestion.ts";
import { GoogleButton } from "../components/GoogleButton.tsx";
import { Card } from "../components/Card.tsx";
import { Chip } from "../components/Chip.tsx";
import { DatePicker } from "../components/DatePicker.tsx";
import { Input, Textarea } from "../components/Fields.tsx";

export function NewReviewPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const [companyQuery, setCompanyQuery] = useState("");
  const [selected, setSelected] = useState<Company | null>(null);
  const [suggestions, setSuggestions] = useState<Company[]>([]);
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
  const [sending, setSending] = useState(false);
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

  useEffect(() => {
    if (selected && companyQuery.trim() === selected.name) {
      setSuggestions([]);
      return;
    }
    const query = (companyCorrection ?? companyQuery).trim();
    if (query.length < 2) {
      setSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      listCompanies(query, 0, controller.signal)
        .then((page) => setSuggestions(page.content.slice(0, 5)))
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
  }, [companyCorrection, companyQuery, selected]);

  const trackLookup = (trackCorrection ?? trackQuery).trim();

  useEffect(() => {
    if (trackLookup.length < 2) {
      setTrackSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(trackLookup, controller.signal)
        .then((page) => {
          if (!controller.signal.aborted) {
            setTrackSuggestions(page.content.filter((hit) => hit.type === "track").slice(0, 5));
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

  const technologyLookup = (technologyCorrection ?? technologyDraft).trim();

  useEffect(() => {
    if (technologyLookup.length < 2) {
      setTechnologySuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(technologyLookup, controller.signal)
        .then((page) => {
          if (controller.signal.aborted) {
            return;
          }
          const taken = new Set(technologies.map((item) => item.toLowerCase()));
          setTechnologySuggestions(
            page.content
              .filter((hit) => hit.type === "technology" && !taken.has(hit.title.toLowerCase()))
              .slice(0, 5),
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
      searchSuggestions(query, controller.signal)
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
              .slice(0, 5),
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
        setError("Название технологии должно быть короче 40 символов.");
        return false;
      }
      if (seen.has(name.toLowerCase())) {
        continue;
      }
      if (next.length >= 12) {
        setError("Можно указать не больше 12 технологий.");
        return false;
      }
      seen.add(name.toLowerCase());
      next.push(name);
    }
    setTechnologies(next);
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
    if (!name) {
      setError("Укажите компанию.");
      return;
    }
    if (!interviewDate) {
      setError("Укажите дату собеседования.");
      return;
    }
    if (interviewDate > today()) {
      setError("Дата собеседования не может быть позже сегодняшнего дня.");
      return;
    }
    const direction = (track ?? trackQuery).trim();
    if (!direction) {
      setError("Укажите направление.");
      return;
    }
    if (direction.length > 80) {
      setError("Название направления должно быть короче 80 символов.");
      return;
    }
    if (!grade) {
      setError("Выберите грейд.");
      return;
    }
    if (stack.length === 0 || stack.length > 12 || stack.some((item) => item.length > 40)) {
      setError("Добавьте от 1 до 12 технологий, каждую короче 40 символов.");
      return;
    }
    if (texts.length === 0 || texts.length > 30) {
      setError("Добавьте от 1 до 30 вопросов.");
      return;
    }
    if (texts.some((text) => text.length > 2000) || name.length > 300) {
      setError("Слишком длинное название или вопрос.");
      return;
    }
    setSending(true);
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
      navigate(`/reviews/${created.id}`);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось отправить отзыв."));
      setSending(false);
    }
  }

  if (auth.ready && !auth.authenticated) {
    return (
      <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
        <Card className="space-y-6">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Новый отзыв</h1>
          <p className="text-sm leading-relaxed text-soft md:text-base">Войдите, чтобы рассказать о собеседовании.</p>
          <div className="flex flex-col items-start gap-3">
            <Button variant="primary" onClick={() => void auth.login()}>
              Войти
            </Button>
            <GoogleButton onClick={() => void auth.loginWithGoogle()} disabled={!auth.ready || auth.failed} />
          </div>
        </Card>
      </main>
    );
  }

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <form
        className="space-y-8"
        onSubmit={(event) => {
          event.preventDefault();
          void submit();
        }}
      >
        <div className="space-y-3">
          <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Новый отзыв</h1>
          <p className="max-w-2xl text-sm leading-relaxed text-soft md:text-base">
            Укажите компанию, вакансию и вопросы, которые вам задали. Отзыв появится в статистике после проверки.
          </p>
        </div>
        <Card className="space-y-6">
          <div className="relative">
            <label className="block space-y-2">
              <span className="text-sm font-medium text-soft">Компания</span>
              <Input
                value={companyQuery}
                onChange={(event) => setCompanyQuery(event.target.value)}
                onFocus={() => setCompanyFocused(true)}
                onBlur={() => setCompanyFocused(false)}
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
                        setSelected(company);
                        setCompanyQuery(company.name);
                        setSuggestions([]);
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
              />
            </label>
            <CompanySuggestions
              companies={suggestions}
              open={companyFocused}
              correction={companyCorrection}
              activeIndex={companyCursor.active}
              onCorrect={applyCompanyCorrection}
              onPick={(company) => {
                setSelected(company);
                setCompanyQuery(company.name);
                setSuggestions([]);
              }}
            />
          </div>
          <label className="block space-y-2">
            <span className="text-sm font-medium text-soft">Дата собеседования</span>
            <DatePicker id="interview-date" value={interviewDate} max={today()} onChange={setInterviewDate} />
          </label>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium text-soft">Направление</legend>
            <div className="flex flex-wrap gap-2">
              {tracks.map((item) => (
                <Chip
                  key={item.id}
                  aria-pressed={track === item.id}
                  className={track === item.id ? "ring-2 ring-primary-action" : ""}
                  onClick={() => {
                    setTrack(item.id);
                    setTrackQuery("");
                    setTrackSuggestions([]);
                  }}
                >
                  {item.label}
                </Chip>
              ))}
            </div>
            <div className="relative">
              <Input
                value={trackQuery}
                placeholder="Или напишите своё"
                autoComplete="off"
                role="combobox"
                aria-expanded={trackFocused && (trackSuggestions.length > 0 || Boolean(trackCorrection))}
                aria-autocomplete="list"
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
                }}
              />
              {trackFocused && (trackSuggestions.length > 0 || trackCorrection) ? (
                <ul
                  className="absolute z-20 mt-2 w-full overflow-hidden rounded-xl border border-line bg-white shadow-card"
                  role="listbox"
                >
                  {trackCorrection ? (
                    <li>
                      <TextCorrectionHint
                        embedded
                        suggestion={trackCorrection}
                        active={trackCursor.active === 0}
                        onApply={applyTrackCorrection}
                      />
                    </li>
                  ) : null}
                  {trackSuggestions.map((hit, index) => (
                    <li key={hit.id}>
                      <button
                        type="button"
                        className={`flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-chip ${trackCursor.active === (trackCorrection ? 1 : 0) + index ? "bg-chip" : ""}`}
                        onMouseDown={(event) => event.preventDefault()}
                        onClick={() => pickTrack(hit)}
                      >
                        <span className="truncate text-sm text-graphite">{hit.title}</span>
                        <span className="shrink-0 text-xs text-muted">Направление</span>
                      </button>
                    </li>
                  ))}
                </ul>
              ) : null}
            </div>
          </fieldset>
          <div className="space-y-2">
            <label className="block space-y-2" htmlFor="technologies">
              <span className="text-sm font-medium text-soft">Технологии</span>
            </label>
            <div className="relative">
              <div className="flex min-h-12 flex-wrap items-center gap-2 rounded-xl border border-line bg-white px-3 py-2 focus-within:border-blue focus-within:ring-2 focus-within:ring-blue/40">
                {technologies.map((item) => (
                  <button
                    key={item}
                    type="button"
                    className="rounded-lg bg-chip px-3 py-1.5 text-xs font-medium text-chip hover:bg-chip-hover"
                    onClick={() => setTechnologies((current) => current.filter((value) => value !== item))}
                  >
                    {item} ×
                  </button>
                ))}
                <input
                  id="technologies"
                  value={technologyDraft}
                  placeholder={technologies.length === 0 ? technologyPlaceholder(track) : ""}
                  autoComplete="off"
                  role="combobox"
                  aria-expanded={technologyFocused && (technologySuggestions.length > 0 || Boolean(technologyCorrection))}
                  aria-autocomplete="list"
                  className="min-w-40 flex-1 bg-transparent text-sm text-graphite outline-none placeholder:text-muted md:text-base"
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
              {technologyFocused && (technologySuggestions.length > 0 || technologyCorrection) ? (
                <ul
                  className="absolute z-20 mt-2 w-full overflow-hidden rounded-xl border border-line bg-white shadow-card"
                  role="listbox"
                >
                  {technologyCorrection ? (
                    <li>
                      <TextCorrectionHint
                        embedded
                        suggestion={technologyCorrection}
                        active={technologyCursor.active === 0}
                        onApply={applyTechnologyCorrection}
                      />
                    </li>
                  ) : null}
                  {technologySuggestions.map((hit, index) => (
                    <li key={hit.id}>
                      <button
                        type="button"
                        className={`flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-chip ${technologyCursor.active === (technologyCorrection ? 1 : 0) + index ? "bg-chip" : ""}`}
                        onMouseDown={(event) => event.preventDefault()}
                        onClick={() => pickTechnology(hit)}
                      >
                        <span className="truncate text-sm text-graphite">{hit.title}</span>
                        <span className="shrink-0 text-xs text-muted">Технология</span>
                      </button>
                    </li>
                  ))}
                </ul>
              ) : null}
            </div>
          </div>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium text-soft">Грейд</legend>
            <div className="flex flex-wrap gap-2">
              {grades.map((item) => (
                <Chip
                  key={item.id}
                  aria-pressed={grade === item.id}
                  className={grade === item.id ? "ring-2 ring-primary-action" : ""}
                  onClick={() => setGrade(item.id)}
                >
                  {item.label}
                </Chip>
              ))}
            </div>
          </fieldset>
          <div className="space-y-4">
            <p className="text-sm font-medium text-soft">Вопросы</p>
            {questions.map((question, index) => (
              <div key={index} className="space-y-2">
                <div className="relative">
                  <Textarea
                    value={question}
                    placeholder={`Вопрос ${index + 1}`}
                    autoComplete="off"
                    role="combobox"
                    aria-expanded={questionFocus === index && (questionSuggestions.length > 0 || Boolean(questionCorrection))}
                    aria-autocomplete="list"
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
                    }}
                  />
                  {questionFocus === index && (questionSuggestions.length > 0 || questionCorrection) ? (
                    <ul
                      className="absolute z-20 mt-2 w-full overflow-hidden rounded-xl border border-line bg-white shadow-card"
                      role="listbox"
                    >
                      {questionCorrection ? (
                        <li>
                          <TextCorrectionHint
                            embedded
                            suggestion={questionCorrection}
                            active={questionCursor.active === 0}
                            onApply={applyQuestionCorrection}
                          />
                        </li>
                      ) : null}
                      {questionSuggestions.map((hit, hitIndex) => (
                        <li key={hit.id}>
                          <button
                            type="button"
                            className={`flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-chip ${questionCursor.active === (questionCorrection ? 1 : 0) + hitIndex ? "bg-chip" : ""}`}
                            onMouseDown={(event) => event.preventDefault()}
                            onClick={() => pickQuestion(hit)}
                          >
                            <span className="truncate text-sm text-graphite">{hit.title}</span>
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
          </div>
          {error ? <p className="text-sm text-danger-action">{error}</p> : null}
          <div className="flex flex-wrap gap-3">
            <Button variant="primary" type="submit" disabled={sending || !auth.ready}>
              Отправить отзыв
            </Button>
            <Button variant="outline" type="button" onClick={() => navigate("/reviews")}>
              Отмена
            </Button>
          </div>
        </Card>
      </form>
    </main>
  );
}

function today() {
  const date = new Date();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

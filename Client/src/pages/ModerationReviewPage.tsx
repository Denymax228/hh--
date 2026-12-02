import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import { getCompany, listCompanies, type Company } from "../api/companies.ts";
import {
  approveSubmission,
  companyLabel,
  getModerationSubmission,
  rejectSubmission,
  statusLabel,
  vacancyLabel,
  type QuestionDecision,
  type Submission,
} from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "../components/Button.tsx";
import { CompanySuggestions } from "../components/CompanySuggestions.tsx";
import { Card } from "../components/Card.tsx";
import { Input, Textarea } from "../components/Fields.tsx";
import { TextCorrectionHint } from "../components/TextCorrectionHint.tsx";
import { useListCursor, useTextSuggestion } from "../components/useTextSuggestion.ts";

type Decision = { action: "CREATE" | "LINK"; questionId?: string };

export function ModerationReviewPage() {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const auth = useAuth();
  const [submission, setSubmission] = useState<Submission | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);
  const [mode, setMode] = useState<"existing" | "create">("create");
  const [existingId, setExistingId] = useState<string | null>(null);
  const [existingName, setExistingName] = useState("");
  const [createName, setCreateName] = useState("");
  const [suggestions, setSuggestions] = useState<Company[]>([]);
  const [companyFocused, setCompanyFocused] = useState(false);
  const [alias, setAlias] = useState(false);
  const [decisions, setDecisions] = useState<Record<string, Decision>>({});
  const [comment, setComment] = useState("");
  const [rejectComment, setRejectComment] = useState("");
  const [createFocused, setCreateFocused] = useState(false);
  const [commentFocused, setCommentFocused] = useState(false);
  const [rejectFocused, setRejectFocused] = useState(false);
  const [sending, setSending] = useState(false);
  const companyCorrection = useTextSuggestion(existingName);
  const createCorrection = useTextSuggestion(createName);
  const commentCorrection = useTextSuggestion(comment);
  const rejectCorrection = useTextSuggestion(rejectComment);
  const companyRows = (companyCorrection ? 1 : 0) + suggestions.length;
  const companyCursor = useListCursor(companyFocused ? companyRows : 0);
  const createCursor = useListCursor(createFocused && createCorrection ? 1 : 0);
  const commentCursor = useListCursor(commentFocused && commentCorrection ? 1 : 0);
  const rejectCursor = useListCursor(rejectFocused && rejectCorrection ? 1 : 0);

  useEffect(() => {
    if (!auth.ready) {
      return;
    }
    if (!auth.authenticated) {
      setStatus("error");
      setError("Войдите, чтобы открыть заявку.");
      return;
    }
    const controller = new AbortController();
    setStatus("loading");
    getModerationSubmission(id, controller.signal)
      .then(async (data) => {
        setSubmission(data);
        setDecisions(Object.fromEntries(data.questions.map((question) => [question.id, { action: "CREATE" }])));
        if (data.requestedCompanyId) {
          setMode("existing");
          setExistingId(data.requestedCompanyId);
          try {
            const company = await getCompany(data.requestedCompanyId, controller.signal);
            setExistingName(company.name);
          } catch {
            setExistingName("");
          }
        } else {
          setMode("create");
          setCreateName(data.proposedCompanyName ?? "");
        }
        setStatus("ready");
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        if (caught instanceof ApiError && caught.status === 404) {
          setStatus("missing");
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось открыть заявку."));
        setStatus("error");
      });
    return () => controller.abort();
  }, [auth.authenticated, auth.ready, id]);

  useEffect(() => {
    if (mode !== "existing") {
      setSuggestions([]);
      return;
    }
    const query = (companyCorrection ?? existingName).trim();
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
  }, [companyCorrection, existingName, mode]);

  async function approve() {
    if (!submission) {
      return;
    }
    const questions: QuestionDecision[] = submission.questions.map((question) => {
      const decision = decisions[question.id] ?? { action: "CREATE" };
      return {
        submissionQuestionId: question.id,
        action: decision.action,
        questionId: decision.action === "LINK" ? decision.questionId : undefined,
      };
    });
    if (questions.some((question) => question.action === "LINK" && !question.questionId)) {
      setError("Для каждого связанного вопроса выберите формулировку из базы.");
      return;
    }
    if (mode === "existing" && !existingId) {
      setError("Выберите компанию из каталога.");
      return;
    }
    if (mode === "create" && !createName.trim()) {
      setError("Укажите название новой компании.");
      return;
    }
    setSending(true);
    setError(null);
    try {
      const updated = await approveSubmission(submission.id, {
        existingCompanyId: mode === "existing" ? existingId ?? undefined : undefined,
        create: mode === "create" ? { name: createName.trim() } : undefined,
        rememberProposedNameAsAlias: mode === "existing" && alias && Boolean(submission.proposedCompanyName),
        questions,
        comment: comment.trim() || undefined,
      });
      setSubmission(updated);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось опубликовать заявку."));
    } finally {
      setSending(false);
    }
  }

  async function reject() {
    if (!submission) {
      return;
    }
    if (!rejectComment.trim()) {
      setError("Напишите, почему заявка отклоняется.");
      return;
    }
    setSending(true);
    setError(null);
    try {
      const updated = await rejectSubmission(submission.id, rejectComment.trim());
      setSubmission(updated);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось отклонить заявку."));
    } finally {
      setSending(false);
    }
  }

  const pending = submission?.status === "PENDING";

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-8">
        <Button variant="outline" onClick={() => navigate("/moderation")}>
          Назад
        </Button>
        {status === "loading" ? <p className="text-sm text-muted md:text-base">Загружаем заявку…</p> : null}
        {status === "missing" ? (
          <Card>
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Заявка не найдена</h1>
          </Card>
        ) : null}
        {status === "error" ? (
          <Card>
            <h1 className="text-xl font-semibold tracking-tight text-graphite">Не удалось открыть заявку</h1>
            <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">{error}</p>
          </Card>
        ) : null}
        {status === "ready" && submission ? (
          <>
            <div className="space-y-3">
              <p className="text-sm text-muted">{statusLabel(submission.status)}</p>
              <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">{companyLabel(submission)}</h1>
              <p className="text-sm text-soft md:text-base">Собеседование {formatDate(submission.interviewDate)}</p>
              {vacancyLabel(submission) ? <p className="text-sm text-soft md:text-base">{vacancyLabel(submission)}</p> : null}
            </div>
            {pending ? (
              <Card className="space-y-6">
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Компания</h2>
                <div className="flex flex-wrap gap-3">
                  <Button variant={mode === "existing" ? "primary" : "outline"} type="button" onClick={() => setMode("existing")}>
                    Из каталога
                  </Button>
                  <Button variant={mode === "create" ? "primary" : "outline"} type="button" onClick={() => setMode("create")}>
                    Новая компания
                  </Button>
                </div>
                {mode === "existing" ? (
                  <div className="space-y-3">
                    <div className="relative">
                      <Input
                        value={existingName}
                        placeholder="Найти компанию"
                        autoComplete="off"
                        role="combobox"
                        aria-expanded={companyFocused && (suggestions.length > 0 || Boolean(companyCorrection))}
                        aria-autocomplete="list"
                        onFocus={() => setCompanyFocused(true)}
                        onBlur={() => setCompanyFocused(false)}
                        onKeyDown={(event) =>
                          companyCursor.onKeyDown(
                            event,
                            (index) => {
                              if (companyCorrection && index === 0) {
                                setExistingName(companyCorrection);
                                setExistingId(null);
                                return;
                              }
                              const company = suggestions[companyCorrection ? index - 1 : index];
                              if (company) {
                                setExistingId(company.id);
                                setExistingName(company.name);
                                setSuggestions([]);
                              }
                            },
                            () => setCompanyFocused(false),
                          )
                        }
                        onChange={(event) => {
                          setExistingName(event.target.value);
                          setExistingId(null);
                        }}
                      />
                      <CompanySuggestions
                        companies={suggestions}
                        open={companyFocused}
                        correction={companyCorrection}
                        activeIndex={companyCursor.active}
                        onCorrect={() => {
                          setExistingName(companyCorrection ?? "");
                          setExistingId(null);
                        }}
                        onPick={(company) => {
                          setExistingId(company.id);
                          setExistingName(company.name);
                          setSuggestions([]);
                        }}
                      />
                    </div>
                    {submission.proposedCompanyName ? (
                      <label className="flex items-center gap-2 text-sm text-soft">
                        <input type="checkbox" checked={alias} onChange={(event) => setAlias(event.target.checked)} />
                        Запомнить «{submission.proposedCompanyName}» как другое написание
                      </label>
                    ) : null}
                  </div>
                ) : (
                  <div>
                    <Input
                      value={createName}
                      placeholder="Название компании"
                      onFocus={() => setCreateFocused(true)}
                      onBlur={() => setCreateFocused(false)}
                      onChange={(event) => setCreateName(event.target.value)}
                      onKeyDown={(event) =>
                        createCursor.onKeyDown(event, () => setCreateName(createCorrection ?? createName), () => setCreateFocused(false))
                      }
                    />
                    {createFocused && createCorrection ? (
                      <TextCorrectionHint
                        suggestion={createCorrection}
                        active={createCursor.active === 0}
                        onApply={() => setCreateName(createCorrection)}
                      />
                    ) : null}
                  </div>
                )}
              </Card>
            ) : null}
            <section className="space-y-6">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Вопросы</h2>
              {submission.questions.map((question) => {
                const decision = decisions[question.id] ?? { action: "CREATE" };
                return (
                  <Card key={question.id} className="space-y-4">
                    <p className="text-sm leading-relaxed text-graphite md:text-base">{question.rawText}</p>
                    {pending ? (
                      <div className="flex flex-wrap gap-3">
                        <Button
                          variant={decision.action === "CREATE" ? "primary" : "outline"}
                          type="button"
                          onClick={() => setDecisions((current) => ({ ...current, [question.id]: { action: "CREATE" } }))}
                        >
                          Новый вопрос
                        </Button>
                        <Button
                          variant={decision.action === "LINK" ? "primary" : "outline"}
                          type="button"
                          onClick={() =>
                            setDecisions((current) => ({
                              ...current,
                              [question.id]: { action: "LINK", questionId: question.matches[0]?.questionId },
                            }))
                          }
                        >
                          Связать с существующим
                        </Button>
                      </div>
                    ) : null}
                    {pending && decision.action === "LINK" ? (
                      question.matches.length > 0 ? (
                        <div className="space-y-2">
                          {question.matches.map((match) => (
                            <label key={match.questionId} className="flex items-start gap-2 text-sm text-soft">
                              <input
                                type="radio"
                                name={`match-${question.id}`}
                                checked={decision.questionId === match.questionId}
                                onChange={() =>
                                  setDecisions((current) => ({
                                    ...current,
                                    [question.id]: { action: "LINK", questionId: match.questionId },
                                  }))
                                }
                              />
                              <span>{match.canonicalText}</span>
                            </label>
                          ))}
                        </div>
                      ) : (
                        <p className="text-sm text-muted">Похожих формулировок нет. Оставьте вопрос новым.</p>
                      )
                    ) : null}
                  </Card>
                );
              })}
            </section>
            {pending ? (
              <Card className="space-y-6">
                <label className="block space-y-2">
                  <span className="text-sm font-medium text-soft">Комментарий к публикации</span>
                  <Textarea
                    value={comment}
                    onFocus={() => setCommentFocused(true)}
                    onBlur={() => setCommentFocused(false)}
                    onChange={(event) => setComment(event.target.value)}
                    onKeyDown={(event) =>
                      commentCursor.onKeyDown(event, () => setComment(commentCorrection ?? comment), () => setCommentFocused(false))
                    }
                  />
                  {commentFocused && commentCorrection ? (
                    <TextCorrectionHint
                      suggestion={commentCorrection}
                      active={commentCursor.active === 0}
                      onApply={() => setComment(commentCorrection)}
                    />
                  ) : null}
                </label>
                <Button variant="primary" disabled={sending} onClick={() => void approve()}>
                  Опубликовать
                </Button>
                <label className="block space-y-2">
                  <span className="text-sm font-medium text-soft">Причина отклонения</span>
                  <Textarea
                    value={rejectComment}
                    onFocus={() => setRejectFocused(true)}
                    onBlur={() => setRejectFocused(false)}
                    onChange={(event) => setRejectComment(event.target.value)}
                    onKeyDown={(event) =>
                      rejectCursor.onKeyDown(
                        event,
                        () => setRejectComment(rejectCorrection ?? rejectComment),
                        () => setRejectFocused(false),
                      )
                    }
                  />
                  {rejectFocused && rejectCorrection ? (
                    <TextCorrectionHint
                      suggestion={rejectCorrection}
                      active={rejectCursor.active === 0}
                      onApply={() => setRejectComment(rejectCorrection)}
                    />
                  ) : null}
                </label>
                <Button variant="danger" disabled={sending} onClick={() => void reject()}>
                  Отклонить
                </Button>
                {error ? <p className="text-sm text-danger-action">{error}</p> : null}
              </Card>
            ) : null}
            {!pending && submission.moderationComment ? (
              <Card>
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Комментарий</h2>
                <p className="mt-2 text-sm leading-relaxed text-soft md:text-base">{submission.moderationComment}</p>
              </Card>
            ) : null}
          </>
        ) : null}
      </div>
    </main>
  );
}

function formatDate(value: string) {
  const [year, month, day] = value.split("-");
  if (!year || !month || !day) {
    return value;
  }
  return `${day}.${month}.${year}`;
}

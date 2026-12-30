import { useEffect, useId, useState } from "react";
import { useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import { getCompany, listCompanies } from "../api/companies.ts";
import { searchSuggestions } from "../api/search.ts";
import {
  approveSubmission,
  companyLabel,
  getModerationSubmission,
  rejectSubmission,
  statusExplanation,
  vacancyLabel,
  type QuestionDecision,
  type Submission,
} from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { AuthPrompt } from "../components/AuthPrompt.tsx";
import { BackLink } from "../components/BackLink.tsx";
import { actionRowClass, Button, ButtonLink } from "../components/Button.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { CatalogLink } from "../components/CatalogLink.tsx";
import { CompanySuggestions, type CompanyHint } from "../components/CompanySuggestions.tsx";
import { Card } from "../components/Card.tsx";
import { Input, Textarea } from "../components/Fields.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { StatusBadge } from "../components/StatusBadge.tsx";
import { TextCorrectionHint } from "../components/TextCorrectionHint.tsx";
import { useListCursor, useTextSuggestion } from "../components/useTextSuggestion.ts";
import { formatIsoDate, questionCount } from "../format.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

type Decision = { action: "CREATE" | "LINK" | "UNSET"; questionId?: string };

export function ModerationReviewPage() {
  const { id = "" } = useParams();
  const auth = useAuth();
  const companyListId = useId();
  const createListId = useId();
  const [submission, setSubmission] = useState<Submission | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);
  const [mode, setMode] = useState<"existing" | "create">("create");
  const [existingId, setExistingId] = useState<string | null>(null);
  const [existingName, setExistingName] = useState("");
  const [createName, setCreateName] = useState("");
  const [suggestions, setSuggestions] = useState<CompanyHint[]>([]);
  const [createSuggestions, setCreateSuggestions] = useState<CompanyHint[]>([]);
  const [companyFocused, setCompanyFocused] = useState(false);
  const [alias, setAlias] = useState(false);
  const [decisions, setDecisions] = useState<Record<string, Decision>>({});
  const [comment, setComment] = useState("");
  const [rejectComment, setRejectComment] = useState("");
  const [createFocused, setCreateFocused] = useState(false);
  const [commentFocused, setCommentFocused] = useState(false);
  const [rejectFocused, setRejectFocused] = useState(false);
  const [sending, setSending] = useState(false);
  const [reloadToken, setReloadToken] = useState(0);
  const [confirmAction, setConfirmAction] = useState<"approve" | "reject" | null>(null);
  const companyCorrection = useTextSuggestion(existingName);
  const createCorrection = useTextSuggestion(createName);
  const commentCorrection = useTextSuggestion(comment);
  const rejectCorrection = useTextSuggestion(rejectComment);
  const companyRows = (companyCorrection ? 1 : 0) + suggestions.length;
  const createRows = (createCorrection ? 1 : 0) + createSuggestions.length;
  const companyCursor = useListCursor(companyFocused ? companyRows : 0);
  const createCursor = useListCursor(createFocused ? createRows : 0);
  const commentCursor = useListCursor(commentFocused && commentCorrection ? 1 : 0);
  const rejectCursor = useListCursor(rejectFocused && rejectCorrection ? 1 : 0);
  useDocumentTitle(status === "missing" ? "Отзыв не найден" : "Модерация отзыва");

  useEffect(() => {
    if (!auth.ready) {
      return;
    }
    if (!auth.authenticated || !auth.moderator) {
      setStatus("error");
      setError(null);
      return;
    }
    const controller = new AbortController();
    setStatus("loading");
    getModerationSubmission(id, controller.signal)
      .then(async (data) => {
        setSubmission(data);
        setDecisions(Object.fromEntries(data.questions.map((question) => [question.id, initialDecision(question)])));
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
        setError(apiErrorMessage(caught, "Не удалось открыть отзыв. Попробуйте ещё раз."));
        setStatus("error");
      });
    return () => controller.abort();
  }, [auth.authenticated, auth.moderator, auth.ready, id, reloadToken]);

  useEffect(() => {
    if (mode !== "existing") {
      setSuggestions([]);
      return;
    }
    const query = existingName.trim();
    if (query.length < 2) {
      setSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      listCompanies(query, 0, controller.signal)
        .then((page) =>
          setSuggestions(
            page.content.slice(0, 8).map((company) => ({
              id: company.id,
              name: company.name,
              companyId: company.id,
            })),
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
  }, [existingName, mode]);

  useEffect(() => {
    if (mode !== "create") {
      setCreateSuggestions([]);
      return;
    }
    const query = createName.trim();
    if (query.length < 2) {
      setCreateSuggestions([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      searchSuggestions(query, controller.signal, "company")
        .then((page) => {
          if (!controller.signal.aborted) {
            setCreateSuggestions(
              page.content
                .filter((hit) => hit.type === "company")
                .slice(0, 8)
                .map((hit) => ({ id: hit.id, name: hit.title, companyId: hit.companyId })),
            );
          }
        })
        .catch(() => {
          if (!controller.signal.aborted) {
            setCreateSuggestions([]);
          }
        });
    }, 300);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [createName, mode]);

  async function approve() {
    if (!submission) {
      return;
    }
    if (submission.questions.some((question) => (decisions[question.id] ?? { action: "UNSET" }).action === "UNSET")) {
      setError("Для каждого вопроса выберите: создать новый или связать с каталогом.");
      return;
    }
    const questions: QuestionDecision[] = submission.questions.map((question) => {
      const decision = decisions[question.id] ?? { action: "UNSET" };
      return {
        submissionQuestionId: question.id,
        action: decision.action === "LINK" ? "LINK" : "CREATE",
        questionId: decision.action === "LINK" ? decision.questionId : undefined,
      };
    });
    if (questions.some((question) => question.action === "LINK" && !question.questionId)) {
      setError("Для каждого связанного вопроса выберите формулировку из каталога.");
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
    if (mode === "create" && createName.trim().length > 300) {
      setError("Название компании должно быть короче 300 символов.");
      return;
    }
    if (comment.trim().length > 4000) {
      setError("Комментарий должен быть короче 4000 символов.");
      return;
    }
    if (confirmAction !== "approve") {
      setConfirmAction("approve");
      setError(null);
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
      setConfirmAction(null);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось опубликовать отзыв. Попробуйте ещё раз."));
    } finally {
      setSending(false);
    }
  }

  async function reject() {
    if (!submission) {
      return;
    }
    if (!rejectComment.trim()) {
      setError("Напишите причину отклонения. Автор увидит этот текст.");
      return;
    }
    if (rejectComment.trim().length > 4000) {
      setError("Причина отклонения должна быть короче 4000 символов.");
      return;
    }
    if (confirmAction !== "reject") {
      setConfirmAction("reject");
      setError(null);
      return;
    }
    setSending(true);
    setError(null);
    try {
      const updated = await rejectSubmission(submission.id, rejectComment.trim());
      setSubmission(updated);
      setConfirmAction(null);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось отклонить отзыв. Попробуйте ещё раз."));
    } finally {
      setSending(false);
    }
  }

  const pending = submission?.status === "PENDING";

  return (
    <PageMain>
      <div className="flex flex-col gap-section">
        <BackLink to="/moderation">К очереди модерации</BackLink>
        {!auth.ready ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Проверяем вход…
          </p>
        ) : null}
        {auth.ready && !auth.authenticated ? (
          <AuthPrompt allowRegister={false} description="Войдите как модератор, чтобы открыть отзыв из очереди." />
        ) : null}
        {auth.ready && auth.authenticated && !auth.moderator ? (
          <EmptyState
            kind="lock"
            title="Нет доступа к отзыву из очереди"
            description="Эта страница доступна только модераторам. Если вы кандидат, откройте свои отзывы."
            actions={
              <ButtonLink to="/reviews" variant="primary">
                Мои отзывы
              </ButtonLink>
            }
          />
        ) : null}
        {status === "loading" && auth.moderator ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Загружаем отзыв…
          </p>
        ) : null}
        {status === "missing" ? (
          <EmptyState
            heading="h1"
            kind="queue"
            title="Отзыв не найден"
            description="Возможно, ссылка устарела. Вернитесь в очередь и откройте отзыв ещё раз."
            actions={
              <ButtonLink to="/moderation" variant="primary">
                К очереди модерации
              </ButtonLink>
            }
          />
        ) : null}
        {status === "error" && auth.moderator ? (
          <LoadError
            message={error ?? "Не удалось открыть отзыв. Попробуйте ещё раз."}
            onRetry={() => setReloadToken((value) => value + 1)}
            onLogin={error?.startsWith("Сессия") ? () => void auth.login() : undefined}
          />
        ) : null}
        {status === "ready" && submission ? (
          <>
            <div className="space-y-3">
              <h1 className="break-words text-3xl font-bold tracking-tight text-graphite md:text-4xl">{companyLabel(submission)}</h1>
              <StatusBadge status={submission.status} />
              {statusExplanation(submission.status) ? (
                <p className="text-sm leading-relaxed text-soft md:text-base">{statusExplanation(submission.status)}</p>
              ) : null}
              <p className="text-sm text-soft md:text-base">Собеседование {formatIsoDate(submission.interviewDate)}</p>
              {vacancyLabel(submission) ? (
                <p className="break-words text-sm text-soft md:text-base">{vacancyLabel(submission)}</p>
              ) : null}
            </div>
            {pending ? (
              <Card className="space-y-6">
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Компания</h2>
                <div className={actionRowClass}>
                  <Button variant={mode === "existing" ? "primary" : "outline"} type="button" onClick={() => setMode("existing")}>
                    Связать с компанией из каталога
                  </Button>
                  <Button variant={mode === "create" ? "primary" : "outline"} type="button" onClick={() => setMode("create")}>
                    Создать компанию
                  </Button>
                </div>
                {mode === "existing" ? (
                  <div className="space-y-3">
                    <div className="relative">
                      <label className="mb-2 block text-sm font-medium text-soft" htmlFor="moderation-company">
                        Компания из каталога
                      </label>
                      <Input
                        id="moderation-company"
                        value={existingName}
                        maxLength={300}
                        placeholder="Начните вводить название"
                        autoComplete="off"
                        role="combobox"
                        aria-expanded={companyFocused && (suggestions.length > 0 || Boolean(companyCorrection))}
                        aria-autocomplete="list"
                        aria-controls={
                          companyFocused && (suggestions.length > 0 || Boolean(companyCorrection)) ? companyListId : undefined
                        }
                        aria-activedescendant={
                          companyFocused && companyCursor.active >= 0 ? `${companyListId}-opt-${companyCursor.active}` : undefined
                        }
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
                              if (company?.companyId) {
                                setExistingId(company.companyId);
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
                        listId={companyListId}
                        companies={suggestions}
                        open={companyFocused}
                        correction={companyCorrection}
                        activeIndex={companyCursor.active}
                        onCorrect={() => {
                          setExistingName(companyCorrection ?? "");
                          setExistingId(null);
                        }}
                        onPick={(company) => {
                          if (!company.companyId) {
                            return;
                          }
                          setExistingId(company.companyId);
                          setExistingName(company.name);
                          setSuggestions([]);
                        }}
                      />
                    </div>
                    {submission.proposedCompanyName ? (
                      <label className="flex items-center gap-2 text-sm text-soft">
                        <input
                          type="checkbox"
                          className="size-5 accent-primary-action"
                          checked={alias}
                          onChange={(event) => setAlias(event.target.checked)}
                        />
                        <span className="break-words">
                          Запомнить «{submission.proposedCompanyName}» как другое написание этой компании
                        </span>
                      </label>
                    ) : null}
                  </div>
                ) : (
                  <div className="relative">
                    <label className="mb-2 block text-sm font-medium text-soft" htmlFor="moderation-new-company">
                      Название новой компании
                    </label>
                    <Input
                      id="moderation-new-company"
                      value={createName}
                      maxLength={300}
                      placeholder="Название компании"
                      autoComplete="off"
                      role="combobox"
                      aria-expanded={createFocused && (createSuggestions.length > 0 || Boolean(createCorrection))}
                      aria-autocomplete="list"
                      aria-controls={
                        createFocused && (createSuggestions.length > 0 || Boolean(createCorrection)) ? createListId : undefined
                      }
                      aria-activedescendant={
                        createFocused && createCursor.active >= 0 ? `${createListId}-opt-${createCursor.active}` : undefined
                      }
                      onFocus={() => setCreateFocused(true)}
                      onBlur={() => setCreateFocused(false)}
                      onChange={(event) => setCreateName(event.target.value)}
                      onKeyDown={(event) =>
                        createCursor.onKeyDown(
                          event,
                          (index) => {
                            if (createCorrection && index === 0) {
                              setCreateName(createCorrection);
                              return;
                            }
                            const company = createSuggestions[createCorrection ? index - 1 : index];
                            if (company) {
                              setCreateName(company.name);
                              setCreateSuggestions([]);
                            }
                          },
                          () => setCreateFocused(false),
                        )
                      }
                    />
                    <CompanySuggestions
                      listId={createListId}
                      companies={createSuggestions}
                      open={createFocused}
                      correction={createCorrection}
                      activeIndex={createCursor.active}
                      onCorrect={() => setCreateName(createCorrection ?? createName)}
                      onPick={(company) => {
                        setCreateName(company.name);
                        setCreateSuggestions([]);
                      }}
                    />
                  </div>
                )}
              </Card>
            ) : null}
            <section className="space-y-3">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Вопросы</h2>
              <div className="flex flex-col gap-list">
              {submission.questions.map((question) => {
                const decision = decisions[question.id] ?? { action: "UNSET" };
                return (
                  <Card key={question.id} padding="compact" className="space-y-4">
                    <p className="break-words text-sm leading-relaxed text-graphite md:text-base">{question.rawText}</p>
                    {pending && decision.action === "UNSET" ? (
                      <p className="text-sm leading-relaxed text-soft">
                        Выберите действие до публикации: создать новый вопрос или связать с каталогом.
                      </p>
                    ) : null}
                    {pending ? (
                      <div className={actionRowClass}>
                        <Button
                          variant={decision.action === "CREATE" ? "primary" : "outline"}
                          type="button"
                          onClick={() => setDecisions((current) => ({ ...current, [question.id]: { action: "CREATE" } }))}
                        >
                          Создать новый вопрос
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
                          Связать с вопросом из каталога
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
                                className="mt-0.5 size-5 accent-primary-action"
                                name={`match-${question.id}`}
                                checked={decision.questionId === match.questionId}
                                onChange={() =>
                                  setDecisions((current) => ({
                                    ...current,
                                    [question.id]: { action: "LINK", questionId: match.questionId },
                                  }))
                                }
                              />
                              <span className="break-words">
                                {match.canonicalText}
                                {match.confidence === "HIGH" ? " · высокая уверенность" : " · проверьте совпадение"}
                              </span>
                            </label>
                          ))}
                        </div>
                      ) : (
                        <p className="text-sm text-muted">
                          Похожих формулировок в каталоге нет. Создайте новый вопрос.
                        </p>
                      )
                    ) : null}
                  </Card>
                );
              })}
              </div>
            </section>
            {submission.similarSubmissions.length > 0 ? (
              <section className="space-y-3">
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Похожие отзывы</h2>
                <p className="text-sm leading-relaxed text-soft md:text-base">
                  Эти отзывы пересекаются по вопросам. Сверьте их перед решением.
                </p>
                <div>
                  {submission.similarSubmissions.map((item) => (
                    <CatalogLink key={item.id} to={`/moderation/${item.id}`}>
                      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
                        <h3 className="text-lg font-semibold tracking-tight text-graphite">Похожий отзыв</h3>
                        <StatusBadge status={item.status} />
                      </div>
                      <p className="mt-1 text-sm text-muted tabular-nums">Совпадает {questionCount(item.overlap)}</p>
                    </CatalogLink>
                  ))}
                </div>
              </section>
            ) : null}
            {pending ? (
              <Card className="space-y-6">
                <label className="block space-y-2">
                  <span className="text-sm font-medium text-soft">Комментарий к публикации</span>
                  <span className="block text-sm leading-relaxed text-muted">
                    Необязательно. Автор увидит этот текст после публикации.
                  </span>
                  <Textarea
                    value={comment}
                    maxLength={4000}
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
                {confirmAction === "approve" ? (
                  <div className="space-y-3 rounded-xl border border-line bg-chip p-4">
                    <p className="text-sm leading-relaxed text-soft md:text-base">
                      Опубликовать отзыв? Вопросы попадут в каталог и статистику компании.
                    </p>
                    <div className={actionRowClass}>
                      <Button variant="primary" disabled={sending} onClick={() => void approve()}>
                        {sending ? "Публикуем отзыв…" : "Подтвердить публикацию"}
                      </Button>
                      <Button variant="outline" disabled={sending} onClick={() => setConfirmAction(null)}>
                        Отмена
                      </Button>
                    </div>
                  </div>
                ) : (
                  <Button variant="primary" disabled={sending} onClick={() => void approve()}>
                    Опубликовать отзыв
                  </Button>
                )}
                <label className="block space-y-2">
                  <span className="text-sm font-medium text-soft">Причина отклонения</span>
                  <span className="block text-sm leading-relaxed text-muted">
                    Обязательно. Автор увидит причину, отзыв не попадёт в каталог.
                  </span>
                  <Textarea
                    value={rejectComment}
                    maxLength={4000}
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
                {confirmAction === "reject" ? (
                  <div className="space-y-3 rounded-xl border border-line bg-chip p-4">
                    <p className="text-sm leading-relaxed text-soft md:text-base">
                      Отклонить отзыв? Автор увидит причину, отзыв не попадёт в каталог.
                    </p>
                    <div className={actionRowClass}>
                      <Button variant="danger" disabled={sending} onClick={() => void reject()}>
                        {sending ? "Отклоняем отзыв…" : "Подтвердить отклонение"}
                      </Button>
                      <Button variant="outline" disabled={sending} onClick={() => setConfirmAction(null)}>
                        Отмена
                      </Button>
                    </div>
                  </div>
                ) : (
                  <Button variant="danger" disabled={sending} onClick={() => void reject()}>
                    Отклонить отзыв
                  </Button>
                )}
                {error ? (
                  <p className="text-sm text-danger-action" role="alert">
                    {error}
                  </p>
                ) : null}
              </Card>
            ) : null}
            {!pending && submission.moderationComment ? (
              <Card>
                <h2 className="text-xl font-semibold tracking-tight text-graphite">Комментарий</h2>
                <p className="mt-2 break-words text-sm leading-relaxed text-soft md:text-base">{submission.moderationComment}</p>
              </Card>
            ) : null}
          </>
        ) : null}
      </div>
    </PageMain>
  );
}

function initialDecision(question: { matches: { questionId: string; confidence: string }[] }): Decision {
  const high = question.matches.find((match) => match.confidence === "HIGH");
  if (high) {
    return { action: "LINK", questionId: high.questionId };
  }
  return { action: "UNSET" };
}

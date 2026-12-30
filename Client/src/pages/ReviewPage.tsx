import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ApiError, apiErrorMessage } from "../api/client.ts";
import { getCompany } from "../api/companies.ts";
import { companyLabel, getSubmission, vacancyLabel, type Submission } from "../api/submissions.ts";
import { useAuth } from "../auth/AuthProvider.tsx";
import { AuthPrompt } from "../components/AuthPrompt.tsx";
import { BackLink } from "../components/BackLink.tsx";
import { ButtonLink } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { StatusBadge } from "../components/StatusBadge.tsx";
import { formatIsoDate } from "../format.ts";
import { useDocumentTitle } from "../useDocumentTitle.ts";

export function ReviewPage() {
  const { id = "" } = useParams();
  const auth = useAuth();
  const [submission, setSubmission] = useState<Submission | null>(null);
  const [companyName, setCompanyName] = useState<string | null>(null);
  const [status, setStatus] = useState<"loading" | "ready" | "missing" | "error">("loading");
  const [error, setError] = useState<string | null>(null);
  const [reloadToken, setReloadToken] = useState(0);
  useDocumentTitle(status === "missing" ? "Отзыв не найден" : "Отзыв");

  useEffect(() => {
    if (!auth.ready) {
      return;
    }
    if (!auth.authenticated) {
      setStatus("error");
      setError(null);
      return;
    }
    const controller = new AbortController();
    setStatus("loading");
    setError(null);
    getSubmission(id, controller.signal)
      .then(async (data) => {
        setSubmission(data);
        if (auth.userId && data.authorId !== auth.userId) {
          setStatus("ready");
          return;
        }
        const companyId = data.resolvedCompanyId ?? data.requestedCompanyId;
        if (companyId && !data.proposedCompanyName) {
          try {
            const company = await getCompany(companyId, controller.signal);
            setCompanyName(company.name);
          } catch {
            setCompanyName(null);
          }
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
  }, [auth.authenticated, auth.ready, auth.userId, id, reloadToken]);

  const title = companyName ?? (submission ? companyLabel(submission) : "");

  return (
    <PageMain>
      <div className="flex flex-col gap-section">
        <BackLink to="/reviews">К моим отзывам</BackLink>
        {!auth.ready ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Проверяем вход…
          </p>
        ) : null}
        {auth.ready && !auth.authenticated ? (
          <>
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Отзыв</h1>
            <AuthPrompt description="Войдите, чтобы открыть свой отзыв. Если аккаунта ещё нет, зарегистрируйтесь." />
          </>
        ) : null}
        {status === "loading" && auth.authenticated ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Загружаем отзыв…
          </p>
        ) : null}
        {status === "missing" ? (
          <EmptyState
            heading="h1"
            kind="review"
            title="Отзыв не найден"
            description="Возможно, ссылка устарела или отзыв принадлежит другому аккаунту. Откройте список своих отзывов."
            actions={
              <ButtonLink to="/reviews" variant="primary">
                Открыть мои отзывы
              </ButtonLink>
            }
          />
        ) : null}
        {status === "error" && auth.authenticated ? (
          <LoadError
            message={error ?? "Не удалось открыть отзыв. Попробуйте ещё раз."}
            onRetry={() => setReloadToken((value) => value + 1)}
            onLogin={error?.startsWith("Сессия") ? () => void auth.login() : undefined}
          />
        ) : null}
        {status === "ready" && submission && auth.userId && submission.authorId !== auth.userId ? (
          <EmptyState
            heading="h1"
            kind="lock"
            title="Это отзыв другого кандидата"
            description={
              auth.moderator
                ? "Полный текст чужого отзыва открывается в очереди модерации."
                : "Этот отзыв принадлежит другому аккаунту. Откройте список своих отзывов."
            }
            actions={
              auth.moderator ? (
                <ButtonLink to={`/moderation/${submission.id}`} variant="primary">
                  Открыть в модерации
                </ButtonLink>
              ) : (
                <ButtonLink to="/reviews" variant="primary">
                  Открыть мои отзывы
                </ButtonLink>
              )
            }
          />
        ) : null}
        {status === "ready" && submission && (!auth.userId || submission.authorId === auth.userId) ? (
          <>
            <div className="space-y-3">
              <h1 className="break-words text-3xl font-bold tracking-tight text-graphite md:text-4xl">{title}</h1>
              <StatusBadge status={submission.status} />
              {submission.status === "PENDING" ? (
                <p className="text-sm leading-relaxed text-soft md:text-base">
                  Отзыв на проверке. После публикации вопросы попадут в каталог и статистику компании.
                </p>
              ) : null}
              {submission.status === "APPROVED" ? (
                <p className="text-sm leading-relaxed text-soft md:text-base">
                  Отзыв опубликован. Вопросы уже учитываются в каталоге. Полный текст отзыва видите только вы.
                </p>
              ) : null}
              {submission.status === "REJECTED" ? (
                <p className="text-sm leading-relaxed text-soft md:text-base">
                  {submission.moderationComment
                    ? "Отзыв отклонён и в каталог не попал. Причина указана в комментарии модератора."
                    : "Отзыв отклонён и в каталог не попал."}
                </p>
              ) : null}
              <p className="text-sm text-soft md:text-base">Собеседование {formatIsoDate(submission.interviewDate)}</p>
              {vacancyLabel(submission) ? (
                <p className="break-words text-sm text-soft md:text-base">{vacancyLabel(submission)}</p>
              ) : null}
            </div>
            {submission.moderationComment ? (
              <Card padding="compact">
                <h2 className="text-lg font-semibold tracking-tight text-graphite">Комментарий модератора</h2>
                <p className="mt-2 break-words text-sm leading-relaxed text-soft md:text-base">{submission.moderationComment}</p>
              </Card>
            ) : null}
            <section className="space-y-3">
              <h2 className="text-xl font-semibold tracking-tight text-graphite">Вопросы</h2>
              <div>
                {submission.questions.map((question) => (
                  <div key={question.id} className="border-b border-line py-4 first:pt-0 last:border-b-0">
                    <p className="break-words text-sm leading-relaxed text-graphite md:text-base">{question.rawText}</p>
                    {question.resolvedQuestionId ? (
                      <Link
                        to={`/questions/${question.resolvedQuestionId}`}
                        className="mt-2 inline-block text-sm font-medium text-primary-action"
                      >
                        Открыть вопрос в каталоге
                      </Link>
                    ) : null}
                  </div>
                ))}
              </div>
            </section>
          </>
        ) : null}
      </div>
    </PageMain>
  );
}

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { apiErrorMessage } from "../api/client.ts";
import {
  deleteModerationQuestion,
  listModerationQuestions,
  updateModerationQuestion,
  type ModeratedQuestion,
  type ModeratedQuestionPage,
} from "../api/questions.ts";
import { actionRowClass, Button } from "../components/Button.tsx";
import { ConfirmAction } from "../components/ConfirmAction.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { Input, Textarea } from "../components/Fields.tsx";
import { LoadError } from "../components/LoadError.tsx";
import { Pager } from "../components/Pager.tsx";
import { mentionCount } from "../format.ts";

export function ModerationQuestionsPanel({
  page,
  onPageChange,
}: {
  page: number;
  onPageChange: (page: number) => void;
}) {
  const [query, setQuery] = useState("");
  const [appliedQuery, setAppliedQuery] = useState("");
  const [result, setResult] = useState<ModeratedQuestionPage | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [reloadToken, setReloadToken] = useState(0);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [draft, setDraft] = useState("");
  const [saving, setSaving] = useState(false);
  const [pendingDeleteId, setPendingDeleteId] = useState<string | null>(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    listModerationQuestions(appliedQuery, page, controller.signal)
      .then((data) => {
        setResult(data);
        setLoading(false);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setError(apiErrorMessage(caught, "Не удалось загрузить вопросы. Попробуйте ещё раз."));
        setLoading(false);
      });
    return () => controller.abort();
  }, [appliedQuery, page, reloadToken]);

  const totalPages = result ? Math.ceil(result.totalElements / result.size) : 0;
  const pageMissing = Boolean(result && result.content.length === 0 && page > 0 && result.totalElements > 0);

  function startEdit(question: ModeratedQuestion) {
    setEditingId(question.id);
    setDraft(question.canonicalText);
    setError(null);
  }

  async function saveEdit() {
    if (!editingId) {
      return;
    }
    setSaving(true);
    setError(null);
    try {
      const updated = await updateModerationQuestion(editingId, draft);
      setResult((current) =>
        current
          ? {
              ...current,
              content: current.content.map((question) =>
                question.id === editingId ? { ...question, canonicalText: updated.canonicalText } : question,
              ),
            }
          : current,
      );
      setEditingId(null);
      setDraft("");
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось сохранить вопрос. Попробуйте ещё раз."));
    } finally {
      setSaving(false);
    }
  }

  async function confirmDelete() {
    if (!pendingDeleteId) {
      return;
    }
    setDeleting(true);
    setError(null);
    try {
      await deleteModerationQuestion(pendingDeleteId);
      setPendingDeleteId(null);
      if (editingId === pendingDeleteId) {
        setEditingId(null);
      }
      setReloadToken((value) => value + 1);
    } catch (caught: unknown) {
      setError(apiErrorMessage(caught, "Не удалось удалить вопрос. Попробуйте ещё раз."));
      setPendingDeleteId(null);
    } finally {
      setDeleting(false);
    }
  }

  return (
    <div className="flex flex-col gap-section">
      <form
        className="flex flex-col gap-3 sm:flex-row"
        onSubmit={(event) => {
          event.preventDefault();
          setAppliedQuery(query);
          if (page !== 0) {
            onPageChange(0);
          } else {
            setReloadToken((value) => value + 1);
          }
        }}
      >
        <label className="min-w-0 flex-1 space-y-2">
          <span className="text-sm font-medium text-soft">Найти вопрос</span>
          <Input
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Например: HashMap"
            autoComplete="off"
          />
        </label>
        <div className="flex items-end">
          <Button type="submit" variant="outline">
            Найти
          </Button>
        </div>
      </form>
      <p className="sr-only" aria-live="polite">
        {loading ? "Загружаем вопросы…" : ""}
      </p>
      {loading && !result ? <p className="text-sm text-muted md:text-base">Загружаем вопросы…</p> : null}
      {error ? <LoadError message={error} onRetry={() => setReloadToken((value) => value + 1)} /> : null}
      {pageMissing ? (
        <EmptyState
          kind="queue"
          title="Такой страницы нет"
          description="Откройте первую страницу списка вопросов."
          actions={
            <Button variant="outline" onClick={() => onPageChange(0)}>
              К первой странице
            </Button>
          }
        />
      ) : null}
      {result && result.content.length === 0 && !pageMissing ? (
        <EmptyState
          kind="catalog"
          title={appliedQuery ? "Таких вопросов нет" : "Опубликованных вопросов пока нет"}
          description={
            appliedQuery
              ? "Измените запрос или очистите поиск, чтобы увидеть весь каталог."
              : "Вопросы появятся после публикации отзывов. Пока можно вернуться к очереди модерации."
          }
        />
      ) : null}
      {result && result.content.length > 0 ? (
        <div aria-busy={loading}>
          {result.content.map((question) => {
            const editing = editingId === question.id;
            return (
              <article key={question.id} className="border-b border-line py-4 last:border-b-0">
                <div className="min-w-0 space-y-3">
                  {editing ? (
                    <div className="space-y-3">
                      <label className="block space-y-2">
                        <span className="text-sm font-medium text-soft">Текст вопроса</span>
                        <Textarea value={draft} onChange={(event) => setDraft(event.target.value)} maxLength={2000} />
                      </label>
                      <div className={actionRowClass}>
                        <Button variant="primary" onClick={() => void saveEdit()} disabled={saving || !draft.trim()}>
                          {saving ? "Сохраняем…" : "Сохранить"}
                        </Button>
                        <Button
                          variant="outline"
                          disabled={saving}
                          onClick={() => {
                            setEditingId(null);
                            setDraft("");
                          }}
                        >
                          Отмена
                        </Button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <h2 className="break-words text-lg font-semibold tracking-tight text-graphite">
                        <Link
                          to={`/questions/${question.id}`}
                          className="rounded-sm hover:underline focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none"
                        >
                          {question.canonicalText}
                        </Link>
                      </h2>
                      <p className="text-sm text-muted tabular-nums">{mentionCount(question.occurrenceCount)}</p>
                      <div className={actionRowClass}>
                        <Button variant="outline" onClick={() => startEdit(question)}>
                          Изменить
                        </Button>
                        <Button variant="danger" onClick={() => setPendingDeleteId(question.id)}>
                          Удалить
                        </Button>
                      </div>
                    </>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      ) : null}
      {result ? (
        <Pager
          page={page}
          totalPages={totalPages}
          onPrevious={() => onPageChange(page - 1)}
          onNext={() => onPageChange(page + 1)}
        />
      ) : null}
      {pendingDeleteId ? (
        <ConfirmAction
          title="Удалить вопрос из каталога?"
          description="Вопрос исчезнет из каталога, статистики и автодополнения. В отзыве останется исходная формулировка кандидата."
          confirmLabel="Удалить вопрос"
          busy={deleting}
          onCancel={() => {
            if (!deleting) {
              setPendingDeleteId(null);
            }
          }}
          onConfirm={() => void confirmDelete()}
        />
      ) : null}
    </div>
  );
}

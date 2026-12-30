import { useAuth } from "../auth/AuthProvider.tsx";
import { AuthPrompt } from "../components/AuthPrompt.tsx";
import { actionRowClass, ButtonLink } from "../components/Button.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { useDocumentTitle } from "../useDocumentTitle.ts";

export function ProfilePage() {
  const auth = useAuth();
  useDocumentTitle("Профиль");

  return (
    <PageMain>
      <div className="flex flex-col gap-section">
        <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Профиль</h1>
        {!auth.ready ? (
          <p className="text-sm text-muted md:text-base" aria-live="polite">
            Проверяем вход…
          </p>
        ) : null}
        {auth.ready && auth.authenticated ? (
          <div className="flex flex-col gap-6">
            <div className="space-y-4">
              <ProfileRow label="Имя пользователя" value={auth.name ?? "Не указано"} />
              <ProfileRow label="Электронная почта" value={auth.email ?? "Не указана"} />
            </div>
            <div className={actionRowClass}>
              <ButtonLink to="/reviews" variant="primary">
                Мои отзывы
              </ButtonLink>
              {auth.moderator ? (
                <ButtonLink to="/moderation" variant="outline">
                  Модерация
                </ButtonLink>
              ) : null}
            </div>
          </div>
        ) : null}
        {auth.ready && !auth.authenticated ? (
          <AuthPrompt description="Войдите, чтобы открыть профиль и свои отзывы." />
        ) : null}
      </div>
    </PageMain>
  );
}

function ProfileRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="space-y-1">
      <p className="text-sm text-muted">{label}</p>
      <p className="break-words text-base font-medium text-graphite">{value}</p>
    </div>
  );
}

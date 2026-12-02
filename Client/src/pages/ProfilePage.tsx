import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthProvider.tsx";
import { Button } from "../components/Button.tsx";
import { Card } from "../components/Card.tsx";
import { GoogleButton } from "../components/GoogleButton.tsx";

export function ProfilePage() {
  const auth = useAuth();

  return (
    <section className="mx-auto w-full max-w-4xl px-6 py-10">
      <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Профиль</h1>
      {auth.ready && auth.authenticated ? (
        <Card className="mt-8 space-y-6">
          <ProfileRow label="Имя пользователя" value={auth.name ?? "—"} />
          <ProfileRow label="Электронная почта" value={auth.email ?? "—"} />
          <Link to="/reviews" className="inline-block text-sm font-medium text-primary-action">
            Мои отзывы
          </Link>
        </Card>
      ) : (
        <Card className="mt-8 space-y-6">
          <p className="text-sm leading-relaxed text-soft md:text-base">Войдите, чтобы открыть свой профиль.</p>
          <div className="flex flex-col items-start gap-3">
            <Button variant="primary" onClick={() => void auth.login()} disabled={!auth.ready || auth.failed}>
              Войти
            </Button>
            <GoogleButton onClick={() => void auth.loginWithGoogle()} disabled={!auth.ready || auth.failed} />
          </div>
        </Card>
      )}
    </section>
  );
}

function ProfileRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="space-y-1">
      <p className="text-sm text-muted">{label}</p>
      <p className="text-base font-medium text-graphite">{value}</p>
    </div>
  );
}

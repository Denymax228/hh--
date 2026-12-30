import { useAuth } from "../auth/AuthProvider.tsx";
import { actionRowClass, Button } from "./Button.tsx";
import { Card } from "./Card.tsx";
import { GoogleButton } from "./GoogleButton.tsx";

type AuthPromptProps = {
  description: string;
  allowRegister?: boolean;
};

export function AuthPrompt({ description, allowRegister = true }: AuthPromptProps) {
  const auth = useAuth();

  return (
    <Card className="space-y-6">
      <p className="text-sm leading-relaxed text-soft md:text-base">{description}</p>
      {auth.failed ? (
        <p className="text-sm text-muted" role="status">
          Вход временно недоступен. Каталог компаний и вопросов можно смотреть без аккаунта.
        </p>
      ) : (
        <div className={actionRowClass}>
          <Button variant="primary" onClick={() => void auth.login()} disabled={!auth.ready}>
            Войти
          </Button>
          {allowRegister ? (
            <Button variant="outline" onClick={() => void auth.register()} disabled={!auth.ready}>
              Зарегистрироваться
            </Button>
          ) : null}
          <GoogleButton onClick={() => void auth.loginWithGoogle()} disabled={!auth.ready || auth.failed} />
        </div>
      )}
    </Card>
  );
}

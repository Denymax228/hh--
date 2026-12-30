import { Button } from "./Button.tsx";

type LoadErrorProps = {
  message: string;
  onRetry?: () => void;
  onLogin?: () => void;
};

export function LoadError({ message, onRetry, onLogin }: LoadErrorProps) {
  return (
    <div className="space-y-4">
      <p className="text-sm leading-relaxed text-soft md:text-base" role="alert">
        {message}
      </p>
      {onRetry || onLogin ? (
        <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap">
          {onLogin ? (
            <Button variant="primary" onClick={onLogin}>
              Войти
            </Button>
          ) : null}
          {onRetry ? (
            <Button variant="outline" onClick={onRetry}>
              Попробовать ещё раз
            </Button>
          ) : null}
        </div>
      ) : null}
    </div>
  );
}

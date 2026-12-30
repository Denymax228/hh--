import { Component, type ErrorInfo, type ReactNode } from "react";
import { actionRowClass, Button } from "./Button.tsx";
import { Card } from "./Card.tsx";
import { PageMain } from "./PageMain.tsx";

type ErrorBoundaryProps = {
  children: ReactNode;
};

type ErrorBoundaryState = {
  failed: boolean;
};

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error(error, info.componentStack);
  }

  render() {
    if (this.state.failed) {
      return (
        <PageMain>
          <Card className="space-y-4">
            <h1 className="text-3xl font-bold tracking-tight text-graphite md:text-4xl">Страница не открылась</h1>
            <p className="text-sm leading-relaxed text-soft md:text-base">
              Произошла ошибка интерфейса. Обновите страницу или вернитесь на главную.
            </p>
            <div className={actionRowClass}>
              <Button variant="primary" onClick={() => window.location.reload()}>
                Обновить страницу
              </Button>
              <Button variant="outline" onClick={() => window.location.assign("/")}>
                На главную
              </Button>
            </div>
          </Card>
        </PageMain>
      );
    }
    return this.props.children;
  }
}

import { ButtonLink } from "../components/Button.tsx";
import { EmptyState } from "../components/EmptyState.tsx";
import { PageMain } from "../components/PageMain.tsx";
import { useDocumentTitle } from "../useDocumentTitle.ts";

export function NotFoundPage() {
  useDocumentTitle("Страница не найдена");

  return (
    <PageMain>
      <EmptyState
        heading="h1"
        title="Страница не найдена"
        description="Такой страницы нет. Проверьте адрес или вернитесь на главную."
        actions={
          <ButtonLink to="/" variant="primary">
            На главную
          </ButtonLink>
        }
      />
    </PageMain>
  );
}

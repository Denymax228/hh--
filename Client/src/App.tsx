import { createBrowserRouter, RouterProvider } from "react-router-dom";
import { AuthProvider } from "./auth/AuthProvider.tsx";
import { ErrorBoundary } from "./components/ErrorBoundary.tsx";
import { Layout } from "./components/Layout.tsx";
import { CompaniesPage } from "./pages/CompaniesPage.tsx";
import { CompanyPage } from "./pages/CompanyPage.tsx";
import { HomePage } from "./pages/HomePage.tsx";
import { ModerationPage } from "./pages/ModerationPage.tsx";
import { ModerationReviewPage } from "./pages/ModerationReviewPage.tsx";
import { NewReviewPage } from "./pages/NewReviewPage.tsx";
import { NotFoundPage } from "./pages/NotFoundPage.tsx";
import { ProfilePage } from "./pages/ProfilePage.tsx";
import { QuestionPage } from "./pages/QuestionPage.tsx";
import { QuestionsPage } from "./pages/QuestionsPage.tsx";
import { ReviewPage } from "./pages/ReviewPage.tsx";
import { ReviewsPage } from "./pages/ReviewsPage.tsx";

const router = createBrowserRouter([
  {
    element: <Layout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: "companies", element: <CompaniesPage /> },
      { path: "companies/:id", element: <CompanyPage /> },
      { path: "questions", element: <QuestionsPage /> },
      { path: "questions/:id", element: <QuestionPage /> },
      { path: "reviews", element: <ReviewsPage /> },
      { path: "reviews/new", element: <NewReviewPage /> },
      { path: "reviews/:id", element: <ReviewPage /> },
      { path: "moderation", element: <ModerationPage /> },
      { path: "moderation/:id", element: <ModerationReviewPage /> },
      { path: "profile", element: <ProfilePage /> },
      { path: "*", element: <NotFoundPage /> },
    ],
  },
]);

export default function App() {
  return (
    <AuthProvider>
      <ErrorBoundary>
        <RouterProvider router={router} />
      </ErrorBoundary>
    </AuthProvider>
  );
}

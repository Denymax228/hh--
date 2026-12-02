import { BrowserRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "./auth/AuthProvider.tsx";
import { Layout } from "./components/Layout.tsx";
import { CompaniesPage } from "./pages/CompaniesPage.tsx";
import { CompanyPage } from "./pages/CompanyPage.tsx";
import { HomePage } from "./pages/HomePage.tsx";
import { ModerationPage } from "./pages/ModerationPage.tsx";
import { ModerationReviewPage } from "./pages/ModerationReviewPage.tsx";
import { NewReviewPage } from "./pages/NewReviewPage.tsx";
import { ProfilePage } from "./pages/ProfilePage.tsx";
import { QuestionPage } from "./pages/QuestionPage.tsx";
import { QuestionsPage } from "./pages/QuestionsPage.tsx";
import { ReviewPage } from "./pages/ReviewPage.tsx";
import { ReviewsPage } from "./pages/ReviewsPage.tsx";

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<Layout />}>
            <Route index element={<HomePage />} />
            <Route path="companies" element={<CompaniesPage />} />
            <Route path="companies/:id" element={<CompanyPage />} />
            <Route path="questions" element={<QuestionsPage />} />
            <Route path="questions/:id" element={<QuestionPage />} />
            <Route path="reviews" element={<ReviewsPage />} />
            <Route path="reviews/new" element={<NewReviewPage />} />
            <Route path="reviews/:id" element={<ReviewPage />} />
            <Route path="moderation" element={<ModerationPage />} />
            <Route path="moderation/:id" element={<ModerationReviewPage />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

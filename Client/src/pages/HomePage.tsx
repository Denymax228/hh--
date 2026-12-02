import { useNavigate } from "react-router-dom";
import { Chip } from "../components/Chip.tsx";
import { SearchBar } from "../components/SearchBar.tsx";

const popular = ["Яндекс", "Сбер", "Тинькофф", "Avito", "Ozon"];

export function HomePage() {
  const navigate = useNavigate();

  return (
    <main className="relative z-10 mx-auto w-full max-w-4xl flex-1 px-6 py-10">
      <div className="space-y-10 text-center">
        <div className="space-y-4">
          <h1 className="text-3xl font-bold tracking-tight text-balance text-graphite md:text-4xl">
            Подготовься к собеседованию на основе реального опыта кандидатов
          </h1>
          <p className="mx-auto max-w-2xl text-sm leading-relaxed text-muted md:text-base">
            База реальных вопросов, этапов отбора и отзывов от тех, кто уже прошел интервью
          </p>
        </div>
        <SearchBar />
        <div className="flex flex-wrap items-center justify-center gap-2">
          <span className="text-sm text-muted">Популярно:</span>
          {popular.map((name) => (
            <Chip key={name} onClick={() => navigate(`/companies?query=${encodeURIComponent(name)}`)}>
              {name}
            </Chip>
          ))}
        </div>
      </div>
    </main>
  );
}

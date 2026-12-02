import { Outlet } from "react-router-dom";
import { Footer } from "./Footer.tsx";
import { Header } from "./Header.tsx";
import { PageShell } from "./PageShell.tsx";

export function Layout() {
  return (
    <PageShell>
      <Header />
      <Outlet />
      <Footer />
    </PageShell>
  );
}

import type { ReactNode } from "react";

type PageMainProps = {
  width?: "catalog" | "detail";
  children: ReactNode;
};

export function PageMain({ width = "detail", children }: PageMainProps) {
  return (
    <main
      id="content"
      tabIndex={-1}
      className={`relative z-10 mx-auto w-full flex-1 px-page-x py-page-y outline-none short:py-3 sm:px-page-x-sm sm:py-page-y-sm short:sm:py-3 ${
        width === "catalog" ? "max-w-7xl" : "max-w-4xl"
      }`}
    >
      {children}
    </main>
  );
}

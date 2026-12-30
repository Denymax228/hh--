import type { HTMLAttributes } from "react";

type CardProps = HTMLAttributes<HTMLDivElement> & {
  padding?: "default" | "compact";
};

export function Card({ className = "", padding = "default", ...props }: CardProps) {
  return (
    <div
      className={`rounded-2xl border border-line bg-white ${
        padding === "compact" ? "p-4" : "p-5 sm:p-6"
      } ${className}`}
      {...props}
    />
  );
}

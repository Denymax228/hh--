import type { ButtonHTMLAttributes } from "react";

type ChipProps = ButtonHTMLAttributes<HTMLButtonElement>;

export function Chip({ className = "", type = "button", ...props }: ChipProps) {
  return (
    <button
      type={type}
      className={`rounded-lg bg-chip px-3 py-1.5 text-xs font-medium text-chip transition-colors hover:bg-chip-hover focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none ${className}`}
      {...props}
    />
  );
}

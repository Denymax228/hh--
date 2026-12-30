import type { ButtonHTMLAttributes } from "react";

type ChipProps = ButtonHTMLAttributes<HTMLButtonElement>;

export function Chip({ className = "", type = "button", ...props }: ChipProps) {
  const pressed = props["aria-pressed"] === true || props["aria-pressed"] === "true";
  return (
    <button
      type={type}
      className={`inline-flex min-h-10 max-w-full items-center break-words rounded-lg px-3 py-2 text-sm font-medium transition-colors focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:outline-none max-lg:min-h-11 pointer-coarse:min-h-11 ${
        pressed
          ? "bg-[color-mix(in_srgb,var(--color-primary-action)_14%,white)] text-graphite ring-2 ring-primary-action"
          : "bg-chip text-chip hover:bg-chip-hover"
      } ${className}`}
      {...props}
    />
  );
}

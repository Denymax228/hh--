import type { ButtonHTMLAttributes } from "react";

type Variant = "primary" | "outline" | "danger";

const variants: Record<Variant, string> = {
  primary:
    "bg-primary-action text-white shadow-glow-blue hover:bg-primary-hover active:bg-primary-active disabled:bg-[color-mix(in_srgb,var(--color-primary-action)_45%,white)] disabled:shadow-none",
  outline:
    "border border-control bg-white text-graphite hover:bg-chip active:bg-chip-hover disabled:bg-chip disabled:text-muted",
  danger:
    "bg-danger-action text-white hover:bg-danger-hover active:bg-danger-active disabled:bg-[color-mix(in_srgb,var(--color-danger-action)_45%,white)]",
};

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant: Variant;
};

export function Button({ variant, className = "", type = "button", ...props }: ButtonProps) {
  return (
    <button
      type={type}
      className={`inline-flex h-10 items-center justify-center rounded-lg px-4 text-sm font-medium transition-colors focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:ring-offset-2 focus-visible:outline-none disabled:cursor-not-allowed ${variants[variant]} ${className}`}
      {...props}
    />
  );
}

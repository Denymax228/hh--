import type { ButtonHTMLAttributes, ReactNode } from "react";
import { Link } from "react-router-dom";

type Variant = "primary" | "outline" | "danger";

const variants: Record<Variant, string> = {
  primary:
    "bg-primary-action text-white hover:bg-primary-hover active:bg-primary-active disabled:bg-[color-mix(in_srgb,var(--color-primary-action)_45%,white)]",
  outline:
    "border border-control bg-white text-graphite hover:bg-chip active:bg-chip-hover disabled:bg-chip disabled:text-muted",
  danger:
    "bg-danger-action text-white hover:bg-danger-hover active:bg-danger-active disabled:bg-[color-mix(in_srgb,var(--color-danger-action)_45%,white)]",
};

export const actionRowClass =
  "flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-center [&>*]:w-full sm:[&>*]:w-auto";

const buttonClass =
  "inline-flex h-10 items-center justify-center rounded-lg px-4 text-sm font-medium transition-colors focus-visible:ring-2 focus-visible:ring-primary-action focus-visible:ring-offset-2 focus-visible:outline-none disabled:cursor-not-allowed max-lg:min-h-11 pointer-coarse:min-h-11";

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant: Variant;
};

export function Button({ variant, className = "", type = "button", ...props }: ButtonProps) {
  return <button type={type} className={`${buttonClass} ${variants[variant]} ${className}`} {...props} />;
}

type ButtonLinkProps = {
  to: string;
  variant: Variant;
  className?: string;
  children: ReactNode;
};

export function ButtonLink({ to, variant, className = "", children }: ButtonLinkProps) {
  return (
    <Link to={to} className={`${buttonClass} ${variants[variant]} ${className}`}>
      {children}
    </Link>
  );
}

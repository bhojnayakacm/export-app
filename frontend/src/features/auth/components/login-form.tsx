"use client";

import { useState, useTransition } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { login } from "@/features/auth/actions";
import { loginSchema, type LoginFormValues } from "@/features/auth/schemas";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Spinner } from "@/components/ui/spinner";

export function LoginForm() {
  const [formError, setFormError] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const form = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    mode: "onTouched",
    defaultValues: { email: "", password: "" },
  });

  const { errors } = form.formState;

  const onSubmit = form.handleSubmit((values) => {
    setFormError(null);
    startTransition(async () => {
      // On success the action sets the HTTP-only session cookie and redirects;
      // it only ever *returns* on failure.
      const result = await login(values);
      setFormError(result.formError);
    });
  });

  return (
    <form onSubmit={onSubmit} noValidate className="flex flex-col gap-4">
      <Field data-invalid={!!errors.email || undefined}>
        <FieldLabel htmlFor="login-email">Work e-mail</FieldLabel>
        <Input
          id="login-email"
          type="email"
          autoComplete="email"
          placeholder="you@company.com"
          aria-invalid={!!errors.email}
          {...form.register("email")}
        />
        <div className="min-h-5">
          <FieldError errors={[errors.email]} />
        </div>
      </Field>

      <Field data-invalid={!!errors.password || undefined}>
        <FieldLabel htmlFor="login-password">Password</FieldLabel>
        <Input
          id="login-password"
          type="password"
          autoComplete="current-password"
          aria-invalid={!!errors.password}
          {...form.register("password")}
        />
        <div className="min-h-5">
          <FieldError errors={[errors.password]} />
        </div>
      </Field>

      <p
        role="alert"
        aria-live="polite"
        className="text-destructive min-h-5 text-sm"
      >
        {formError}
      </p>

      <Button type="submit" disabled={isPending} className="w-full">
        {isPending && <Spinner data-icon="inline-start" />}
        {isPending ? "Signing in…" : "Sign in"}
      </Button>
    </form>
  );
}

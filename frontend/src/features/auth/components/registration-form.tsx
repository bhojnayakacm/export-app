"use client";

import { useState, useTransition } from "react";
import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { AnimatePresence, m } from "motion/react";
import {
  ArrowLeft,
  ArrowRight,
  Building2,
  CircleCheck,
  Truck,
} from "lucide-react";
import { useForm, type Path } from "react-hook-form";
import { registerCompany } from "@/features/auth/actions";
import {
  organizationTypeOptions,
  registerSchema,
  type RegisterFormValues,
} from "@/features/auth/schemas";
import { FadeIn } from "@/components/motion/primitives";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Spinner } from "@/components/ui/spinner";
import { cn } from "@/lib/utils";

const STEP_FIELDS: Path<RegisterFormValues>[][] = [
  [
    "company.name",
    "company.taxNumber",
    "company.licenseNumber",
    "company.type",
  ],
  [
    "admin.firstName",
    "admin.lastName",
    "admin.email",
    "admin.password",
    "admin.confirmPassword",
  ],
];

const STEP_TITLES = ["Company details", "Admin account"] as const;

export function RegistrationForm() {
  const [step, setStep] = useState(0);
  const [formError, setFormError] = useState<string | null>(null);
  const [organizationId, setOrganizationId] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const form = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    mode: "onTouched",
    defaultValues: {
      company: { name: "", taxNumber: "", licenseNumber: "", type: undefined },
      admin: {
        firstName: "",
        lastName: "",
        email: "",
        password: "",
        confirmPassword: "",
      },
    },
  });

  const { errors } = form.formState;
  const selectedType = form.watch("company.type");

  const goToAdminStep = async () => {
    const valid = await form.trigger(STEP_FIELDS[0], { shouldFocus: true });
    if (valid) {
      setStep(1);
    }
  };

  const onSubmit = form.handleSubmit((values) => {
    setFormError(null);
    startTransition(async () => {
      const result = await registerCompany(values);
      if (result.status === "success") {
        setOrganizationId(result.organizationId);
        return;
      }
      if (result.fieldErrors) {
        for (const [path, message] of Object.entries(result.fieldErrors)) {
          form.setError(path as Path<RegisterFormValues>, {
            type: "server",
            message,
          });
        }
        if (result.fieldErrors["company.taxNumber"]) {
          setStep(0);
        }
      }
      setFormError(result.formError ?? null);
    });
  });

  if (organizationId) {
    return (
      <FadeIn className="flex flex-col items-start gap-4 rounded-xl border p-6">
        <CircleCheck className="size-8 text-emerald-600 dark:text-emerald-400" />
        <div className="space-y-1.5">
          <h2 className="text-lg font-semibold tracking-tight">
            Application received
          </h2>
          <p className="text-muted-foreground text-sm leading-relaxed">
            Your company is registered and pending review by our team — you can
            already sign in to track the application. Reference:{" "}
            <span className="text-foreground font-mono text-xs">
              {organizationId.slice(0, 8)}
            </span>
          </p>
        </div>
        <Button render={<Link href="/login" />}>
          Go to sign in
          <ArrowRight data-icon="inline-end" />
        </Button>
      </FadeIn>
    );
  }

  return (
    <form onSubmit={onSubmit} noValidate>
      {/* Step indicator */}
      <div
        className="mb-6 flex items-center gap-3"
        aria-label={`Step ${step + 1} of 2`}
      >
        {STEP_TITLES.map((title, index) => (
          <div key={title} className="flex flex-1 items-center gap-2">
            <span
              className={cn(
                "flex size-5 shrink-0 items-center justify-center rounded-full text-[11px] font-semibold transition-colors",
                step >= index
                  ? "bg-primary text-primary-foreground"
                  : "bg-muted text-muted-foreground",
              )}
            >
              {index + 1}
            </span>
            <span
              className={cn(
                "text-xs font-medium transition-colors",
                step >= index ? "text-foreground" : "text-muted-foreground",
              )}
            >
              {title}
            </span>
          </div>
        ))}
      </div>

      {/* Fixed-height stage so step changes never move the buttons (CLS 0). */}
      <div className="relative min-h-[430px]">
        <AnimatePresence mode="wait" initial={false}>
          <m.div
            key={step}
            initial={{ opacity: 0, x: 24 }}
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: -24 }}
            transition={{ duration: 0.22, ease: "easeOut" }}
            className="flex flex-col gap-4"
          >
            {step === 0 ? (
              <>
                <Field data-invalid={!!errors.company?.name || undefined}>
                  <FieldLabel htmlFor="company-name">
                    Registered company name
                  </FieldLabel>
                  <Input
                    id="company-name"
                    autoComplete="organization"
                    placeholder="Stoneworks Fabrication LLC"
                    aria-invalid={!!errors.company?.name}
                    {...form.register("company.name")}
                  />
                  <div className="min-h-5">
                    <FieldError errors={[errors.company?.name]} />
                  </div>
                </Field>

                <div className="grid gap-4 sm:grid-cols-2">
                  <Field
                    data-invalid={!!errors.company?.taxNumber || undefined}
                  >
                    <FieldLabel htmlFor="company-tax">Tax number</FieldLabel>
                    <Input
                      id="company-tax"
                      placeholder="e.g. GSTIN / VAT ID"
                      aria-invalid={!!errors.company?.taxNumber}
                      {...form.register("company.taxNumber")}
                    />
                    <div className="min-h-5">
                      <FieldError errors={[errors.company?.taxNumber]} />
                    </div>
                  </Field>
                  <Field
                    data-invalid={!!errors.company?.licenseNumber || undefined}
                  >
                    <FieldLabel htmlFor="company-license">
                      License number
                    </FieldLabel>
                    <Input
                      id="company-license"
                      placeholder="Business license"
                      aria-invalid={!!errors.company?.licenseNumber}
                      {...form.register("company.licenseNumber")}
                    />
                    <div className="min-h-5">
                      <FieldError errors={[errors.company?.licenseNumber]} />
                    </div>
                  </Field>
                </div>

                <Field data-invalid={!!errors.company?.type || undefined}>
                  <FieldLabel>How will you use the platform?</FieldLabel>
                  <div className="grid gap-3 sm:grid-cols-2" role="radiogroup">
                    {organizationTypeOptions.map((option) => {
                      const selected = selectedType === option.value;
                      const Icon =
                        option.value === "DELIVERY_PARTNER" ? Truck : Building2;
                      return (
                        <button
                          key={option.value}
                          type="button"
                          role="radio"
                          aria-checked={selected}
                          onClick={() =>
                            form.setValue("company.type", option.value, {
                              shouldValidate: true,
                            })
                          }
                          className={cn(
                            "rounded-lg border p-3 text-left transition-colors",
                            selected
                              ? "border-primary ring-primary bg-primary/5 ring-1"
                              : "border-input hover:bg-muted/50",
                          )}
                        >
                          <Icon
                            className={cn(
                              "mb-2 size-4",
                              selected
                                ? "text-primary"
                                : "text-muted-foreground",
                            )}
                          />
                          <div className="text-sm font-medium">
                            {option.label}
                          </div>
                          <p className="text-muted-foreground mt-0.5 text-xs leading-snug">
                            {option.description}
                          </p>
                        </button>
                      );
                    })}
                  </div>
                  <div className="min-h-5">
                    <FieldError errors={[errors.company?.type]} />
                  </div>
                </Field>
              </>
            ) : (
              <>
                <div className="grid gap-4 sm:grid-cols-2">
                  <Field data-invalid={!!errors.admin?.firstName || undefined}>
                    <FieldLabel htmlFor="admin-first-name">
                      First name
                    </FieldLabel>
                    <Input
                      id="admin-first-name"
                      autoComplete="given-name"
                      aria-invalid={!!errors.admin?.firstName}
                      {...form.register("admin.firstName")}
                    />
                    <div className="min-h-5">
                      <FieldError errors={[errors.admin?.firstName]} />
                    </div>
                  </Field>
                  <Field data-invalid={!!errors.admin?.lastName || undefined}>
                    <FieldLabel htmlFor="admin-last-name">Last name</FieldLabel>
                    <Input
                      id="admin-last-name"
                      autoComplete="family-name"
                      aria-invalid={!!errors.admin?.lastName}
                      {...form.register("admin.lastName")}
                    />
                    <div className="min-h-5">
                      <FieldError errors={[errors.admin?.lastName]} />
                    </div>
                  </Field>
                </div>

                <Field data-invalid={!!errors.admin?.email || undefined}>
                  <FieldLabel htmlFor="admin-email">Work e-mail</FieldLabel>
                  <Input
                    id="admin-email"
                    type="email"
                    autoComplete="email"
                    placeholder="you@company.com"
                    aria-invalid={!!errors.admin?.email}
                    {...form.register("admin.email")}
                  />
                  <div className="min-h-5">
                    <FieldError errors={[errors.admin?.email]} />
                  </div>
                </Field>

                <Field data-invalid={!!errors.admin?.password || undefined}>
                  <FieldLabel htmlFor="admin-password">Password</FieldLabel>
                  <Input
                    id="admin-password"
                    type="password"
                    autoComplete="new-password"
                    aria-invalid={!!errors.admin?.password}
                    {...form.register("admin.password")}
                  />
                  <div className="min-h-5">
                    <FieldError errors={[errors.admin?.password]} />
                  </div>
                </Field>

                <Field
                  data-invalid={!!errors.admin?.confirmPassword || undefined}
                >
                  <FieldLabel htmlFor="admin-confirm-password">
                    Confirm password
                  </FieldLabel>
                  <Input
                    id="admin-confirm-password"
                    type="password"
                    autoComplete="new-password"
                    aria-invalid={!!errors.admin?.confirmPassword}
                    {...form.register("admin.confirmPassword")}
                  />
                  <div className="min-h-5">
                    <FieldError errors={[errors.admin?.confirmPassword]} />
                  </div>
                </Field>
              </>
            )}
          </m.div>
        </AnimatePresence>
      </div>

      {/* Reserved line for cross-field/server errors (no layout shift). */}
      <p
        role="alert"
        aria-live="polite"
        className="text-destructive min-h-5 text-sm"
      >
        {formError}
      </p>

      <div className="mt-4 flex items-center justify-between gap-3">
        {step === 1 ? (
          <Button
            type="button"
            variant="ghost"
            onClick={() => setStep(0)}
            disabled={isPending}
          >
            <ArrowLeft data-icon="inline-start" />
            Back
          </Button>
        ) : (
          <span />
        )}
        {step === 0 ? (
          <Button type="button" onClick={goToAdminStep}>
            Continue
            <ArrowRight data-icon="inline-end" />
          </Button>
        ) : (
          <Button type="submit" disabled={isPending}>
            {isPending && <Spinner data-icon="inline-start" />}
            {isPending ? "Submitting…" : "Submit application"}
          </Button>
        )}
      </div>
    </form>
  );
}

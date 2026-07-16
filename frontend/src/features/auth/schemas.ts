import { z } from "zod";

/**
 * Client-side mirrors of the backend validation rules (Bean Validation on the
 * auth DTOs). Server actions re-validate with these same schemas before any
 * network call; the backend remains the final authority.
 */

export const organizationTypeOptions = [
  {
    value: "STANDARD_FABRICATOR",
    label: "Standard fabricator",
    description: "Buy quartz, tiles and stone directly at source prices.",
  },
  {
    value: "DELIVERY_PARTNER",
    label: "Delivery partner",
    description:
      "Run a local hub and fulfil final-mile deliveries at a ~15% margin.",
  },
] as const;

export const companyDetailsSchema = z.object({
  name: z
    .string()
    .trim()
    .min(2, "Enter the registered company name")
    .max(200, "Company name is too long"),
  taxNumber: z
    .string()
    .trim()
    .min(3, "Enter the company tax number")
    .max(50, "Tax number is too long"),
  licenseNumber: z
    .string()
    .trim()
    .min(3, "Enter the business license number")
    .max(50, "License number is too long"),
  type: z.enum(["STANDARD_FABRICATOR", "DELIVERY_PARTNER"], {
    error: "Choose how your company will use the platform",
  }),
});

export const adminDetailsSchema = z
  .object({
    firstName: z.string().trim().min(1, "Enter a first name").max(100),
    lastName: z.string().trim().min(1, "Enter a last name").max(100),
    email: z.email("Enter a valid work e-mail").max(254),
    password: z
      .string()
      .min(10, "Use at least 10 characters")
      .max(72, "Use at most 72 characters")
      .regex(/[A-Za-z]/, "Include at least one letter")
      .regex(/\d/, "Include at least one number"),
    confirmPassword: z.string(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    path: ["confirmPassword"],
    error: "Passwords do not match",
  });

export const registerSchema = z.object({
  company: companyDetailsSchema,
  admin: adminDetailsSchema,
});

export const loginSchema = z.object({
  email: z.email("Enter a valid e-mail"),
  password: z.string().min(1, "Enter your password"),
});

export type RegisterFormValues = z.infer<typeof registerSchema>;
export type LoginFormValues = z.infer<typeof loginSchema>;

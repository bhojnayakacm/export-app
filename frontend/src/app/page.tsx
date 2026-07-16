import Link from "next/link";
import { ArrowRight, Boxes, Database, ServerCog } from "lucide-react";
import { FadeIn } from "@/components/motion/primitives";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

const stack = [
  {
    icon: Boxes,
    title: "Storefront",
    detail: "Next.js 16 · React 19 · Tailwind 4 · Motion",
  },
  {
    icon: ServerCog,
    title: "Platform API",
    detail: "Spring Boot 4 · Java 21 virtual threads",
  },
  {
    icon: Database,
    title: "Data",
    detail: "PostgreSQL 17 · Flyway migrations",
  },
];

export default function Home() {
  return (
    <main className="flex flex-1 flex-col items-center justify-center gap-10 px-6 py-24">
      <FadeIn className="flex flex-col items-center gap-4 text-center">
        <Badge variant="secondary">Foundation · Step 1 complete</Badge>
        <h1 className="max-w-2xl text-4xl font-semibold tracking-tight text-balance sm:text-5xl">
          ExportApp
        </h1>
        <p className="text-muted-foreground max-w-xl text-lg text-pretty">
          Direct-from-manufacturer B2B platform for quartz, tiles and natural
          stone — fabricators buy at source, serving fabricators deliver the
          final mile.
        </p>
        <div className="mt-2 flex flex-wrap items-center justify-center gap-3">
          <Button render={<Link href="/register" />}>
            Register your company
            <ArrowRight data-icon="inline-end" />
          </Button>
          <Button variant="outline" render={<Link href="/login" />}>
            Sign in
          </Button>
        </div>
      </FadeIn>

      <div className="grid w-full max-w-3xl gap-4 sm:grid-cols-3">
        {stack.map((item, index) => (
          <FadeIn key={item.title} delay={0.1 + index * 0.07}>
            <Card className="h-full transition-[transform,box-shadow] duration-200 ease-out hover:-translate-y-0.5 hover:shadow-md">
              <CardHeader>
                <item.icon className="text-muted-foreground mb-2 size-5" />
                <CardTitle>{item.title}</CardTitle>
                <CardDescription>{item.detail}</CardDescription>
              </CardHeader>
            </Card>
          </FadeIn>
        ))}
      </div>
    </main>
  );
}

import { redirect } from "next/navigation";
import { AppHeader } from "@/components/app-header";
import { getMe } from "@/features/auth/queries";
import { CartProvider } from "@/features/cart/cart-context";
import { getSession } from "@/lib/session";

export default async function AppLayout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  const session = await getSession();
  if (!session) {
    redirect("/login");
  }
  const me = await getMe();

  return (
    <CartProvider>
      <div className="flex flex-1 flex-col">
        <AppHeader
          me={me}
          isExporter={session.organizationType === "EXPORTER"}
        />
        {children}
      </div>
    </CartProvider>
  );
}

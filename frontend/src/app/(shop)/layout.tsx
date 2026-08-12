import { auth } from "@/auth";
import Header from "@/components/layout/Header";
import Footer from "@/components/layout/Footer";
import ChatWidget from "@/components/chat/ChatWidget";
import Providers from "@/components/Providers";

export default async function ShopLayout({ children }: { children: React.ReactNode }) {
  const session = await auth();

  return (
    <Providers session={session}>
      <Header role={session?.user.role} />
      <main className="flex-1">{children}</main>
      <Footer />
      <ChatWidget />
    </Providers>
  );
}

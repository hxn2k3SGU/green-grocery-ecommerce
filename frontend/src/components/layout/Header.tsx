"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useState } from "react";
import { Menu, Search, ShoppingCart, X } from "lucide-react";
import { cartTotalItems, useCartStore } from "@/store/cartStore";
import { useHasMounted } from "@/hooks/useHasMounted";
import UserMenu from "@/components/layout/UserMenu";
import { isBackOffice, type UserRole } from "@/types";
import { adminUrl } from "@/lib/config";

const NAV_LINKS = [
  { href: "/", label: "Trang chủ" },
  { href: "/products", label: "Sản phẩm" },
  { href: "/orders", label: "Đơn hàng của tôi" },
];

export default function Header({ role }: { role?: UserRole }) {
  const router = useRouter();
  const [menuOpen, setMenuOpen] = useState(false);
  const [keyword, setKeyword] = useState("");
  const mounted = useHasMounted();
  const itemCount = useCartStore((state) => cartTotalItems(state.items));
  const backOffice = isBackOffice(role);
  const navLinks = backOffice
    ? [
        { href: "/", label: "Trang chủ" },
        { href: "/products", label: "Sản phẩm" },
        { href: adminUrl("/admin/orders"), label: "Quản lý đơn hàng" },
      ]
    : NAV_LINKS;

  function handleSearch(e: FormEvent) {
    e.preventDefault();
    const query = keyword.trim();
    router.push(query ? `/products?q=${encodeURIComponent(query)}` : "/products");
    setMenuOpen(false);
  }

  return (
    <header className="sticky top-0 z-40 border-b border-navy-100 bg-white">
      <div className="mx-auto flex max-w-7xl items-center gap-4 px-4 py-3 sm:px-6 lg:px-8">
        <button
          className="md:hidden"
          aria-label="Mở menu"
          onClick={() => setMenuOpen((open) => !open)}
        >
          {menuOpen ? <X className="h-6 w-6 text-navy-900" /> : <Menu className="h-6 w-6 text-navy-900" />}
        </button>

        <Link href="/" className="shrink-0 text-xl font-extrabold tracking-tight text-navy-900">
          Tạp Hóa <span className="text-gold-500">Xanh</span>
        </Link>

        <nav className="hidden items-center gap-6 md:flex">
          {navLinks.map((link) => (
            <Link
              key={link.href}
              href={link.href}
              className="text-sm font-medium text-navy-700 hover:text-navy-900"
            >
              {link.label}
            </Link>
          ))}
        </nav>

        <form onSubmit={handleSearch} className="ml-auto hidden flex-1 max-w-md items-center sm:flex">
          <div className="relative w-full">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-navy-400" />
            <input
              type="search"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Tìm sản phẩm..."
              className="w-full rounded-full border border-navy-100 bg-navy-50/50 py-2 pl-9 pr-4 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-300 focus:outline-none"
            />
          </div>
        </form>

        <div className="ml-auto flex items-center gap-4 sm:ml-0">
          <UserMenu />
          {!backOffice && (
            <Link href="/cart" aria-label="Giỏ hàng" className="relative text-navy-700 hover:text-navy-900">
              <ShoppingCart className="h-6 w-6" />
              {mounted && itemCount > 0 && (
                <span className="absolute -right-2 -top-2 flex h-4 min-w-4 items-center justify-center rounded-full bg-gold-500 px-1 text-[10px] font-bold text-navy-900">
                  {itemCount > 99 ? "99+" : itemCount}
                </span>
              )}
            </Link>
          )}
        </div>
      </div>

      {menuOpen && (
        <div className="border-t border-navy-100 px-4 pb-4 md:hidden">
          <form onSubmit={handleSearch} className="mt-3 flex items-center">
            <div className="relative w-full">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-navy-400" />
              <input
                type="search"
                value={keyword}
                onChange={(e) => setKeyword(e.target.value)}
                placeholder="Tìm sản phẩm..."
                className="w-full rounded-full border border-navy-100 bg-navy-50/50 py-2 pl-9 pr-4 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-300 focus:outline-none"
              />
            </div>
          </form>
          <nav className="mt-3 flex flex-col gap-1">
            {navLinks.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setMenuOpen(false)}
                className="rounded-md px-2 py-2 text-sm font-medium text-navy-700 hover:bg-navy-50"
              >
                {link.label}
              </Link>
            ))}
          </nav>
        </div>
      )}
    </header>
  );
}

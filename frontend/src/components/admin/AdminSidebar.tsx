"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  BarChart3,
  Boxes,
  Package,
  ReceiptText,
  ScanLine,
  ShoppingBag,
  Store,
  Tags,
  TicketPercent,
  Truck,
  Users,
  Wallet,
} from "lucide-react";
import { cn } from "@/lib/utils";

type AdminRole = "STAFF" | "MANAGER";

interface NavItem {
  href: string;
  label: string;
  icon: typeof Package;
  roles: AdminRole[];
  exact?: boolean;
}

/**
 * Menu khu quản trị, chia đúng theo bảng phân quyền ở backend.
 * Mỗi mục khai báo rõ vai trò nào thấy được — thêm trang mới chỉ cần thêm một dòng.
 */
const NAV_GROUPS: { title: string; roles: AdminRole[]; items: NavItem[] }[] = [
  {
    title: "Hậu mãi & kiểm soát",
    roles: ["STAFF", "MANAGER"],
    items: [
      { href: "/admin/returns", label: "Đổi trả hàng", icon: ShoppingBag, roles: ["STAFF", "MANAGER"] },
      { href: "/admin/audit-logs", label: "Nhật ký quản trị", icon: ReceiptText, roles: ["MANAGER"] },
      { href: "/admin/reviews", label: "Kiểm duyệt đánh giá", icon: TicketPercent, roles: ["MANAGER"] },
    ],
  },
  {
    title: "Bán hàng",
    roles: ["STAFF", "MANAGER"],
    items: [
      { href: "/admin/pos", label: "Bán hàng tại quầy", icon: ScanLine, roles: ["STAFF"] },
      { href: "/admin/orders", label: "Đơn hàng", icon: ReceiptText, roles: ["STAFF", "MANAGER"] },
    ],
  },
  {
    title: "Kinh doanh",
    roles: ["MANAGER"],
    items: [
      { href: "/admin/stats", label: "Thống kê doanh số", icon: BarChart3, roles: ["MANAGER"] },
      { href: "/admin/products", label: "Sản phẩm", icon: Package, roles: ["MANAGER"] },
      { href: "/admin/categories", label: "Danh mục", icon: Tags, roles: ["MANAGER"] },
      { href: "/admin/coupons", label: "Khuyến mãi", icon: TicketPercent, roles: ["MANAGER"] },
    ],
  },
  {
    title: "Kho hàng",
    roles: ["STAFF", "MANAGER"],
    items: [
      { href: "/admin/inventory", label: "Tồn kho", icon: Boxes, roles: ["STAFF", "MANAGER"] },
      { href: "/admin/purchases", label: "Phiếu nhập hàng", icon: ShoppingBag, roles: ["MANAGER"] },
      { href: "/admin/suppliers", label: "Nhà cung cấp", icon: Truck, roles: ["MANAGER"] },
    ],
  },
  {
    title: "Nhân sự",
    roles: ["MANAGER"],
    items: [
      { href: "/admin/employees", label: "Nhân viên", icon: Users, roles: ["MANAGER"] },
      { href: "/admin/salaries", label: "Bảng lương", icon: Wallet, roles: ["MANAGER"] },
    ],
  },
];

export default function AdminSidebar({ role }: { role: AdminRole }) {
  const pathname = usePathname();

  const groups = NAV_GROUPS.map((group) => ({
    ...group,
    items: group.items.filter((item) => item.roles.includes(role)),
  })).filter((group) => group.items.length > 0);

  return (
    <aside className="w-64 shrink-0 border-r border-navy-800 bg-navy-900 text-navy-100">
      <div className="px-5 py-5">
        <Link href={role === "MANAGER" ? "/admin/stats" : "/admin/pos"} className="text-lg font-extrabold text-white">
          Tạp Hóa <span className="text-gold-400">{role === "MANAGER" ? "Quản lý" : "Nhân viên"}</span>
        </Link>
        <p className="mt-1 text-xs text-navy-400">
          {role === "MANAGER" ? "Toàn quyền vận hành cửa hàng" : "Bán hàng và hoá đơn"}
        </p>
      </div>

      <nav className="space-y-5 px-3 pb-6">
        {groups.map((group) => (
          <div key={group.title}>
            <p className="px-3 pb-1.5 text-[11px] font-semibold uppercase tracking-wider text-navy-400">
              {group.title}
            </p>
            <div className="space-y-1">
              {group.items.map((item) => {
                const active = item.exact ? pathname === item.href : pathname.startsWith(item.href);
                const Icon = item.icon;
                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    className={cn(
                      "flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors",
                      active ? "bg-gold-500 text-navy-900" : "text-navy-200 hover:bg-navy-800 hover:text-white"
                    )}
                  >
                    <Icon className="h-5 w-5" />
                    {item.label}
                  </Link>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="border-t border-navy-800 px-3 pt-4">
        <Link
          href="/"
          className="flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-navy-200 hover:bg-navy-800 hover:text-white"
        >
          <Store className="h-5 w-5" />
          Về trang cửa hàng
        </Link>
      </div>
    </aside>
  );
}

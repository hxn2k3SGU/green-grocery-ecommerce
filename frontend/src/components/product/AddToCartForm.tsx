"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import { CheckCircle2, Minus, Plus, ShoppingCart, Zap } from "lucide-react";
import Button from "@/components/ui/Button";
import { useCartStore } from "@/store/cartStore";
import { isBackOffice, type ProductDetail } from "@/types";
import { adminUrl } from "@/lib/config";

export default function AddToCartForm({ product }: { product: ProductDetail }) {
  const router = useRouter();
  const { data: session, status: sessionStatus } = useSession();
  const [quantity, setQuantity] = useState(1);
  const [added, setAdded] = useState(false);
  const [buying, setBuying] = useState(false);
  const addItem = useCartStore((state) => state.addItem);
  const outOfStock = product.stockQuantity <= 0;

  useEffect(() => {
    if (!added) return;
    const timer = setTimeout(() => setAdded(false), 2000);
    return () => clearTimeout(timer);
  }, [added]);

  function addToCart() {
    addItem(
      {
        productId: product.id,
        slug: product.slug,
        name: product.name,
        price: product.price,
        salePrice: product.salePrice,
        thumbnailUrl: product.thumbnailUrl,
        unit: product.unit,
        stockQuantity: product.stockQuantity,
      },
      quantity
    );
  }

  function handleAdd() {
    addToCart();
    setAdded(true);
  }

  /** Mua ngay: thêm vào giỏ rồi đi thẳng tới trang thanh toán. */
  function handleBuyNow() {
    addToCart();
    setBuying(true);
    // Chưa đăng nhập thì proxy sẽ tự đưa qua /login kèm callbackUrl=/checkout,
    // đăng nhập xong quay lại thanh toán — giỏ hàng vẫn còn vì lưu ở localStorage.
    router.push("/checkout");
  }

  if (sessionStatus === "loading") {
    return (
      <Button disabled size="lg" className="w-full sm:w-auto">
        Đang kiểm tra tài khoản...
      </Button>
    );
  }

  if (isBackOffice(session?.user.role)) {
    const isManager = session?.user.role === "MANAGER";
    return (
      <div className="rounded-lg border border-amber-200 bg-amber-50 p-4">
        <p className="text-sm font-medium text-amber-900">Tài khoản nội bộ không thể đặt hàng online.</p>
        <p className="mt-1 text-xs text-amber-700">
          {isManager
            ? "Hãy dùng khu quản lý để vận hành cửa hàng."
            : "Hãy dùng chức năng bán hàng tại quầy để lập đơn cho khách."}
        </p>
        <Link href={isManager ? adminUrl("/admin/products") : adminUrl("/admin/pos")} className="mt-3 inline-block">
          <Button variant="outline" size="sm">
            {isManager ? "Về khu quản lý" : "Bán hàng tại quầy"}
          </Button>
        </Link>
      </div>
    );
  }

  if (outOfStock) {
    return (
      <Button disabled size="lg" className="w-full sm:w-auto">
        Hết hàng
      </Button>
    );
  }

  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
      <div className="flex items-center rounded-lg border border-navy-200">
        <button
          type="button"
          aria-label="Giảm số lượng"
          onClick={() => setQuantity((q) => Math.max(1, q - 1))}
          className="p-2.5 text-navy-700 hover:bg-navy-50 disabled:opacity-40"
          disabled={quantity <= 1}
        >
          <Minus className="h-4 w-4" />
        </button>
        <span className="w-10 text-center text-sm font-medium text-navy-900">{quantity}</span>
        <button
          type="button"
          aria-label="Tăng số lượng"
          onClick={() => setQuantity((q) => Math.min(product.stockQuantity, q + 1))}
          className="p-2.5 text-navy-700 hover:bg-navy-50 disabled:opacity-40"
          disabled={quantity >= product.stockQuantity}
        >
          <Plus className="h-4 w-4" />
        </button>
      </div>

      <Button variant="gold" size="lg" onClick={handleAdd} disabled={buying} className="w-full sm:w-auto">
        {added ? <CheckCircle2 className="h-5 w-5" /> : <ShoppingCart className="h-5 w-5" />}
        {added ? "Đã thêm vào giỏ" : "Thêm vào giỏ hàng"}
      </Button>

      <Button variant="primary" size="lg" onClick={handleBuyNow} isLoading={buying} className="w-full sm:w-auto">
        {!buying && <Zap className="h-5 w-5" />}
        {buying ? "Đang chuyển tới thanh toán..." : "Mua ngay"}
      </Button>
    </div>
  );
}

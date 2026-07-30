import Link from "next/link";
import { Truck, ShieldCheck, BadgePercent, Headset } from "lucide-react";
import BannerSlider from "@/components/home/BannerSlider";
import CategoryGrid from "@/components/home/CategoryGrid";
import FeaturedProducts from "@/components/home/FeaturedProducts";
import { getCategories } from "@/lib/categories";
import { getFeaturedProducts } from "@/lib/products";

const TRUST_BADGES = [
  { icon: Truck, title: "Giao hàng nhanh", desc: "Nội thành trong 2 giờ" },
  { icon: ShieldCheck, title: "Hàng chính hãng", desc: "Cam kết 100% xuất xứ rõ ràng" },
  { icon: BadgePercent, title: "Giá tốt mỗi ngày", desc: "Ưu đãi hấp dẫn liên tục" },
  { icon: Headset, title: "Hỗ trợ 24/7", desc: "Tư vấn nhiệt tình, nhanh chóng" },
];

export default async function HomePage() {
  const [categories, featuredProducts] = await Promise.all([
    getCategories().catch(() => []),
    getFeaturedProducts().catch(() => []),
  ]);

  return (
    <div className="mx-auto max-w-7xl space-y-12 px-4 py-6 sm:px-6 lg:px-8">
      <BannerSlider />

      <section className="grid grid-cols-2 gap-4 rounded-2xl border border-navy-100 p-4 sm:grid-cols-4 sm:p-6">
        {TRUST_BADGES.map(({ icon: Icon, title, desc }) => (
          <div key={title} className="flex items-center gap-3">
            <Icon className="h-8 w-8 shrink-0 text-gold-500" />
            <div>
              <p className="text-sm font-semibold text-navy-900">{title}</p>
              <p className="text-xs text-navy-500">{desc}</p>
            </div>
          </div>
        ))}
      </section>

      {categories.length > 0 && (
        <section>
          <h2 className="mb-4 text-xl font-bold text-navy-900">Danh mục sản phẩm</h2>
          <CategoryGrid categories={categories} />
        </section>
      )}

      <section>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-xl font-bold text-navy-900">Sản phẩm nổi bật</h2>
          <Link href="/products" className="text-sm font-medium text-navy-600 hover:text-navy-900">
            Xem tất cả &rarr;
          </Link>
        </div>
        <FeaturedProducts products={featuredProducts} />
      </section>
    </div>
  );
}

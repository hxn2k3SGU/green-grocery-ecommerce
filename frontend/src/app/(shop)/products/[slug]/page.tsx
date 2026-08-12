import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ApiError } from "@/lib/api";
import { getProductBySlug, getProductReviews } from "@/lib/products";
import { auth } from "@/auth";
import { ProductReviews } from "@/components/product/ProductReviews";
import { formatCurrency } from "@/lib/utils";
import ProductGallery from "@/components/product/ProductGallery";
import AddToCartForm from "@/components/product/AddToCartForm";

interface ProductDetailPageProps {
  params: Promise<{ slug: string }>;
}

async function loadProduct(slug: string) {
  try {
    return await getProductBySlug(slug);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }
}

export async function generateMetadata({ params }: ProductDetailPageProps): Promise<Metadata> {
  const { slug } = await params;
  const product = await loadProduct(slug);

  return {
    title: product.name,
    description: product.description ?? `Mua ${product.name} giá tốt tại Tạp Hóa Xanh Online.`,
    openGraph: {
      images: product.thumbnailUrl ? [product.thumbnailUrl] : [],
    },
  };
}

export default async function ProductDetailPage({ params }: ProductDetailPageProps) {
  const { slug } = await params;
  const product = await loadProduct(slug);
  const [reviewPage, session] = await Promise.all([getProductReviews(product.id), auth()]);

  const hasDiscount = product.salePrice != null && product.salePrice < product.price;

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-6 lg:px-8">
      <nav className="mb-4 flex flex-wrap items-center gap-1 text-xs text-navy-500">
        <Link href="/" className="hover:text-navy-900">Trang chủ</Link>
        <span>/</span>
        <Link href={`/products?category=${product.categorySlug}`} className="hover:text-navy-900">
          {product.categoryName}
        </Link>
        <span>/</span>
        <span className="text-navy-800">{product.name}</span>
      </nav>

      <div className="grid gap-8 lg:grid-cols-2">
        <ProductGallery
          images={product.images.length > 0 ? product.images : product.thumbnailUrl ? [product.thumbnailUrl] : []}
          name={product.name}
        />

        <div className="flex flex-col gap-4">
          <div>
            <span className="text-xs font-medium uppercase tracking-wide text-navy-400">
              {product.categoryName}
            </span>
            <h1 className="mt-1 text-2xl font-bold text-navy-900">{product.name}</h1>
            {product.sku && <p className="mt-1 text-xs text-navy-400">Mã SP: {product.sku}</p>}
          </div>

          <div className="flex items-baseline gap-3 border-y border-navy-100 py-4">
            <span className="text-3xl font-bold text-gold-600">
              {formatCurrency(hasDiscount ? product.salePrice! : product.price)}
            </span>
            {hasDiscount && (
              <span className="text-lg text-navy-400 line-through">{formatCurrency(product.price)}</span>
            )}
            <span className="text-sm text-navy-400">/ {product.unit}</span>
          </div>

          <p className="text-sm">
            {product.stockQuantity > 0 ? (
              <span className="font-medium text-green-600">
                Còn hàng ({product.stockQuantity} {product.unit})
              </span>
            ) : (
              <span className="font-medium text-red-600">Hết hàng</span>
            )}
          </p>

          <AddToCartForm product={product} />

          {product.description && (
            <div className="mt-4 border-t border-navy-100 pt-4">
              <h2 className="mb-2 text-sm font-semibold text-navy-900">Mô tả sản phẩm</h2>
              <p className="whitespace-pre-line text-sm leading-relaxed text-navy-600">
                {product.description}
              </p>
            </div>
          )}
        </div>
      </div>
      <ProductReviews productId={product.id} average={product.ratingAverage} count={product.reviewCount}
        reviews={reviewPage.items} token={session?.accessToken} />
    </div>
  );
}

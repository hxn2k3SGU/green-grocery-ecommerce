"use client";

import { useState } from "react";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Loader2, Upload, X } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { createProduct, updateProduct, uploadImage, type ProductPayload } from "@/lib/admin";
import type { Category, ProductDetail } from "@/types";

const productSchema = z.object({
  name: z.string().min(2, "Tên sản phẩm phải có ít nhất 2 ký tự").max(200),
  description: z.string().optional(),
  price: z.number({ error: "Giá không hợp lệ" }).min(0, "Giá phải >= 0"),
  salePrice: z.union([z.number().min(0), z.nan()]).optional(),
  sku: z.string().optional(),
  stockQuantity: z.number({ error: "Số lượng không hợp lệ" }).int().min(0, "Số lượng phải >= 0"),
  unit: z.string().min(1, "Vui lòng nhập đơn vị tính"),
  categoryId: z.number({ error: "Vui lòng chọn danh mục" }).min(1, "Vui lòng chọn danh mục"),
  isFeatured: z.boolean(),
  isActive: z.boolean(),
});

type ProductFormValues = z.infer<typeof productSchema>;

export default function ProductForm({
  categories,
  product,
}: {
  categories: Category[];
  product?: ProductDetail;
}) {
  const router = useRouter();
  const { data: session } = useSession();
  const [thumbnailUrl, setThumbnailUrl] = useState(product?.thumbnailUrl ?? "");
  const [images, setImages] = useState<string[]>(product?.images ?? []);
  const [uploadingThumbnail, setUploadingThumbnail] = useState(false);
  const [uploadingGallery, setUploadingGallery] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ProductFormValues>({
    resolver: zodResolver(productSchema),
    defaultValues: product
      ? {
          name: product.name,
          description: product.description ?? "",
          price: product.price,
          salePrice: product.salePrice ?? undefined,
          sku: product.sku ?? "",
          stockQuantity: product.stockQuantity,
          unit: product.unit,
          categoryId: product.categoryId,
          isFeatured: product.isFeatured,
          isActive: product.isActive,
        }
      : { isFeatured: false, isActive: true, unit: "sản phẩm" },
  });

  async function handleThumbnailChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file || !session?.accessToken) return;
    setUploadingThumbnail(true);
    try {
      const { url } = await uploadImage(file, session.accessToken);
      setThumbnailUrl(url);
    } catch (err) {
      setSubmitError(err instanceof Error ? err.message : "Tải ảnh thất bại");
    } finally {
      setUploadingThumbnail(false);
      e.target.value = "";
    }
  }

  async function handleGalleryChange(e: React.ChangeEvent<HTMLInputElement>) {
    const files = Array.from(e.target.files ?? []);
    if (files.length === 0 || !session?.accessToken) return;
    setUploadingGallery(true);
    try {
      const uploaded = await Promise.all(files.map((file) => uploadImage(file, session.accessToken!)));
      setImages((prev) => [...prev, ...uploaded.map((u) => u.url)]);
    } catch (err) {
      setSubmitError(err instanceof Error ? err.message : "Tải ảnh thất bại");
    } finally {
      setUploadingGallery(false);
      e.target.value = "";
    }
  }

  function removeImage(url: string) {
    setImages((prev) => prev.filter((img) => img !== url));
  }

  async function onSubmit(values: ProductFormValues) {
    if (!session?.accessToken) return;
    setSubmitError(null);

    const payload: ProductPayload = {
      name: values.name,
      description: values.description || undefined,
      price: values.price,
      salePrice: values.salePrice === undefined || Number.isNaN(values.salePrice) ? null : values.salePrice,
      sku: values.sku || undefined,
      stockQuantity: values.stockQuantity,
      unit: values.unit,
      categoryId: values.categoryId,
      thumbnailUrl: thumbnailUrl || undefined,
      images,
      isFeatured: values.isFeatured,
      isActive: values.isActive,
    };

    try {
      if (product) {
        await updateProduct(product.id, payload, session.accessToken);
      } else {
        await createProduct(payload, session.accessToken);
      }
      router.push("/admin/products");
      router.refresh();
    } catch (err) {
      setSubmitError(err instanceof Error ? err.message : "Đã có lỗi xảy ra");
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="max-w-3xl space-y-6">
      <div className="grid gap-4 rounded-xl border border-navy-100 bg-white p-5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <FormField label="Tên sản phẩm" error={errors.name?.message} {...register("name")} />
        </div>

        <div className="sm:col-span-2">
          <label className="mb-1.5 block text-sm font-medium text-navy-800">Mô tả</label>
          <textarea
            rows={4}
            className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
            {...register("description")}
          />
        </div>

        <FormField
          label="Giá gốc (đ)"
          type="number"
          step="1000"
          error={errors.price?.message}
          {...register("price", { valueAsNumber: true })}
        />
        <FormField
          label="Giá khuyến mãi (đ, để trống nếu không có)"
          type="number"
          step="1000"
          error={errors.salePrice?.message}
          {...register("salePrice", { valueAsNumber: true })}
        />
        <FormField label="SKU (không bắt buộc)" error={errors.sku?.message} {...register("sku")} />
        <FormField label="Đơn vị tính (vd: chai, hộp, kg)" error={errors.unit?.message} {...register("unit")} />
        <FormField
          label="Số lượng tồn kho"
          type="number"
          error={errors.stockQuantity?.message}
          {...register("stockQuantity", { valueAsNumber: true })}
        />

        <div>
          <label className="mb-1.5 block text-sm font-medium text-navy-800">Danh mục</label>
          <select
            className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
            {...register("categoryId", { valueAsNumber: true })}
          >
            <option value="">-- Chọn danh mục --</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
          {errors.categoryId && <p className="mt-1 text-xs text-red-600">{errors.categoryId.message}</p>}
        </div>

        <div className="flex items-center gap-6 sm:col-span-2">
          <label className="flex items-center gap-2 text-sm text-navy-800">
            <input type="checkbox" className="h-4 w-4" {...register("isFeatured")} />
            Sản phẩm nổi bật
          </label>
          <label className="flex items-center gap-2 text-sm text-navy-800">
            <input type="checkbox" className="h-4 w-4" {...register("isActive")} />
            Đang kinh doanh
          </label>
        </div>
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-3 text-sm font-semibold text-navy-900">Ảnh đại diện</h2>
        <div className="flex items-center gap-4">
          {thumbnailUrl && (
            <div className="relative h-20 w-20 overflow-hidden rounded-lg bg-navy-50">
              <Image src={thumbnailUrl} alt="Thumbnail" fill sizes="80px" className="object-cover" />
            </div>
          )}
          <label className="flex cursor-pointer items-center gap-2 rounded-lg border border-dashed border-navy-300 px-4 py-2.5 text-sm text-navy-600 hover:bg-navy-50">
            {uploadingThumbnail ? <Loader2 className="h-4 w-4 animate-spin" /> : <Upload className="h-4 w-4" />}
            Tải ảnh lên
            <input type="file" accept="image/*" className="hidden" onChange={handleThumbnailChange} />
          </label>
        </div>
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-3 text-sm font-semibold text-navy-900">Thư viện ảnh (tùy chọn)</h2>
        <div className="flex flex-wrap gap-3">
          {images.map((url) => (
            <div key={url} className="relative h-20 w-20 overflow-hidden rounded-lg bg-navy-50">
              <Image src={url} alt="Gallery" fill sizes="80px" className="object-cover" />
              <button
                type="button"
                onClick={() => removeImage(url)}
                className="absolute right-1 top-1 rounded-full bg-black/60 p-0.5 text-white"
              >
                <X className="h-3 w-3" />
              </button>
            </div>
          ))}
          <label className="flex h-20 w-20 cursor-pointer flex-col items-center justify-center gap-1 rounded-lg border border-dashed border-navy-300 text-navy-500 hover:bg-navy-50">
            {uploadingGallery ? <Loader2 className="h-4 w-4 animate-spin" /> : <Upload className="h-4 w-4" />}
            <span className="text-xs">Thêm ảnh</span>
            <input type="file" accept="image/*" multiple className="hidden" onChange={handleGalleryChange} />
          </label>
        </div>
      </div>

      {submitError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{submitError}</p>}

      <div className="flex gap-3">
        <Button type="submit" variant="gold" isLoading={isSubmitting}>
          {product ? "Lưu thay đổi" : "Tạo sản phẩm"}
        </Button>
        <Button type="button" variant="outline" onClick={() => router.back()}>
          Hủy
        </Button>
      </div>
    </form>
  );
}

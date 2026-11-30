"use client";

import { useState } from "react";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Loader2, Upload } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { createCategory, updateCategory, uploadImage, type CategoryPayload } from "@/lib/admin";
import type { Category } from "@/types";

const categorySchema = z.object({
  name: z.string().min(2, "Tên danh mục phải có ít nhất 2 ký tự").max(150),
  description: z.string().optional(),
  sortOrder: z.number().int().optional(),
});

type CategoryFormValues = z.infer<typeof categorySchema>;

export default function CategoryForm({ category }: { category?: Category }) {
  const router = useRouter();
  const { data: session } = useSession();
  const [imageUrl, setImageUrl] = useState(category?.imageUrl ?? "");
  const [uploading, setUploading] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<CategoryFormValues>({
    resolver: zodResolver(categorySchema),
    defaultValues: category
      ? { name: category.name, description: category.description ?? "", sortOrder: category.sortOrder }
      : { sortOrder: 0 },
  });

  async function handleImageChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file || !session?.accessToken) return;
    setUploading(true);
    try {
      const { url } = await uploadImage(file, session.accessToken);
      setImageUrl(url);
    } catch (err) {
      setSubmitError(err instanceof Error ? err.message : "Tải ảnh thất bại");
    } finally {
      setUploading(false);
      e.target.value = "";
    }
  }

  async function onSubmit(values: CategoryFormValues) {
    if (!session?.accessToken) return;
    setSubmitError(null);

    const payload: CategoryPayload = {
      name: values.name,
      description: values.description || undefined,
      imageUrl: imageUrl || undefined,
      sortOrder: values.sortOrder ?? 0,
    };

    try {
      if (category) {
        await updateCategory(category.id, payload, session.accessToken);
      } else {
        await createCategory(payload, session.accessToken);
      }
      router.push("/admin/categories");
      router.refresh();
    } catch (err) {
      setSubmitError(err instanceof Error ? err.message : "Đã có lỗi xảy ra");
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="max-w-xl space-y-6">
      <div className="space-y-4 rounded-xl border border-navy-100 bg-white p-5">
        <FormField label="Tên danh mục" error={errors.name?.message} {...register("name")} />

        <div>
          <label className="mb-1.5 block text-sm font-medium text-navy-800">Mô tả</label>
          <textarea
            rows={3}
            className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
            {...register("description")}
          />
        </div>

        <FormField
          label="Thứ tự hiển thị"
          type="number"
          error={errors.sortOrder?.message}
          {...register("sortOrder", { valueAsNumber: true })}
        />
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-3 text-sm font-semibold text-navy-900">Ảnh danh mục</h2>
        <div className="flex items-center gap-4">
          {imageUrl && (
            <div className="relative h-16 w-16 overflow-hidden rounded-lg bg-navy-50">
              <Image src={imageUrl} alt="Category" fill sizes="64px" className="object-cover" />
            </div>
          )}
          <label className="flex cursor-pointer items-center gap-2 rounded-lg border border-dashed border-navy-300 px-4 py-2.5 text-sm text-navy-600 hover:bg-navy-50">
            {uploading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Upload className="h-4 w-4" />}
            Tải ảnh lên
            <input type="file" accept="image/*" className="hidden" onChange={handleImageChange} />
          </label>
        </div>
      </div>

      {submitError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{submitError}</p>}

      <div className="flex gap-3">
        <Button type="submit" variant="gold" isLoading={isSubmitting}>
          {category ? "Lưu thay đổi" : "Tạo danh mục"}
        </Button>
        <Button type="button" variant="outline" onClick={() => router.back()}>
          Hủy
        </Button>
      </div>
    </form>
  );
}

"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { saveProductReview } from "@/lib/products";
import type { ProductReview } from "@/types";

export function ProductReviews({ productId, average, count, reviews, token }: {
  productId: number; average: number; count: number; reviews: ProductReview[]; token?: string;
}) {
  const router = useRouter();
  const [rating, setRating] = useState(5);
  const [title, setTitle] = useState("");
  const [comment, setComment] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  async function submit(event: React.FormEvent) {
    event.preventDefault(); if (!token) return;
    setBusy(true); setMessage("");
    try {
      await saveProductReview(productId, token, { rating, title, comment });
      setMessage("Đã lưu đánh giá của bạn."); setTitle(""); setComment(""); router.refresh();
    } catch (error) { setMessage(error instanceof Error ? error.message : "Không thể gửi đánh giá"); }
    finally { setBusy(false); }
  }
  return <section className="mt-10 border-t border-navy-100 pt-8">
    <h2 className="text-xl font-bold text-navy-900">Đánh giá sản phẩm</h2>
    <p className="mt-1 text-sm text-navy-600"><span className="text-amber-500">★</span> {Number(average || 0).toFixed(1)}/5 · {count} đánh giá đã mua hàng</p>
    {token && <form onSubmit={submit} className="mt-5 grid gap-3 rounded-xl bg-navy-50 p-4">
      <label className="text-sm">Số sao <select value={rating} onChange={(e) => setRating(Number(e.target.value))} className="ml-2 rounded border px-2 py-1">{[5,4,3,2,1].map(n => <option key={n} value={n}>{n} sao</option>)}</select></label>
      <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} placeholder="Tiêu đề (không bắt buộc)" className="rounded-lg border px-3 py-2" />
      <textarea value={comment} onChange={(e) => setComment(e.target.value)} maxLength={2000} placeholder="Chia sẻ trải nghiệm của bạn" className="min-h-24 rounded-lg border px-3 py-2" />
      <button disabled={busy} className="w-fit rounded-lg bg-navy-900 px-4 py-2 text-sm text-white disabled:opacity-50">{busy ? "Đang gửi..." : "Gửi đánh giá"}</button>
      {message && <p className="text-sm text-navy-600">{message}</p>}
    </form>}
    <div className="mt-5 space-y-3">{reviews.length === 0 ? <p className="text-sm text-navy-500">Chưa có đánh giá.</p> : reviews.map(review => <article key={review.id} className="rounded-xl border border-navy-100 p-4">
      <div className="flex justify-between gap-3"><strong>{review.userName}</strong><span className="text-amber-500">{"★".repeat(review.rating)}<span className="text-navy-200">{"★".repeat(5-review.rating)}</span></span></div>
      <p className="mt-1 text-xs text-green-700">✓ Đã mua hàng</p>{review.title && <h3 className="mt-2 font-medium">{review.title}</h3>}{review.comment && <p className="mt-1 text-sm text-navy-600">{review.comment}</p>}
    </article>)}</div>
  </section>;
}

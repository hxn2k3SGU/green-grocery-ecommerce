/**
 * Cấu hình trung tâm của web QUẢN TRỊ — nơi DUY NHẤT đọc biến môi trường
 * NEXT_PUBLIC_*. Mọi file khác import hằng số từ đây, không đọc process.env
 * trực tiếp, để khi đổi địa chỉ chỉ cần sửa .env.local (hoặc một dòng ở đây).
 *
 * Lưu ý: NEXT_PUBLIC_* được Next.js "nướng" vào bundle lúc build, nên đổi
 * .env.local xong phải khởi động lại dev server.
 */

/** Địa chỉ gốc của REST API backend (Spring Boot). */
export const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api";

/** Địa chỉ công khai của chính web này. */
export const SITE_URL = process.env.NEXT_PUBLIC_SITE_URL ?? "http://localhost:3001";

import { apiFetch } from "@/lib/api";
import type { MessageResponse } from "@/types";

/**
 * Yêu cầu backend gửi mật khẩu tạm qua email.
 * Backend LUÔN trả 200 với cùng một thông báo, kể cả khi email không tồn tại,
 * để không ai dò được email nào đã đăng ký.
 */
export function requestPasswordReset(email: string): Promise<MessageResponse> {
  return apiFetch<MessageResponse>("/auth/forgot-password", {
    method: "POST",
    body: JSON.stringify({ email }),
  });
}

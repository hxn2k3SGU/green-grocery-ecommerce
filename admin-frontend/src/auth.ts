import NextAuth from "next-auth";
import Credentials from "next-auth/providers/credentials";
import Google from "next-auth/providers/google";
import { apiFetch, ApiError } from "@/lib/api";
import { AUTH_ERROR_GOOGLE_EMAIL_EXISTS, AUTH_ERROR_GOOGLE_FAILED } from "@/lib/authErrors";
import type { AuthResponse } from "@/types";

/**
 * Đổi Google ID token lấy JWT nội bộ của backend.
 * Backend tự xác thực chữ ký + audience của ID token (TAPHOA_GOOGLE_CLIENT_ID).
 */
function exchangeGoogleIdToken(idToken: string): Promise<AuthResponse> {
  return apiFetch<AuthResponse>("/auth/google", {
    method: "POST",
    body: JSON.stringify({ idToken }),
  });
}

export const { handlers, auth, signIn, signOut } = NextAuth({
  session: { strategy: "jwt" },
  // Cả trang đăng nhập lẫn trang báo lỗi đều là /login để mọi lỗi OAuth
  // đều hiện thông báo tiếng Việt ngay tại form đăng nhập.
  // /login không yêu cầu đăng nhập nên không gây vòng lặp trang lỗi.
  pages: { signIn: "/admin/login", error: "/admin/login" },
  // Tên cookie riêng để phiên đăng nhập quản trị không đè lên phiên của web
  // khách hàng — hai web cùng chạy trên localhost nên mặc định sẽ dùng chung cookie.
  cookies: {
    sessionToken: { name: "taphoa-admin.session-token" },
    callbackUrl: { name: "taphoa-admin.callback-url" },
    csrfToken: { name: "taphoa-admin.csrf-token" },
  },
  providers: [
    Credentials({
      credentials: {
        email: { label: "Email", type: "email" },
        password: { label: "Mật khẩu", type: "password" },
      },
      authorize: async (credentials) => {
        const email = credentials?.email;
        const password = credentials?.password;
        if (typeof email !== "string" || typeof password !== "string") {
          return null;
        }

        try {
          const res = await apiFetch<AuthResponse>("/auth/login", {
            method: "POST",
            body: JSON.stringify({ email, password }),
          });

          return {
            id: String(res.user.id),
            name: res.user.fullName,
            email: res.user.email,
            role: res.user.role,
            accessToken: res.accessToken,
            provider: res.user.provider,
            mustChangePassword: res.user.mustChangePassword,
          };
        } catch {
          return null;
        }
      },
    }),
    // clientId/clientSecret được Auth.js tự suy ra từ AUTH_GOOGLE_ID / AUTH_GOOGLE_SECRET.
    // Chưa điền key thì các cách đăng nhập khác vẫn chạy bình thường,
    // chỉ nút "Đăng nhập với Google" báo lỗi cấu hình.
    Google({
      authorization: {
        params: { prompt: "select_account" },
      },
    }),
  ],
  callbacks: {
    /**
     * Với Google: đổi ID token lấy JWT nội bộ NGAY tại đây, vì đây là chỗ duy nhất
     * có thể chặn đăng nhập và chuyển hướng người dùng (trả về chuỗi = URL redirect).
     * Kết quả được gắn vào `user` để callback `jwt` bên dưới đọc lại.
     */
    async signIn({ user, account }) {
      if (account?.provider !== "google") return true;

      const idToken = account.id_token;
      if (typeof idToken !== "string" || idToken.length === 0) {
        return `/admin/login?error=${AUTH_ERROR_GOOGLE_FAILED}`;
      }

      try {
        const res = await exchangeGoogleIdToken(idToken);
        user.id = String(res.user.id);
        user.name = res.user.fullName;
        user.email = res.user.email;
        user.role = res.user.role;
        user.accessToken = res.accessToken;
        user.provider = res.user.provider;
        user.mustChangePassword = res.user.mustChangePassword;
        return true;
      } catch (error) {
        // 409: email đã đăng ký bằng mật khẩu → KHÔNG tự động liên kết tài khoản.
        if (error instanceof ApiError && error.status === 409) {
          return `/admin/login?error=${AUTH_ERROR_GOOGLE_EMAIL_EXISTS}`;
        }
        return `/admin/login?error=${AUTH_ERROR_GOOGLE_FAILED}`;
      }
    },

    async jwt({ token, user, account, trigger, session }) {
      if (user) {
        token.accessToken = user.accessToken;
        token.role = user.role;
        token.id = user.id!;
        token.provider = user.provider ?? "LOCAL";
        token.mustChangePassword = user.mustChangePassword ?? false;
      }

      // Lưới an toàn: nếu vì lý do nào đó object `user` không mang được dữ liệu
      // từ callback signIn sang, đổi lại ID token một lần nữa để token không rỗng.
      if (!token.accessToken && account?.provider === "google" && typeof account.id_token === "string") {
        try {
          const res = await exchangeGoogleIdToken(account.id_token);
          token.accessToken = res.accessToken;
          token.role = res.user.role;
          token.id = String(res.user.id);
          token.name = res.user.fullName;
          token.email = res.user.email;
          token.provider = res.user.provider;
          token.mustChangePassword = res.user.mustChangePassword;
        } catch {
          // Bỏ qua: callback signIn đã chuyển hướng người dùng kèm thông báo lỗi.
        }
      }

      // Khi người dùng đổi tên ở trang tài khoản, đồng bộ lại vào token
      // để header hiển thị tên mới mà không cần đăng nhập lại.
      if (trigger === "update" && typeof session?.name === "string") {
        token.name = session.name;
      }
      return token;
    },

    async session({ session, token }) {
      session.accessToken = token.accessToken;
      session.user.id = token.id;
      session.user.role = token.role;
      session.user.provider = token.provider ?? "LOCAL";
      session.user.mustChangePassword = token.mustChangePassword ?? false;
      return session;
    },
  },
});

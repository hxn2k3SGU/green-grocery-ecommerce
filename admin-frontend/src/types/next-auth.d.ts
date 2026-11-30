import type { DefaultSession } from "@auth/core/types";
import type { AuthProvider, UserRole } from "@/types";

declare module "@auth/core/types" {
  interface User {
    role: UserRole;
    accessToken: string;
    /**
     * Chỉ có sau khi backend trả dữ liệu (Credentials.authorize hoặc callback signIn
     * của Google). Google trả về object user "thô" trước đó nên để optional.
     */
    provider?: AuthProvider;
    mustChangePassword?: boolean;
  }

  interface Session {
    accessToken: string;
    user: {
      id: string;
      role: UserRole;
      provider: AuthProvider;
      /** true = bắt buộc đổi mật khẩu trước khi dùng tiếp (proxy.ts sẽ chặn). */
      mustChangePassword: boolean;
    } & DefaultSession["user"];
  }
}

declare module "@auth/core/jwt" {
  interface JWT {
    accessToken: string;
    role: UserRole;
    id: string;
    provider: AuthProvider;
    mustChangePassword: boolean;
  }
}

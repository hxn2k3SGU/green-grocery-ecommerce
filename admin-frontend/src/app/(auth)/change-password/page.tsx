import type { Metadata } from "next";
import Link from "next/link";
import { redirect } from "next/navigation";
import { KeyRound, ShieldAlert } from "lucide-react";
import { auth } from "@/auth";
import ChangePasswordForm from "@/components/account/ChangePasswordForm";
import SignOutLink from "@/components/auth/SignOutLink";

export const metadata: Metadata = {
  title: "Đổi mật khẩu",
  robots: { index: false, follow: false },
};

export default async function ChangePasswordPage() {
  const session = await auth();

  // proxy.ts đã chặn khách chưa đăng nhập, đây chỉ là lớp bảo vệ dự phòng.
  if (!session?.accessToken) {
    redirect("/login?callbackUrl=%2Fchange-password");
  }

  const isForced = session.user.mustChangePassword;
  const isGoogleAccount = session.user.provider === "GOOGLE";

  return (
    <div className="w-full max-w-md">
      <div className="rounded-xl border border-navy-100 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex h-12 w-12 items-center justify-center rounded-full bg-navy-900">
          <KeyRound className="h-6 w-6 text-gold-400" />
        </div>

        <h1 className="mt-4 text-xl font-bold text-navy-900">
          {isForced ? "Bạn cần đặt mật khẩu mới" : "Đổi mật khẩu"}
        </h1>

        {isForced && (
          <div className="mt-4 flex items-start gap-2 rounded-lg border border-gold-200 bg-gold-50 px-3 py-3 text-sm text-navy-800">
            <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-gold-600" />
            <div className="space-y-2">
              <p>
                Tài khoản <span className="font-semibold">{session.user.email}</span> vừa đăng nhập
                bằng <span className="font-semibold">mật khẩu tạm</span> mà chúng tôi gửi qua email.
                Vì lý do an toàn, bạn phải đặt mật khẩu mới trước khi tiếp tục mua sắm — mọi chức
                năng khác đang tạm khoá.
              </p>
              <p>
                Ô &ldquo;Mật khẩu tạm&rdquo; bên dưới điền chuỗi bạn nhận trong email. Nếu vẫn nhớ
                mật khẩu cũ thì điền mật khẩu cũ cũng được — cả hai đều dùng để xác nhận danh tính.
                Sau khi đặt mật khẩu mới, <span className="font-semibold">mật khẩu cũ và mật khẩu
                tạm đều hết hiệu lực</span>.
              </p>
            </div>
          </div>
        )}

        {isGoogleAccount ? (
          <p className="mt-4 rounded-lg bg-navy-50 px-3 py-3 text-sm text-navy-700">
            Tài khoản này đăng nhập bằng Google nên không có mật khẩu để đổi. Bạn có thể tiếp tục
            đăng nhập bằng nút &ldquo;Đăng nhập với Google&rdquo;.
          </p>
        ) : (
          <div className="mt-6">
            <ChangePasswordForm
              currentPasswordLabel={isForced ? "Mật khẩu tạm (nhận qua email)" : "Mật khẩu hiện tại"}
              submitLabel="Đặt mật khẩu mới"
              hint="Mật khẩu mới cần tối thiểu 6 ký tự. Đổi xong bạn sẽ được đăng xuất ngay để đăng nhập lại bằng mật khẩu mới."
              fullWidthSubmit
            />
          </div>
        )}

        {/*
          Lối thoát LUÔN NHÌN THẤY ĐƯỢC. Nếu vì lý do nào đó cờ mustChangePassword
          trong cookie bị kẹt (đã đổi mật khẩu nhưng phiên cũ chưa bị xoá), đăng xuất
          là cách gỡ dứt điểm. Không giấu nó trong một câu chữ nhỏ ở cuối trang.
        */}
        <div className="mt-6 border-t border-navy-100 pt-4">
          <SignOutLink variant="button" label="Đăng xuất và quay lại trang đăng nhập" />
          <p className="mt-2 text-center text-xs text-navy-400">
            Không phải tài khoản của bạn, hoặc bạn đã đổi mật khẩu ở nơi khác? Hãy đăng xuất rồi
            đăng nhập lại.
          </p>
        </div>
      </div>

      <p className="mt-6 text-center text-sm text-navy-500">
        Bạn cũng có thể{" "}
        <Link href="/forgot-password" className="font-medium text-navy-800 hover:underline">
          yêu cầu mật khẩu tạm mới
        </Link>{" "}
        nếu mật khẩu tạm đã hết hạn.
      </p>
    </div>
  );
}

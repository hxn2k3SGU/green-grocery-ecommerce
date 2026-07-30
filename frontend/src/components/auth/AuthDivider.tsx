/** Đường kẻ phân cách giữa form và các cách đăng nhập khác. */
export default function AuthDivider({ label = "hoặc" }: { label?: string }) {
  return (
    <div className="my-6 flex items-center gap-3">
      <span className="h-px flex-1 bg-navy-100" />
      <span className="text-xs font-medium uppercase tracking-wider text-navy-400">{label}</span>
      <span className="h-px flex-1 bg-navy-100" />
    </div>
  );
}

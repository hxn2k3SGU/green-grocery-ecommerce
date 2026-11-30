import { auth } from "@/auth";
import { getAuditLogs } from "@/lib/backoffice";
import { formatDate } from "@/lib/utils";

export default async function AuditLogsPage() {
  const session = await auth(); if (!session?.accessToken) return null;
  const result = await getAuditLogs(session.accessToken);
  return <div><h1 className="text-xl font-bold text-navy-900">Nhật ký quản trị</h1><p className="mb-5 mt-1 text-sm text-navy-500">Các thao tác làm thay đổi dữ liệu trong khu quản trị.</p>
    <div className="overflow-x-auto rounded-xl border bg-white"><table className="w-full text-sm"><thead className="bg-navy-50 text-left"><tr><th className="p-3">Thời gian</th><th>Người thực hiện</th><th>Thao tác</th><th>Đường dẫn</th><th>Kết quả</th><th>IP</th></tr></thead><tbody className="divide-y">{result.items.map(log => <tr key={log.id}><td className="p-3 whitespace-nowrap">{formatDate(log.createdAt)}</td><td>{log.actorEmail ?? "—"}</td><td className="font-mono">{log.method}</td><td className="max-w-sm truncate font-mono text-xs">{log.path}</td><td className={log.status < 400 ? "text-green-700" : "text-red-600"}>{log.status}</td><td>{log.ipAddress ?? "—"}</td></tr>)}</tbody></table></div>
  </div>;
}

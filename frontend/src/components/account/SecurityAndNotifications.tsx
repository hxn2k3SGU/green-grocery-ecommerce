"use client";
import { useRouter } from "next/navigation";
import { revokeOtherSessions, revokeSession, readNotification } from "@/lib/security";
import type { AuthSessionInfo, UserNotification } from "@/types";

export function SecurityAndNotifications({ token, sessions, notifications }: { token: string; sessions: AuthSessionInfo[]; notifications: UserNotification[] }) {
  const router=useRouter();
  async function revoke(id:string){if(!confirm("Thu hồi phiên đăng nhập này?"))return;await revokeSession(token,id);router.refresh()}
  async function others(){if(!confirm("Đăng xuất tất cả thiết bị khác?"))return;await revokeOtherSessions(token);router.refresh()}
  async function read(id:number){await readNotification(token,id);router.refresh()}
  return <div className="mt-6 grid gap-6 lg:grid-cols-2"><section className="rounded-xl border p-5"><div className="flex justify-between"><h2 className="font-semibold">Thiết bị đăng nhập</h2><button onClick={others} className="text-xs text-red-600 hover:underline">Đăng xuất thiết bị khác</button></div><div className="mt-3 space-y-2">{sessions.filter(s=>!s.revoked).map(s=><div key={s.id} className="rounded border p-3 text-sm"><div className="flex justify-between gap-2"><span className="font-medium">{s.current?"Thiết bị hiện tại":s.ipAddress??"Không rõ IP"}</span>{!s.current&&<button onClick={()=>revoke(s.id)} className="text-red-600">Thu hồi</button>}</div><p className="mt-1 truncate text-xs text-navy-500">{s.userAgent??"Không rõ trình duyệt"}</p></div>)}</div></section>
    <section className="rounded-xl border p-5"><h2 className="font-semibold">Thông báo</h2><div className="mt-3 space-y-2">{notifications.length===0?<p className="text-sm text-navy-500">Chưa có thông báo.</p>:notifications.map(n=><button key={n.id} onClick={()=>read(n.id)} className={`block w-full rounded border p-3 text-left ${n.read?"opacity-60":"bg-gold-50"}`}><strong className="text-sm">{n.title}</strong><p className="text-xs text-navy-600">{n.message}</p></button>)}</div></section></div>;
}

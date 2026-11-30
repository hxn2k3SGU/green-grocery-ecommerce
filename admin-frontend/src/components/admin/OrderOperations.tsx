"use client";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { issueInvoice, refundOrder, saveAdminShipment } from "@/lib/admin";
import type { Order, PaymentRefund, Shipment } from "@/types";

export function OrderOperations({ order, token, role, shipment, refunds }: {
  order: Order; token: string; role?: string; shipment: Shipment | null; refunds: PaymentRefund[];
}) {
  const router = useRouter(); const [busy,setBusy]=useState(false);
  const [carrier,setCarrier]=useState(shipment?.carrier ?? "GHN"); const [tracking,setTracking]=useState(shipment?.trackingCode ?? "");
  const [status,setStatus]=useState<Shipment["status"]>(shipment?.status ?? "CREATED");
  async function saveShipment(){setBusy(true);try{await saveAdminShipment(order.id,token,{carrier,trackingCode:tracking,status,shippingFee:order.shippingFee});router.refresh();}catch(e){window.alert(e instanceof Error?e.message:"Không thể lưu vận đơn");}finally{setBusy(false)}}
  async function refund(){if(!window.confirm("Gửi yêu cầu hoàn tiền tới VNPay?"))return;setBusy(true);try{const value=await refundOrder(order.id,token);window.alert(`${value.status}: ${value.message??""}`);router.refresh();}catch(e){window.alert(e instanceof Error?e.message:"Không thể hoàn tiền");}finally{setBusy(false)}}
  async function invoice(){setBusy(true);try{const value=await issueInvoice(order.id,token);window.alert(`Đã phát hành ${value.invoiceNumber}`);router.refresh();}catch(e){window.alert(e instanceof Error?e.message:"Không thể phát hành hóa đơn");}finally{setBusy(false)}}
  return <div className="mt-6 space-y-4 rounded-xl border border-navy-100 bg-white p-5"><h2 className="font-semibold text-navy-900">Vận chuyển, hóa đơn và hoàn tiền</h2>
    {order.channel === "ONLINE" && <div className="grid gap-2 sm:grid-cols-4"><input value={carrier} onChange={e=>setCarrier(e.target.value)} placeholder="Đơn vị vận chuyển" className="rounded border px-2 py-2 text-sm"/><input value={tracking} onChange={e=>setTracking(e.target.value)} placeholder="Mã vận đơn" className="rounded border px-2 py-2 text-sm"/><select value={status} onChange={e=>setStatus(e.target.value as Shipment["status"])} className="rounded border px-2 py-2 text-sm">{["CREATED","PICKED_UP","IN_TRANSIT","DELIVERED","FAILED","RETURNED"].map(s=><option key={s}>{s}</option>)}</select><button disabled={busy} onClick={saveShipment} className="rounded bg-navy-900 px-3 py-2 text-sm text-white">Lưu vận đơn</button></div>}
    <div className="flex flex-wrap gap-3">{order.status === "COMPLETED" && order.paymentStatus === "PAID" && <button disabled={busy} onClick={invoice} className="rounded border px-3 py-2 text-sm">Phát hành hóa đơn</button>}{role === "MANAGER" && order.paymentStatus === "REFUND_PENDING" && <button disabled={busy} onClick={refund} className="rounded bg-red-600 px-3 py-2 text-sm text-white">Hoàn tiền VNPay</button>}</div>
    {refunds.length>0&&<div className="text-sm"><strong>Lịch sử hoàn tiền</strong>{refunds.map(r=><p key={r.id} className="mt-1">{r.status} · {r.amount.toLocaleString("vi-VN")}đ · {r.message}</p>)}</div>}
  </div>;
}

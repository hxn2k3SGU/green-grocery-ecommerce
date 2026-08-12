"use client";
import { useRouter } from "next/navigation";
import { setReviewVisibility } from "@/lib/backoffice";
export function ReviewVisibilityButton({ token, id, visible }: { token:string; id:number; visible:boolean }) {
  const router=useRouter(); async function toggle(){try{await setReviewVisibility(token,id,!visible);router.refresh()}catch(e){alert(e instanceof Error?e.message:"Không thể cập nhật")}}
  return <button onClick={toggle} className={visible?"text-red-600 hover:underline":"text-green-700 hover:underline"}>{visible?"Ẩn":"Hiện"}</button>;
}

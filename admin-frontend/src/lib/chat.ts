import { apiFetch } from "@/lib/api";
import type { ChatMessageResult } from "@/types";

export function sendChatMessage(message: string): Promise<ChatMessageResult> {
  return apiFetch<ChatMessageResult>("/chat/message", {
    method: "POST",
    body: JSON.stringify({ message }),
  });
}

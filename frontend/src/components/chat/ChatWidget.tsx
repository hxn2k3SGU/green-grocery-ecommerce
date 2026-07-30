"use client";

import Link from "next/link";
import { FormEvent, useEffect, useId, useRef, useState } from "react";
import { Bot, MessageCircle, Send, Sparkles, X } from "lucide-react";
import { sendChatMessage } from "@/lib/chat";
import type { ProductSummary } from "@/types";
import ChatProductResult from "@/components/chat/ChatProductResult";
import { cn } from "@/lib/utils";

interface ChatMessage {
  id: string;
  role: "user" | "assistant";
  text: string;
  products?: ProductSummary[];
  totalMatches?: number;
  viewAllQuery?: string | null;
}

const GREETING: ChatMessage = {
  id: "greeting",
  role: "assistant",
  text: "Chào bạn! Mình là trợ lý mua sắm của Tạp Hóa Xanh 🛒. Bạn muốn tìm sản phẩm gì hôm nay?",
};

const SUGGESTIONS = ["Gợi ý dưới 100k", "Bánh kẹo giá rẻ", "Đồ uống dưới 50k", "Sản phẩm nổi bật"];

export default function ChatWidget() {
  const [isOpen, setIsOpen] = useState(false);
  const [messages, setMessages] = useState<ChatMessage[]>([GREETING]);
  const [input, setInput] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const scrollRef = useRef<HTMLDivElement>(null);
  const inputId = useId();

  useEffect(() => {
    scrollRef.current?.scrollTo({ top: scrollRef.current.scrollHeight, behavior: "smooth" });
  }, [messages, isLoading]);

  async function handleSend(text: string) {
    const trimmed = text.trim();
    if (!trimmed || isLoading) return;

    setMessages((prev) => [...prev, { id: crypto.randomUUID(), role: "user", text: trimmed }]);
    setInput("");
    setIsLoading(true);

    try {
      const result = await sendChatMessage(trimmed);
      setMessages((prev) => [
        ...prev,
        {
          id: crypto.randomUUID(),
          role: "assistant",
          text: result.reply,
          products: result.products,
          totalMatches: result.totalMatches,
          viewAllQuery: result.viewAllQuery,
        },
      ]);
    } catch {
      setMessages((prev) => [
        ...prev,
        {
          id: crypto.randomUUID(),
          role: "assistant",
          text: "Xin lỗi, mình đang gặp sự cố kết nối. Bạn thử lại sau nhé!",
        },
      ]);
    } finally {
      setIsLoading(false);
    }
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault();
    handleSend(input);
  }

  return (
    <div className="fixed bottom-5 right-5 z-50 flex flex-col items-end gap-3">
      {isOpen && (
        <div className="flex h-[560px] max-h-[70vh] w-[380px] max-w-[calc(100vw-2.5rem)] flex-col overflow-hidden rounded-2xl border border-navy-100 bg-white shadow-2xl">
          <div className="flex items-center justify-between bg-navy-900 px-4 py-3 text-white">
            <div className="flex items-center gap-2">
              <div className="flex h-8 w-8 items-center justify-center rounded-full bg-gold-500 text-navy-900">
                <Sparkles className="h-4 w-4" />
              </div>
              <div>
                <p className="text-sm font-semibold">Trợ lý mua sắm</p>
                <p className="text-xs text-navy-300">Luôn sẵn sàng hỗ trợ bạn</p>
              </div>
            </div>
            <button
              onClick={() => setIsOpen(false)}
              aria-label="Đóng chat"
              className="rounded-full p-1 text-navy-300 hover:bg-navy-800 hover:text-white"
            >
              <X className="h-5 w-5" />
            </button>
          </div>

          <div ref={scrollRef} className="flex-1 space-y-4 overflow-y-auto bg-navy-50/40 p-4">
            {messages.map((message) => (
              <div key={message.id}>
                {message.role === "user" ? (
                  <div className="flex justify-end">
                    <div className="max-w-[80%] rounded-2xl rounded-br-sm bg-navy-900 px-4 py-2 text-sm text-white">
                      {message.text}
                    </div>
                  </div>
                ) : (
                  <div className="flex items-start gap-2">
                    <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-gold-100 text-gold-700">
                      <Bot className="h-4 w-4" />
                    </div>
                    <div className="flex min-w-0 flex-1 flex-col gap-2">
                      <div className="max-w-[90%] rounded-2xl rounded-bl-sm border border-navy-100 bg-white px-4 py-2 text-sm text-navy-800">
                        {message.text}
                      </div>

                      {message.products && message.products.length > 0 && (
                        <div className="flex gap-2 overflow-x-auto pb-1">
                          {message.products.map((product) => (
                            <ChatProductResult key={product.id} product={product} />
                          ))}
                        </div>
                      )}

                      {message.viewAllQuery && (message.totalMatches ?? 0) > (message.products?.length ?? 0) && (
                        <Link
                          href={`/products?${message.viewAllQuery}`}
                          className="text-xs font-medium text-navy-600 hover:text-navy-900 hover:underline"
                        >
                          Xem tất cả {message.totalMatches} kết quả &rarr;
                        </Link>
                      )}

                      {message.id === "greeting" && (
                        <div className="flex flex-wrap gap-1.5">
                          {SUGGESTIONS.map((suggestion) => (
                            <button
                              key={suggestion}
                              onClick={() => handleSend(suggestion)}
                              className="rounded-full border border-navy-200 bg-white px-3 py-1 text-xs text-navy-700 hover:bg-navy-50"
                            >
                              {suggestion}
                            </button>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                )}
              </div>
            ))}

            {isLoading && (
              <div className="flex items-start gap-2">
                <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-gold-100 text-gold-700">
                  <Bot className="h-4 w-4" />
                </div>
                <div className="flex items-center gap-1 rounded-2xl rounded-bl-sm border border-navy-100 bg-white px-4 py-3">
                  {[0, 1, 2].map((i) => (
                    <span
                      key={i}
                      className="h-1.5 w-1.5 animate-bounce rounded-full bg-navy-300"
                      style={{ animationDelay: `${i * 0.15}s` }}
                    />
                  ))}
                </div>
              </div>
            )}
          </div>

          <form onSubmit={onSubmit} className="flex items-center gap-2 border-t border-navy-100 p-3">
            <label htmlFor={inputId} className="sr-only">
              Nhập tin nhắn
            </label>
            <input
              id={inputId}
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Gợi ý cho tôi sản phẩm dưới 200k..."
              className="flex-1 rounded-full border border-navy-200 px-4 py-2 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-400 focus:outline-none"
            />
            <button
              type="submit"
              disabled={isLoading || !input.trim()}
              aria-label="Gửi"
              className={cn(
                "flex h-9 w-9 shrink-0 items-center justify-center rounded-full transition-colors",
                isLoading || !input.trim() ? "bg-navy-100 text-navy-300" : "bg-gold-500 text-navy-900 hover:bg-gold-600"
              )}
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      )}

      <button
        onClick={() => setIsOpen((open) => !open)}
        aria-label={isOpen ? "Đóng trợ lý mua sắm" : "Mở trợ lý mua sắm"}
        className="flex h-14 w-14 items-center justify-center rounded-full bg-gold-500 text-navy-900 shadow-lg transition-transform hover:scale-105 hover:bg-gold-600"
      >
        {isOpen ? <X className="h-6 w-6" /> : <MessageCircle className="h-6 w-6" />}
      </button>
    </div>
  );
}

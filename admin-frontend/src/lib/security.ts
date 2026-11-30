import { apiFetch } from "@/lib/api";
import type { AuthSessionInfo, PageResponse, UserNotification } from "@/types";
export function getSessions(token: string): Promise<AuthSessionInfo[]> { return apiFetch<AuthSessionInfo[]>("/sessions", { token, cache: "no-store" }); }
export function revokeSession(token: string, id: string): Promise<void> { return apiFetch<void>(`/sessions/${id}`, { method: "DELETE", token }); }
export function revokeOtherSessions(token: string): Promise<void> { return apiFetch<void>("/sessions/others", { method: "DELETE", token }); }
export function getNotifications(token: string): Promise<PageResponse<UserNotification>> { return apiFetch<PageResponse<UserNotification>>("/notifications?page=0&size=20", { token, cache: "no-store" }); }
export function readNotification(token: string, id: number): Promise<UserNotification> { return apiFetch<UserNotification>(`/notifications/${id}/read`, { method: "PATCH", token }); }

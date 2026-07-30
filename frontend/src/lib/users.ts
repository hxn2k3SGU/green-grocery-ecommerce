import { apiFetch } from "@/lib/api";
import type { UserProfile } from "@/types";

export function getMyProfile(token: string): Promise<UserProfile> {
  return apiFetch<UserProfile>("/users/me", { token, cache: "no-store" });
}

export function updateMyProfile(
  payload: { fullName: string; phone?: string },
  token: string
): Promise<UserProfile> {
  return apiFetch<UserProfile>("/users/me", {
    method: "PUT",
    token,
    body: JSON.stringify({ fullName: payload.fullName, phone: payload.phone ?? "" }),
  });
}

export function changeMyPassword(
  payload: { currentPassword: string; newPassword: string },
  token: string
): Promise<void> {
  return apiFetch<void>("/users/me/password", {
    method: "PUT",
    token,
    body: JSON.stringify(payload),
  });
}

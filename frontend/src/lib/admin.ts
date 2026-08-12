import { apiFetch, buildQueryString } from "@/lib/api";
import type { AdminProduct, Category, DashboardStats, Order, OrderStatus, OrderStatusHistory, PageResponse, PaymentTransaction, ProductDetail, PaymentRefund, Shipment, Invoice } from "@/types";

const API_BASE = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api";

export interface ProductPayload {
  name: string;
  description?: string;
  price: number;
  salePrice?: number | null;
  /** Bỏ trống khi sửa = giữ nguyên giá vốn do phiếu nhập tính ra. */
  costPrice?: number | null;
  sku?: string;
  stockQuantity: number;
  unit: string;
  categoryId: number;
  thumbnailUrl?: string;
  images?: string[];
  isFeatured: boolean;
  isActive: boolean;
}

export interface CategoryPayload {
  name: string;
  description?: string;
  imageUrl?: string;
  parentId?: number | null;
  sortOrder?: number;
}

export function getDashboardStats(token: string): Promise<DashboardStats> {
  return apiFetch<DashboardStats>("/admin/dashboard", { token, cache: "no-store" });
}

// Products — endpoint quản trị trả về thêm giá vốn (AdminProduct)
export function getAdminProducts(token: string, q?: string, page = 0, size = 50): Promise<PageResponse<AdminProduct>> {
  const qs = buildQueryString({ q, page, size });
  return apiFetch<PageResponse<AdminProduct>>(`/admin/products${qs}`, { token, cache: "no-store" });
}

export function getAdminProductById(id: number | string, token: string): Promise<AdminProduct> {
  return apiFetch<AdminProduct>(`/admin/products/${id}`, { token, cache: "no-store" });
}

export function createProduct(payload: ProductPayload, token: string): Promise<ProductDetail> {
  return apiFetch<ProductDetail>("/products", { method: "POST", token, body: JSON.stringify(payload) });
}

export function updateProduct(id: number, payload: ProductPayload, token: string): Promise<ProductDetail> {
  return apiFetch<ProductDetail>(`/products/${id}`, { method: "PUT", token, body: JSON.stringify(payload) });
}

export function deleteProduct(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/products/${id}`, { method: "DELETE", token });
}

// Categories
export function createCategory(payload: CategoryPayload, token: string): Promise<Category> {
  return apiFetch<Category>("/categories", { method: "POST", token, body: JSON.stringify(payload) });
}

export function updateCategory(id: number, payload: CategoryPayload, token: string): Promise<Category> {
  return apiFetch<Category>(`/categories/${id}`, { method: "PUT", token, body: JSON.stringify(payload) });
}

export function deleteCategory(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/categories/${id}`, { method: "DELETE", token });
}

// Orders
export function getAdminOrders(
  token: string,
  status?: string,
  page = 0,
  size = 20,
  channel?: string
): Promise<PageResponse<Order>> {
  const qs = buildQueryString({ status, channel, page, size });
  return apiFetch<PageResponse<Order>>(`/admin/orders${qs}`, { token, cache: "no-store" });
}

export function getAdminOrderById(id: number | string, token: string): Promise<Order> {
  return apiFetch<Order>(`/admin/orders/${id}`, { token, cache: "no-store" });
}

export function getOrderPayments(id: number | string, token: string): Promise<PaymentTransaction[]> {
  return apiFetch<PaymentTransaction[]>(`/admin/orders/${id}/payments`, { token, cache: "no-store" });
}

export function getOrderStatusHistory(id: number | string, token: string): Promise<OrderStatusHistory[]> {
  return apiFetch<OrderStatusHistory[]>(`/admin/orders/${id}/history`, { token, cache: "no-store" });
}

export function updateOrderStatus(id: number, status: OrderStatus, token: string): Promise<Order> {
  return apiFetch<Order>(`/admin/orders/${id}/status`, { method: "PATCH", token, body: JSON.stringify({ status }) });
}
export function getOrderRefunds(id: number | string, token: string): Promise<PaymentRefund[]> {
  return apiFetch<PaymentRefund[]>(`/admin/orders/${id}/refunds`, { token, cache: "no-store" });
}
export function refundOrder(id: number, token: string): Promise<PaymentRefund> {
  return apiFetch<PaymentRefund>(`/admin/orders/${id}/refund`, { method: "POST", token });
}
export function getAdminShipment(id: number | string, token: string): Promise<Shipment> {
  return apiFetch<Shipment>(`/admin/orders/${id}/shipment`, { token, cache: "no-store" });
}
export function saveAdminShipment(id: number, token: string, payload: { carrier: string; trackingCode?: string; status: Shipment["status"]; shippingFee: number; estimatedDeliveryAt?: string; note?: string }): Promise<Shipment> {
  return apiFetch<Shipment>(`/admin/orders/${id}/shipment`, { method: "PUT", token, body: JSON.stringify(payload) });
}
export function issueInvoice(id: number, token: string): Promise<Invoice> {
  return apiFetch<Invoice>(`/admin/orders/${id}/invoice`, { method: "POST", token });
}

// Upload
export async function uploadImage(file: File, token: string): Promise<{ url: string }> {
  const formData = new FormData();
  formData.append("file", file);

  const res = await fetch(`${API_BASE}/admin/uploads`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: formData,
  });

  if (!res.ok) {
    const body = await res.json().catch(() => null);
    throw new Error(body?.message ?? "Tải ảnh lên thất bại");
  }

  return res.json();
}

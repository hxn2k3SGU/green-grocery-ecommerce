import { apiFetch, buildQueryString } from "@/lib/api";
import type {
  Employee,
  InventoryItem,
  InventorySummary,
  Order,
  PageResponse,
  PaymentMethod,
  PosProduct,
  PurchaseOrder,
  SalaryPayment,
  SalesStats,
  Supplier,
} from "@/types";

/**
 * Toàn bộ lời gọi API của khu quản trị mới (nhân viên + quản lý).
 *
 * <p>Gom vào một chỗ để sau này nếu tách khu quản trị thành ứng dụng riêng thì
 * chỉ cần bê file này đi, không phải lần theo từng component.
 */

// ---------------------------------------------------------------------------
// Tồn kho — cả hai vai trò
// ---------------------------------------------------------------------------

export function getInventory(
  token: string,
  params: { keyword?: string; lowStockOnly?: boolean; page?: number; size?: number } = {}
): Promise<PageResponse<InventoryItem>> {
  const qs = buildQueryString({
    keyword: params.keyword,
    lowStockOnly: params.lowStockOnly ? "true" : undefined,
    page: params.page ?? 0,
    size: params.size ?? 50,
  });
  return apiFetch<PageResponse<InventoryItem>>(`/admin/inventory${qs}`, { token, cache: "no-store" });
}

export function getInventorySummary(token: string): Promise<InventorySummary> {
  return apiFetch<InventorySummary>("/admin/inventory/summary", { token, cache: "no-store" });
}

// ---------------------------------------------------------------------------
// Bán hàng tại quầy — nhân viên
// ---------------------------------------------------------------------------

export function searchPosProducts(token: string, keyword?: string): Promise<PosProduct[]> {
  const qs = buildQueryString({ keyword });
  return apiFetch<PosProduct[]>(`/admin/pos/products${qs}`, { token, cache: "no-store" });
}

export interface PosSalePayload {
  items: { productId: number; quantity: number }[];
  paymentMethod: PaymentMethod;
  customerName?: string;
  customerPhone?: string;
  note?: string;
}

export interface PosSaleResult {
  order: Order;
  paymentUrl: string | null;
}

export function createPosSale(payload: PosSalePayload, token: string): Promise<PosSaleResult> {
  return apiFetch<PosSaleResult>("/admin/pos/sales", {
    method: "POST",
    token,
    body: JSON.stringify(payload),
  });
}

export function deleteOrder(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/admin/orders/${id}`, { method: "DELETE", token });
}

// ---------------------------------------------------------------------------
// Nhà cung cấp — quản lý
// ---------------------------------------------------------------------------

export interface SupplierPayload {
  name: string;
  contactPerson?: string;
  phone?: string;
  email?: string;
  address?: string;
  taxCode?: string;
  note?: string;
  isActive: boolean;
}

export function getSuppliers(
  token: string,
  keyword?: string,
  page = 0,
  size = 50
): Promise<PageResponse<Supplier>> {
  const qs = buildQueryString({ keyword, page, size });
  return apiFetch<PageResponse<Supplier>>(`/admin/suppliers${qs}`, { token, cache: "no-store" });
}

export function getActiveSuppliers(token: string): Promise<Supplier[]> {
  return apiFetch<Supplier[]>("/admin/suppliers/active", { token, cache: "no-store" });
}

export function getSupplierById(id: number | string, token: string): Promise<Supplier> {
  return apiFetch<Supplier>(`/admin/suppliers/${id}`, { token, cache: "no-store" });
}

export function createSupplier(payload: SupplierPayload, token: string): Promise<Supplier> {
  return apiFetch<Supplier>("/admin/suppliers", { method: "POST", token, body: JSON.stringify(payload) });
}

export function updateSupplier(id: number, payload: SupplierPayload, token: string): Promise<Supplier> {
  return apiFetch<Supplier>(`/admin/suppliers/${id}`, { method: "PUT", token, body: JSON.stringify(payload) });
}

export function deleteSupplier(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/admin/suppliers/${id}`, { method: "DELETE", token });
}

// ---------------------------------------------------------------------------
// Nhân viên — quản lý
// ---------------------------------------------------------------------------

export interface EmployeePayload {
  fullName: string;
  email: string;
  /** Bỏ trống khi sửa = giữ nguyên mật khẩu cũ. */
  password?: string;
  phone?: string;
  role: "STAFF" | "MANAGER";
  position: string;
  baseSalary: number;
  hiredAt?: string;
  status: "ACTIVE" | "INACTIVE";
  note?: string;
}

export function getEmployees(
  token: string,
  status?: string,
  page = 0,
  size = 50
): Promise<PageResponse<Employee>> {
  const qs = buildQueryString({ status, page, size });
  return apiFetch<PageResponse<Employee>>(`/admin/employees${qs}`, { token, cache: "no-store" });
}

export function getActiveEmployees(token: string): Promise<Employee[]> {
  return apiFetch<Employee[]>("/admin/employees/active", { token, cache: "no-store" });
}

export function getEmployeeById(id: number | string, token: string): Promise<Employee> {
  return apiFetch<Employee>(`/admin/employees/${id}`, { token, cache: "no-store" });
}

export function createEmployee(payload: EmployeePayload, token: string): Promise<Employee> {
  return apiFetch<Employee>("/admin/employees", { method: "POST", token, body: JSON.stringify(payload) });
}

export function updateEmployee(id: number, payload: EmployeePayload, token: string): Promise<Employee> {
  return apiFetch<Employee>(`/admin/employees/${id}`, { method: "PUT", token, body: JSON.stringify(payload) });
}

export function deleteEmployee(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/admin/employees/${id}`, { method: "DELETE", token });
}

// ---------------------------------------------------------------------------
// Bảng lương — quản lý
// ---------------------------------------------------------------------------

export interface SalaryPayload {
  employeeId: number;
  periodMonth: number;
  periodYear: number;
  bonus?: number;
  deduction?: number;
  note?: string;
}

export function getSalaries(
  token: string,
  params: { year?: number; month?: number; page?: number; size?: number } = {}
): Promise<PageResponse<SalaryPayment>> {
  const qs = buildQueryString({
    year: params.year,
    month: params.month,
    page: params.page ?? 0,
    size: params.size ?? 50,
  });
  return apiFetch<PageResponse<SalaryPayment>>(`/admin/salaries${qs}`, { token, cache: "no-store" });
}

export function createSalary(payload: SalaryPayload, token: string): Promise<SalaryPayment> {
  return apiFetch<SalaryPayment>("/admin/salaries", { method: "POST", token, body: JSON.stringify(payload) });
}

/** Lập bảng lương hàng loạt cho toàn bộ nhân viên đang làm việc của một tháng. */
export function generateSalaries(year: number, month: number, token: string): Promise<SalaryPayment[]> {
  const qs = buildQueryString({ year, month });
  return apiFetch<SalaryPayment[]>(`/admin/salaries/generate${qs}`, { method: "POST", token });
}

export function updateSalary(id: number, payload: SalaryPayload, token: string): Promise<SalaryPayment> {
  return apiFetch<SalaryPayment>(`/admin/salaries/${id}`, { method: "PUT", token, body: JSON.stringify(payload) });
}

export function paySalary(id: number, token: string): Promise<SalaryPayment> {
  return apiFetch<SalaryPayment>(`/admin/salaries/${id}/pay`, { method: "PATCH", token });
}

export function deleteSalary(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/admin/salaries/${id}`, { method: "DELETE", token });
}

// ---------------------------------------------------------------------------
// Phiếu nhập hàng — quản lý
// ---------------------------------------------------------------------------

export interface PurchasePayload {
  supplierId: number;
  note?: string;
  items: { productId: number; quantity: number; unitCost: number }[];
}

export function getPurchases(
  token: string,
  status?: string,
  page = 0,
  size = 20
): Promise<PageResponse<PurchaseOrder>> {
  const qs = buildQueryString({ status, page, size });
  return apiFetch<PageResponse<PurchaseOrder>>(`/admin/purchases${qs}`, { token, cache: "no-store" });
}

export function getPurchaseById(id: number | string, token: string): Promise<PurchaseOrder> {
  return apiFetch<PurchaseOrder>(`/admin/purchases/${id}`, { token, cache: "no-store" });
}

export function createPurchase(payload: PurchasePayload, token: string): Promise<PurchaseOrder> {
  return apiFetch<PurchaseOrder>("/admin/purchases", { method: "POST", token, body: JSON.stringify(payload) });
}

/** Nhận hàng vào kho — cộng tồn kho và cập nhật lại giá vốn. */
export function receivePurchase(id: number, token: string): Promise<PurchaseOrder> {
  return apiFetch<PurchaseOrder>(`/admin/purchases/${id}/receive`, { method: "PATCH", token });
}

export function cancelPurchase(id: number, token: string): Promise<PurchaseOrder> {
  return apiFetch<PurchaseOrder>(`/admin/purchases/${id}/cancel`, { method: "PATCH", token });
}

export function deletePurchase(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/admin/purchases/${id}`, { method: "DELETE", token });
}

// ---------------------------------------------------------------------------
// Thống kê — quản lý
// ---------------------------------------------------------------------------

export function getSalesStats(
  token: string,
  fromDate?: string,
  toDate?: string
): Promise<SalesStats> {
  const qs = buildQueryString({ fromDate, toDate });
  return apiFetch<SalesStats>(`/admin/stats${qs}`, { token, cache: "no-store" });
}

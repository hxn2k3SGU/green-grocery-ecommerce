export interface Category {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  imageUrl: string | null;
  parentId: number | null;
  sortOrder: number;
}

export interface ProductSummary {
  id: number;
  name: string;
  slug: string;
  price: number;
  salePrice: number | null;
  unit: string;
  thumbnailUrl: string | null;
  isFeatured: boolean;
  stockQuantity: number;
  categoryName: string;
  categorySlug: string;
  ratingAverage: number;
  reviewCount: number;
}

export interface ProductDetail {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  price: number;
  salePrice: number | null;
  sku: string | null;
  stockQuantity: number;
  unit: string;
  thumbnailUrl: string | null;
  images: string[];
  isFeatured: boolean;
  isActive: boolean;
  categoryId: number;
  categoryName: string;
  categorySlug: string;
  ratingAverage: number;
  reviewCount: number;
}

export interface ProductReview {
  id: number; productId: number; userName: string; rating: number;
  title: string | null; comment: string | null; verifiedPurchase: boolean;
  visible: boolean; createdAt: string; updatedAt: string;
}

/**
 * Sản phẩm nhìn từ khu quản trị: giống ProductDetail nhưng có thêm giá vốn.
 * Backend chỉ trả hai trường này ở /api/admin/products (vai trò QUẢN LÝ) —
 * endpoint công khai không kèm giá vốn để không lộ biên lợi nhuận.
 */
export interface AdminProduct extends ProductDetail {
  costPrice: number;
  /** Lãi gộp dự kiến trên một đơn vị, theo giá bán đang áp dụng. */
  expectedMargin: number;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  message: string;
  fieldErrors?: Record<string, string> | null;
}

export type OrderStatus = "PENDING" | "PROCESSING" | "SHIPPING" | "COMPLETED" | "CANCELLED";
export type PaymentMethod = "COD" | "VNPAY";
export type PaymentStatus = "UNPAID" | "PAID" | "FAILED" | "EXPIRED" | "REFUND_PENDING" | "REFUNDED";

export interface OrderItem {
  id: number;
  productId: number | null;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

/** ONLINE = khách đặt trên website, POS = nhân viên bán tại quầy. */
export type OrderChannel = "ONLINE" | "POS";

export interface Order {
  id: number;
  orderCode: string;
  channel: OrderChannel;
  status: OrderStatus;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentStatus;
  subtotal: number;
  couponCode: string | null;
  discountAmount: number;
  shippingFee: number;
  total: number;
  shippingName: string;
  shippingPhone: string;
  shippingAddress: string;
  note: string | null;
  cancelledAt: string | null;
  cancellationReason: string | null;
  cancellationSource: "CUSTOMER" | "STAFF" | "SYSTEM" | null;
  /** Nhân viên đã lập hoá đơn — null với đơn khách tự đặt. */
  createdByName: string | null;
  createdAt: string;
  items: OrderItem[];
}

export interface PaymentTransaction {
  id: number;
  provider: string;
  gatewayTransactionNo: string | null;
  amount: number;
  status: "SUCCESS" | "FAILED";
  responseCode: string | null;
  gatewayStatus: string | null;
  bankCode: string | null;
  cardType: string | null;
  paidAt: string | null;
  firstCallbackSource: "RETURN" | "IPN";
  lastCallbackSource: "RETURN" | "IPN";
  callbackCount: number;
  receivedAt: string;
  lastReceivedAt: string;
}

export interface OrderStatusHistory {
  id: number;
  fromStatus: OrderStatus | null;
  toStatus: OrderStatus;
  source: "CUSTOMER" | "STAFF" | "SYSTEM" | "PAYMENT";
  actorId: number | null;
  actorName: string | null;
  note: string | null;
  createdAt: string;
}

export type DiscountType = "PERCENT" | "FIXED";

export interface Coupon {
  id: number;
  code: string;
  description: string | null;
  discountType: DiscountType;
  discountValue: number;
  maxDiscountAmount: number | null;
  minOrderAmount: number;
  usageLimit: number | null;
  usedCount: number;
  perCustomerLimit: number | null;
  firstOrderOnly: boolean;
  categoryIds: number[];
  productIds: number[];
  startsAt: string | null;
  expiresAt: string | null;
  isActive: boolean;
  /** Máy chủ gộp sẵn mọi điều kiện: còn hiệu lực, chưa hết hạn, chưa hết lượt. */
  usable: boolean;
  createdAt: string;
}

/** Kết quả xem thử mã — chỉ để hiển thị, không dùng để tính tiền thật. */
export interface ValidatedCoupon {
  code: string;
  description: string | null;
  discountAmount: number;
  subtotalAfterDiscount: number;
}

/**
 * Vai trò tài khoản. Khu quản trị gồm hai vai trò tách bạch:
 *   STAFF   — nhân viên: bán hàng tại quầy, xem tồn kho, quản lý đơn hàng
 *   MANAGER — quản lý  : quản lý đơn hàng, nhân sự và lương, thống kê, nhà cung cấp,
 *                        phiếu nhập, sản phẩm, xem tồn kho
 * Nguồn sự thật của bảng phân quyền nằm ở backend (SecurityConfig).
 */
export type UserRole = "CUSTOMER" | "STAFF" | "MANAGER";

/** Các vai trò được phép vào khu quản trị. */
export const BACK_OFFICE_ROLES: UserRole[] = ["STAFF", "MANAGER"];

export function isBackOffice(role: string | undefined): boolean {
  return role === "STAFF" || role === "MANAGER";
}

/** Cách tài khoản được tạo: đăng ký bằng mật khẩu hay đăng nhập bằng Google. */
export type AuthProvider = "LOCAL" | "GOOGLE";

export interface AuthUser {
  id: number;
  fullName: string;
  email: string;
  phone: string | null;
  role: UserRole;
  provider: AuthProvider;
  mustChangePassword: boolean;
}

export interface AuthResponse {
  accessToken: string;
  user: AuthUser;
}

export interface UserProfile {
  id: number;
  fullName: string;
  email: string;
  phone: string | null;
  role: UserRole;
  provider: AuthProvider;
  mustChangePassword: boolean;
  avatarUrl: string | null;
  createdAt: string;
  totalOrders: number;
  totalSpent: number;
}

/** Phản hồi dạng thông báo đơn giản, ví dụ POST /auth/forgot-password. */
export interface MessageResponse {
  message: string;
}

export interface DashboardStats {
  totalProducts: number;
  totalCategories: number;
  totalOrders: number;
  pendingOrders: number;
  totalRevenue: number;
}

export interface ChatMessageResult {
  reply: string;
  products: ProductSummary[];
  totalMatches: number;
  viewAllQuery: string | null;
}

// ---------------------------------------------------------------------------
// Khu quản trị — nhân viên
// ---------------------------------------------------------------------------

export type StockLevel = "OUT_OF_STOCK" | "LOW" | "OK";

export interface InventoryItem {
  id: number;
  name: string;
  sku: string | null;
  unit: string;
  categoryName: string | null;
  stockQuantity: number;
  minStockQuantity: number;
  price: number;
  salePrice: number | null;
  /** Chỉ quản lý mới nhận được giá vốn; nhân viên nhận null. */
  costPrice: number | null;
  stockValue: number | null;
  stockLevel: StockLevel;
  isActive: boolean;
}

export interface InventorySummary {
  totalProducts: number;
  outOfStockCount: number;
  lowStockCount: number;
  totalQuantity: number;
  totalStockValue: number | null;
}

export type InventoryMovementType = "INITIAL" | "SALE_ONLINE" | "SALE_POS" | "PURCHASE" |
  "ORDER_CANCELLATION" | "ADJUSTMENT" | "STOCKTAKE";

export interface InventoryMovement {
  id: number; productId: number; productName: string; sku: string | null;
  movementType: InventoryMovementType; quantityDelta: number; stockBefore: number; stockAfter: number;
  referenceType: string | null; referenceCode: string | null; actorName: string | null;
  reason: string; createdAt: string;
}

export type StocktakeStatus = "DRAFT" | "COMPLETED" | "CANCELLED";
export interface Stocktake {
  id: number; code: string; status: StocktakeStatus; note: string | null;
  createdBy: string | null; completedBy: string | null; createdAt: string; completedAt: string | null;
  items: { productId: number; productName: string; sku: string | null; expectedQuantity: number; countedQuantity: number; variance: number }[];
}

export type ReturnStatus = "REQUESTED" | "APPROVED" | "REJECTED" | "COMPLETED";
export interface MerchandiseReturn {
  id: number; returnCode: string; orderId: number; orderCode: string; status: ReturnStatus;
  reason: string; customerNote: string | null; staffNote: string | null; refundAmount: number;
  items: { orderItemId: number; productName: string; quantity: number; refundAmount: number }[];
  requestedAt: string; reviewedAt: string | null; completedAt: string | null;
}
export interface Shipment {
  id: number; orderId: number; carrier: string; trackingCode: string | null;
  status: "CREATED" | "PICKED_UP" | "IN_TRANSIT" | "DELIVERED" | "FAILED" | "RETURNED";
  shippingFee: number; estimatedDeliveryAt: string | null; pickedUpAt: string | null;
  deliveredAt: string | null; note: string | null; updatedAt: string;
}
export interface Invoice {
  id: number; invoiceNumber: string; orderId: number; orderCode: string; subtotal: number;
  discountAmount: number; shippingFee: number; taxAmount: number; totalAmount: number;
  buyerName: string; buyerPhone: string; buyerAddress: string; issuedAt: string;
}
export interface PaymentRefund {
  id: number; orderId: number; requestId: string; gatewayTransactionNo: string; amount: number;
  status: "REQUESTED" | "SUCCESS" | "FAILED"; responseCode: string | null; message: string | null;
  requestedBy: string | null; requestedAt: string; completedAt: string | null;
}
export interface AdminAuditLog {
  id: number; actorId: number | null; actorEmail: string | null; method: string;
  path: string; status: number; ipAddress: string | null; createdAt: string;
}
export interface AuthSessionInfo {
  id: string; ipAddress: string | null; userAgent: string | null; createdAt: string;
  lastSeenAt: string; expiresAt: string; current: boolean; revoked: boolean;
}
export interface UserNotification {
  id: number; type: string; title: string; message: string; actionUrl: string | null;
  read: boolean; createdAt: string; readAt: string | null;
}

/** Sản phẩm trên màn hình bán hàng — cố tình không có giá vốn. */
export interface PosProduct {
  id: number;
  name: string;
  sku: string | null;
  unit: string;
  price: number;
  stockQuantity: number;
  thumbnailUrl: string | null;
}

// ---------------------------------------------------------------------------
// Khu quản trị — quản lý
// ---------------------------------------------------------------------------

export type EmployeeStatus = "ACTIVE" | "INACTIVE";

export interface Employee {
  id: number;
  employeeCode: string;
  userId: number;
  fullName: string;
  email: string;
  phone: string | null;
  role: "STAFF" | "MANAGER";
  position: string;
  baseSalary: number;
  hiredAt: string;
  status: EmployeeStatus;
  note: string | null;
  createdAt: string;
}

export type SalaryStatus = "PENDING" | "PAID";

export interface SalaryPayment {
  id: number;
  employeeId: number;
  employeeCode: string;
  employeeName: string;
  position: string;
  periodMonth: number;
  periodYear: number;
  baseSalary: number;
  bonus: number;
  deduction: number;
  netAmount: number;
  status: SalaryStatus;
  paidAt: string | null;
  note: string | null;
}

export interface Supplier {
  id: number;
  name: string;
  contactPerson: string | null;
  phone: string | null;
  email: string | null;
  address: string | null;
  taxCode: string | null;
  note: string | null;
  isActive: boolean;
  createdAt: string;
}

export type PurchaseStatus = "DRAFT" | "RECEIVED" | "CANCELLED";

export interface PurchaseOrderItem {
  id: number;
  productId: number | null;
  productName: string;
  quantity: number;
  unitCost: number;
  lineTotal: number;
}

export interface PurchaseOrder {
  id: number;
  code: string;
  supplierId: number;
  supplierName: string;
  status: PurchaseStatus;
  totalAmount: number;
  note: string | null;
  createdByName: string | null;
  receivedAt: string | null;
  createdAt: string;
  items: PurchaseOrderItem[];
}

export interface SalesStats {
  fromDate: string;
  toDate: string;

  revenue: number;
  cogs: number;
  grossProfit: number;
  salaryCost: number;
  netProfit: number;
  /** Tiền hàng đã nhập trong kỳ — thông tin dòng tiền, không trừ vào lợi nhuận. */
  purchaseCost: number;

  discountTotal: number;
  orderCount: number;
  unitCount: number;
  averageOrderValue: number;
  grossMarginPercent: number;

  daily: { date: string; revenue: number; cogs: number; profit: number; orderCount: number }[];
  byChannel: { channel: OrderChannel; orderCount: number; revenue: number }[];
  topProducts: { productName: string; quantity: number; revenue: number; profit: number }[];
}

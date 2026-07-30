import { z } from "zod";

export const checkoutSchema = z.object({
  shippingName: z.string().min(2, "Vui lòng nhập họ tên người nhận").max(150),
  shippingPhone: z
    .string()
    .min(1, "Vui lòng nhập số điện thoại")
    .regex(/^(0|\+84)[0-9]{9,10}$/, "Số điện thoại không hợp lệ"),
  shippingAddress: z.string().min(5, "Vui lòng nhập địa chỉ giao hàng đầy đủ").max(500),
  note: z.string().max(500).optional(),
  paymentMethod: z.enum(["COD", "VNPAY"]),
});

export type CheckoutFormValues = z.infer<typeof checkoutSchema>;

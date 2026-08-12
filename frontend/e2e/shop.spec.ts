import { test, expect } from "@playwright/test";

test("trang chủ và danh sách sản phẩm tải được dữ liệu", async ({ page }) => {
  await page.goto("/");
  await expect(page).toHaveTitle(/Tạp Hóa|Tạp hoá|Tạp Hóa Xanh/i);
  await page.goto("/products?q=gao");
  await expect(page.locator("body")).toContainText(/Sản phẩm|sản phẩm|Tìm kiếm/i);
});

test("khách có thể đăng ký và được đăng nhập", async ({ page }) => {
  const suffix = `${Date.now()}-${Math.floor(Math.random() * 10000)}`;
  await page.goto("/register");
  await page.locator('input[name="fullName"]').fill("Khách E2E");
  await page.locator('input[name="email"]').fill(`e2e-${suffix}@example.com`);
  await page.locator('input[name="phone"]').fill("0901234567");
  await page.locator('input[name="password"]').fill("E2ePassword123!");
  await page.locator('input[name="confirmPassword"]').fill("E2ePassword123!");
  await page.locator('button[type="submit"]').click();
  await expect(page).toHaveURL(/\/$/, { timeout: 20_000 });
});

test("API công khai phản hồi qua giao diện sản phẩm", async ({ request }) => {
  const response = await request.get("http://localhost:8080/api/products?page=0&size=1");
  expect(response.ok()).toBeTruthy();
  const body = await response.json();
  expect(Array.isArray(body.items)).toBeTruthy();
});

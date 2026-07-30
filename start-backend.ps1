# ===========================================================================
# Khởi động backend Spring Boot, tự nạp cấu hình từ backend\.env
#
# Cách dùng:  .\start-backend.ps1
#
# Vì sao cần script này: Spring Boot KHÔNG tự đọc file .env như Next.js.
# Không có script, bạn phải gõ tay từng dòng $env:... mỗi lần mở PowerShell mới.
# ===========================================================================

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $root "backend\.env"

if (-not (Test-Path $envFile)) {
    Write-Host "Khong tim thay backend\.env" -ForegroundColor Red
    Write-Host "Hay tao file do (xem backend\.env.example) roi chay lai." -ForegroundColor Yellow
    exit 1
}

# --- Nạp từng dòng KEY=VALUE, bỏ qua dòng trống và dòng chú thích ---
# Cảnh báo khoá trùng: dòng sau đè dòng trước, rất dễ tưởng đã bật mà thực ra đang tắt.
$loaded = 0
$seen = @{}
$duplicates = @()

foreach ($line in Get-Content $envFile -Encoding UTF8) {
    $trimmed = $line.Trim()
    if ($trimmed -eq "" -or $trimmed.StartsWith("#")) { continue }

    $idx = $trimmed.IndexOf("=")
    if ($idx -lt 1) { continue }

    $key = $trimmed.Substring(0, $idx).Trim()
    $value = $trimmed.Substring($idx + 1).Trim()

    if ($seen.ContainsKey($key)) { $duplicates += $key }
    $seen[$key] = $true

    # Bỏ dấu nháy bao quanh nếu có
    if ($value.StartsWith('"') -and $value.EndsWith('"') -and $value.Length -ge 2) {
        $value = $value.Substring(1, $value.Length - 2)
    }

    Set-Item -Path "Env:$key" -Value $value
    $loaded++
}

Write-Host "Da nap $loaded bien moi truong tu backend\.env" -ForegroundColor Green

if ($duplicates.Count -gt 0) {
    $list = ($duplicates | Select-Object -Unique) -join ", "
    Write-Host "  [!] CANH BAO: cac bien bi khai NHIEU LAN: $list" -ForegroundColor Red
    Write-Host "      Dong ben duoi de len dong ben tren. Hay xoa bot dong trung." -ForegroundColor Red
}

# --- Báo trạng thái các tính năng cần cấu hình ---
if ([string]::IsNullOrWhiteSpace($env:TAPHOA_GOOGLE_CLIENT_ID)) {
    Write-Host "  [ ] Dang nhap Google : CHUA cau hinh (TAPHOA_GOOGLE_CLIENT_ID trong)" -ForegroundColor DarkYellow
} else {
    Write-Host "  [x] Dang nhap Google : da co Client ID" -ForegroundColor Green
}

if ($env:TAPHOA_MAIL_ENABLED -eq "true") {
    if ([string]::IsNullOrWhiteSpace($env:TAPHOA_MAIL_USERNAME)) {
        Write-Host "  [!] Gui email        : BAT nhung THIEU TAPHOA_MAIL_USERNAME" -ForegroundColor Red
    } else {
        Write-Host "  [x] Gui email        : gui that qua $($env:TAPHOA_MAIL_USERNAME)" -ForegroundColor Green
    }
} else {
    Write-Host "  [ ] Gui email        : TAT - mat khau tam se in ra console ben duoi" -ForegroundColor DarkYellow
}

if ([string]::IsNullOrWhiteSpace($env:TAPHOA_VNPAY_TMN_CODE) -or
    [string]::IsNullOrWhiteSpace($env:TAPHOA_VNPAY_HASH_SECRET)) {
    Write-Host "  [ ] Thanh toan VNPay : CHUA cau hinh day du TMN_CODE / HASH_SECRET" -ForegroundColor DarkYellow
} else {
    Write-Host "  [x] Thanh toan VNPay : ma $($env:TAPHOA_VNPAY_TMN_CODE)" -ForegroundColor Green
}

Write-Host ""
Write-Host "Dang khoi dong backend tren http://localhost:8080 ..." -ForegroundColor Cyan
Write-Host ""

Set-Location (Join-Path $root "backend")
& .\mvnw.cmd spring-boot:run

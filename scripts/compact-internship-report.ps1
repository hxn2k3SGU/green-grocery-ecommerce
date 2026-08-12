param(
    [string]$Source = "docs\BAO_CAO_THUC_TAP_8_TUAN.md",
    [string]$Output = "docs\BAO_CAO_THUC_TAP_8_TUAN_RUT_GON.md"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$sourcePath = [IO.Path]::GetFullPath((Join-Path $root $Source))
$outputPath = [IO.Path]::GetFullPath((Join-Path $root $Output))
$lines = [IO.File]::ReadAllLines($sourcePath, [Text.Encoding]::UTF8)

# Khoảng dòng (đánh số từ 1) được bỏ vì trùng ý, quá chi tiết hoặc thuộc phụ lục vận hành.
$excluded = @(
    @(118, 129),   # Abstract trùng nội dung tóm tắt tiếng Việt
    @(282, 294),   # Bảng tiêu chí nghiệm thu chi tiết
    @(416, 455),   # Bảo mật/công cụ/lý do chọn công nghệ đã thể hiện ở các chương sau
    @(500, 516),   # Ma trận phân quyền chi tiết
    @(536, 591),   # Đặc tả use case dạng bảng; giữ các luồng và sơ đồ ngay sau đó
    @(699, 729),   # Từ điển dữ liệu, index và constraint chi tiết
    @(760, 812),   # Danh sách endpoint/request-response chi tiết
    @(922, 935),   # Coupon là chức năng phụ
    @(1029, 1070), # Trả hàng, đánh giá, nhân sự, audit và báo cáo nâng cao
    @(1071, 1108), # Dữ liệu mẫu, cấu hình và quy trình bàn giao
    @(1149, 1215), # Bảng test case chi tiết; giữ kết quả và đánh giá
    @(1259, 1279), # Đối chiếu/hạn chế kiểm thử lặp với kết luận
    @(1329, 1353), # Hướng phát triển dài; giữ kinh nghiệm và hạn chế
    @(1362, 1524), # Nhật ký từng ngày/tuần quá dài
    @(1545, 1779)  # Toàn bộ phụ lục vận hành và checklist
)

$result = New-Object System.Collections.Generic.List[string]
for ($i = 1; $i -le $lines.Length; $i++) {
    $skip = $false
    foreach ($range in $excluded) {
        if ($i -ge $range[0] -and $i -le $range[1]) { $skip = $true; break }
    }
    if (-not $skip) { $result.Add($lines[$i - 1]) }
}

# Thêm nhật ký cô đọng và kết luận phát triển để vẫn đáp ứng cấu trúc báo cáo thực tập.
$insertAt = $result.FindLastIndex({ param($line) $line -like "# T*" })
if ($insertAt -ge 0) {
    $summary = @(
        "# NHAT KY THUC TAP TOM TAT",
        "",
        "| Tuan | Noi dung chinh | Ket qua |",
        "|---|---|---|",
        "| 1 | Khao sat yeu cau, thiet ke kien truc va co so du lieu | Hoan thanh pham vi, ERD va ke hoach |",
        "| 2 | Xay dung xac thuc, JWT va phan quyen | Hoan thanh dang nhap va bao ve endpoint |",
        "| 3 | Phat trien danh muc, san pham va tim kiem | Hoan thanh API va giao dien san pham |",
        "| 4 | Phat trien gio hang va dat hang | Hoan thanh luong mua hang COD |",
        "| 5 | Tich hop VNPay va quan ly trang thai don | Hoan thanh create URL, return va IPN |",
        "| 6 | Xay dung nhap hang va quan ly ton kho | Hoan thanh phieu nhap va lich su kho |",
        "| 7 | Hoan thien tra hang, danh gia va thong ke | Hoan thanh cac chuc nang ho tro |",
        "| 8 | Kiem thu, sua loi va ban giao | Hoan thanh build va tai lieu |",
        "",
        "## Huong phat trien",
        "",
        "He thong co the tiep tuc mo rong theo huong trien khai cloud, bo sung quan sat he thong, toi uu truy van bao cao, tang do phu kiem thu tu dong va hoan thien quy trinh hoan tien truc tuyen.",
        "",
        "---",
        ""
    )
    for ($j = $summary.Count - 1; $j -ge 0; $j--) { $result.Insert($insertAt, $summary[$j]) }
}

[IO.File]::WriteAllLines($outputPath, $result, [Text.UTF8Encoding]::new($false))
Write-Output $outputPath

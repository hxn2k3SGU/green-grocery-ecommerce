param(
    [string]$Output = "docs\figures\database-relationships.svg"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$outputPath = [IO.Path]::GetFullPath((Join-Path $root $Output))

$groups = @(
    @{ Name = "TÀI KHOẢN & NHÂN SỰ"; Color = "#eaf6ee"; Tables = @(
        @{ N="users"; F=@() },
        @{ N="auth_sessions"; F=@("user_id → users (N:1)") },
        @{ N="employees"; F=@("user_id → users (1:1)") },
        @{ N="salary_payments"; F=@("employee_id → employees (N:1)") },
        @{ N="notifications"; F=@("user_id → users (N:1)") },
        @{ N="admin_audit_logs"; F=@("actor_id → users (N:1)") }
    )},
    @{ Name = "SẢN PHẨM & KHUYẾN MÃI"; Color = "#edf4fb"; Tables = @(
        @{ N="categories"; F=@("parent_id → categories (N:1)") },
        @{ N="products"; F=@("category_id → categories (N:1)") },
        @{ N="product_images"; F=@("product_id → products (N:1)") },
        @{ N="product_reviews"; F=@("order_id → orders (N:1)","product_id → products (N:1)","user_id → users (N:1)") },
        @{ N="coupons"; F=@() },
        @{ N="coupon_categories"; F=@("category_id → categories (N:1)","coupon_id → coupons (N:1)") },
        @{ N="coupon_products"; F=@("coupon_id → coupons (N:1)","product_id → products (N:1)") },
        @{ N="coupon_usages"; F=@("coupon_id → coupons (N:1)","user_id → users (N:1)") }
    )},
    @{ Name = "BÁN HÀNG"; Color = "#fff4e5"; Tables = @(
        @{ N="orders"; F=@("coupon_id → coupons (N:1)","created_by_id → users (N:1)","user_id → users (N:1)") },
        @{ N="order_items"; F=@("order_id → orders (N:1)","product_id → products (N:1)") },
        @{ N="order_status_history"; F=@("actor_id → users (N:1)","order_id → orders (N:1)") },
        @{ N="order_shipments"; F=@("order_id → orders (1:1)","updated_by → users (N:1)") },
        @{ N="invoices"; F=@("order_id → orders (1:1)") }
    )},
    @{ Name = "THANH TOÁN & HẬU MÃI"; Color = "#fdeef0"; Tables = @(
        @{ N="payment_transactions"; F=@("order_id → orders (N:1)") },
        @{ N="payment_refunds"; F=@("order_id → orders (N:1)","requested_by → users (N:1)") },
        @{ N="merchandise_returns"; F=@("order_id → orders (N:1)","reviewed_by → users (N:1)") },
        @{ N="merchandise_return_items"; F=@("order_item_id → order_items (N:1)","return_id → merchandise_returns (N:1)") }
    )},
    @{ Name = "KHO & MUA HÀNG"; Color = "#f3edfb"; Tables = @(
        @{ N="inventory_movements"; F=@("actor_id → users (N:1)","product_id → products (N:1)") },
        @{ N="suppliers"; F=@() },
        @{ N="purchase_orders"; F=@("created_by_id → users (N:1)","supplier_id → suppliers (N:1)") },
        @{ N="purchase_order_items"; F=@("product_id → products (N:1)","purchase_order_id → purchase_orders (N:1)") },
        @{ N="stocktakes"; F=@("completed_by → users (N:1)","created_by → users (N:1)") },
        @{ N="stocktake_items"; F=@("product_id → products (N:1)","stocktake_id → stocktakes (N:1)") }
    )}
)

function Escape([string]$value) {
    return [Security.SecurityElement]::Escape($value)
}

$positions = @{}
$columnWidth = 470
$boxWidth = 410
$rowHeight = 158
$startX = 40
$startY = 150

for ($g = 0; $g -lt $groups.Count; $g++) {
    for ($r = 0; $r -lt $groups[$g].Tables.Count; $r++) {
        $positions[$groups[$g].Tables[$r].N] = @{
            X = $startX + ($g * $columnWidth)
            Y = $startY + ($r * $rowHeight)
        }
    }
}

$svg = [Text.StringBuilder]::new()
[void]$svg.AppendLine('<svg xmlns="http://www.w3.org/2000/svg" width="2400" height="1510" viewBox="0 0 2400 1510">')
[void]$svg.AppendLine('<defs><marker id="arrow" markerWidth="8" markerHeight="8" refX="7" refY="3" orient="auto"><path d="M0,0 L0,6 L7,3z" fill="#52705d"/></marker><style>.title{font:700 34px Arial;fill:#173a29}.group{font:700 19px Arial;fill:#173a29}.name{font:700 17px Consolas;fill:#173a29}.field{font:14px Consolas;fill:#263b30}.box{stroke:#47775a;stroke-width:2;rx:10}.edge{stroke:#52705d;stroke-width:1.8;opacity:.38;fill:none;marker-end:url(#arrow)}</style></defs>')
[void]$svg.AppendLine('<rect width="2400" height="1510" fill="#fcfdfc"/>')
[void]$svg.AppendLine('<text x="1200" y="48" text-anchor="middle" class="title">ERD TẠP HÓA XANH — 29 BẢNG, 44 KHÓA NGOẠI</text>')
[void]$svg.AppendLine('<text x="1200" y="82" text-anchor="middle" class="field">Mỗi bảng dùng PK id; mũi tên đi từ bảng chứa FK (N) đến bảng được tham chiếu (1). Quan hệ 1:1 được ghi trực tiếp trong ô.</text>')

for ($g = 0; $g -lt $groups.Count; $g++) {
    $gx = $startX + ($g * $columnWidth) - 15
    [void]$svg.AppendLine(('<rect x="{0}" y="104" width="440" height="1340" rx="18" fill="{1}" stroke="#b6c9bc"/>' -f $gx, $groups[$g].Color))
    [void]$svg.AppendLine(('<text x="{0}" y="132" text-anchor="middle" class="group">{1}</text>' -f ($gx + 220), (Escape $groups[$g].Name)))
}

# Vẽ quan hệ trước để các hộp thực thể che phần đường đi qua nội dung.
foreach ($group in $groups) {
    foreach ($table in $group.Tables) {
        $from = $positions[$table.N]
        foreach ($fk in $table.F) {
            if ($fk -notmatch '→\s*([a-z_]+)') { continue }
            $targetName = $Matches[1]
            $to = $positions[$targetName]
            if ($null -eq $to) { continue }
            $x1 = $from.X + ($boxWidth / 2)
            $y1 = $from.Y + 62
            $x2 = $to.X + ($boxWidth / 2)
            $y2 = $to.Y + 62
            $midY = [Math]::Round(($y1 + $y2) / 2)
            [void]$svg.AppendLine(('<path d="M{0} {1} V{2} H{3} V{4}" class="edge"/>' -f $x1, $y1, $midY, $x2, $y2))
        }
    }
}

foreach ($group in $groups) {
    foreach ($table in $group.Tables) {
        $p = $positions[$table.N]
        $height = 68 + ([Math]::Max(1, $table.F.Count) * 20)
        [void]$svg.AppendLine(('<rect x="{0}" y="{1}" width="{2}" height="{3}" class="box" fill="#ffffff"/>' -f $p.X, $p.Y, $boxWidth, $height))
        [void]$svg.AppendLine(('<text x="{0}" y="{1}" class="name">{2}</text>' -f ($p.X + 14), ($p.Y + 25), (Escape $table.N)))
        [void]$svg.AppendLine(('<text x="{0}" y="{1}" class="field">PK  id</text>' -f ($p.X + 14), ($p.Y + 48)))
        if ($table.F.Count -eq 0) {
            [void]$svg.AppendLine(('<text x="{0}" y="{1}" class="field">FK  —</text>' -f ($p.X + 14), ($p.Y + 70)))
        } else {
            for ($i = 0; $i -lt $table.F.Count; $i++) {
                $prefix = if ($i -eq 0) { "FK  " } else { "    " }
                [void]$svg.AppendLine(('<text x="{0}" y="{1}" class="field">{2}</text>' -f ($p.X + 14), ($p.Y + 70 + ($i * 20)), (Escape ($prefix + $table.F[$i]))))
            }
        }
    }
}

[void]$svg.AppendLine('<text x="1200" y="1480" text-anchor="middle" class="field">Nguồn đối chiếu: backend/src/main/resources/db/migration/V1__schema.sql</text>')
[void]$svg.AppendLine('</svg>')

[IO.Directory]::CreateDirectory((Split-Path -Parent $outputPath)) | Out-Null
[IO.File]::WriteAllText($outputPath, $svg.ToString(), [Text.UTF8Encoding]::new($false))
Write-Output $outputPath

function Write-ErdPage {
    param(
        [int[]]$GroupIndexes,
        [string]$Title,
        [string]$FileName
    )

    $selected = @($GroupIndexes | ForEach-Object { $groups[$_] })
    $pageColumnWidth = 520
    $pageBoxWidth = 470
    $pageRowHeight = 150
    $pageStartX = 45
    $pageStartY = 145
    $maxRows = ($selected | ForEach-Object { $_.Tables.Count } | Measure-Object -Maximum).Maximum
    $pageWidth = 80 + ($selected.Count * $pageColumnWidth)
    $pageHeight = 220 + ($maxRows * $pageRowHeight)
    $pagePositions = @{}

    for ($g = 0; $g -lt $selected.Count; $g++) {
        for ($r = 0; $r -lt $selected[$g].Tables.Count; $r++) {
            $pagePositions[$selected[$g].Tables[$r].N] = @{
                X = $pageStartX + ($g * $pageColumnWidth)
                Y = $pageStartY + ($r * $pageRowHeight)
            }
        }
    }

    $page = [Text.StringBuilder]::new()
    [void]$page.AppendLine(('<svg xmlns="http://www.w3.org/2000/svg" width="{0}" height="{1}" viewBox="0 0 {0} {1}">' -f $pageWidth, $pageHeight))
    [void]$page.AppendLine('<defs><marker id="arrow" markerWidth="8" markerHeight="8" refX="7" refY="3" orient="auto"><path d="M0,0 L0,6 L7,3z" fill="#52705d"/></marker><style>.title{font:700 29px Arial;fill:#173a29}.group{font:700 19px Arial;fill:#173a29}.name{font:700 18px Consolas;fill:#173a29}.field{font:16px Consolas;fill:#263b30}.box{stroke:#47775a;stroke-width:2;rx:10}.edge{stroke:#52705d;stroke-width:1.8;opacity:.42;fill:none;marker-end:url(#arrow)}</style></defs>')
    [void]$page.AppendLine(('<rect width="{0}" height="{1}" fill="#fcfdfc"/>' -f $pageWidth, $pageHeight))
    [void]$page.AppendLine(('<text x="{0}" y="42" text-anchor="middle" class="title">{1}</text>' -f ($pageWidth / 2), (Escape $Title)))
    [void]$page.AppendLine(('<text x="{0}" y="74" text-anchor="middle" class="field">PK: khóa chính; FK: khóa ngoại; mũi tên N → 1. Quan hệ 1:1 được ghi trong ô.</text>' -f ($pageWidth / 2)))

    for ($g = 0; $g -lt $selected.Count; $g++) {
        $gx = $pageStartX + ($g * $pageColumnWidth) - 15
        [void]$page.AppendLine(('<rect x="{0}" y="102" width="500" height="{1}" rx="18" fill="{2}" stroke="#b6c9bc"/>' -f $gx, ($pageHeight - 145), $selected[$g].Color))
        [void]$page.AppendLine(('<text x="{0}" y="130" text-anchor="middle" class="group">{1}</text>' -f ($gx + 250), (Escape $selected[$g].Name)))
    }

    foreach ($group in $selected) {
        foreach ($table in $group.Tables) {
            $from = $pagePositions[$table.N]
            foreach ($fk in $table.F) {
                if ($fk -notmatch '→\s*([a-z_]+)') { continue }
                $target = $pagePositions[$Matches[1]]
                if ($null -eq $target) { continue }
                $x1 = $from.X + ($pageBoxWidth / 2)
                $y1 = $from.Y + 57
                $x2 = $target.X + ($pageBoxWidth / 2)
                $y2 = $target.Y + 57
                $midY = [Math]::Round(($y1 + $y2) / 2)
                [void]$page.AppendLine(('<path d="M{0} {1} V{2} H{3} V{4}" class="edge"/>' -f $x1, $y1, $midY, $x2, $y2))
            }
        }
    }

    foreach ($group in $selected) {
        foreach ($table in $group.Tables) {
            $p = $pagePositions[$table.N]
            $height = 68 + ([Math]::Max(1, $table.F.Count) * 21)
            [void]$page.AppendLine(('<rect x="{0}" y="{1}" width="{2}" height="{3}" class="box" fill="#ffffff"/>' -f $p.X, $p.Y, $pageBoxWidth, $height))
            [void]$page.AppendLine(('<text x="{0}" y="{1}" class="name">{2}</text>' -f ($p.X + 14), ($p.Y + 25), (Escape $table.N)))
            [void]$page.AppendLine(('<text x="{0}" y="{1}" class="field">PK  id</text>' -f ($p.X + 14), ($p.Y + 49)))
            if ($table.F.Count -eq 0) {
                [void]$page.AppendLine(('<text x="{0}" y="{1}" class="field">FK  —</text>' -f ($p.X + 14), ($p.Y + 72)))
            } else {
                for ($i = 0; $i -lt $table.F.Count; $i++) {
                    $prefix = if ($i -eq 0) { "FK  " } else { "    " }
                    [void]$page.AppendLine(('<text x="{0}" y="{1}" class="field">{2}</text>' -f ($p.X + 14), ($p.Y + 72 + ($i * 21)), (Escape ($prefix + $table.F[$i]))))
                }
            }
        }
    }

    [void]$page.AppendLine(('<text x="{0}" y="{1}" text-anchor="middle" class="field">Nguồn: V1__schema.sql</text>' -f ($pageWidth / 2), ($pageHeight - 18)))
    [void]$page.AppendLine('</svg>')
    $pagePath = Join-Path (Split-Path -Parent $outputPath) $FileName
    [IO.File]::WriteAllText($pagePath, $page.ToString(), [Text.UTF8Encoding]::new($false))
    Write-Output $pagePath
}

Write-ErdPage -GroupIndexes @(0, 2) -Title "ERD 1/3 — TÀI KHOẢN, NHÂN SỰ VÀ BÁN HÀNG" -FileName "database-erd-1.svg"
Write-ErdPage -GroupIndexes @(1, 3) -Title "ERD 2/3 — SẢN PHẨM, KHUYẾN MÃI, THANH TOÁN VÀ HẬU MÃI" -FileName "database-erd-2.svg"
Write-ErdPage -GroupIndexes @(4) -Title "ERD 3/3 — KHO VÀ MUA HÀNG" -FileName "database-erd-3.svg"

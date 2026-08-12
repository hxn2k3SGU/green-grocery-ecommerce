param(
    [string]$Source = "docs\BAO_CAO_THUC_TAP_8_TUAN.md",
    [string]$Output = "docs\BAO_CAO_THUC_TAP_8_TUAN.docx",
    [string]$PdfOutput = ""
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$sourcePath = [IO.Path]::GetFullPath((Join-Path $root $Source))
$outputPath = [IO.Path]::GetFullPath((Join-Path $root $Output))
$pdfOutputPath = if ([string]::IsNullOrWhiteSpace($PdfOutput)) { $null } else { [IO.Path]::GetFullPath((Join-Path $root $PdfOutput)) }

if (-not (Test-Path -LiteralPath $sourcePath)) {
    throw "Không tìm thấy báo cáo nguồn: $sourcePath"
}

function Clean-Markdown([string]$text) {
    $value = $text -replace '\*\*', ''
    $value = $value -replace '`', ''
    $value = $value -replace '&nbsp;', ' '
    return $value.Trim()
}

function Add-Paragraph {
    param(
        $Document,
        [string]$Text = "",
        [string]$Style = "Normal",
        [int]$Alignment = 3,
        [bool]$KeepWithNext = $false
    )

    $paragraph = $Document.Paragraphs.Add()
    $paragraph.Range.Text = (Clean-Markdown $Text)
    $paragraph.Range.Style = $Style
    $paragraph.Alignment = $Alignment
    $paragraph.Format.KeepWithNext = $KeepWithNext
    $paragraph.Range.InsertParagraphAfter()
    return $paragraph
}

$word = $null
$document = $null

try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    $document = $word.Documents.Add()

    try {
        $document.BuiltInDocumentProperties.Item("Title").Value = "Báo cáo thực tập tốt nghiệp – Website Tạp Hóa Xanh"
        $document.BuiltInDocumentProperties.Item("Subject").Value = "Phân tích, thiết kế, xây dựng và kiểm thử hệ thống bán hàng tạp hóa"
        $document.BuiltInDocumentProperties.Item("Author").Value = "Sinh viên thực hiện"
        $document.BuiltInDocumentProperties.Item("Keywords").Value = "Spring Boot, Next.js, PostgreSQL, VNPay, quản lý kho"
    } catch {
        Write-Warning "Không thể đặt metadata tài liệu trên phiên bản Word hiện tại."
    }

    # A4; lề trên 25 mm, dưới 20 mm, trái 30 mm, phải 20 mm.
    $document.PageSetup.PaperSize = 7
    $document.PageSetup.TopMargin = $word.CentimetersToPoints(2.5)
    $document.PageSetup.BottomMargin = $word.CentimetersToPoints(2.0)
    $document.PageSetup.LeftMargin = $word.CentimetersToPoints(3.0)
    $document.PageSetup.RightMargin = $word.CentimetersToPoints(2.0)
    $document.PageSetup.HeaderDistance = $word.CentimetersToPoints(1.2)
    $document.PageSetup.FooterDistance = $word.CentimetersToPoints(1.2)

    $normal = $document.Styles.Item("Normal")
    $normal.Font.Name = "Times New Roman"
    $normal.Font.Size = 13
    $normal.ParagraphFormat.Alignment = 3
    $normal.ParagraphFormat.LineSpacingRule = 1
    $normal.ParagraphFormat.LineSpacing = 18
    $normal.ParagraphFormat.SpaceAfter = 2
    $normal.ParagraphFormat.FirstLineIndent = $word.CentimetersToPoints(1.0)
    $normal.ParagraphFormat.WidowControl = $true

    foreach ($headingName in @("Heading 1", "Heading 2", "Heading 3")) {
        $style = $document.Styles.Item($headingName)
        $style.Font.Name = "Times New Roman"
        $style.Font.Bold = $true
        $style.Font.Color = 0
        $style.ParagraphFormat.FirstLineIndent = 0
        $style.ParagraphFormat.KeepWithNext = $true
    }
    $document.Styles.Item("Heading 1").Font.Size = 16
    $document.Styles.Item("Heading 1").ParagraphFormat.Alignment = 1
    $document.Styles.Item("Heading 1").ParagraphFormat.SpaceBefore = 12
    $document.Styles.Item("Heading 1").ParagraphFormat.SpaceAfter = 12
    $document.Styles.Item("Heading 2").Font.Size = 14
    $document.Styles.Item("Heading 2").ParagraphFormat.Alignment = 0
    $document.Styles.Item("Heading 3").Font.Size = 13
    $document.Styles.Item("Heading 3").ParagraphFormat.Alignment = 0

    foreach ($frontStyleDefinition in @(
        @{ Name = "Front Matter Title"; Size = 16; Bold = $true },
        @{ Name = "Front Matter Subtitle"; Size = 14; Bold = $true }
    )) {
        try { $frontStyle = $document.Styles.Item($frontStyleDefinition.Name) }
        catch { $frontStyle = $document.Styles.Add($frontStyleDefinition.Name, 1) }
        $frontStyle.Font.Name = "Times New Roman"
        $frontStyle.Font.Size = $frontStyleDefinition.Size
        $frontStyle.Font.Bold = $frontStyleDefinition.Bold
        $frontStyle.Font.Color = 0
        $frontStyle.ParagraphFormat.Alignment = 1
        $frontStyle.ParagraphFormat.FirstLineIndent = 0
        $frontStyle.ParagraphFormat.SpaceBefore = 12
        $frontStyle.ParagraphFormat.SpaceAfter = 12
        $frontStyle.ParagraphFormat.KeepWithNext = $true
        # Không dùng Heading cho bìa, trang nhận xét và tiêu đề Mục lục,
        # nếu không Word sẽ đưa các trang này vào chính Mục lục.
        $frontStyle.ParagraphFormat.OutlineLevel = 9
    }

    foreach ($styleDefinition in @(
        @{ Name = "Figure Caption"; Alignment = 1 },
        @{ Name = "Table Caption"; Alignment = 1 }
    )) {
        try { $captionStyle = $document.Styles.Item($styleDefinition.Name) }
        catch { $captionStyle = $document.Styles.Add($styleDefinition.Name, 1) }
        $captionStyle.Font.Name = "Times New Roman"
        $captionStyle.Font.Size = 11
        $captionStyle.Font.Italic = $true
        $captionStyle.Font.Bold = $false
        $captionStyle.ParagraphFormat.Alignment = $styleDefinition.Alignment
        $captionStyle.ParagraphFormat.FirstLineIndent = 0
        $captionStyle.ParagraphFormat.SpaceBefore = 3
        $captionStyle.ParagraphFormat.SpaceAfter = 6
        $captionStyle.ParagraphFormat.KeepWithNext = $false
    }

    $lines = [IO.File]::ReadAllLines($sourcePath, [Text.Encoding]::UTF8)
    $inCode = $false
    $onCover = $true
    $mainSectionCreated = $false
    $tableRows = New-Object System.Collections.Generic.List[object]

    function Flush-Table {
        if ($tableRows.Count -eq 0) { return }
        $usableRows = @($tableRows | Where-Object {
            $cells = $_
            -not (($cells | ForEach-Object { $_ -match '^:?-{3,}:?$' }) -notcontains $false)
        })
        if ($usableRows.Count -gt 0) {
            $columnCount = ($usableRows | ForEach-Object Count | Measure-Object -Maximum).Maximum
            $range = $document.Range($document.Content.End - 1, $document.Content.End - 1)
            $table = $document.Tables.Add($range, $usableRows.Count, $columnCount)
            $table.Style = "Table Grid"
            # Các ô phải dùng kiểu đoạn Normal. Nếu bảng nằm ngay sau chú thích
            # hình, Word có thể kế thừa Figure Caption và đưa toàn bộ nội dung
            # bảng vào Danh mục hình.
            $table.Range.Style = "Normal"
            $table.AllowAutoFit = $true
            $table.Rows.Item(1).HeadingFormat = $true
            # Word có thể kế thừa bullet/numbering từ đoạn ngay trước bảng.
            # Xóa định dạng danh sách để ô chỉ chứa đúng nội dung nguồn.
            $table.Range.ListFormat.RemoveNumbers() | Out-Null
            for ($rowIndex = 0; $rowIndex -lt $usableRows.Count; $rowIndex++) {
                $table.Rows.Item($rowIndex + 1).AllowBreakAcrossPages = $false
                for ($columnIndex = 0; $columnIndex -lt $usableRows[$rowIndex].Count; $columnIndex++) {
                    $cell = $table.Cell($rowIndex + 1, $columnIndex + 1)
                    $cell.Range.Text = Clean-Markdown $usableRows[$rowIndex][$columnIndex]
                    $cell.Range.Style = "Normal"
                    $cell.Range.Font.Name = "Times New Roman"
                    $cell.Range.Font.Size = 10.5
                    $cell.Range.ParagraphFormat.FirstLineIndent = 0
                    $cell.Range.ParagraphFormat.SpaceAfter = 2
                    $cell.Range.ListFormat.RemoveNumbers() | Out-Null
                    $cell.VerticalAlignment = 1
                }
            }
            # Với bảng đủ ngắn để nằm trên một trang, giữ các hàng liên tiếp
            # để Word chuyển cả bảng sang trang sau thay vì cắt đôi bảng.
            if ($usableRows.Count -le 12) {
                for ($rowIndex = 1; $rowIndex -lt $usableRows.Count; $rowIndex++) {
                    $table.Rows.Item($rowIndex).Range.ParagraphFormat.KeepWithNext = $true
                }
            }
            $table.Rows.Item(1).Range.Font.Bold = $true
            $table.Rows.Item(1).Shading.BackgroundPatternColor = 14277081
            $table.Rows.Item(1).Range.ParagraphFormat.Alignment = 1
            $table.Range.InsertParagraphAfter()
        }
        $tableRows.Clear()
    }

    for ($index = 0; $index -lt $lines.Length; $index++) {
        $line = $lines[$index]

        if ($line.Trim().StartsWith("|")) {
            $cells = @($line.Trim().Trim("|").Split("|") | ForEach-Object { $_.Trim() })
            $tableRows.Add($cells)
            continue
        }
        Flush-Table

        if ($line.Trim().StartsWith('```')) {
            $inCode = -not $inCode
            continue
        }

        if ($line.Trim() -eq "---") {
            $range = $document.Range($document.Content.End - 1, $document.Content.End - 1)
            if (-not $mainSectionCreated) {
                # Tách bìa thành section riêng để bỏ header/footer và bắt đầu lại số trang.
                $range.InsertBreak(2)
                $mainSectionCreated = $true
            } else {
                $range.InsertBreak(7)
            }
            $onCover = $false
            continue
        }

        if ($inCode) {
            $paragraph = Add-Paragraph -Document $document -Text $line -Alignment 0
            $paragraph.Range.Font.Name = "Consolas"
            $paragraph.Range.Font.Size = 9
            $paragraph.Range.Shading.BackgroundPatternColor = 15132390
            $paragraph.Format.FirstLineIndent = 0
            continue
        }

        if ([string]::IsNullOrWhiteSpace($line)) {
            # Khoảng cách giữa đoạn được điều khiển bằng style, không thêm dòng rỗng.
            continue
        }

        if ($line -match '^!\[(?<alt>.*?)\]\((?<path>.*?)\)$') {
            $imagePath = $Matches.path
            $imageAlt = $Matches.alt
            if (-not [IO.Path]::IsPathRooted($imagePath)) {
                $imagePath = Join-Path (Split-Path -Parent $sourcePath) $imagePath
            }
            $imagePath = [IO.Path]::GetFullPath($imagePath)
            if (-not (Test-Path -LiteralPath $imagePath)) {
                throw "Không tìm thấy hình minh họa: $imagePath"
            }
            $paragraph = $document.Paragraphs.Add()
            # Đoạn chứa hình phải dùng Normal. Nếu để Word tự kế thừa style của
            # chú thích trước đó, hình sẽ bị đưa nguyên vào Danh mục hình.
            $paragraph.Range.Style = "Normal"
            $paragraph.Alignment = 1
            $paragraph.Format.FirstLineIndent = 0
            $paragraph.Format.SpaceBefore = 6
            $paragraph.Format.SpaceAfter = 3
            $paragraph.Format.KeepWithNext = $true
            $shape = $document.InlineShapes.AddPicture($imagePath, $false, $true, $paragraph.Range)
            $shape.LockAspectRatio = -1
            $maxWidth = $document.PageSetup.PageWidth - $document.PageSetup.LeftMargin - $document.PageSetup.RightMargin
            if ($imagePath -match '[\\/]figures[\\/]ui[\\/]') {
                $maxWidth = [Math]::Min($maxWidth, $word.CentimetersToPoints(13.5))
            }
            if ($shape.Width -gt $maxWidth) { $shape.Width = $maxWidth }
            try { $shape.AlternativeText = $imageAlt } catch { }
            $paragraph.Range.InsertParagraphAfter()
            # InsertParagraphAfter tạo một đoạn trống sau hình. Đoạn trống này
            # cũng phải giữ với chú thích để Word không tách hình sang trang trước.
            $paragraphAfterImage = $paragraph.Next()
            if ($null -ne $paragraphAfterImage) {
                $paragraphAfterImage.Range.Style = "Normal"
                $paragraphAfterImage.Format.FirstLineIndent = 0
                $paragraphAfterImage.Format.KeepWithNext = $true
            }
            continue
        }

        if ($line.StartsWith("[CHÈN HÌNH")) {
            $range = $document.Range($document.Content.End - 1, $document.Content.End - 1)
            $placeholder = $document.Tables.Add($range, 1, 1)
            $placeholder.Borders.Enable = 1
            $placeholder.Rows.HeightRule = 2
            $placeholder.Rows.Height = $word.CentimetersToPoints(6.5)
            $placeholder.Cell(1, 1).VerticalAlignment = 1
            $placeholder.Cell(1, 1).Range.Text = Clean-Markdown $line
            $placeholder.Cell(1, 1).Range.Font.Name = "Times New Roman"
            $placeholder.Cell(1, 1).Range.Font.Size = 12
            $placeholder.Cell(1, 1).Range.Font.Italic = $true
            $placeholder.Cell(1, 1).Range.Font.Color = 8421504
            $placeholder.Cell(1, 1).Range.ParagraphFormat.Alignment = 1
            $placeholder.Cell(1, 1).Shading.BackgroundPatternColor = 15921906
            $placeholder.Range.InsertParagraphAfter()
            continue
        }

        if ($line -eq "# MỤC LỤC") {
            Add-Paragraph -Document $document -Text "MỤC LỤC" -Style "Front Matter Title" -Alignment 1 -KeepWithNext $true | Out-Null
            $tocRange = $document.Range($document.Content.End - 1, $document.Content.End - 1)
            $document.TablesOfContents.Add($tocRange, $true, 1, 3) | Out-Null
            while (($index + 1) -lt $lines.Length -and $lines[$index + 1].Trim() -ne "---") { $index++ }
            continue
        }

        if ($line -eq "[[DANH_MUC_HINH]]") {
            $range = $document.Range($document.Content.End - 1, $document.Content.End - 1)
            $document.Fields.Add($range, -1, 'TOC \h \z \t "Figure Caption,1"', $true) | Out-Null
            $range.InsertParagraphAfter()
            continue
        }

        if ($line -eq "[[DANH_MUC_BANG]]") {
            $range = $document.Range($document.Content.End - 1, $document.Content.End - 1)
            $document.Fields.Add($range, -1, 'TOC \h \z \t "Table Caption,1"', $true) | Out-Null
            $range.InsertParagraphAfter()
            continue
        }

        if ($line.StartsWith("### ")) {
            Add-Paragraph -Document $document -Text $line.Substring(4) -Style "Heading 3" -Alignment 0 -KeepWithNext $true | Out-Null
            continue
        }
        if ($line.StartsWith("## ")) {
            $alignment = if ($onCover) { 1 } else { 0 }
            $styleName = if ($onCover) { "Front Matter Subtitle" } else { "Heading 2" }
            Add-Paragraph -Document $document -Text $line.Substring(3) -Style $styleName -Alignment $alignment -KeepWithNext $true | Out-Null
            continue
        }
        if ($line.StartsWith("# ")) {
            $text = $line.Substring(2)
            $alignment = 1
            if ($text.StartsWith("CHƯƠNG ")) {
                $chapterRange = $document.Range($document.Content.End - 1, $document.Content.End - 1)
                $chapterRange.InsertBreak(7)
            }
            $styleName = if ($onCover -or $text.StartsWith("NHẬN XÉT CỦA ")) { "Front Matter Title" } else { "Heading 1" }
            $paragraph = Add-Paragraph -Document $document -Text $text -Style $styleName -Alignment $alignment -KeepWithNext $true
            if ($onCover -and $text -eq "BÁO CÁO THỰC TẬP TỐT NGHIỆP") {
                $paragraph.Range.Font.Size = 20
                $paragraph.Format.SpaceBefore = 42
                $paragraph.Format.SpaceAfter = 18
            }
            continue
        }
        if ($line.StartsWith("- ")) {
            $paragraph = Add-Paragraph -Document $document -Text $line.Substring(2) -Alignment 0
            $paragraph.Range.ListFormat.ApplyBulletDefault()
            $paragraph.Format.FirstLineIndent = 0
            continue
        }
        if ($line -match '^\d+\.\s+') {
            $paragraph = Add-Paragraph -Document $document -Text ($line -replace '^\d+\.\s+', '') -Alignment 0
            $paragraph.Range.ListFormat.ApplyNumberDefault()
            $paragraph.Format.FirstLineIndent = 0
            continue
        }

        if ($line.StartsWith("**Hình ")) {
            Add-Paragraph -Document $document -Text $line -Style "Figure Caption" -Alignment 1 | Out-Null
            continue
        }
        if ($line.StartsWith("**Bảng ")) {
            Add-Paragraph -Document $document -Text $line -Style "Table Caption" -Alignment 1 | Out-Null
            continue
        }

        $alignment = if ($onCover) { 1 } else { 3 }
        $paragraph = Add-Paragraph -Document $document -Text $line -Alignment $alignment
        if ($line.StartsWith("**")) {
            $paragraph.Range.Font.Bold = $true
            $paragraph.Format.FirstLineIndent = 0
            if (-not $onCover) { $paragraph.Alignment = 0 }
        }
    }
    Flush-Table

    # Bìa không có header/footer. Phần nội dung có header và số trang bắt đầu từ 1.
    $coverSection = $document.Sections.Item(1)
    foreach ($headerType in @(1, 2, 3)) {
        try { $coverSection.Headers.Item($headerType).Range.Text = "" } catch { }
        try { $coverSection.Footers.Item($headerType).Range.Text = "" } catch { }
    }

    if ($document.Sections.Count -ge 2) {
        $mainSection = $document.Sections.Item(2)
        $mainSection.Headers.Item(1).LinkToPrevious = $false
        $mainSection.Footers.Item(1).LinkToPrevious = $false

        $header = $mainSection.Headers.Item(1).Range
        $header.Text = "BÁO CÁO THỰC TẬP – WEBSITE TẠP HÓA XANH"
        $header.Font.Name = "Times New Roman"
        $header.Font.Size = 9
        $header.Font.Italic = $true
        $header.ParagraphFormat.Alignment = 2

        $footer = $mainSection.Footers.Item(1).Range
        $footer.Text = ""
        $footer.ParagraphFormat.Alignment = 1
        $mainSection.Footers.Item(1).PageNumbers.Add(0, $true) | Out-Null
        $mainSection.Footers.Item(1).PageNumbers.RestartNumberingAtSection = $true
        $mainSection.Footers.Item(1).PageNumbers.StartingNumber = 1
    }

    foreach ($toc in $document.TablesOfContents) {
        try { $toc.Update() }
        catch { Write-Warning "Không thể cập nhật một mục lục tự động; có thể cập nhật lại bằng F9 trong Word." }
    }
    try { $document.Fields.Update() | Out-Null }
    catch { Write-Warning "Không thể cập nhật toàn bộ trường tự động; có thể cập nhật lại bằng F9 trong Word." }
    $document.SaveAs2($outputPath, 16)
    Write-Output $outputPath
    if ($pdfOutputPath) {
        $document.ExportAsFixedFormat($pdfOutputPath, 17, $false, 0, 0) | Out-Null
        Write-Output $pdfOutputPath
    }
}
finally {
    if ($document) { $document.Close($false) }
    if ($word) { $word.Quit() }
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}

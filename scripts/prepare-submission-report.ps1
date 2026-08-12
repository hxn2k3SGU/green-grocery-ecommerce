param(
    [string]$Source = "docs\BAO_CAO_THUC_TAP_8_TUAN_RUT_GON.md",
    [string]$Output = "docs\BAO_CAO_THUC_TAP_BAN_NOP.md"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$sourcePath = [IO.Path]::GetFullPath((Join-Path $root $Source))
$outputPath = [IO.Path]::GetFullPath((Join-Path $root $Output))
$lines = [IO.File]::ReadAllLines($sourcePath, [Text.Encoding]::UTF8)
$result = New-Object System.Collections.Generic.List[string]
$removeMissingCaption = $false

foreach ($line in $lines) {
    if ($line.StartsWith("[CH")) {
        $removeMissingCaption = $true
        continue
    }
    if ($removeMissingCaption) {
        if ([string]::IsNullOrWhiteSpace($line)) { continue }
        if ($line.StartsWith("**H")) {
            $removeMissingCaption = $false
            continue
        }
        $removeMissingCaption = $false
    }
    if ($line.StartsWith("**Th") -and $line.Contains("[") -and $line.Contains("]")) { continue }
    if ($line.StartsWith("- [ ]")) { continue }
    if ($line.StartsWith("13.") -and $line.Contains("[")) { continue }
    $result.Add($line)
}

# Xoa tieu de checklist neu phan nay khong con noi dung.
for ($i = $result.Count - 1; $i -ge 0; $i--) {
    if ($result[$i] -like "## Checklist*") { $result.RemoveAt($i) }
}

[IO.File]::WriteAllLines($outputPath, $result, [Text.UTF8Encoding]::new($false))
Write-Output $outputPath

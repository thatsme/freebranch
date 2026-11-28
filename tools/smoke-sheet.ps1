# Runs smoke.ps1 for several look and feels (with and without the bundled
# documentation map) and combines the screenshots into bin\sheet.png.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$smoke = Join-Path $PSScriptRoot 'smoke.ps1'
$map = Join-Path $root 'bin\dist\doc\freebranch.mm'
$runs = @(
  @('flatlight', $map), @('flatdark', $map), @('flatintellij', ''),
  @('flatdarcula', ''), @('flatdark', ''), @('flatlight', ''))
for ($i = 0; $i -lt $runs.Count; $i++) {
  & $smoke -LookAndFeel $runs[$i][0] -Out "r$($i + 1)" -Map $runs[$i][1] | Out-Null
}
Add-Type -AssemblyName System.Drawing
$tw = 640; $th = 344
$sheet = New-Object System.Drawing.Bitmap ($tw * 2), ($th * 3)
$g = [System.Drawing.Graphics]::FromImage($sheet)
$g.InterpolationMode = 'HighQualityBicubic'
$font = New-Object System.Drawing.Font 'Arial', 14
for ($i = 0; $i -lt $runs.Count; $i++) {
  $img = [System.Drawing.Image]::FromFile((Join-Path $root "bin\r$($i + 1).png"))
  $x = ($i % 2) * $tw; $y = [math]::Floor($i / 2) * $th
  $g.DrawImage($img, $x, $y, $tw, $th)
  $label = $runs[$i][0] + $(if ($runs[$i][1]) { ' +map' } else { '' })
  $g.DrawString($label, $font, [System.Drawing.Brushes]::Magenta, $x + 300, $y + 5)
  $img.Dispose()
}
$out = Join-Path $root 'bin\sheet.png'
$sheet.Save($out); $g.Dispose(); $sheet.Dispose()
$out

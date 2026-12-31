# Draws the test sheet with WPF, which many programs for Windows are made with.
#     powershell -STA -File tests/windows/wpf.ps1 rows.txt fonts\ttf out\wpf.png
param([string]$Rows, [string]$Fonts, [string]$Out)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName PresentationCore, WindowsBase
$row, $column, $size, $left, $baseline = 120, 400, 64, 40, 88
$lines = [IO.File]::ReadAllLines((Resolve-Path $Rows), [Text.Encoding]::UTF8) | Where-Object { $_ }
$folder = [Uri]('file:///' + ((Resolve-Path $Fonts).Path -replace '\\', '/') + '/')
$sheet = New-Object Windows.Media.DrawingVisual
$pen = $sheet.RenderOpen()
$pen.DrawRectangle([Windows.Media.Brushes]::White, $null, (New-Object Windows.Rect 0, 0, (2 * $column), ($lines.Count * $row)))
for ($at = 0; $at -lt $lines.Count; $at++) {
    $family, $style, $file, $colour = $lines[$at] -split "`t"
    $weight = if ($style -eq 'Bold') { [Windows.FontWeights]::Bold } else { [Windows.FontWeights]::Normal }
    $letters = if ($file) { New-Object Windows.Media.FontFamily $folder, "./#$family" } else { New-Object Windows.Media.FontFamily $family }
    $face = New-Object Windows.Media.Typeface $letters, ([Windows.FontStyles]::Normal), $weight, ([Windows.FontStretches]::Normal)
    $side = 0
    foreach ($word in 'MOJiLM', "MOJi$([char]0x034F)LM") {
        $text = New-Object Windows.Media.FormattedText $word, ([Globalization.CultureInfo]'en-US'), ([Windows.FlowDirection]::LeftToRight), $face, $size, ([Windows.Media.Brushes]::Black), 1.0
        $pen.DrawText($text, (New-Object Windows.Point ($side * $column + $left), ($at * $row + $baseline - $text.Baseline)))
        $side++
    }
}
$pen.Close()
$bitmap = New-Object Windows.Media.Imaging.RenderTargetBitmap (2 * $column), ($lines.Count * $row), 96, 96, ([Windows.Media.PixelFormats]::Pbgra32)
$bitmap.Render($sheet)
$encoder = New-Object Windows.Media.Imaging.PngBitmapEncoder
$encoder.Frames.Add([Windows.Media.Imaging.BitmapFrame]::Create($bitmap))
$stream = [IO.File]::Create([IO.Path]::GetFullPath($Out))
$encoder.Save($stream)
$stream.Close()

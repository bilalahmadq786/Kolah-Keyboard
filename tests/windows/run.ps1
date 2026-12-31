# Draws the test sheet on Windows: with DirectWrite, Uniscribe, GDI and WPF, and in its browsers.
Set-Location (Join-Path $PSScriptRoot '..\..')
$out = 'out\windows'
New-Item -ItemType Directory -Force $out | Out-Null
cmd /c "python tests\rows.py windows > $out\rows.txt"
cmd /c "python tests\rows.py web > $out\web-rows.txt"
"$((Get-CimInstance Win32_OperatingSystem).Caption) $([Environment]::OSVersion.Version)" | Out-File -Encoding utf8 "$out\about.txt"

Write-Host '::group::DirectWrite, Uniscribe and GDI'
$studio = & "${env:ProgramFiles(x86)}\Microsoft Visual Studio\Installer\vswhere.exe" -latest -products * -property installationPath
cmd /c "`"$studio\VC\Auxiliary\Build\vcvars64.bat`" >nul && cl /nologo /std:c++17 /EHsc /utf-8 /W3 tests\windows\sheet.cpp /Fo:$out\ /Fe:$out\sheet.exe d2d1.lib dwrite.lib windowscodecs.lib usp10.lib gdi32.lib user32.lib ole32.lib"
& "$out\sheet.exe" "$out\rows.txt" fonts\ttf $out
Remove-Item "$out\sheet.*" -ErrorAction SilentlyContinue
Write-Host '::endgroup::'

Write-Host '::group::WPF'
powershell -STA -ExecutionPolicy Bypass -File tests\windows\wpf.ps1 "$out\rows.txt" fonts\ttf "$out\wpf.png"
Write-Host '::endgroup::'

Write-Host '::group::Browsers'
$server = Start-Process python -ArgumentList 'tests\web\server.py', $out, "$out\web-rows.txt", '8000' -PassThru -NoNewWindow
Start-Sleep 2
foreach ($browser in 'edge', 'chrome', 'firefox') {
    python tests\web\drive.py $browser "windows-$browser" http://localhost:8000/tests/web/sheet.html $out
}
Stop-Process $server
Write-Host '::endgroup::'
Get-ChildItem $out | Select-Object Name, Length
exit 0

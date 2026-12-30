# PowerShell Runner Script for Lab 7
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$adoptiumPath = "C:\Program Files\Eclipse Adoptium\jdk-21.0.7.6-hotspot\bin"
if (Test-Path $adoptiumPath) {
    $env:PATH = "$adoptiumPath;" + $env:PATH
}

Write-Host "=======================================================================" -ForegroundColor Cyan
Write-Host "   CHUONG TRINH MO PHONG CLIENT-CENTRIC CONSISTENCY SESSION PROXY" -ForegroundColor Cyan
Write-Host "=======================================================================" -ForegroundColor Cyan

Write-Host "`n[1/2] Dang bien dich cac file Java..." -ForegroundColor Yellow
if (-not (Test-Path "bin")) { New-Item -ItemType Directory -Path "bin" | Out-Null }

javac -encoding UTF-8 -d bin src\consistency\*.java
if ($LASTEXITCODE -ne 0) {
    Write-Host "[LOI] Bien dich that bai!" -ForegroundColor Red
    exit $LASTEXITCODE
}
Write-Host "[OK] Bien dich thanh cong!" -ForegroundColor Green

Write-Host "`n[2/2] Dang thuc thi chuong trinh..." -ForegroundColor Yellow

if ($args[0] -eq "--interactive") {
    java "-Dfile.encoding=UTF-8" -cp bin consistency.Main --interactive
} elseif ($args[0] -eq "--test") {
    java -ea "-Dfile.encoding=UTF-8" -cp bin consistency.ConsistencyTest
} else {
    java "-Dfile.encoding=UTF-8" -cp bin consistency.Main
}


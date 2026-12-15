$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
$JarPath = Join-Path $RootDir "backend\target\pokemon-battle-backend-0.1.0-SNAPSHOT.jar"

# Discover primary Wi-Fi / LAN IPv4 addresses
$lanIps = Get-NetIPAddress -AddressFamily IPv4 |
  Where-Object {
    $_.IPAddress -notlike "127.*" -and
    $_.IPAddress -notlike "169.254.*" -and
    $_.InterfaceAlias -notmatch "vEthernet|WSL|Loopback|VirtualBox|VMware|Docker"
  } |
  Sort-Object @{ Expression = { if ($_.InterfaceAlias -match "Wi-Fi|WLAN|Wireless") { 0 } else { 1 } } } |
  Select-Object -ExpandProperty IPAddress -Unique

Write-Host ""
Write-Host "=== PokéSim Arena — LAN Wi-Fi Host ===" -ForegroundColor Yellow
if ($lanIps) {
  $primary = $lanIps | Select-Object -First 1
  Write-Host "Your device is hosting on local Wi-Fi:" -ForegroundColor Green
  Write-Host "  Host PC:      http://localhost:3000" -ForegroundColor Cyan
  Write-Host "  Other Devices (phone / friend laptop on same Wi-Fi):" -ForegroundColor Green
  foreach ($ip in $lanIps) {
    Write-Host "    http://${ip}:3000" -ForegroundColor Yellow
  }
  Write-Host ""
  Write-Host "Tip: If another device cannot connect, allow TCP ports 3000 & 8080 in Windows Defender Firewall (Private network):" -ForegroundColor DarkGray
  Write-Host "  New-NetFirewallRule -DisplayName 'PokeSim LAN' -Direction Inbound -Protocol TCP -LocalPort 3000,8080 -Action Allow -Profile Private" -ForegroundColor DarkGray
} else {
  Write-Host "Warning: No non-loopback LAN IPv4 address detected. Check your Wi-Fi connection." -ForegroundColor Red
}
Write-Host ""

if (-not (Test-Path $JarPath)) {
  Write-Host "Building backend JAR (first run)..." -ForegroundColor Cyan
  & mvn -f (Join-Path $RootDir "backend\pom.xml") package -DskipTests
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$backendProc = Start-Process -FilePath "java" -ArgumentList "-jar", $JarPath -WorkingDirectory $RootDir -PassThru -NoNewWindow
Write-Host "Backend started on 0.0.0.0:8080 (PID $($backendProc.Id))" -ForegroundColor Cyan

try {
  Push-Location (Join-Path $RootDir "frontend")
  Write-Host "Starting Next.js frontend on 0.0.0.0:3000... (Press Ctrl+C to stop both servers)" -ForegroundColor Cyan
  npm run dev:lan
} finally {
  Pop-Location -ErrorAction SilentlyContinue
  if ($backendProc -and -not $backendProc.HasExited) {
    Write-Host "Stopping backend server (PID $($backendProc.Id))..." -ForegroundColor Yellow
    Stop-Process -Id $backendProc.Id -Force -ErrorAction SilentlyContinue
  }
}

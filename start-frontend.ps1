# ============================================================
#  RouteIQ – Start Frontend (run in a SEPARATE PowerShell window)
#  Double-click OR: powershell -ExecutionPolicy Bypass -File start-frontend.ps1
# ============================================================

Write-Host ""
Write-Host "============================================" -ForegroundColor Green
Write-Host "  RouteIQ Frontend starting on port 5173  " -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Green
Write-Host ""

Set-Location "$PSScriptRoot\routeiq-ui"
npm run dev

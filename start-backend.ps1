# ============================================================
#  RouteIQ – Start Backend
#  Right-click → "Run with PowerShell"  OR
#  powershell -ExecutionPolicy Bypass -File start-backend.ps1
# ============================================================

# 1. Java
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path      = "$env:JAVA_HOME\bin;$env:Path"

# 2. Database (Neon – direct connection, no pooler)
$env:ROUTEIQ_DB_URL      = "jdbc:postgresql://ep-small-rice-bi7rrh39.c-5.ap-southeast-1.aws.neon.tech/routeiq?sslmode=require"
$env:ROUTEIQ_DB_USER     = "routeiq_owner"
$env:ROUTEIQ_DB_PASSWORD = "npg_1LoWbcRrjTB0"

# 3. Security
$env:ROUTEIQ_JWT_SECRET  = "RouteIQSynapseTeamSecretKey2026AB"

# 4. CORS – allow the React dev server
$env:ROUTEIQ_CORS_ORIGINS = "http://localhost:5173"

# 5. Tell Maven NOT to use OS file-channel locking (avoids AccessDeniedException on .m2)
$env:MAVEN_OPTS = "-Daether.syncContext.named.factory=noop -Daether.updateCheckManager.sessionState=bypass"

# 6. Clear any stale Maven lock / metadata files left by a previous session
Write-Host "Clearing Maven locks..." -ForegroundColor Yellow
Remove-Item -Recurse -Force "C:\Users\LENOVO\.m2\repository\.locks" -ErrorAction SilentlyContinue
Remove-Item -Force "C:\Users\LENOVO\.m2\repository\.meta\resolver-status.properties" -ErrorAction SilentlyContinue

Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host "  RouteIQ Backend starting on port 8080   " -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan
Write-Host ""

Set-Location "$PSScriptRoot\routeiq"
.\mvnw.cmd spring-boot:run

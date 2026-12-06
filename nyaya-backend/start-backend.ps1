# NYAYA AI - Spring Boot Safe Interactive Launcher
$ErrorActionPreference = "Stop"

# Refresh PATH so mvn is available even in older terminals
$env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")

# Check if MySQL is listening on localhost:3306
$mysqlCheck = Test-NetConnection -ComputerName "127.0.0.1" -Port 3306 -WarningAction SilentlyContinue
if (-not $mysqlCheck.TcpTestSucceeded) {
    Write-Host ""
    Write-Host "[ERROR] MySQL Server is NOT running on localhost:3306." -ForegroundColor Red
    Write-Host "Fix: Open Windows Services (services.msc), find 'MySQL80', and click Start." -ForegroundColor Yellow
    exit 1
}

if (-not $env:MYSQL_USER) {
    $env:MYSQL_USER = "root"
}

if (-not $env:MYSQL_PASSWORD) {
    $secPwd = Read-Host "Enter your MySQL password for user '$($env:MYSQL_USER)'" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPwd)
    try {
        $env:MYSQL_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

Write-Host "Starting NYAYA AI Spring Boot Backend on http://localhost:8080 ..." -ForegroundColor Green
Set-Location $PSScriptRoot
mvn spring-boot:run

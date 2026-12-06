# NYAYA AI - Python Flask AI Service Launcher
Set-Location $PSScriptRoot
Write-Host "Starting NYAYA AI Python Flask Service on http://localhost:5000 ..." -ForegroundColor Green
& "$PSScriptRoot\venv\Scripts\python.exe" "$PSScriptRoot\app.py"

# Arrête les services lancés par start-local.ps1.
$root = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $root 'logs\pids.txt'

if (-not (Test-Path $pidFile)) {
    Write-Host 'Aucun service lancé (logs\pids.txt absent).'
    exit 0
}

foreach ($id in Get-Content $pidFile) {
    try {
        Stop-Process -Id ([int]$id) -Force -ErrorAction Stop
        Write-Host "Arrêté : PID $id"
    } catch {
        Write-Host "Déjà arrêté : PID $id"
    }
}
Remove-Item $pidFile

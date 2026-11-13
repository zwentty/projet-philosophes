# Lance le monitor-service (port 8080) et N philosophes (ports 8081..8080+N) en arrière-plan.
# Usage :  .\scripts\start-local.ps1            (5 philosophes)
#          .\scripts\start-local.ps1 -N 8
#          .\scripts\start-local.ps1 -SkipBuild  (réutilise les jars déjà construits)
param(
    [int]$N = 5,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$logs = Join-Path $root 'logs'
$pidFile = Join-Path $logs 'pids.txt'

if (Test-Path $pidFile) {
    Write-Host "Des services semblent déjà lancés ($pidFile). Lancez d'abord .\scripts\stop-local.ps1" -ForegroundColor Yellow
    exit 1
}

if (-not $SkipBuild) {
    Write-Host 'Construction des jars...'
    & (Join-Path $root 'mvnw.cmd') -q -B -f (Join-Path $root 'pom.xml') package
    if ($LASTEXITCODE -ne 0) { throw 'La construction Maven a échoué' }
}

New-Item -ItemType Directory -Force $logs | Out-Null

function Find-Jar([string]$module) {
    $jar = Get-ChildItem (Join-Path $root "$module\target") -Filter "$module-*.jar" | Select-Object -First 1
    if (-not $jar) { throw "Jar introuvable pour $module : lancez sans -SkipBuild" }
    return $jar.FullName
}

function Start-Service([string]$name, [string]$jar, [string[]]$appArgs) {
    $javaArgs = @('-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8', '-jar', $jar) + $appArgs
    $p = Start-Process java -ArgumentList $javaArgs -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $logs "$name.log") `
        -RedirectStandardError (Join-Path $logs "$name.err.log")
    Add-Content -Path $pidFile -Value $p.Id
    Write-Host ("  {0,-15} PID {1,-6} {2}" -f $name, $p.Id, ($appArgs -join ' '))
}

Write-Host 'Démarrage :'
Start-Service 'monitor' (Find-Jar 'monitor-service') @('--server.port=8080')

$philosopherJar = Find-Jar 'philosopher-service'
for ($i = 1; $i -le $N; $i++) {
    Start-Service "philosopher-$i" $philosopherJar @(
        "--server.port=$(8080 + $i)",
        "--philosopher.id=$i",
        '--philosopher.monitor-url=http://localhost:8080')
}

Write-Host ''
Write-Host 'Moniteur        : http://localhost:8080/api/philosophers' -ForegroundColor Green
Write-Host "Logs            : $logs"
Write-Host 'Arrêt           : .\scripts\stop-local.ps1'

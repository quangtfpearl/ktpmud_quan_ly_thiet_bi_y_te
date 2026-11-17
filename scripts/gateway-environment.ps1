$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskGatewayJar = Join-Path $taskRoot 'gateway\target\qltbyt-gateway-0.1.0-SNAPSHOT.jar'
$taskGatewayMaven = Join-Path $taskRoot '.tools\maven\bin\mvn.cmd'
$taskGatewayJava = Join-Path $taskRoot '.tools\java\bin\java.exe'
$taskGatewayPom = Join-Path $taskRoot 'gateway\pom.xml'
$taskGatewayRepository = Join-Path $taskRoot '.tools\m2'
if (-not (Test-Path -LiteralPath $taskGatewayJava)) { throw 'Run scripts/setup-tools.ps1 first.' }
$env:JAVA_HOME = Join-Path $taskRoot '.tools\java'
$env:PATH = (Split-Path $taskGatewayJava -Parent) + [IO.Path]::PathSeparator + $env:PATH
# Gateway does not read .env.local and does not need DB credentials or JWT_SECRET.
function Invoke-WithoutBackendSecrets([scriptblock]$Action) {
    $taskGatewaySavedSecrets = @{}
    foreach($taskGatewayVariable in Get-ChildItem Env:) {
        if($taskGatewayVariable.Name -match '^(DB_|JWT_|APP_DEMO_|SPRING_DATASOURCE_)' -or $taskGatewayVariable.Name -eq 'ALLOWED_ORIGINS') {
            $taskGatewaySavedSecrets[$taskGatewayVariable.Name]=$taskGatewayVariable.Value
        }
    }
    try {
        foreach($taskGatewayName in $taskGatewaySavedSecrets.Keys){[Environment]::SetEnvironmentVariable($taskGatewayName,$null,'Process')}
        & $Action
    } finally {
        foreach($taskGatewayName in $taskGatewaySavedSecrets.Keys){[Environment]::SetEnvironmentVariable($taskGatewayName,$taskGatewaySavedSecrets[$taskGatewayName],'Process')}
    }
}

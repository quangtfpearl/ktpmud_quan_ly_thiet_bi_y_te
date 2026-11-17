param([switch]$Mock,[int]$Port=8081,[string]$BackendUrl='http://127.0.0.1:8080')
. (Join-Path $PSScriptRoot 'gateway-environment.ps1')
if(-not (Test-Path -LiteralPath $taskGatewayJar)){ & (Join-Path $PSScriptRoot 'build-gateway.ps1') }
$taskGatewayRuntime=Join-Path $taskRoot '.runtime'
$null=New-Item -ItemType Directory -Path $taskGatewayRuntime -Force
$taskGatewayPidFile=Join-Path $taskGatewayRuntime 'gateway.pid'
if(Test-Path -LiteralPath $taskGatewayPidFile){
    $taskGatewaySavedPid=[int](Get-Content -LiteralPath $taskGatewayPidFile)
    $taskGatewayExisting=Get-CimInstance Win32_Process -Filter "ProcessId=$taskGatewaySavedPid" -ErrorAction SilentlyContinue
    if($taskGatewayExisting -and $taskGatewayExisting.CommandLine -and $taskGatewayExisting.CommandLine.Contains($taskGatewayJar)){Write-Host 'Gateway already running. Stop it before changing profile/port.';return}
}
if([Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port -contains $Port){throw "Port $Port is already occupied. No existing process was stopped."}
$taskGatewayProfile=if($Mock){'mock'}else{'default'}
$taskGatewayProcess=Invoke-WithoutBackendSecrets {Start-Process -FilePath $taskGatewayJava -ArgumentList @('-Djava.net.preferIPv4Stack=true','-jar',('"'+$taskGatewayJar+'"'),'--server.address=127.0.0.1',"--server.port=$Port",("--app.backend-url="+$BackendUrl),"--spring.profiles.active=$taskGatewayProfile") -WorkingDirectory $taskRoot -WindowStyle Hidden -RedirectStandardOutput (Join-Path $taskGatewayRuntime 'gateway.log') -RedirectStandardError (Join-Path $taskGatewayRuntime 'gateway-error.log') -PassThru}
$taskGatewayProcess.Id | Set-Content -LiteralPath $taskGatewayPidFile -Encoding ascii
Write-Host "Gateway launched on http://127.0.0.1:$Port. Logs: .runtime/gateway.log"

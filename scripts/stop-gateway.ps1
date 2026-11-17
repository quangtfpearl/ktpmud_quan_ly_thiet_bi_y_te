. (Join-Path $PSScriptRoot 'gateway-environment.ps1')
$taskGatewayPidFile=Join-Path $taskRoot '.runtime\gateway.pid'
if(-not (Test-Path -LiteralPath $taskGatewayPidFile)){Write-Host 'No recorded gateway process.';return}
$taskGatewaySavedPid=[int](Get-Content -LiteralPath $taskGatewayPidFile)
$taskGatewayExisting=Get-CimInstance Win32_Process -Filter "ProcessId=$taskGatewaySavedPid"
if($taskGatewayExisting){if(-not $taskGatewayExisting.CommandLine -or -not $taskGatewayExisting.CommandLine.Contains($taskGatewayJar)){throw 'PID belongs to another application. Refusing to stop it.'};Stop-Process -Id $taskGatewaySavedPid}
Remove-Item -LiteralPath $taskGatewayPidFile
Write-Host 'Gateway stopped. Backend and database were kept.'

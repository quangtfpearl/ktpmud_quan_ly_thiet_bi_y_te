. (Join-Path $PSScriptRoot 'gateway-environment.ps1')
Invoke-WithoutBackendSecrets {
    & $taskGatewayMaven '-B' '-ntp' "-Dmaven.repo.local=$taskGatewayRepository" '-f' $taskGatewayPom 'verify'
    if($LASTEXITCODE -ne 0){throw 'Gateway tests/package failed.'}
}
Write-Host 'Gateway verified and packaged: gateway/target/qltbyt-gateway-0.1.0-SNAPSHOT.jar'

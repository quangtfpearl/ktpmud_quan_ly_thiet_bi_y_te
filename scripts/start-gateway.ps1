param([switch]$Mock,[int]$Port=8081,[string]$BackendUrl='http://127.0.0.1:8080')
. (Join-Path $PSScriptRoot 'gateway-environment.ps1')
if(-not (Test-Path -LiteralPath $taskGatewayJar)){ & (Join-Path $PSScriptRoot 'build-gateway.ps1') }
$taskGatewayProfile = if($Mock){'mock'}else{'default'}
Invoke-WithoutBackendSecrets {
    & $taskGatewayJava '-Djava.net.preferIPv4Stack=true' '-jar' $taskGatewayJar '--server.address=127.0.0.1' "--server.port=$Port" "--app.backend-url=$BackendUrl" "--spring.profiles.active=$taskGatewayProfile"
    if($LASTEXITCODE -ne 0){throw 'Gateway exited with an error. See the output above.'}
}

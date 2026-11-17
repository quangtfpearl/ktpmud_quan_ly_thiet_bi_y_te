$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
& (Join-Path $PSScriptRoot 'build-frontend.ps1')
. (Join-Path $PSScriptRoot 'environment.ps1')
& $taskMaven '-B' '-ntp' "-Dmaven.repo.local=$taskRepository" '-f' $taskPom 'clean'
if ($LASTEXITCODE -ne 0) { throw 'Maven clean failed.' }
& (Join-Path $PSScriptRoot 'test-backend.ps1') -BundleWeb
if ($LASTEXITCODE -ne 0) { throw 'Backend tests failed. Deployment bundle was not created.' }
& $taskMaven '-B' '-ntp' "-Dmaven.repo.local=$taskRepository" '-f' $taskPom '-Pbundle-web' '-DskipTests' 'package'
if ($LASTEXITCODE -ne 0) { throw 'Deployment packaging failed.' }
Write-Host 'Da tao JAR chua giao dien va API: backend/target/qltbyt-backend-0.1.0-SNAPSHOT.jar'
& (Join-Path $PSScriptRoot 'build-gateway.ps1')
Write-Host 'Day la kiem tra ban dong goi local; chua build Docker hoac deploy Render.'

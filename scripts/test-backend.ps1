. (Join-Path $PSScriptRoot 'environment.ps1')
& $taskMaven '-B' '-ntp' "-Dmaven.repo.local=$taskRepository" '-f' $taskPom 'test'
exit $LASTEXITCODE

. (Join-Path $PSScriptRoot 'environment.ps1')
$env:JAVA_TOOL_OPTIONS = '-Djava.net.preferIPv4Stack=true'
Write-Host 'Backend: http://127.0.0.1:8080/swagger-ui/index.html'
Write-Host 'Demo usernames (new database): admin, director, manager, manager2, staff, technician. Password: APP_DEMO_PASSWORD in .env.local.'
& $taskMaven '-B' '-ntp' "-Dmaven.repo.local=$taskRepository" '-f' $taskPom 'spring-boot:run'
exit $LASTEXITCODE

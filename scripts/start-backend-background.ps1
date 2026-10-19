. (Join-Path $PSScriptRoot 'environment.ps1')
$taskJar = Join-Path $taskRoot 'backend\target\qltbyt-backend-0.1.0-SNAPSHOT.jar'
$taskPidFile = Join-Path $taskRuntime 'backend.pid'
if (-not (Test-Path -LiteralPath $taskJar)) {
    & $taskMaven '-B' '-ntp' "-Dmaven.repo.local=$taskRepository" '-f' $taskPom '-DskipTests' 'package'
    if ($LASTEXITCODE -ne 0) { throw 'Backend package failed.' }
}
if (Test-Path -LiteralPath $taskPidFile) {
    $taskOldPid = [int](Get-Content -LiteralPath $taskPidFile)
    $taskOldProcess = Get-CimInstance Win32_Process -Filter "ProcessId=$taskOldPid"
    if ($taskOldProcess -and $taskOldProcess.CommandLine -and $taskOldProcess.CommandLine.Contains($taskJar)) {
        Write-Host 'Project backend is already running.'
        return
    }
}
$taskArguments = @('-Djava.net.preferIPv4Stack=true','-jar',('"' + $taskJar + '"'))
$taskProcess = Start-Process -FilePath (Join-Path $env:JAVA_HOME 'bin\java.exe') -ArgumentList $taskArguments -WorkingDirectory $taskRoot -WindowStyle Hidden -RedirectStandardOutput (Join-Path $taskRuntime 'backend.log') -RedirectStandardError (Join-Path $taskRuntime 'backend-error.log') -PassThru
Set-Content -LiteralPath $taskPidFile -Value $taskProcess.Id -Encoding ascii
Write-Host 'Backend launched in background. Logs: .runtime/backend.log. Stop with scripts/stop-backend.ps1.'

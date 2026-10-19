$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskJar = Join-Path $taskRoot 'backend\target\qltbyt-backend-0.1.0-SNAPSHOT.jar'
$taskPidFile = Join-Path $taskRoot '.runtime\backend.pid'
if (-not (Test-Path -LiteralPath $taskPidFile)) { Write-Host 'No recorded backend process.'; return }
$taskSavedPid = [int](Get-Content -LiteralPath $taskPidFile)
$taskProcess = Get-CimInstance Win32_Process -Filter "ProcessId=$taskSavedPid"
if ($taskProcess) {
    if (-not $taskProcess.CommandLine -or -not $taskProcess.CommandLine.Contains($taskJar)) { throw 'PID belongs to another command. Refusing to stop it.' }
    Stop-Process -Id $taskSavedPid
}
Remove-Item -LiteralPath $taskPidFile
Write-Host 'Project backend stopped. Database and files were kept.'

. (Join-Path $PSScriptRoot 'frontend-environment.ps1')
$taskPidFile = Join-Path $taskRoot '.runtime\frontend.pid'
if (-not (Test-Path -LiteralPath $taskPidFile)) { Write-Host 'Khong co frontend chay nen do script quan ly.'; return }
$taskSavedPid = [int](Get-Content -LiteralPath $taskPidFile)
$taskExisting = Get-CimInstance Win32_Process -Filter "ProcessId=$taskSavedPid" -ErrorAction SilentlyContinue
$taskVite = Join-Path $taskFrontend 'node_modules\vite\bin\vite.js'
if ($taskExisting) {
    if (-not $taskExisting.CommandLine -or -not $taskExisting.CommandLine.Contains($taskVite)) { throw 'PID khong thuoc frontend du an. Khong dung tien trinh.' }
    Stop-Process -Id $taskSavedPid
}
Remove-Item -LiteralPath $taskPidFile
Write-Host 'Da dung frontend chay nen.'

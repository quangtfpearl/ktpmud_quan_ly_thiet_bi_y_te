. (Join-Path $PSScriptRoot 'frontend-environment.ps1')
$taskRuntime = Join-Path $taskRoot '.runtime'
New-Item -ItemType Directory -Path $taskRuntime -Force | Out-Null
$taskPidFile = Join-Path $taskRuntime 'frontend.pid'
$taskVite = Join-Path $taskFrontend 'node_modules\vite\bin\vite.js'
if (-not (Test-Path -LiteralPath $taskVite)) { throw 'Chay scripts/setup-frontend-tools.ps1 truoc.' }
if (Test-Path -LiteralPath $taskPidFile) {
    $taskSavedPid = [int](Get-Content -LiteralPath $taskPidFile)
    $taskExisting = Get-CimInstance Win32_Process -Filter "ProcessId=$taskSavedPid" -ErrorAction SilentlyContinue
    if ($taskExisting -and $taskExisting.CommandLine -and $taskExisting.CommandLine.Contains($taskVite)) {
        Write-Host 'Frontend dang chay: http://127.0.0.1:5173'; return
    }
}
$taskProcess = Start-Process -FilePath $taskNode -ArgumentList @(('"' + $taskVite + '"'), '--host', '127.0.0.1', '--port', '5173', '--strictPort') -WorkingDirectory $taskFrontend -WindowStyle Hidden -RedirectStandardOutput (Join-Path $taskRuntime 'frontend.log') -RedirectStandardError (Join-Path $taskRuntime 'frontend-error.log') -PassThru
$taskProcess.Id | Set-Content -LiteralPath $taskPidFile
Write-Host 'Da yeu cau khoi dong frontend: http://127.0.0.1:5173. Log: .runtime/frontend.log'

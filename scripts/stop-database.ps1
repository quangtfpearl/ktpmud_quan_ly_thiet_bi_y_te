$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskCtl = Join-Path $taskRoot '.tools\postgres\bin\pg_ctl.exe'
$taskData = Join-Path $taskRoot '.runtime\postgres-data'
if (Test-Path -LiteralPath $taskCtl) {
    & $taskCtl '-D' $taskData '-w' 'stop'
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL did not stop normally.' }
}

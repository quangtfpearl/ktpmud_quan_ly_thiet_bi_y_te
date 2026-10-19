$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskBundledNode = Join-Path $env:USERPROFILE '.cache\codex-runtimes\codex-primary-runtime\dependencies\node'
$taskLocalNode = Join-Path $taskRoot '.tools\node'
if (Test-Path -LiteralPath (Join-Path $taskLocalNode 'node.exe')) {
    $taskNode = Join-Path $taskLocalNode 'node.exe'
    $taskNpmCli = Join-Path $taskLocalNode 'node_modules\npm\bin\npm-cli.js'
    $taskPackageManager = 'npm'
} elseif (Test-Path -LiteralPath (Join-Path $taskBundledNode 'bin\node.exe')) {
    $taskNode = Join-Path $taskBundledNode 'bin\node.exe'
    $taskPnpmCli = Join-Path $taskBundledNode 'node_modules\pnpm\bin\pnpm.cjs'
    $taskPackageManager = 'pnpm'
} else {
    throw 'Chua co Node.js portable. Chay .\scripts\setup-frontend-tools.ps1 truoc.'
}
$env:PATH = (Split-Path $taskNode -Parent) + [IO.Path]::PathSeparator + $env:PATH
$taskFrontend = Join-Path $taskRoot 'frontend'
function Invoke-FrontendTask([string]$taskName) {
    Push-Location -LiteralPath $taskFrontend
    try {
        if ($taskPackageManager -eq 'pnpm') { & $taskNode $taskPnpmCli run $taskName }
        else { & $taskNode $taskNpmCli run $taskName }
        if ($LASTEXITCODE -ne 0) { throw "Frontend task failed: $taskName" }
    } finally { Pop-Location }
}

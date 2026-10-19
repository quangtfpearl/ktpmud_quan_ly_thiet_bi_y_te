$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskBundledNode = Join-Path $env:USERPROFILE '.cache\codex-runtimes\codex-primary-runtime\dependencies\node\bin\node.exe'
if (-not (Test-Path -LiteralPath $taskBundledNode) -and -not (Test-Path -LiteralPath (Join-Path $taskRoot '.tools\node\node.exe'))) {
    $taskVersion = '24.19.0'
    $taskArchive = "node-v$taskVersion-win-x64.zip"
    $taskTools = Join-Path $taskRoot '.tools'
    New-Item -ItemType Directory -Path $taskTools -Force | Out-Null
    $taskZip = Join-Path $taskTools $taskArchive
    $taskBase = "https://nodejs.org/dist/v$taskVersion"
    Invoke-WebRequest "$taskBase/SHASUMS256.txt" -UseBasicParsing -OutFile (Join-Path $taskTools 'node-SHASUMS256.txt')
    $taskLine = Get-Content -LiteralPath (Join-Path $taskTools 'node-SHASUMS256.txt') | Where-Object { $_ -match "\s+$([regex]::Escape($taskArchive))$" }
    if (-not $taskLine) { throw 'Khong tim thay checksum chinh thuc cua Node.js.' }
    Invoke-WebRequest "$taskBase/$taskArchive" -UseBasicParsing -OutFile $taskZip
    $taskExpected = ($taskLine -split '\s+')[0]
    if ((Get-FileHash -LiteralPath $taskZip -Algorithm SHA256).Hash -ne $taskExpected) { throw 'Node.js checksum khong khop.' }
    Expand-Archive -LiteralPath $taskZip -DestinationPath $taskTools -Force
    Rename-Item -LiteralPath (Join-Path $taskTools "node-v$taskVersion-win-x64") -NewName 'node'
}
. (Join-Path $PSScriptRoot 'frontend-environment.ps1')
Push-Location -LiteralPath $taskFrontend
try {
    if ($taskPackageManager -eq 'pnpm') {
        & $taskNode $taskPnpmCli install --frozen-lockfile --store-dir (Join-Path $taskRoot '.tools\pnpm-store')
    } else {
        # Use the same committed pnpm lockfile on other machines; do not create a second lockfile.
        & $taskNode $taskNpmCli exec --yes --package=pnpm@11.25.0 -- pnpm install --frozen-lockfile --store-dir (Join-Path $taskRoot '.tools\pnpm-store')
    }
    if ($LASTEXITCODE -ne 0) { throw 'Khong tai duoc thu vien frontend.' }
} finally { Pop-Location }
Write-Host 'Da san sang. Chay .\scripts\start-frontend.ps1.'

$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskRuntime = Join-Path $taskRoot '.runtime'
New-Item -ItemType Directory -Path $taskRuntime -Force | Out-Null
if (-not (Test-Path -LiteralPath (Join-Path $taskRoot '.tools\java\bin\java.exe'))) { throw 'Run scripts/setup-tools.ps1 first.' }
$env:JAVA_HOME = Join-Path $taskRoot '.tools\java'
$env:PATH = (Join-Path $env:JAVA_HOME 'bin') + [IO.Path]::PathSeparator + $env:PATH
$taskEnvFile = Join-Path $taskRoot '.env.local'
if (-not (Test-Path -LiteralPath $taskEnvFile)) {
    function New-LocalSecret {
        $taskBytes = New-Object byte[] 32
        $taskRandom = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $taskRandom.GetBytes($taskBytes); return [BitConverter]::ToString($taskBytes).Replace('-','').ToLowerInvariant() }
        finally { $taskRandom.Dispose() }
    }
    @(
        'DB_URL=jdbc:postgresql://127.0.0.1:54329/qltbyt'
        'DB_USERNAME=qltbyt'
        ('DB_PASSWORD=' + (New-LocalSecret))
        ('JWT_SECRET=' + (New-LocalSecret))
        'APP_DEMO_ENABLED=true'
        ('APP_DEMO_PASSWORD=' + (New-LocalSecret))
    ) | Set-Content -LiteralPath $taskEnvFile -Encoding utf8
    Write-Host 'Created .env.local with random local-development credentials. Do not share or commit this file.'
}
foreach ($taskLine in Get-Content -LiteralPath $taskEnvFile) {
    if ($taskLine.Trim() -and -not $taskLine.TrimStart().StartsWith('#')) {
        $taskParts = $taskLine.Split('=',2)
        if ($taskParts.Length -ne 2 -or $taskParts[0] -notmatch '^[A-Z_]+$') { throw 'Invalid .env.local line.' }
        [Environment]::SetEnvironmentVariable($taskParts[0],$taskParts[1],'Process')
    }
}
$taskMaven = Join-Path $taskRoot '.tools\maven\bin\mvn.cmd'
$taskRepository = Join-Path $taskRoot '.tools\m2'
$taskPom = Join-Path $taskRoot 'backend\pom.xml'

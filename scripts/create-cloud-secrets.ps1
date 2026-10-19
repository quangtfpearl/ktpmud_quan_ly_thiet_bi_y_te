$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskRuntime = Join-Path $taskRoot '.runtime'
$taskSecretFile = Join-Path $taskRuntime 'render-secrets.txt'
New-Item -ItemType Directory -Path $taskRuntime -Force | Out-Null
if (Test-Path -LiteralPath $taskSecretFile) {
    Write-Host 'Da co file .runtime/render-secrets.txt. Giu nguyen gia tri da tao, khong tu doi mat khau DB da seed.'
    return
}
function New-CloudSecret([int]$taskByteCount) {
    $taskBytes = New-Object byte[] $taskByteCount
    $taskRandom = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $taskRandom.GetBytes($taskBytes); return [BitConverter]::ToString($taskBytes).Replace('-','').ToLowerInvariant() }
    finally { $taskRandom.Dispose() }
}
@(
    '# Chi luu tren may nay; khong dua len GitHub, khong gui vao chat.'
    ('JWT_SECRET=' + (New-CloudSecret 32))
    ('APP_DEMO_PASSWORD=' + (New-CloudSecret 20))
) | Set-Content -LiteralPath $taskSecretFile -Encoding utf8
Write-Host 'Da tao .runtime/render-secrets.txt voi khoa va mat khau online rieng. Khong dung lai .env.local.'

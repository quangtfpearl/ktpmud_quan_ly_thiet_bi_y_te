. (Join-Path $PSScriptRoot 'frontend-environment.ps1')
if (-not (Test-Path -LiteralPath (Join-Path $taskFrontend 'node_modules\vite'))) {
    throw 'Chay .\scripts\setup-frontend-tools.ps1 de tai thu vien truoc.'
}
Write-Host 'Giao dien: http://127.0.0.1:5173 — giu cua so nay mo. Ctrl+C de dung.'
Write-Host 'Backend can chay o cong 8080. Khong khoi dong backend lan hai neu da chay.'
Invoke-FrontendTask 'dev'

. (Join-Path $PSScriptRoot 'environment.ps1')
$taskPg = Join-Path $taskRoot '.tools\postgres'
if (-not (Test-Path -LiteralPath (Join-Path $taskPg 'bin\pg_ctl.exe'))) {
    $taskBinaryRoot = Join-Path $taskRepository 'io\zonky\test\postgres\embedded-postgres-binaries-windows-amd64'
    if (-not (Test-Path $taskBinaryRoot)) {
        & $taskMaven '-B' '-ntp' "-Dmaven.repo.local=$taskRepository" '-f' $taskPom 'test-compile'
        if ($LASTEXITCODE -ne 0) { throw 'Could not prepare PostgreSQL binaries.' }
    }
    $taskBinary = Get-ChildItem -LiteralPath $taskBinaryRoot -Recurse -Filter '*.jar' | Sort-Object FullName | Select-Object -Last 1
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $taskArchive = [IO.Compression.ZipFile]::OpenRead($taskBinary.FullName)
    $taskCompressed = Join-Path $taskRuntime 'postgres.txz'
    try {
        $taskEntry = $taskArchive.Entries | Where-Object { $_.Name -like '*.txz' } | Select-Object -First 1
        [IO.Compression.ZipFileExtensions]::ExtractToFile($taskEntry,$taskCompressed,$true)
    } finally { $taskArchive.Dispose() }
    New-Item -ItemType Directory -Path $taskPg -Force | Out-Null
    & (Join-Path $env:WINDIR 'System32\tar.exe') '-xf' $taskCompressed '-C' $taskPg
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL extraction failed.' }
    Remove-Item -LiteralPath $taskCompressed
}
$taskData = Join-Path $taskRuntime 'postgres-data'
$taskCtl = Join-Path $taskPg 'bin\pg_ctl.exe'
$taskNewDatabase = -not (Test-Path -LiteralPath (Join-Path $taskData 'PG_VERSION'))
if ($taskNewDatabase) {
    $taskPasswordFile = Join-Path $taskRuntime 'initdb-password.tmp'
    try {
        [IO.File]::WriteAllText($taskPasswordFile,$env:DB_PASSWORD + [Environment]::NewLine,[Text.UTF8Encoding]::new($false))
        & (Join-Path $taskPg 'bin\initdb.exe') '-D' $taskData '-U' $env:DB_USERNAME '-E' 'UTF8' '--locale=C' '--auth=scram-sha-256' "--pwfile=$taskPasswordFile"
        if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL initdb failed.' }
    } finally { if (Test-Path -LiteralPath $taskPasswordFile) { Remove-Item -LiteralPath $taskPasswordFile } }
}
& $taskCtl '-D' $taskData 'status' *> $null
if ($LASTEXITCODE -ne 0) {
    & $taskCtl '-D' $taskData '-l' (Join-Path $taskRuntime 'postgres.log') '-o' '-h 127.0.0.1 -p 54329' '-w' 'start'
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL could not start. Inspect .runtime/postgres.log.' }
}
$taskDriver = Get-ChildItem -LiteralPath (Join-Path $taskRepository 'org\postgresql\postgresql') -Recurse -Filter 'postgresql-*.jar' | Sort-Object FullName | Select-Object -Last 1
& (Join-Path $env:JAVA_HOME 'bin\java.exe') '-Djava.net.preferIPv4Stack=true' '-cp' $taskDriver.FullName (Join-Path $PSScriptRoot 'CreateLocalDatabase.java')
if ($LASTEXITCODE -ne 0) { throw 'Cannot create/connect to local qltbyt database.' }
Write-Host 'PostgreSQL ready at 127.0.0.1:54329. Data persists in .runtime/postgres-data.'

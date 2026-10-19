$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path $PSScriptRoot -Parent
$taskTools = Join-Path $taskRoot '.tools'
New-Item -ItemType Directory -Path $taskTools -Force | Out-Null
if (-not (Test-Path (Join-Path $taskTools 'java\bin\java.exe'))) {
    $taskAssets = Invoke-RestMethod 'https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse'
    $taskPackage = $taskAssets[0].binary.package
    $taskZip = Join-Path $taskTools 'jdk.zip'
    Write-Host 'Downloading Java 21 into this project...'
    Invoke-WebRequest $taskPackage.link -OutFile $taskZip
    if ((Get-FileHash $taskZip -Algorithm SHA256).Hash -ne $taskPackage.checksum) { throw 'Java checksum mismatch.' }
    Expand-Archive -LiteralPath $taskZip -DestinationPath $taskTools
    $taskExtracted = Get-ChildItem $taskTools -Directory | Where-Object { $_.Name -like 'jdk-*' } | Select-Object -First 1
    Move-Item -LiteralPath $taskExtracted.FullName -Destination (Join-Path $taskTools 'java')
    Remove-Item -LiteralPath $taskZip
}
if (-not (Test-Path (Join-Path $taskTools 'maven\bin\mvn.cmd'))) {
    $taskMavenVersion = '3.9.11'
    $taskUrl = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$taskMavenVersion/apache-maven-$taskMavenVersion-bin.zip"
    $taskZip = Join-Path $taskTools 'maven.zip'
    Write-Host 'Downloading Maven into this project...'
    Invoke-WebRequest $taskUrl -OutFile $taskZip
    $taskExpected = (Invoke-WebRequest "$taskUrl.sha512").Content.Trim().Split(' ')[0]
    if ((Get-FileHash $taskZip -Algorithm SHA512).Hash -ne $taskExpected) { throw 'Maven checksum mismatch.' }
    Expand-Archive -LiteralPath $taskZip -DestinationPath $taskTools
    Move-Item -LiteralPath (Join-Path $taskTools "apache-maven-$taskMavenVersion") -Destination (Join-Path $taskTools 'maven')
    Remove-Item -LiteralPath $taskZip
}
Write-Host 'Java and Maven are ready. No system-wide settings were changed.'

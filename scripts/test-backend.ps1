param([switch]$BundleWeb)
. (Join-Path $PSScriptRoot 'environment.ps1')
$taskTestArguments = @('-B', '-ntp', "-Dmaven.repo.local=$taskRepository", '-f', $taskPom)
if ($BundleWeb) { $taskTestArguments += '-Pbundle-web' }
& $taskMaven @taskTestArguments 'test'
exit $LASTEXITCODE

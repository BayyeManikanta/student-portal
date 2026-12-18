$ErrorActionPreference = 'Stop'
$driverRoot = Join-Path $env:USERPROFILE '.m2\repository\com\mysql\mysql-connector-j'
$driver = Get-ChildItem -LiteralPath $driverRoot -Recurse -Filter 'mysql-connector-j-*.jar' |
    Where-Object { $_.Name -notmatch '-(sources|javadoc)\.jar$' } |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $driver) { throw 'MySQL JDBC driver not found in the Maven cache.' }
$javaCommand = if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    Join-Path $env:JAVA_HOME 'bin\java.exe'
} else { (Get-Command java -ErrorAction Stop).Source }
& $javaCommand --class-path $driver.FullName (Join-Path $PSScriptRoot 'CheckDatabase.java')

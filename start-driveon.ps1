$ErrorActionPreference = "Stop"

$ToolsRoot = "C:\Users\gowsh\.driveon-tools"
$JdkPath = "$ToolsRoot\jdk\jdk-17.0.21.1+2"
$MavenBin = "$ToolsRoot\maven\apache-maven-3.9.16\bin"
$MysqlBase = "$ToolsRoot\mysql\mysql-8.4.9-winx64"
$MysqlData = "$ToolsRoot\mysql-data"

if (Test-Path $JdkPath) {
    $env:JAVA_HOME = $JdkPath
    $env:PATH = "$JdkPath\bin;$env:PATH"
}
if (Test-Path $MavenBin) {
    $env:PATH = "$MavenBin;$env:PATH"
}

if (Test-Path "$MysqlBase\bin\mysqld.exe") {
    $mysqlRunning = Get-Process mysqld -ErrorAction SilentlyContinue
    if (-not $mysqlRunning) {
        Write-Host "Starting portable MySQL 8.4 on port 3306..." -ForegroundColor Cyan
        Start-Process -FilePath "$MysqlBase\bin\mysqld.exe" `
            -ArgumentList "--basedir=`"$MysqlBase`" --datadir=`"$MysqlData`" --port=3306" `
            -WindowStyle Hidden
        Start-Sleep -Seconds 3
    }
}

Write-Host "Starting DRIVEON Spring Boot application on http://localhost:8080 ..." -ForegroundColor Green
mvn spring-boot:run

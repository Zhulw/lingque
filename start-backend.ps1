# 加载 .env（UTF-8 编码，兼容 BOM）并启动后端服务
$envFile = Join-Path $PSScriptRoot '.env'
if (Test-Path $envFile) {
    Get-Content $envFile -Encoding UTF8 | ForEach-Object {
        $line = $_.Trim()
        if ($line -match '^\s*([^#]\w+)=(.*)$') {
            [Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
        }
    }
}

$backendDir = Join-Path $PSScriptRoot 'backend'
Set-Location $backendDir
mvn spring-boot:run -DskipTests

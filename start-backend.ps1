Get-Content ".env" | ForEach-Object {
    if ($_ -match '^([^=]+)=(.+)$') {
        $name = $matches[1].Trim()
        $value = $matches[2].Trim()
        [Environment]::SetEnvironmentVariable($name, $value, "Process")
    }
}

java "-Dfile.encoding=UTF-8" "-Dsun.jnu.encoding=UTF-8" -jar backend/target/lingque-geo-java-api-0.1.0.jar
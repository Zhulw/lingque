# 灵雀 GEO API 冒烟测试脚本
# 用法：.\api-smoke-test.ps1
# 要求：后端已启动在 http://localhost:4000，PostgreSQL 可连接

$baseUrl = 'http://localhost:4000/api/v1'
$loginBody = '{"username":"admin","password":"admin123"}'

function Invoke-Api($method, $path, $body = $null, $auth = $true) {
    $headers = @{ 'Content-Type' = 'application/json' }
    if ($auth -and $script:token) {
        $headers['Authorization'] = 'Bearer ' + $script:token
    }
    $uri = $baseUrl + $path
    try {
        if ($body) {
            $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes($body)
            $response = Invoke-WebRequest -Uri $uri -Method $method -Headers $headers -Body $bodyBytes -UseBasicParsing -TimeoutSec 30
        } else {
            $response = Invoke-WebRequest -Uri $uri -Method $method -Headers $headers -UseBasicParsing -TimeoutSec 30
        }
        return @{ status = [int]$response.StatusCode; body = $response.Content }
    } catch {
        $err = $_
        $status = if ($err.Exception.Response) { [int]$err.Exception.Response.StatusCode } else { 0 }
        $body = if ($err.ErrorDetails) { $err.ErrorDetails.Message } else { $err.Exception.Message }
        return @{ status = $status; body = $body }
    }
}

Write-Host '=== 1. Health Check ===' -ForegroundColor Cyan
$r = Invoke-Api GET '/health' $null $false
Write-Host ('GET /health => ' + $r.status)

Write-Host "`n=== 2. Login ===" -ForegroundColor Cyan
$r = Invoke-Api POST '/auth/login' $loginBody $false
Write-Host ('POST /auth/login => ' + $r.status)
if ($r.status -eq 200) {
    $json = $r.body | ConvertFrom-Json
    $script:token = $json.data.token
    Write-Host 'Token obtained'
} else {
    Write-Host 'Login failed, exiting'
    exit 1
}

$endpoints = @(
    @{ method = 'GET'; path = '/users?page=1&size=10'; name = 'User list' },
    @{ method = 'GET'; path = '/articles?page=1&size=10'; name = 'Article list' },
    @{ method = 'GET'; path = '/content/articles'; name = 'Content articles' },
    @{ method = 'GET'; path = '/brands'; name = 'Brands' },
    @{ method = 'GET'; path = '/knowledge/brand/items'; name = 'Knowledge items' },
    @{ method = 'GET'; path = '/keywords'; name = 'Keywords' },
    @{ method = 'GET'; path = '/visibility/runs'; name = 'Visibility runs' },
    @{ method = 'GET'; path = '/monitoring/records'; name = 'Monitoring records' },
    @{ method = 'GET'; path = '/optimizer/tasks'; name = 'Optimizer tasks' },
    @{ method = 'GET'; path = '/eeat/assessments'; name = 'EEAT assessments' },
    @{ method = 'GET'; path = '/automations'; name = 'Automations' },
    @{ method = 'GET'; path = '/crawler/tasks'; name = 'Crawler tasks' },
    @{ method = 'GET'; path = '/media?page=1&size=10'; name = 'Media outlets' },
    @{ method = 'GET'; path = '/notifications'; name = 'Notifications' },
    @{ method = 'GET'; path = '/files'; name = 'Files' },
    @{ method = 'GET'; path = '/publishing/tasks'; name = 'Publishing tasks' },
    @{ method = 'GET'; path = '/site-configs'; name = 'Site configs' },
    @{ method = 'GET'; path = '/search?keyword=GEO'; name = 'Search' },
    @{ method = 'GET'; path = '/dashboard/stats'; name = 'Dashboard stats' },
    @{ method = 'GET'; path = '/wallet'; name = 'Wallet' },
    @{ method = 'GET'; path = '/subscription/plans'; name = 'Subscription plans' },
    @{ method = 'POST'; path = '/assistant/chat'; body = '{"sessionId":"test","message":"How to improve GEO visibility"}'; name = 'Assistant chat' },
    @{ method = 'GET'; path = '/alert/rules'; name = 'Alert rules' },
    @{ method = 'GET'; path = '/competitor/profiles'; name = 'Competitor profiles' },
    @{ method = 'GET'; path = '/content-health/reports'; name = 'Content health reports' },
    @{ method = 'GET'; path = '/cross-border/locales'; name = 'Cross border locales' },
    @{ method = 'GET'; path = '/schema/templates'; name = 'Schema templates' },
    @{ method = 'GET'; path = '/content/templates'; name = 'Content templates' }
)

Write-Host "`n=== 3. Core Module GET APIs ===" -ForegroundColor Cyan
$failures = @()
foreach ($ep in $endpoints) {
    $body = if ($ep.body) { $ep.body } else { $null }
    $r = Invoke-Api $ep.method $ep.path $body
    $statusStr = if ($r.status -ge 200 -and $r.status -lt 300) { 'OK' } elseif ($r.status -eq 400) { 'BAD_REQUEST' } elseif ($r.status -eq 404) { 'NOT_FOUND' } else { 'FAIL' }
    Write-Host ($ep.method + ' ' + $ep.path + ' [' + $ep.name + '] => ' + $r.status + ' (' + $statusStr + ')')
    if ($r.status -ge 500) {
        $failures += ($ep.method + ' ' + $ep.path + ' => ' + $r.status)
    }
}

Write-Host "`n=== 4. Summary ===" -ForegroundColor Cyan
if ($failures.Count -eq 0) {
    Write-Host 'No 5xx errors found' -ForegroundColor Green
} else {
    Write-Host ('Found ' + $failures.Count + ' 5xx errors:') -ForegroundColor Red
    $failures | ForEach-Object { Write-Host ('  - ' + $_) -ForegroundColor Red }
}

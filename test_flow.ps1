# Login as superadmin
$captcha = Invoke-RestMethod -Uri 'http://localhost:4000/api/v1/auth/captcha/slider' -Method Get
$body = @{sessionId=$captcha.data.sessionId;moveX=$captcha.data.targetX} | ConvertTo-Json
$verify = Invoke-RestMethod -Uri 'http://localhost:4000/api/v1/auth/captcha/verify' -Method Post -Body $body -ContentType 'application/json'
$captchaToken = $verify.data.captchaToken
$loginBody = @{username='superadmin';password='admin12345678';captchaToken=$captchaToken} | ConvertTo-Json
$loginResult = Invoke-RestMethod -Uri 'http://localhost:4000/api/v1/auth/login' -Method Post -Body $loginBody -ContentType 'application/json'
$superToken = $loginResult.data.token
Write-Output "SUPERADMIN_TOKEN=$superToken"

# Create TENANT_MEMBER under tenant 2 (ceshi)
$body = '{"tenantId":1785165044,"username":"membertest","password":"Member@123","realName":"测试普通成员","role":"TENANT_MEMBER"}'
$result = Invoke-RestMethod -Uri 'http://localhost:4000/api/v1/users' -Method Post -ContentType 'application/json' -Headers @{Authorization="Bearer $superToken"} -Body $body
Write-Output "MEMBER_CREATED: id=$($result.data.id) role=$($result.data.role) tenant=$($result.data.tenantId)"

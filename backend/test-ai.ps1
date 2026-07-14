$TOKEN = "eyJhbGciOiJIUzUxMiJ9.eyJyb2xlIjoiVEVOQU5UX0FETUlOIiwidGVuYW50SWQiOjEsInVzZXJJZCI6MSwic3ViIjoiYWRtaW4iLCJpYXQiOjE3ODM2NTY0NDMsImV4cCI6MTc4Mzc0Mjg0M30.aX-ZquZazjMJcvBKYfJGFadsJqcik79N3EY8TC-rc3ZJ5KgLyjjPTErMKzSqoRRaERazOaupNqWVb9UJNNJyow"
$BASE = "http://localhost:4000/api/v1"
$AUTH = "Authorization: Bearer $TOKEN"

Write-Host "=== 1. Content Health Audit (with AI) ===" -ForegroundColor Cyan
$body = '{"title":"How to Optimize Content for AI Search Engines","content":"Generative Engine Optimization (GEO) is the practice of optimizing web content to increase its visibility and citation frequency in AI-generated responses. Unlike traditional SEO which focuses on search engine rankings, GEO targets large language models like GPT-4, Claude, and Gemini. Key strategies include: 1) Adding authoritative citations and references, 2) Using structured data and schema markup, 3) Writing clear, factual statements with statistical evidence, 4) Building E-E-A-T signals through expert authorship, 5) Matching question-answer patterns that AI models prefer. Research shows that content implementing these strategies see a 40% increase in AI citation rates."}'
[System.IO.File]::WriteAllText("d:\code\lingque\backend\test-body.json", $body)
$r = curl.exe -s -X POST "$BASE/content-health/audit" -H "Content-Type: application/json" -H $AUTH -d "@d:\code\lingque\backend\test-body.json"
Write-Host "POST /content-health/audit:"
Write-Host $r

Write-Host "`n=== 2. Schema Generate (with AI) ===" -ForegroundColor Cyan
$body = '{"schemaType":"FAQ","content":"What is GEO? GEO stands for Generative Engine Optimization, a practice of optimizing content for AI search engines. How does GEO differ from SEO? While SEO targets traditional search engines like Google, GEO focuses on large language models and AI-generated responses."}'
[System.IO.File]::WriteAllText("d:\code\lingque\backend\test-body.json", $body)
$r = curl.exe -s -X POST "$BASE/schema/generate" -H "Content-Type: application/json" -H $AUTH -d "@d:\code\lingque\backend\test-body.json"
Write-Host "POST /schema/generate:"
Write-Host $r

Write-Host "`n=== 3. Dashboard Stats (updated) ===" -ForegroundColor Cyan
$r = curl.exe -s "$BASE/dashboard/stats" -H $AUTH
Write-Host "GET /dashboard/stats:"
Write-Host $r

Write-Host "`n=== AI tests completed ===" -ForegroundColor Green

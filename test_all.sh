#!/bin/bash
# 全功能测试脚本
BASE="http://localhost:4000/api/v1"
PASS=0; FAIL=0
RED='\033[0;31m'; GREEN='\033[0;32m'; NC='\033[0m'

check() { local name="$1" code="$2" expect="$3"
  if [ "$code" = "$expect" ]; then echo -e "  ${GREEN}PASS${NC} $name"; ((PASS++))
  else echo -e "  ${RED}FAIL${NC} $name (got $code, expected $expect)"; ((FAIL++)); fi; }
check_ok() { check "$1" "$2" "200"; }

echo "=== 1. 获取验证码 ==="
CAPTCHA=$(curl -s "$BASE/auth/captcha/slider")
SID=$(echo "$CAPTCHA" | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['sessionId'])")
TX=$(echo "$CAPTCHA" | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['targetX'])")

echo "=== 2. 验证验证码 ==="
VERIFY=$(curl -s -X POST "$BASE/auth/captcha/verify" -H "Content-Type: application/json" -d "{\"sessionId\":\"$SID\",\"moveX\":$TX}")
CAP_TOKEN=$(echo "$VERIFY" | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['captchaToken'])")

echo "=== 3. 登录 ==="
LOGIN=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"admin123\",\"captchaToken\":\"$CAP_TOKEN\"}")
TOKEN=$(echo "$LOGIN" | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
CODE=$(echo "$LOGIN" | python3 -c "import sys,json; print(json.load(sys.stdin)['code'])")
if [ "$CODE" != "0" ]; then echo -e "  ${RED}LOGIN FAILED${NC}: $LOGIN"; exit 1; fi
echo -e "  ${GREEN}OK${NC}"

call() { curl -s -w "\n%{http_code}" -H "Authorization: Bearer $TOKEN" "$@"; }
g() { local r=$(call -X GET "$1"); check_ok "$2" "$(echo "$r" | tail -1)"; }
p() { local r=$(call -X POST "$1"); check_ok "$2" "$(echo "$r" | tail -1)"; }

echo -e "\n============ 健康检查 ============"
g "$BASE/actuator/health" "Health Check"
check_ok "前端服务" "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/)"

echo -e "\n============ 内容生成/文章 ============"
g "$BASE/content/articles" "文章列表"
g "$BASE/content/templates" "模板列表"
g "$BASE/content/generations/nonexist" "生成任务查询"

echo -e "\n============ 发布文章/记录 ============"
g "$BASE/content/publish-records/stats" "发布统计"
g "$BASE/content/publish-records" "发布记录"

echo -e "\n============ 预警/通知 ============"
g "$BASE/alert/rules" "预警规则"
g "$BASE/alert/events/active-count" "活跃事件数"
g "$BASE/alert/events" "预警事件"
g "$BASE/notifications" "通知列表(分页)"
g "$BASE/notifications/settings" "通知设置"

echo -e "\n============ 可见度检测 ============"
g "$BASE/visibility/runs?limit=3" "可见度运行"

echo -e "\n============ 爬虫 ============"
g "$BASE/crawler/tasks?offset=0&limit=5" "爬虫任务"

echo -e "\n============ 竞品情报 ============"
g "$BASE/competitor/profiles" "竞品画像"

echo -e "\n============ 品牌 ============"
g "$BASE/brands/current" "品牌画像"

echo -e "\n============ 知识库 ============"
g "$BASE/knowledge/brand/items" "知识库"

echo -e "\n============ 套餐/充值 ============"
g "$BASE/subscription/plans" "套餐列表"
g "$BASE/subscription/tenant/usage-quotas" "额度查询"
g "$BASE/recharge/wallet" "充值钱包"

echo -e "\n============ 租户/用户 ============"
g "$BASE/tenants/current" "租户信息"
g "$BASE/auth/me" "用户信息"
g "$BASE/users?pageNo=1&pageSize=5" "成员列表"

echo -e "\n============ 钱包/交易 ============"
g "$BASE/wallet" "钱包余额"
g "$BASE/wallet/transactions?pageNo=1&pageSize=5" "交易记录"

echo ""
echo "========================================"
echo -e "  Pass: ${GREEN}$PASS${NC}  Fail: ${RED}$FAIL${NC}"
[ "$FAIL" -gt 0 ] && echo -e "  ${RED}$FAIL endpoint(s) failed!${NC}" || echo -e "  ${GREEN}All $PASS endpoints OK${NC}"
echo "========================================"
[ "$FAIL" -gt 0 ] && exit 1 || exit 0

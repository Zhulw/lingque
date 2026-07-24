#!/bin/bash
# ============================================================
# 可见度变化通知 - 功能验证测试脚本
# 用法: bash test_visibility_notification.sh
# ============================================================

API_BASE="${API_BASE:-http://localhost:4000/api/v1}"
PASS=0
FAIL=0

green()  { echo -e "\033[32m$1\033[0m"; }
red()    { echo -e "\033[31m$1\033[0m"; }
yellow() { echo -e "\033[33m$1\033[0m"; }

call_api() {
  local desc="$1" data="$2"
  echo ""
  echo "============================================================"
  echo " 测试: $desc"
  echo "============================================================"
  echo "请求: $data"
  local resp
  resp=$(curl -s -w "\n%{http_code}" -X POST "$API_BASE/notifications/test-visibility-change" \
    -H "Content-Type: application/json" \
    -d "$data")
  local http_code
  http_code=$(echo "$resp" | tail -1)
  local body
  body=$(echo "$resp" | sed '$d')

  echo "HTTP状态: $http_code"
  echo "响应: $body" | head -30

  if echo "$body" | grep -q '"code":0'; then
    green "  [PASS] $desc"
    ((PASS++))
  else
    red "  [FAIL] $desc"
    ((FAIL++))
  fi
}

# 获取未读数量
get_unread() {
  echo ""
  echo "============================================================"
  echo " 查询未读通知数量"
  echo "============================================================"
  curl -s "$API_BASE/notifications/unread-count" | python3 -m json.tool 2>/dev/null || \
  curl -s "$API_BASE/notifications/unread-count"
}

echo "============================================================"
echo "  实时可见度变化通知 - 功能验证"
echo "============================================================"
echo "服务地址: $API_BASE"
echo ""
yellow "提示: 这些测试用例会向数据库写入真实通知记录。"
yellow "      测试完成后可手动清理或在通知中心标记已读。"
echo ""

# ---------------------- 测试用例 ----------------------

# 用例1: 品牌可见度下降 (最核心场景)
call_api "品牌可见度下降通知" '{
  "tenantId": 1,
  "userId": 1,
  "brandName": "青禾餐饮",
  "changeType": "decrease",
  "oldValue": 45.2,
  "newValue": 28.5,
  "keyword": "健康饮食推荐",
  "competitorName": "绿野食集"
}'

# 用例2: 品牌可见度上升
call_api "品牌可见度上升通知" '{
  "tenantId": 1,
  "userId": 1,
  "brandName": "智联科技",
  "changeType": "increase",
  "oldValue": 12.3,
  "newValue": 31.8,
  "keyword": "AI解决方案",
  "competitorName": "百度智能云"
}'

# 用例3: 品牌被竞品替代
call_api "品牌被竞品替代通知" '{
  "tenantId": 1,
  "userId": 1,
  "brandName": "悦己美妆",
  "changeType": "replaced",
  "oldValue": 55.0,
  "newValue": 18.2,
  "keyword": "敏感肌护肤品推荐",
  "competitorName": "薇诺娜"
}'

# 用例4: 无竞品信息的纯可见度下降
call_api "可见度下降(无竞品)" '{
  "tenantId": 2,
  "userId": 2,
  "brandName": "极光出行",
  "changeType": "decrease",
  "oldValue": 67.8,
  "newValue": 42.1,
  "keyword": "新能源车评测"
}'

# 用例5: 多品牌测试 - 小幅波动
call_api "小幅可见度波动" '{
  "tenantId": 1,
  "userId": 1,
  "brandName": "方舟教育",
  "changeType": "decrease",
  "oldValue": 23.5,
  "newValue": 20.1,
  "keyword": "K12在线教育",
  "competitorName": "学而思"
}'

# ---------------------- 验证环节 ----------------------
echo ""
echo "============================================================"
echo "  验证结果汇总"
echo "============================================================"

# 查询未读通知数
echo ""
echo "--- 查询未读通知数量 ---"
UNREAD=$(curl -s "$API_BASE/notifications/unread-count")
echo "未读数量响应: $UNREAD"

# 查询visibility_change类型的通知列表
echo ""
echo "--- 查询可见度变化类通知列表 ---"
NOTIFS=$(curl -s "$API_BASE/notifications?type=visibility_change&pageNo=1&pageSize=10")
echo "通知列表响应: $NOTIFS" | head -80

echo ""
echo "============================================================"
green " 通过: $PASS  |  失败: $FAIL"
echo "============================================================"

if [ "$FAIL" -gt 0 ]; then
  red "存在失败用例，请检查服务日志"
  exit 1
else
  green "全部测试通过!"
  exit 0
fi

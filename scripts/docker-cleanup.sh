#!/bin/bash
#
# Docker 磁盘清理脚本
# 每日凌晨 3 点执行，磁盘使用率超过阈值时清理编译缓存和无用镜像
#
# 安装到 crontab:
#   crontab -e
#   0 3 * * * /opt/lingque/scripts/docker-cleanup.sh >> /var/log/docker-cleanup.log 2>&1
#

set -e

THRESHOLD=75          # 磁盘使用率超过此阈值才执行清理
LOG_FILE="/var/log/docker-cleanup.log"
FREE_BEFORE=""
FREE_AFTER=""

log() {
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] $1"
}

# 获取磁盘使用率（百分比数字），兼容不同 df 版本
get_disk_usage() {
    df / | tail -1 | awk '{print $5}' | tr -d '%'
}

# 获取可用空间
get_free_space() {
    df -h / | tail -1 | awk '{print $4}'
}

usage_pct=$(get_disk_usage)
FREE_BEFORE=$(get_free_space)

log "磁盘使用率: ${usage_pct}%, 可用空间: ${FREE_BEFORE}"

if [ "$usage_pct" -lt "$THRESHOLD" ]; then
    log "磁盘使用率 ${usage_pct}% < ${THRESHOLD}%，无需清理，退出。"
    exit 0
fi

log "磁盘使用率 ${usage_pct}% >= ${THRESHOLD}%，开始清理..."

# 1. 清理 Docker 编译缓存（占用最大，每次 build 累积新层）
log "清理 Docker 编译缓存 (builder prune)..."
docker builder prune -a -f

# 2. 清理悬空镜像（<none>:<none>，无标签的中间层）
log "清理悬空镜像..."
docker image prune -f

# 3. 清理已停止的容器
log "清理已停止的容器..."
docker container prune -f

# 4. 清理未使用的存储卷（仅清理无引用的）
log "清理未使用的存储卷..."
docker volume prune -f

FREE_AFTER=$(get_free_space)
usage_after=$(get_disk_usage)

log "清理完成。可用空间: ${FREE_BEFORE} -> ${FREE_AFTER}, 使用率: ${usage_after}%"

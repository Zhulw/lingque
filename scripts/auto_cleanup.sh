#!/bin/bash
# 自动清理 Docker 和系统日志脚本
LOG_FILE="/var/log/auto_cleanup.log"

echo "=====================================" >> $LOG_FILE
echo "[$(date '+%Y-%m-%d %H:%M:%S')] 开始执行自动清理任务..." >> $LOG_FILE

# 清理 Docker 构建缓存
echo "-> 清理 Docker 构建缓存..." >> $LOG_FILE
docker builder prune -f >> $LOG_FILE 2>&1

# 清理无用的镜像、容器和网络
echo "-> 清理悬空镜像和停止的容器..." >> $LOG_FILE
docker system prune -a -f >> $LOG_FILE 2>&1

# 清理超过 7 天的系统日志
echo "-> 清理系统过期日志..." >> $LOG_FILE
journalctl --vacuum-time=7d >> $LOG_FILE 2>&1

echo "[$(date '+%Y-%m-%d %H:%M:%S')] 自动清理任务执行完毕。" >> $LOG_FILE
echo "=====================================" >> $LOG_FILE


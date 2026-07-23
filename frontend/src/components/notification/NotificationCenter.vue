<template>
  <div class="notification-center">
    <button class="notification-btn" type="button" @click="togglePanel" :class="{ active: showPanel }">
      <span class="icon">🔔</span>
      <span v-if="unreadCount > 0" class="badge">{{ unreadCount }}</span>
    </button>

    <div v-if="showPanel" class="notification-panel" @click.self="showPanel = false">
      <div class="panel-header">
        <h3>通知中心</h3>
        <button v-if="notifications.length > 0" class="mark-all-btn" @click="handleMarkAllRead">
          全部已读
        </button>
      </div>

      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="notifications.length === 0" class="empty">暂无通知</div>
      <div v-else class="notification-list">
        <div
          v-for="n in notifications"
          :key="n.id"
          class="notification-item"
          :class="{ unread: !n.isRead, [n.level.toLowerCase()]: true }"
          @click="handleClick(n)"
        >
          <div class="notification-icon">{{ levelIcon(n.level) }}</div>
          <div class="notification-content">
            <div class="notification-title">{{ n.title }}</div>
            <div class="notification-body">{{ n.content }}</div>
            <div class="notification-meta">
              <span>{{ formatDate(n.createdAt) }}</span>
              <span v-if="n.type">{{ typeLabel(n.type) }}</span>
            </div>
          </div>
          <button class="delete-btn" @click.stop="handleDelete(n.id)">×</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  getUnreadNotificationCount,
  deleteNotification,
  type Notification
} from '@/api/notification'

const showPanel = ref(false)
const notifications = ref<Notification[]>([])
const unreadCount = ref(0)
const loading = ref(false)

let refreshTimer: ReturnType<typeof setInterval> | null = null

function formatDate(date?: string) {
  if (!date) return '-'
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) {
      return date.replace('T', ' ').slice(0, 16)
    }
    const year = d.getFullYear()
    const month = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    const hours = String(d.getHours()).padStart(2, '0')
    const minutes = String(d.getMinutes()).padStart(2, '0')
    return `${year}-${month}-${day} ${hours}:${minutes}`
  } catch {
    return date.replace('T', ' ').slice(0, 16)
  }
}

function levelIcon(level: string) {
  return {
    HIGH: '❗',
    MEDIUM: '⚠',
    INFO: 'ℹ'
  }[level] || '📢'
}

function typeLabel(type: string) {
  return {
    ALERT: '预警',
    SYSTEM: '系统',
    INFO: '通知'
  }[type] || type
}

async function loadNotifications() {
  loading.value = true
  try {
    notifications.value = (await getNotifications({ pageSize: 20 })).records
    unreadCount.value = await getUnreadNotificationCount()
  } catch { /* ignore */ }
  loading.value = false
}

async function loadUnreadCount() {
  try {
    unreadCount.value = await getUnreadNotificationCount()
  } catch { /* ignore */ }
}

function togglePanel() {
  showPanel.value = !showPanel.value
  if (showPanel.value) {
    loadNotifications()
  }
}

async function handleClick(notification: Notification) {
  if (!notification.isRead) {
    await markNotificationAsRead(notification.id)
    await loadUnreadCount()
  }
  if (notification.actionUrl) {
    window.location.href = notification.actionUrl
  }
}

async function handleMarkAllRead() {
  await markAllNotificationsAsRead()
  await loadNotifications()
}

async function handleDelete(id: number) {
  await deleteNotification(id)
  await loadNotifications()
}

onMounted(() => {
  loadUnreadCount()
  refreshTimer = setInterval(loadUnreadCount, 30000)
})

onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
  }
})
</script>

<style scoped>
.notification-center {
  position: relative;
}

.notification-btn {
  position: relative;
  width: 44px;
  height: 44px;
  border: none;
  background: none;
  border-radius: 12px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.notification-btn:hover {
  background: rgba(0, 0, 0, 0.05);
}

.notification-btn.active {
  background: rgba(41, 167, 143, 0.1);
}

.notification-btn .icon {
  font-size: 20px;
}

.notification-btn .badge {
  position: absolute;
  top: 4px;
  right: 4px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  background: #dc2626;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.notification-panel {
  position: fixed;
  top: 72px;
  right: 24px;
  width: 380px;
  max-height: 520px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
  z-index: 1000;
  overflow: hidden;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
}

.panel-header h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #1a1a1a;
}

.mark-all-btn {
  border: none;
  background: none;
  color: #29a78f;
  font-size: 13px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 6px;
}

.mark-all-btn:hover {
  background: rgba(41, 167, 143, 0.1);
}

.notification-list {
  max-height: 420px;
  overflow-y: auto;
}

.notification-item {
  display: flex;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid #f8f8f8;
  cursor: pointer;
  transition: background 0.15s;
}

.notification-item:hover {
  background: #fafafa;
}

.notification-item.unread {
  background: #fefefe;
}

.notification-item.high {
  border-left: 3px solid #dc2626;
}

.notification-item.medium {
  border-left: 3px solid #f59e0b;
}

.notification-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.notification-item.high .notification-icon {
  background: #fef2f2;
}

.notification-item.medium .notification-icon {
  background: #fef9c3;
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-title {
  font-size: 14px;
  font-weight: 600;
  color: #1a1a1a;
  margin-bottom: 4px;
}

.notification-body {
  font-size: 13px;
  color: #666;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notification-meta {
  display: flex;
  gap: 10px;
  margin-top: 6px;
}

.notification-meta span {
  font-size: 11px;
  color: #999;
}

.delete-btn {
  border: none;
  background: none;
  color: #ccc;
  font-size: 18px;
  cursor: pointer;
  padding: 0 4px;
  opacity: 0;
  transition: all 0.15s;
}

.notification-item:hover .delete-btn {
  opacity: 1;
}

.delete-btn:hover {
  color: #dc2626;
}

.loading, .empty {
  padding: 32px;
  text-align: center;
  color: #999;
  font-size: 14px;
}
</style>

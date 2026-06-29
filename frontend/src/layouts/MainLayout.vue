<template>
  <div class="app-shell">
    <!-- 侧边栏 -->
    <aside class="sidebar">
      <a class="brand sidebar-brand" href="/">
        <img class="brand-logo sidebar-logo" src="/lingque-official-logo-v4.png" alt="灵雀数据" />
      </a>
      <button class="project-switch">
        <img class="project-logo" src="/lingque-official-logo-v4.png" alt="灵雀数据项目" />
        <span>
          <small>当前品牌项目</small>
          <b>灵雀数据科技</b>
        </span>
        <svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="m6 9 6 6 6-6"></path>
        </svg>
      </button>
      <nav>
        <div class="nav-group">
          <label>增长洞察</label>
          <router-link to="/dashboard" :class="{ active: isActive('/dashboard') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M15.6 2.7a10 10 0 1 0 5.7 5.7"></path>
              <circle cx="12" cy="12" r="2"></circle>
              <path d="M13.4 10.6 19 5"></path>
            </svg>
            <span>全局驾驶舱</span>
          </router-link>
          <router-link to="/monitoring" :class="{ active: isActive('/monitoring') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 8V4H8"></path>
              <rect width="16" height="12" x="4" y="8" rx="2"></rect>
              <path d="M2 14h2"></path>
              <path d="M20 14h2"></path>
              <path d="M15 13v2"></path>
              <path d="M9 13v2"></path>
            </svg>
            <span>AI 可见度</span>
          </router-link>
        </div>
        <div class="nav-group">
          <label>内容资产</label>
          <router-link to="/brand" :class="{ active: isActive('/brand') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <rect width="8" height="18" x="3" y="3" rx="1"></rect>
              <path d="M7 3v18"></path>
              <path d="M20.4 18.9c.2.5-.1 1.1-.6 1.3l-1.9.7c-.5.2-1.1-.1-1.3-.6L11.1 5.1c-.2-.5.1-1.1.6-1.3l1.9-.7c.5-.2 1.1.1 1.3.6Z"></path>
            </svg>
            <span>品牌知识库</span>
          </router-link>
          <router-link to="/keywords" :class="{ active: isActive('/keywords') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M2.586 17.414A2 2 0 0 0 2 18.828V21a1 1 0 0 0 1 1h3a1 1 0 0 0 1-1v-1a1 1 0 0 1 1-1h1a1 1 0 0 0 1-1v-1a1 1 0 0 1 1-1h.172a2 2 0 0 0 1.414-.586l.814-.814a6.5 6.5 0 1 0-4-4z"></path>
              <circle cx="16.5" cy="7.5" r=".5" fill="currentColor"></circle>
            </svg>
            <span>关键词与问题</span>
          </router-link>
          <router-link to="/articles" :class="{ active: isActive('/articles') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"></path>
              <path d="M14 2v4a2 2 0 0 0 2 2h4"></path>
              <path d="M10 9H8"></path>
              <path d="M16 13H8"></path>
              <path d="M16 17H8"></path>
            </svg>
            <span>内容工坊</span>
          </router-link>
        </div>
        <div class="nav-group">
          <label>全域传播</label>
          <router-link to="/media" :class="{ active: isActive('/media') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4.9 16.1C1 12.2 1 5.8 4.9 1.9"></path>
              <path d="M7.8 4.7a6.14 6.14 0 0 0-.8 7.5"></path>
              <circle cx="12" cy="9" r="2"></circle>
              <path d="M16.2 4.8c2 2 2.26 5.11.8 7.47"></path>
              <path d="M19.1 1.9a9.96 9.96 0 0 1 0 14.1"></path>
              <path d="M9.5 18h5"></path>
              <path d="m8 22 4-11 4 11"></path>
            </svg>
            <span>媒体资源库</span>
          </router-link>
          <router-link to="/publish" :class="{ active: isActive('/publish') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="m21.64 3.64-1.28-1.28a1.21 1.21 0 0 0-1.72 0L2.36 18.64a1.21 1.21 0 0 0 0 1.72l1.28 1.28a1.2 1.2 0 0 0 1.72 0L21.64 5.36a1.2 1.2 0 0 0 0-1.72"></path>
              <path d="m14 7 3 3"></path>
              <path d="M5 6v4"></path>
              <path d="M19 14v4"></path>
              <path d="M10 2v2"></path>
              <path d="M7 8H3"></path>
              <path d="M21 16h-4"></path>
              <path d="M11 3H9"></path>
            </svg>
            <span>发布文章</span>
          </router-link>
          <router-link to="/automations" :class="{ active: isActive('/automations') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M20 7h-9"></path>
              <path d="M14 17H5"></path>
              <circle cx="17" cy="17" r="3"></circle>
              <circle cx="7" cy="7" r="3"></circle>
            </svg>
            <span>自动发布</span>
          </router-link>
          <router-link to="/records" :class="{ active: isActive('/records') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 7v14"></path>
              <path d="M16 12h2"></path>
              <path d="M16 8h2"></path>
              <path d="M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z"></path>
              <path d="M6 12h2"></path>
              <path d="M6 8h2"></path>
            </svg>
            <span>发布记录</span>
          </router-link>
        </div>
        <div class="nav-group">
          <label>企业管理</label>
          <router-link to="/wallet" :class="{ active: isActive('/wallet') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <rect width="18" height="18" x="3" y="3" rx="2"></rect>
              <path d="M3 9a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2"></path>
              <path d="M3 11h3c.8 0 1.6.3 2.1.9l1.1.9c1.6 1.6 4.1 1.6 5.7 0l1.1-.9c.5-.5 1.3-.9 2.1-.9H21"></path>
            </svg>
            <span>余额与订单</span>
          </router-link>
          <router-link to="/site" :class="{ active: isActive('/site') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21.54 15H17a2 2 0 0 0-2 2v4.54"></path>
              <path d="M7 3.34V5a3 3 0 0 0 3 3a2 2 0 0 1 2 2c0 1.1.9 2 2 2a2 2 0 0 0 2-2c0-1.1.9-2 2-2h3.17"></path>
              <path d="M11 21.95V18a2 2 0 0 0-2-2a2 2 0 0 1-2-2v-1a2 2 0 0 0-2-2H2.05"></path>
              <circle cx="12" cy="12" r="10"></circle>
            </svg>
            <span>品牌知识站</span>
          </router-link>
          <router-link to="/members" :class="{ active: isActive('/members') }">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path>
              <circle cx="9" cy="7" r="4"></circle>
              <path d="M22 21v-2a4 4 0 0 0-3-3.87"></path>
              <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
            </svg>
            <span>成员权限</span>
          </router-link>
        </div>
      </nav>
      <button class="sidebar-usage usage-click">
        <div>
          <svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="8" cy="8" r="6"></circle>
            <path d="M18.09 10.37A6 6 0 1 1 10.34 18"></path>
            <path d="M7 6h1v4"></path>
            <path d="m16.71 13.88.7.71-2.82 2.82"></path>
          </svg>
          <span>本月算力</span>
          <b>68%</b>
        </div>
        <i><span></span></i>
        <small>34,200 / 50,000</small>
      </button>
      <div class="sidebar-user" style="position:relative">
        <span class="avatar">{{ userAvatar }}</span>
        <span>
          <b>{{ displayName }}</b>
          <small>{{ userRoleLabel }}</small>
        </span>
        <button title="账号菜单" @click="toggleUserMenu">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="4" x2="20" y1="12" y2="12"></line>
            <line x1="4" x2="20" y1="6" y2="6"></line>
            <line x1="4" x2="20" y1="18" y2="18"></line>
          </svg>
        </button>
        <div v-if="showUserMenu" class="user-menu">
          <button @click="handleLogout">退出登录</button>
        </div>
      </div>
    </aside>

    <!-- 主内容区 -->
    <section class="app-main">
      <header class="topbar">
        <div class="global-search" style="position:relative">
          <svg xmlns="http://www.w3.org/2000/svg" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="11" cy="11" r="8"></circle>
            <path d="m21 21-4.3-4.3"></path>
          </svg>
          <input v-model="searchQuery" placeholder="搜索文章、关键词或媒体..." @input="handleSearch" @focus="showSearchResults = true" @blur="delayedHideSearch" />
          <kbd>Ctrl K</kbd>
          <div v-if="showSearchResults && searchQuery" class="search-dropdown">
            <div v-if="searchLoading" class="search-loading">搜索中...</div>
            <div v-else-if="searchResults.total === 0" class="search-empty">无搜索结果</div>
            <div v-else>
              <div v-if="searchResults.articles?.length" class="search-group">
                <label>文章</label>
                <div v-for="item in searchResults.articles" :key="item.id" class="search-item" @mousedown.prevent="navigateToSearch(item)">
                  <b>{{ item.title }}</b>
                  <small>{{ item.description }}</small>
                </div>
              </div>
              <div v-if="searchResults.keywords?.length" class="search-group">
                <label>关键词</label>
                <div v-for="item in searchResults.keywords" :key="item.id" class="search-item" @mousedown.prevent="navigateToSearch(item)">
                  <b>{{ item.title }}</b>
                  <small>{{ item.description }}</small>
                </div>
              </div>
              <div v-if="searchResults.media?.length" class="search-group">
                <label>媒体</label>
                <div v-for="item in searchResults.media" :key="item.id" class="search-item" @mousedown.prevent="navigateToSearch(item)">
                  <b>{{ item.title }}</b>
                  <small>{{ item.description }}</small>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="top-actions">
          <button title="通知中心" style="position:relative" @click="toggleNotificationPanel">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M10.268 21a2 2 0 0 0 3.464 0"></path>
              <path d="M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326"></path>
            </svg>
            <i v-if="unreadCount > 0" class="notification-badge">{{ unreadCount }}</i>
          </button>
          <div v-if="showNotificationPanel" class="notification-panel">
            <div class="notification-panel-head">
              <h4>通知中心</h4>
              <button v-if="unreadCount > 0" @click="handleMarkAllRead" class="mark-all-btn">全部已读</button>
            </div>
            <div class="notification-list">
              <div v-if="notificationLoading" class="search-loading">加载中...</div>
              <div v-else-if="notifications.length === 0" class="search-empty">暂无通知</div>
              <div v-for="notif in notifications" :key="notif.id" class="notification-item" :class="{ unread: !notif.isRead }" @click="handleNotificationClick(notif)">
                <div class="notification-title">{{ notif.title }}</div>
                <div class="notification-content">{{ notif.content }}</div>
                <div class="notification-time">{{ formatDate(notif.createdAt) }}</div>
              </div>
            </div>
          </div>
          <button title="系统设置" @click="showSettingsTip">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M20 7h-9"></path>
              <path d="M14 17H5"></path>
              <circle cx="17" cy="17" r="3"></circle>
              <circle cx="7" cy="7" r="3"></circle>
            </svg>
          </button>
          <span class="status-dot"></span> 系统运行正常
        </div>
      </header>
      <main class="page-wrap">
        <router-view />
      </main>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { search as searchApi, type SearchResponse } from '@/api/search'
import { getNotifications, markNotificationAsRead, markAllNotificationsAsRead, getUnreadNotificationCount, type Notification } from '@/api/notification'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const showUserMenu = ref(false)

const displayName = computed(() => authStore.displayName || '灵雀用户')
const userRole = computed(() => authStore.userRole)
const userRoleLabel = computed(() => {
  const roleMap: Record<string, string> = {
    'platform-admin': '平台管理员',
    'client': '客户企业管理员',
    'agent': '代理端账号',
    'media-operator': '媒体运营',
    'finance': '财务人员'
  }
  return roleMap[userRole.value] || '企业管理员'
})
const userAvatar = computed(() => {
  const name = displayName.value
  return name.slice(0, 2).toUpperCase()
})

const searchQuery = ref('')
const showSearchResults = ref(false)
const searchLoading = ref(false)
const searchResults = ref<SearchResponse>({ keyword: '', articles: [], keywords: [], media: [], total: 0 })
let searchTimer: ReturnType<typeof setTimeout> | null = null

const showNotificationPanel = ref(false)
const notifications = ref<Notification[]>([])
const notificationLoading = ref(false)
const unreadCount = ref(0)
let notificationCheckTimer: ReturnType<typeof setInterval> | null = null

onMounted(async () => {
  await loadUnreadCount()
  notificationCheckTimer = setInterval(loadUnreadCount, 60000)
})

onUnmounted(() => {
  if (notificationCheckTimer) clearInterval(notificationCheckTimer)
  if (searchTimer) clearTimeout(searchTimer)
})

function isActive(path: string) {
  return route.path === path || route.path.startsWith(path + '/')
}

function toggleUserMenu() {
  showUserMenu.value = !showUserMenu.value
}

function handleLogout() {
  authStore.logout()
  showUserMenu.value = false
  router.push('/login')
}

function handleSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  if (!searchQuery.value.trim()) {
    searchResults.value = { keyword: '', articles: [], keywords: [], media: [], total: 0 }
    return
  }
  searchLoading.value = true
  searchTimer = setTimeout(async () => {
    try {
      searchResults.value = await searchApi(searchQuery.value, undefined, 5)
    } catch {
      searchResults.value = { keyword: '', articles: [], keywords: [], media: [], total: 0 }
    } finally {
      searchLoading.value = false
    }
  }, 300)
}

function delayedHideSearch() {
  setTimeout(() => {
    showSearchResults.value = false
  }, 200)
}

function navigateToSearch(item: { type: string; id: number; url: string }) {
  showSearchResults.value = false
  searchQuery.value = ''
  if (item.type === 'article') {
    router.push('/articles')
  } else if (item.type === 'keyword') {
    router.push('/keywords')
  } else if (item.type === 'media') {
    router.push('/media')
  }
}

async function loadUnreadCount() {
  try {
    unreadCount.value = await getUnreadNotificationCount()
  } catch {
    unreadCount.value = 0
  }
}

async function toggleNotificationPanel() {
  showNotificationPanel.value = !showNotificationPanel.value
  if (showNotificationPanel.value && notifications.value.length === 0) {
    await loadNotifications()
  }
}

async function loadNotifications() {
  notificationLoading.value = true
  try {
    const result = await getNotifications({ pageNo: 1, pageSize: 10 })
    notifications.value = result.records
  } catch {
    notifications.value = []
  } finally {
    notificationLoading.value = false
  }
}

async function handleNotificationClick(notif: Notification) {
  if (!notif.isRead) {
    try {
      await markNotificationAsRead(notif.id)
      notif.isRead = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch {
    }
  }
  if (notif.actionUrl) {
    router.push(notif.actionUrl)
    showNotificationPanel.value = false
  }
}

async function handleMarkAllRead() {
  try {
    await markAllNotificationsAsRead()
    notifications.value.forEach(n => { n.isRead = true })
    unreadCount.value = 0
  } catch {
  }
}

function showSettingsTip() {
  alert('系统设置功能开发中')
}

function formatDate(date: string) {
  if (!date) return ''
  return date.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>


.user-menu {
  position: absolute;
  bottom: 100%;
  right: 0;
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 8px;
  box-shadow: 0 10px 30px rgba(7, 59, 54, 0.1);
  margin-bottom: 8px;
}

.user-menu button {
  display: block;
  width: 100%;
  padding: 8px 12px;
  border: none;
  background: transparent;
  color: #073b36;
  font-size: 13px;
  cursor: pointer;
  border-radius: 8px;
}

.user-menu button:hover {
  background: #f0f8f5;
}

.search-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  box-shadow: 0 10px 30px rgba(7, 59, 54, 0.1);
  max-height: 400px;
  overflow-y: auto;
  z-index: 1000;
}

.search-group {
  padding: 8px 0;
  border-bottom: 1px solid #f0f2f0;
}

.search-group:last-child {
  border-bottom: none;
}

.search-group label {
  display: block;
  padding: 4px 16px;
  font-size: 11px;
  font-weight: 700;
  color: #6d7f7b;
  text-transform: uppercase;
}

.search-item {
  padding: 8px 16px;
  cursor: pointer;
}

.search-item:hover {
  background: #f0f8f5;
}

.search-item b {
  display: block;
  font-size: 13px;
  color: #073b36;
}

.search-item small {
  display: block;
  font-size: 12px;
  color: #6d7f7b;
  margin-top: 2px;
}

.search-loading, .search-empty {
  padding: 16px;
  text-align: center;
  color: #6d7f7b;
  font-size: 13px;
}

.notification-badge {
  position: absolute !important;
  top: -4px;
  right: -4px;
  background: #dc2626;
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  min-width: 16px;
  height: 16px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 4px;
  z-index: 1;
}

.notification-panel {
  position: absolute;
  top: 100%;
  right: 0;
  width: 360px;
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  box-shadow: 0 10px 30px rgba(7, 59, 54, 0.1);
  z-index: 1000;
  margin-top: 8px;
}

.notification-panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #e7ebe7;
}

.notification-panel-head h4 {
  margin: 0;
  font-size: 15px;
}

.mark-all-btn {
  border: none;
  background: transparent;
  color: #29a78f;
  font-size: 12px;
  cursor: pointer;
  font-weight: 600;
}

.notification-list {
  max-height: 360px;
  overflow-y: auto;
}

.notification-item {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f0;
  cursor: pointer;
}

.notification-item:hover {
  background: #f8faf9;
}

.notification-item.unread {
  background: #f0f8f5;
}

.notification-title {
  font-size: 13px;
  font-weight: 600;
  color: #073b36;
}

.notification-content {
  font-size: 12px;
  color: #6d7f7b;
  margin-top: 4px;
  line-height: 1.5;
}

.notification-time {
  font-size: 11px;
  color: #9ba8a5;
  margin-top: 4px;
}
</style>
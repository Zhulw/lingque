<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <button
        class="sidebar-rail"
        type="button"
        :title="sidebarCollapsed ? '展开侧栏' : '收起侧栏'"
        @click="toggleSidebarCollapsed"
      >
        <span>{{ sidebarCollapsed ? '›' : '‹' }}</span>
      </button>
      <router-link class="brand sidebar-brand" to="/workspace/dashboard">
        <img class="brand-logo sidebar-logo" src="/lingque-official-logo-v4.png" alt="灵雀数据" />
      </router-link>

      <button class="project-switch" type="button">
        <img class="project-logo" src="/lingque-official-logo-v4.png" alt="灵雀数据项目" />
        <span>
          <small>当前品牌项目</small>
          <b>灵雀数据科技</b>
        </span>
        <svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="m6 9 6 6 6-6"></path>
        </svg>
      </button>

      <nav>
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <label>{{ group.label }}</label>
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            :class="{ active: isActive(item.path) }"
          >
            <span class="nav-icon">{{ item.icon }}</span>
            <span>{{ item.name }}</span>
            <em v-if="item.badge" class="nav-badge">{{ item.badge }}</em>
          </router-link>
        </div>
      </nav>

      <button class="sidebar-usage" type="button" @click="router.push('/workspace/wallet')">
        <div>
          <span>本月算力</span>
          <b>68%</b>
        </div>
        <i><span></span></i>
        <small>34,200 / 50,000</small>
      </button>

      <div class="sidebar-user">
        <div class="avatar">{{ userAvatar }}</div>
        <span>
          <b>{{ displayName }}</b>
          <small>{{ userRoleLabel }}</small>
        </span>
        <button type="button" title="用户菜单" @click="toggleUserMenu">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M4 12h16"></path>
            <path d="M4 6h16"></path>
            <path d="M4 18h16"></path>
          </svg>
        </button>

        <div v-if="showUserMenu" class="user-menu">
          <button type="button" @click="router.push('/workspace/members')">成员权限</button>
          <button type="button" @click="router.push('/workspace/wallet')">余额与订单</button>
          <button type="button" @click="handleLogout">退出登录</button>
        </div>
      </div>
    </aside>

    <section class="app-main">
      <header class="topbar">
        <div class="global-search">
          <svg xmlns="http://www.w3.org/2000/svg" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="#6d7f7b" stroke-width="2">
            <circle cx="11" cy="11" r="8"></circle>
            <path d="m21 21-4.35-4.35"></path>
          </svg>
          <input
            v-model="searchQuery"
            placeholder="搜索文章、关键词或媒体..."
            @input="handleSearch"
            @focus="showSearchResults = true"
            @blur="delayedHideSearch"
          />
          <kbd>⌘ K</kbd>

          <div v-if="showSearchResults && (searchLoading || searchResults.total > 0 || searchQuery)" class="search-dropdown">
            <div v-if="searchLoading" class="search-loading">搜索中...</div>
            <div v-else-if="searchResults.total === 0 && searchQuery" class="search-empty">暂无匹配结果</div>
            <div v-else>
              <div v-if="searchResults.articles?.length" class="search-group">
                <label>文章</label>
                <div
                  v-for="item in searchResults.articles"
                  :key="item.id"
                  class="search-item"
                  @mousedown.prevent="navigateToSearch(item)"
                >
                  <b>{{ item.title }}</b>
                  <small>{{ item.description }}</small>
                </div>
              </div>

              <div v-if="searchResults.keywords?.length" class="search-group">
                <label>关键词</label>
                <div
                  v-for="item in searchResults.keywords"
                  :key="item.id"
                  class="search-item"
                  @mousedown.prevent="navigateToSearch(item)"
                >
                  <b>{{ item.title }}</b>
                  <small>{{ item.description }}</small>
                </div>
              </div>

              <div v-if="searchResults.media?.length" class="search-group">
                <label>媒体</label>
                <div
                  v-for="item in searchResults.media"
                  :key="item.id"
                  class="search-item"
                  @mousedown.prevent="navigateToSearch(item)"
                >
                  <b>{{ item.title }}</b>
                  <small>{{ item.description }}</small>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="top-actions">
          <button type="button" title="通知中心" @click="toggleNotificationPanel">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M10.268 21a2 2 0 0 0 3.464 0"></path>
              <path d="M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326"></path>
            </svg>
            <i v-if="unreadCount > 0" class="notification-badge">{{ unreadCount }}</i>
          </button>

          <div v-if="showNotificationPanel" class="notification-panel">
            <div class="notification-panel-head">
              <h4>通知中心</h4>
              <button v-if="unreadCount > 0" class="mark-all-btn" type="button" @click="handleMarkAllRead">全部已读</button>
            </div>
            <div class="notification-list">
              <div v-if="notificationLoading" class="search-loading">加载中...</div>
              <div v-else-if="notifications.length === 0" class="search-empty">暂无通知</div>
              <div
                v-for="notif in notifications"
                :key="notif.id"
                class="notification-item"
                :class="{ unread: !notif.isRead }"
                @click="handleNotificationClick(notif)"
              >
                <div class="notification-title">{{ notif.title }}</div>
                <div class="notification-content">{{ notif.content }}</div>
                <div class="notification-time">{{ formatDate(notif.createdAt) }}</div>
              </div>
            </div>
          </div>

          <button type="button" title="系统设置" @click="showSettingsTip">
            <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M20 7h-9"></path>
              <path d="M14 17H5"></path>
              <circle cx="17" cy="17" r="3"></circle>
              <circle cx="7" cy="7" r="3"></circle>
            </svg>
          </button>

          <span class="status-dot"></span>
          系统运行正常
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
import {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  getUnreadNotificationCount,
  type Notification
} from '@/api/notification'

interface NavItem {
  name: string
  path: string
  icon: string
  badge?: string
}

interface NavGroup {
  label: string
  items: NavItem[]
}

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const SIDEBAR_COLLAPSED_KEY = 'lingque_sidebar_collapsed'
const sidebarCollapsed = ref(localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === '1')

function toggleSidebarCollapsed() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem(SIDEBAR_COLLAPSED_KEY, sidebarCollapsed.value ? '1' : '0')
}

const navGroups: NavGroup[] = [
  {
    label: '增长洞察',
    items: [
      { name: '全局驾驶舱', path: '/workspace/dashboard', icon: '◉' },
      { name: 'AI 可见度', path: '/workspace/monitoring', icon: '▣' },
      { name: '自动优化引擎', path: '/workspace/optimizer', icon: '✦' },
      { name: 'AI 收录抓取', path: '/workspace/crawler', icon: '⌁' },
      { name: 'E-E-A-T 评分', path: '/workspace/eeat', icon: '≋' }
    ]
  },
  {
    label: '内容资产',
    items: [
      { name: '品牌知识库', path: '/workspace/brand', icon: '▥' },
      { name: '关键词与问题', path: '/workspace/keywords', icon: '⚿' },
      { name: '内容工坊', path: '/workspace/articles', icon: '▤' }
    ]
  },
  {
    label: '全域传播',
    items: [
      { name: '媒体资源库', path: '/workspace/media', icon: '◌' },
      { name: '发布文章', path: '/workspace/publish', icon: '✎' },
      { name: '自动发布', path: '/workspace/automations', icon: '⌘' },
      { name: '发布记录', path: '/workspace/records', icon: '▧', badge: '12' }
    ]
  },
  {
    label: '企业管理',
    items: [
      { name: '余额与订单', path: '/workspace/wallet', icon: '▭' },
      { name: '品牌知识站', path: '/workspace/site', icon: '◎' },
      { name: '成员权限', path: '/workspace/members', icon: '♙' }
    ]
  }
]

const showUserMenu = ref(false)

const displayName = computed(() => authStore.displayName || '灵雀管理员')
const userRole = computed(() => authStore.userRole)
const userRoleLabel = computed(() => {
  const roleMap: Record<string, string> = {
    'platform-admin': '平台管理员',
    client: '客户企业管理员',
    agent: '代理端账号',
    'media-operator': '媒体运营',
    finance: '财务人员'
  }
  return roleMap[userRole.value] || '企业管理员'
})
const userAvatar = computed(() => displayName.value.slice(0, 2).toUpperCase())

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

function normalizePath(path: string) {
  if (path.length > 1 && path.endsWith('/')) return path.slice(0, -1)
  return path
}

function isActive(path: string) {
  const current = normalizePath(route.path)
  const target = normalizePath(path)
  const legacy = normalizePath(path.replace(/^\/workspace/, '') || '/dashboard')

  return current === target || current.startsWith(target + '/') || current === legacy || current.startsWith(legacy + '/')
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
    searchLoading.value = false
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
    router.push('/workspace/articles')
  } else if (item.type === 'keyword') {
    router.push('/workspace/keywords')
  } else if (item.type === 'media') {
    router.push('/workspace/media')
  } else if (item.url) {
    router.push(item.url)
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
      // 忽略通知已读失败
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
    notifications.value.forEach((item) => {
      item.isRead = true
    })
    unreadCount.value = 0
  } catch {
    // 忽略全部已读失败
  }
}

function showSettingsTip() {
  window.alert('系统设置功能开发中')
}

function formatDate(date: string) {
  if (!date) return ''
  return date.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.nav-icon {
  width: 18px;
  height: 18px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 14px;
  opacity: 0.86;
}

.nav-badge {
  margin-left: auto;
  min-width: 20px;
  height: 18px;
  padding: 0 6px;
  border-radius: 999px;
  background: #d9ab4e;
  color: #073b36;
  font-size: 11px;
  font-style: normal;
  font-weight: 800;
  line-height: 18px;
  text-align: center;
}

.sidebar-user {
  position: relative;
}

.user-menu {
  position: absolute;
  bottom: 100%;
  right: 0;
  width: 140px;
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 8px;
  box-shadow: 0 10px 30px rgba(7, 59, 54, 0.1);
  margin-bottom: 8px;
  z-index: 100;
}

.user-menu button {
  display: block;
  width: 100%;
  padding: 8px 12px;
  border: none;
  background: transparent;
  color: #073b36;
  font-size: 13px;
  text-align: left;
  cursor: pointer;
  border-radius: 8px;
}

.user-menu button:hover {
  background: #f0f8f5;
}

.global-search {
  position: relative;
}

.search-dropdown {
  position: absolute;
  top: calc(100% + 8px);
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

.search-loading,
.search-empty {
  padding: 16px;
  text-align: center;
  color: #6d7f7b;
  font-size: 13px;
}

.top-actions {
  position: relative;
}

.notification-badge {
  position: absolute !important;
  top: -4px;
  right: -4px;
  background: #dc2626 !important;
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  min-width: 16px;
  height: 16px;
  border-radius: 8px;
  display: flex !important;
  align-items: center;
  justify-content: center;
  padding: 0 4px;
  z-index: 1;
}

.notification-panel {
  position: absolute;
  top: calc(100% + 10px);
  right: 0;
  width: 360px;
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  box-shadow: 0 10px 30px rgba(7, 59, 54, 0.1);
  z-index: 1000;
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

/* ===== Lingque layout refinement: sidebar rail + separated workspace ===== */
.app-shell {
  display: flex;
  min-height: 100vh;
  width: 100%;
  background: #f3f6f9;
  overflow: hidden;
}

.sidebar {
  position: sticky;
  top: 0;
  left: 0;
  width: 280px;
  flex: 0 0 280px;
  height: 100vh;
  z-index: 30;
  transition: width 0.22s ease, flex-basis 0.22s ease, padding 0.22s ease;
}

.sidebar.collapsed {
  width: 86px;
  flex-basis: 86px;
}

.sidebar-rail {
  position: absolute;
  top: 88px;
  right: -14px;
  width: 28px;
  height: 58px;
  border: 1px solid rgba(15, 23, 42, 0.12);
  border-left: none;
  border-radius: 0 14px 14px 0;
  background: #ffffff;
  color: #0f3f36;
  box-shadow: 8px 12px 28px rgba(15, 23, 42, 0.12);
  cursor: pointer;
  z-index: 50;
}

.sidebar-rail span {
  display: block;
  font-size: 24px;
  font-weight: 900;
  line-height: 1;
}

.sidebar.collapsed .sidebar-brand,
.sidebar.collapsed .project-switch span,
.sidebar.collapsed .project-switch svg,
.sidebar.collapsed nav label,
.sidebar.collapsed nav a span:not(.nav-icon),
.sidebar.collapsed .nav-badge,
.sidebar.collapsed .sidebar-usage,
.sidebar.collapsed .sidebar-user span,
.sidebar.collapsed .sidebar-user > button {
  display: none;
}

.sidebar.collapsed .project-switch {
  justify-content: center;
  padding-left: 0;
  padding-right: 0;
}

.sidebar.collapsed nav a {
  justify-content: center;
  padding-left: 0;
  padding-right: 0;
}

.sidebar.collapsed .nav-icon {
  margin: 0;
  font-size: 18px;
}

.sidebar.collapsed .sidebar-user {
  justify-content: center;
  padding-left: 0;
  padding-right: 0;
}

.app-main {
  flex: 1;
  min-width: 0;
  height: 100vh;
  overflow: auto;
  display: flex;
  flex-direction: column;
  background: #f3f6f9;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  flex: 0 0 auto;
  border-bottom: 1px solid rgba(15, 23, 42, 0.08);
  backdrop-filter: blur(16px);
}

.page-wrap {
  flex: 1;
  min-width: 0;
  width: 100%;
  box-sizing: border-box;
  overflow: visible;
}

.global-search {
  max-width: 520px;
}

@media (min-width: 1440px) {
  .global-search {
    max-width: 620px;
  }
}

@media (max-width: 900px) {
  .sidebar {
    position: fixed;
    transform: translateX(0);
  }

  .sidebar.collapsed {
    width: 76px;
    flex-basis: 76px;
  }

  .app-main {
    margin-left: 76px;
  }
}

</style>

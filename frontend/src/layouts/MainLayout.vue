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
</router-link>

      <button class="project-switch" type="button">
        <img class="project-logo" :src="currentProjectLogoSrc" alt="当前品牌项目" @error="handleProjectLogoError" />
        <span>
          <small>当前品牌项目</small>
          <b>{{ currentProjectName }}</b>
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
            <span class="nav-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24">
                <path v-for="path in getIconPaths(item.icon)" :key="path" :d="path"></path>
              </svg>
            </span>
            <span>{{ item.name }}</span>
            <em v-if="item.badge" class="nav-badge">{{ item.badge }}</em>
          </router-link>
        </div>
      </nav>

      <button v-if="isTenantAdmin" class="sidebar-usage" type="button" @click="router.push('/workspace/wallet')">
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
          <button v-if="isTenantAdmin" type="button" @click="router.push('/workspace/members')">成员权限</button>
          <button v-if="isTenantAdmin" type="button" @click="router.push('/workspace/wallet')">余额与订单</button>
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
import { getCurrentTenant, type CurrentTenant } from '@/api/tenant'
import { getCurrentBrand, type BrandProfile } from '@/api/brand'
import { getFileObjectUrl } from '@/api/file'
import { search as searchApi, type SearchResponse } from '@/api/search'
import {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  getUnreadNotificationCount,
  type Notification
} from '@/api/notification'
import { getPublishRecords } from '@/api/content'

type IconKey =
  | 'dashboard'
  | 'visibility'
  | 'recheck'
  | 'advice'
  | 'brand'
  | 'keywords'
  | 'content'
  | 'publish'
  | 'records'
  | 'members'
  | 'wallet'
  | 'competitor'
  | 'alert'
  | 'health'
  | 'schema'
  | 'globe'

type UserRole = 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER' | 'UNKNOWN'

interface NavItem {
  name: string
  path: string
  icon: IconKey
  badge?: string
  roles?: UserRole[]
}

interface NavGroup {
  label: string
  items: NavItem[]
}

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const currentTenant = ref<CurrentTenant | null>(null)
const currentBrand = ref<BrandProfile | null>(null)
const DEFAULT_PROJECT_LOGO = '/lingque-official-logo-v4.png'
const currentProjectLogoObjectUrl = ref('')

const currentProjectName = computed(() => {
  return currentBrand.value?.brandName
    || currentTenant.value?.shortName
    || currentTenant.value?.name
    || '当前品牌项目'
})

const currentProjectLogoSrc = computed(() => {
  return currentProjectLogoObjectUrl.value || DEFAULT_PROJECT_LOGO
})

async function loadCurrentTenant() {
  try {
    currentTenant.value = await getCurrentTenant()
  } catch {
    currentTenant.value = null
  }
}

async function loadCurrentBrand() {
  try {
    currentBrand.value = await getCurrentBrand()
    await setCurrentProjectLogo(currentBrand.value?.logoUrl)
  } catch {
    currentBrand.value = null
    clearCurrentProjectLogo()
  }
}

function clearCurrentProjectLogo() {
  if (currentProjectLogoObjectUrl.value && currentProjectLogoObjectUrl.value.startsWith('blob:')) {
    URL.revokeObjectURL(currentProjectLogoObjectUrl.value)
  }
  currentProjectLogoObjectUrl.value = ''
}

async function setCurrentProjectLogo(logoUrl?: string) {
  clearCurrentProjectLogo()
  if (!logoUrl) return

  try {
    currentProjectLogoObjectUrl.value = await getFileObjectUrl(logoUrl)
  } catch {
    currentProjectLogoObjectUrl.value = ''
  }
}

function handleProjectLogoError(event: Event) {
  const target = event.target as HTMLImageElement
  target.src = DEFAULT_PROJECT_LOGO
}


const SIDEBAR_COLLAPSED_KEY = 'lingque_sidebar_collapsed'
const sidebarCollapsed = ref(localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === '1')

function toggleSidebarCollapsed() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem(SIDEBAR_COLLAPSED_KEY, sidebarCollapsed.value ? '1' : '0')
}

const iconPaths: Record<IconKey, string[]> = {
  dashboard: [
    'M4 13h6V4H4v9Z',
    'M14 20h6V4h-6v16Z',
    'M4 20h6v-4H4v4Z'
  ],
  visibility: [
    'M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z',
    'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z'
  ],
  recheck: [
    'M20 7v5h-5',
    'M4 17v-5h5',
    'M18.5 9A7 7 0 0 0 6.1 6.4',
    'M5.5 15A7 7 0 0 0 17.9 17.6'
  ],
  advice: [
    'M9 18h6',
    'M10 22h4',
    'M8.5 14.5A6 6 0 1 1 15.5 14.5c-.9.7-1.5 1.8-1.5 3h-4c0-1.2-.6-2.3-1.5-3Z'
  ],
  brand: [
    'M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3V4Z',
    'M8 4v16',
    'M11 8h5',
    'M11 12h4'
  ],
  keywords: [
    'M20 10 14 4H6a2 2 0 0 0-2 2v8l6 6 10-10Z',
    'M8.5 8.5h.01',
    'M13 13l-3 3'
  ],
  content: [
    'M7 3h7l5 5v13H7V3Z',
    'M14 3v6h5',
    'M10 13h6',
    'M10 17h4'
  ],
  publish: [
    'M4 12 20 4l-7 16-2-7-7-1Z',
    'M11 13l9-9'
  ],
  records: [
    'M5 5h14',
    'M5 12h14',
    'M5 19h14',
    'M3 5h.01',
    'M3 12h.01',
    'M3 19h.01'
  ],
  members: [
    'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2',
    'M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z',
    'M22 21v-2a4 4 0 0 0-3-3.87',
    'M16 3.13a4 4 0 0 1 0 7.75'
  ],
  wallet: [
    'M4 7h16v12H4V7Z',
    'M4 10h16',
    'M15 15h3'
  ],
  competitor: [
    'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2',
    'M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z',
    'M22 21v-2a4 4 0 0 0-3-3.87',
    'M16 3.13a4 4 0 0 1 0 7.75'
  ],
  alert: [
    'M10.268 21a2 2 0 0 0 3.464 0',
    'M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326'
  ],
  health: [
    'M22 12h-4l-3 9L9 3l-3 9H2'
  ],
  schema: [
    'M16 18l6-6-6-6',
    'M8 6l-6 6 6 6'
  ],
  globe: [
    'M12 22c5.523 0 10-4.477 10-10S17.523 2 12 2 2 6.477 2 12s4.477 10 10 10Z',
    'M2 12h20',
    'M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10Z'
  ]
}

function getIconPaths(icon: IconKey) {
  return iconPaths[icon] || iconPaths.dashboard
}

function normalizeRole(role?: string): UserRole {
  const value = String(role || '').trim().toUpperCase().replace(/-/g, '_')

  if (value === 'PLATFORM_ADMIN') return 'PLATFORM_ADMIN'
  if (value === 'TENANT_ADMIN' || value === 'CLIENT' || value === 'ADMIN') return 'TENANT_ADMIN'
  if (value === 'TENANT_MEMBER' || value === 'MEMBER') return 'TENANT_MEMBER'

  return 'UNKNOWN'
}

const currentRole = computed<UserRole>(() => normalizeRole(authStore.userRole))
const isTenantAdmin = computed(() => currentRole.value === 'TENANT_ADMIN')

const allNavGroups: NavGroup[] = [
  {
    label: '工作台',
    items: [
      { name: 'GEO 驾驶舱', path: '/workspace/dashboard', icon: 'dashboard' }
    ]
  },
  {
    label: '诊断增长',
    items: [
      { name: 'AI 可见度', path: '/workspace/monitoring', icon: 'visibility' },
      { name: '自动优化引擎', path: '/workspace/optimizer', icon: 'advice' },
      { name: 'AI 收录抓取', path: '/workspace/crawler', icon: 'visibility' },
      { name: 'E-E-A-T 评分', path: '/workspace/eeat', icon: 'advice' },
      { name: '竞品情报', path: '/workspace/competitor', icon: 'competitor' },
      { name: 'AI 自动监控与预警', path: '/workspace/alert', icon: 'alert' },
      { name: 'AI 购物搜索追踪', path: '/workspace/shopping', icon: 'visibility' }
    ]
  },
  {
    label: '内容资产',
    items: [
      { name: '品牌知识库', path: '/workspace/brand', icon: 'brand' },
      { name: '关键词与问题', path: '/workspace/keywords', icon: 'keywords' },
      { name: '内容工坊', path: '/workspace/articles', icon: 'content' },
      { name: '媒体资源库', path: '/workspace/media', icon: 'content' },
      { name: '内容健康', path: '/workspace/content-health', icon: 'health' },
      { name: 'Schema 工具', path: '/workspace/schema', icon: 'schema' }
    ]
  },
  {
    label: '发布闭环',
    items: [
      { name: '发布文章', path: '/workspace/publish', icon: 'publish' },
      { name: '自动发布', path: '/workspace/automations', icon: 'publish' },
      { name: '发布记录', path: '/workspace/records', icon: 'records' }
    ]
  },
  {
    label: '系统管理',
    items: [
      { name: '成员权限', path: '/workspace/members', icon: 'members', roles: ['TENANT_ADMIN'] },
      { name: '套餐与额度', path: '/workspace/wallet', icon: 'wallet', roles: ['TENANT_ADMIN'] },
      { name: '品牌知识站', path: '/workspace/site', icon: 'brand' },
      { name: '跨境 GEO', path: '/workspace/cross-border', icon: 'globe' }
    ]
  }
]

const navGroups = computed<NavGroup[]>(() => {
  return allNavGroups
    .map(group => ({
      label: group.label,
      items: group.items
        .map(item => {
          if (item.name === '发布记录' && pendingPublishCount.value) {
            return { ...item, badge: pendingPublishCount.value }
          }
          return item
        })
        .filter(item => {
          if (!item.roles || item.roles.length === 0) return true
          return item.roles.includes(currentRole.value)
        })
    }))
    .filter(group => group.items.length > 0)
})

const showUserMenu = ref(false)

const displayName = computed(() => authStore.displayName || '灵雀管理员')
const userRoleLabel = computed(() => {
  const roleMap: Record<UserRole, string> = {
    PLATFORM_ADMIN: '平台管理员',
    TENANT_ADMIN: '租户管理员',
    TENANT_MEMBER: '普通成员',
    UNKNOWN: '企业成员'
  }

  return roleMap[currentRole.value]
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
const pendingPublishCount = ref('')
let notificationCheckTimer: ReturnType<typeof setInterval> | null = null

onMounted(async () => {
  await Promise.allSettled([
    loadUnreadCount(),
    loadCurrentTenant(),
    loadCurrentBrand(),
    loadPendingPublishCount()
  ])
  notificationCheckTimer = setInterval(loadUnreadCount, 60000)
})

async function loadPendingPublishCount() {
  try {
    const records = await getPublishRecords({ status: 'PENDING' })
    const count = records.length
    pendingPublishCount.value = count > 0 ? String(count) : ''
  } catch {
    pendingPublishCount.value = ''
  }
}

onUnmounted(() => {
  if (notificationCheckTimer) clearInterval(notificationCheckTimer)
  if (searchTimer) clearTimeout(searchTimer)
  clearCurrentProjectLogo()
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
  router.replace('/login')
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
  router.push('/workspace/settings')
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

/* ===== Lingque SaaS navigation polish ===== */
.sidebar {
  padding: 18px 12px;
  background:
    radial-gradient(circle at 24px 24px, rgba(45, 212, 191, 0.16), transparent 34%),
    linear-gradient(180deg, #063f39 0%, #052f2c 52%, #041f1f 100%);
  color: rgba(236, 253, 245, 0.9);
  box-shadow: inset -1px 0 0 rgba(255, 255, 255, 0.08);
}

.sidebar-brand {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  height: 56px;
  padding: 0 8px;
}

.sidebar-logo {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  background: #ffffff;
  box-shadow: 0 12px 28px rgba(0, 0, 0, 0.12);
}

.project-switch {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 12px 0 18px;
  padding: 12px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.075);
  color: #ecfdf5;
  cursor: pointer;
  text-align: left;
}

.project-switch:hover {
  background: rgba(255, 255, 255, 0.105);
}

.project-logo {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  background: #ffffff;
}

.project-switch small {
  display: block;
  color: rgba(209, 250, 229, 0.72);
  font-size: 11px;
}

.project-switch b {
  display: block;
  margin-top: 2px;
  color: #ffffff;
  font-size: 14px;
}

.sidebar nav {
  max-height: calc(100vh - 250px);
  overflow-y: auto;
  padding: 0 4px 10px;
}

.sidebar nav::-webkit-scrollbar {
  width: 4px;
}

.sidebar nav::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(153, 246, 228, 0.28);
}

.nav-group {
  margin: 0 0 20px;
}

.nav-group label {
  display: block;
  margin: 0 0 8px;
  padding: 0 10px;
  color: rgba(204, 251, 241, 0.54);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.nav-group a {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  min-height: 44px;
  margin: 4px 0;
  padding: 0 12px;
  border-radius: 15px;
  color: rgba(236, 253, 245, 0.76);
  text-decoration: none;
  font-size: 14px;
  font-weight: 700;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.nav-group a:hover {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.08);
}

.nav-group a.active {
  color: #ffffff;
  background: linear-gradient(135deg, #14b8a6 0%, #0f766e 100%);
  box-shadow: 0 12px 26px rgba(20, 184, 166, 0.22);
}

.nav-group a.active::before {
  content: '';
  position: absolute;
  left: -6px;
  width: 3px;
  height: 22px;
  border-radius: 999px;
  background: #99f6e4;
}

.nav-icon {
  width: 32px;
  height: 32px;
  display: inline-grid;
  place-items: center;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.07);
  color: #c6f7ec;
  opacity: 1;
}

.nav-icon svg {
  width: 17px;
  height: 17px;
  stroke: currentColor;
  fill: none;
  stroke-width: 1.9;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.nav-group a.active .nav-icon {
  background: rgba(255, 255, 255, 0.18);
  color: #ffffff;
}

.nav-badge {
  margin-left: auto;
  min-width: 22px;
  height: 20px;
  padding: 0 7px;
  border-radius: 999px;
  background: #f4c85d;
  color: #083632;
  font-size: 11px;
  font-style: normal;
  font-weight: 900;
  line-height: 20px;
  text-align: center;
}

.sidebar-usage {
  width: 100%;
  margin-top: auto;
  padding: 13px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 17px;
  background: rgba(255, 255, 255, 0.075);
  color: #ecfdf5;
}

.sidebar-usage div {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sidebar-usage span,
.sidebar-usage small {
  color: rgba(209, 250, 229, 0.72);
}

.sidebar-usage b {
  color: #ffffff;
}

.sidebar-usage i {
  display: block;
  height: 6px;
  margin: 10px 0 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  overflow: hidden;
}

.sidebar-usage i span {
  display: block;
  width: 68%;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #5eead4, #f4c85d);
}

.sidebar-user {
  margin-top: 12px;
  padding: 12px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.075);
  color: #ffffff;
}

.sidebar-user .avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: 13px;
  background: #ecfdf5;
  color: #075e55;
  font-weight: 900;
}

.sidebar-user b {
  color: #ffffff;
}

.sidebar-user small {
  color: rgba(209, 250, 229, 0.68);
}

.topbar {
  height: 72px;
  padding: 0 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(248, 250, 252, 0.86);
}

.global-search {
  height: 44px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 14px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.04);
}

.global-search input {
  flex: 1;
  border: 0;
  outline: 0;
  background: transparent;
  color: #0f172a;
  font-size: 14px;
}

.global-search kbd {
  padding: 3px 7px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  color: #94a3b8;
  background: #f8fafc;
  font-size: 12px;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.top-actions > button {
  position: relative;
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 13px;
  color: #475569;
  background: transparent;
  cursor: pointer;
}

.top-actions > button:hover {
  background: #ffffff;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.06);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: #14b8a6;
  box-shadow: 0 0 0 4px rgba(20, 184, 166, 0.12);
}

.page-wrap {
  padding: 28px 34px 46px;
}

.sidebar.collapsed {
  padding-left: 10px;
  padding-right: 10px;
}

.sidebar.collapsed .project-switch,
.sidebar.collapsed .sidebar-user {
  padding: 10px;
}

.sidebar.collapsed .nav-group {
  margin-bottom: 14px;
}

.sidebar.collapsed .nav-group a {
  justify-content: center;
  padding: 0;
}

.sidebar.collapsed .nav-icon {
  width: 38px;
  height: 38px;
}

@media (max-width: 900px) {
  .page-wrap {
    padding: 22px 20px 38px;
  }

  .topbar {
    padding: 0 20px;
  }
}


/* ===== refine sidebar collapse button ===== */
.sidebar-toggle,
.collapse-toggle,
.sidebar-collapse,
.collapse-btn,
.toggle-sidebar {
  position: absolute !important;
  right: -12px !important;
  top: 92px !important;
  z-index: 30 !important;

  width: 28px !important;
  height: 44px !important;
  min-width: 28px !important;
  padding: 0 !important;

  display: grid !important;
  place-items: center !important;

  border-radius: 0 14px 14px 0 !important;
  border: 1px solid rgba(15, 118, 110, 0.16) !important;
  border-left: 0 !important;

  background: rgba(255, 255, 255, 0.72) !important;
  color: #0f766e !important;
  box-shadow: 8px 10px 28px rgba(15, 23, 42, 0.08) !important;
  backdrop-filter: blur(14px) !important;

  font-size: 0 !important;
  cursor: pointer !important;
  transition:
    transform 0.18s ease,
    background 0.18s ease,
    color 0.18s ease,
    box-shadow 0.18s ease !important;
}

.sidebar-toggle::before,
.collapse-toggle::before,
.sidebar-collapse::before,
.collapse-btn::before,
.toggle-sidebar::before {
  content: '';
  width: 8px;
  height: 8px;
  border-left: 2px solid currentColor;
  border-bottom: 2px solid currentColor;
  transform: rotate(45deg);
}

.sidebar-toggle:hover,
.collapse-toggle:hover,
.sidebar-collapse:hover,
.collapse-btn:hover,
.toggle-sidebar:hover {
  background: rgba(240, 253, 250, 0.96) !important;
  color: #0f766e !important;
  box-shadow: 10px 14px 34px rgba(15, 118, 110, 0.18) !important;
  transform: translateX(2px) !important;
}

.sidebar.collapsed .sidebar-toggle,
.sidebar.collapsed .collapse-toggle,
.sidebar.collapsed .sidebar-collapse,
.sidebar.collapsed .collapse-btn,
.sidebar.collapsed .toggle-sidebar {
  right: -12px !important;
  border-radius: 0 14px 14px 0 !important;
}

.sidebar.collapsed .sidebar-toggle::before,
.sidebar.collapsed .collapse-toggle::before,
.sidebar.collapsed .sidebar-collapse::before,
.sidebar.collapsed .collapse-btn::before,
.sidebar.collapsed .toggle-sidebar::before {
  transform: rotate(-135deg);
}

</style>

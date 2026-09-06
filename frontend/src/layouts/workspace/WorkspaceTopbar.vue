<template>
  <header class="lq-topbar">
    <div class="lq-topbar__leading">
      <button
        class="lq-topbar__menu"
        type="button"
        aria-label="打开导航"
        @click="emit('open-mobile')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 7h16M4 12h16M4 17h16" />
        </svg>
      </button>

      <h1 class="lq-topbar__title">{{ pageTitle }}</h1>
    </div>

    <div class="lq-topbar__actions">
      <div class="lq-search">
        <svg class="lq-search__icon" viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="11" cy="11" r="7" />
          <path d="m20 20-3.5-3.5" />
        </svg>

        <input
          ref="searchInputRef"
          v-model="searchQuery"
          type="search"
          placeholder="搜索"
          aria-label="搜索内容、关键词或渠道"
          @input="handleSearch"
          @focus="showSearchResults = true"
          @blur="delayedHideSearch"
        />

        <div
          v-if="showSearchResults && (searchResults.total > 0 || searchLoading)"
          class="lq-search-panel"
        >
          <div v-if="searchLoading" class="lq-panel-state">
            搜索中...
          </div>

          <template v-else>
            <div
              v-for="group in searchGroups"
              :key="group.label"
              class="lq-search-group"
            >
              <template v-if="group.items.length">
                <label>{{ group.label }}</label>

                <button
                  v-for="item in group.items"
                  :key="`${item.type}-${item.id}`"
                  type="button"
                  @mousedown.prevent="navigateToSearch(item)"
                >
                  <strong>{{ item.title }}</strong>
                  <small v-if="item.description">
                    {{ item.description }}
                  </small>
                </button>
              </template>
            </div>
          </template>
        </div>
      </div>

      <button
        class="lq-ai-button"
        type="button"
        title="打开灵雀 GEO 助手"
        aria-label="打开灵雀 GEO 助手"
        @click="openAiAdvisor"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="m12 3 1.25 4.15a5.2 5.2 0 0 0 3.6 3.6L21 12l-4.15 1.25a5.2 5.2 0 0 0-3.6 3.6L12 21l-1.25-4.15a5.2 5.2 0 0 0-3.6-3.6L3 12l4.15-1.25a5.2 5.2 0 0 0 3.6-3.6L12 3Z" />
        </svg>
        <span>AI 助手</span>
      </button>

      <BrandSwitcher />

      <div ref="notificationPopoverRef" class="lq-popover">
        <button
          class="lq-icon-button"
          :class="{ 'is-active': showNotificationPanel }"
          type="button"
          title="通知中心"
          aria-label="通知中心"
          @click="toggleNotificationPanel"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M10.3 21a2 2 0 0 0 3.4 0" />
            <path d="M4 17h16c-1.4-1.5-2-3.2-2-8a6 6 0 0 0-12 0c0 4.8-.7 6.5-2 8Z" />
          </svg>
          <em v-if="unreadCount > 0">
            {{ unreadCount > 99 ? '99+' : unreadCount }}
          </em>
        </button>

        <div v-if="showNotificationPanel" class="lq-notification-panel">
          <div class="lq-popover-head">
            <strong>通知中心</strong>
            <div>
              <span v-if="unreadCount > 0">{{ unreadCount }} 条未读</span>
              <button
                v-if="unreadCount > 0"
                type="button"
                @click="handleMarkAllRead"
              >
                全部已读
              </button>
            </div>
          </div>

          <div class="lq-notification-list">
            <div v-if="notificationLoading" class="lq-panel-state">
              加载中...
            </div>

            <div
              v-else-if="notifications.length === 0"
              class="lq-panel-state"
            >
              暂无通知
            </div>

            <button
              v-for="notification in notifications"
              :key="notification.id"
              type="button"
              :class="{ 'is-unread': !notification.isRead }"
              @click="handleNotificationClick(notification)"
            >
              <span class="lq-notification-dot" aria-hidden="true"></span>
              <span class="lq-notification-copy">
                <strong>{{ notification.title }}</strong>
                <small>{{ notification.content }}</small>
                <time>{{ formatDate(notification.createdAt) }}</time>
              </span>
            </button>
          </div>
        </div>
      </div>

      <div ref="userPopoverRef" class="lq-popover">
        <button
          class="lq-user-trigger"
          :class="{ 'is-active': showUserMenu }"
          type="button"
          aria-label="用户菜单"
          :aria-expanded="showUserMenu"
          @click="toggleUserMenu"
        >
          <span class="lq-user-trigger__avatar">{{ userAvatar }}</span>
          <strong>{{ displayName }}</strong>
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m7 10 5 5 5-5" />
          </svg>
        </button>

        <div v-if="showUserMenu" class="lq-user-menu">
          <div class="lq-user-menu__identity">
            <span>{{ userAvatar }}</span>
            <div>
              <strong>{{ displayName }}</strong>
              <small>{{ userRoleLabel }}</small>
            </div>
          </div>

          <button class="is-danger" type="button" @click="handleLogout">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M10 17l5-5-5-5M15 12H3M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4" />
            </svg>
            <span>退出登录</span>
          </button>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  search as searchApi,
  type SearchResponse,
  type SearchResultItem
} from '@/api/search'
import {
  getNotifications,
  getUnreadNotificationCount,
  markAllNotificationsAsRead,
  markNotificationAsRead,
  type Notification
} from '@/api/notification'
import { useAuthStore } from '@/stores/auth'
import BrandSwitcher from './components/BrandSwitcher.vue'
import {
  getActiveWorkspaceSection,
  normalizeWorkspaceRole,
  type WorkspaceRole
} from '@/config/workspace-navigation'

const emit = defineEmits<{
  (event: 'open-mobile'): void
}>()

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const activeSection = computed(() => {
  return getActiveWorkspaceSection(route.path, route.query)
})

const sectionTitle = computed(() => {
  return route.meta.workspaceSection === 'settings'
    ? '工作区设置'
    : activeSection.value.label
})

const pageTitle = computed(() => {
  return String(route.meta.title || sectionTitle.value)
})

const currentRole = computed(() => {
  return normalizeWorkspaceRole(authStore.userRole)
})

const displayName = computed(() => {
  return authStore.displayName || '灵雀用户'
})

const userAvatar = computed(() => {
  return displayName.value.slice(0, 2).toUpperCase()
})

const userRoleLabel = computed(() => {
  const labels: Record<WorkspaceRole, string> = {
    PLATFORM_ADMIN: '平台管理员',
    TENANT_ADMIN: '租户管理员',
    TENANT_MEMBER: '企业成员',
    UNKNOWN: '企业成员'
  }
  return labels[currentRole.value]
})

const searchInputRef = ref<HTMLInputElement | null>(null)
const searchQuery = ref('')
const showSearchResults = ref(false)
const searchLoading = ref(false)
const searchResults = ref<SearchResponse>({
  keyword: '',
  articles: [],
  keywords: [],
  media: [],
  total: 0
})

const searchGroups = computed(() => {
  return [
    { label: '文章', items: searchResults.value.articles },
    { label: '关键词', items: searchResults.value.keywords },
    { label: '渠道', items: searchResults.value.media }
  ]
})

let searchTimer: ReturnType<typeof setTimeout> | null = null

const showNotificationPanel = ref(false)
const notificationPopoverRef = ref<HTMLElement | null>(null)
const notifications = ref<Notification[]>([])
const notificationLoading = ref(false)
const unreadCount = ref(0)
let notificationCheckTimer: ReturnType<typeof setInterval> | null = null

const showUserMenu = ref(false)
const userPopoverRef = ref<HTMLElement | null>(null)

function resetSearchResults() {
  searchResults.value = {
    keyword: '',
    articles: [],
    keywords: [],
    media: [],
    total: 0
  }
}

function handleGlobalShortcut(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    showNotificationPanel.value = false
    showUserMenu.value = false
    showSearchResults.value = false
    searchInputRef.value?.blur()
    return
  }

  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    searchInputRef.value?.focus()
  }
}

function handleDocumentPointerDown(event: PointerEvent) {
  const target = event.target as Node | null
  if (!target) return

  if (
    showNotificationPanel.value &&
    !notificationPopoverRef.value?.contains(target)
  ) {
    showNotificationPanel.value = false
  }

  if (
    showUserMenu.value &&
    !userPopoverRef.value?.contains(target)
  ) {
    showUserMenu.value = false
  }
}

function handleSearch() {
  if (searchTimer) clearTimeout(searchTimer)

  const keyword = searchQuery.value.trim()
  if (!keyword) {
    resetSearchResults()
    searchLoading.value = false
    return
  }

  searchLoading.value = true
  searchTimer = window.setTimeout(async () => {
    try {
      searchResults.value = await searchApi(keyword, undefined, 5)
      showSearchResults.value = true
    } catch {
      resetSearchResults()
    } finally {
      searchLoading.value = false
    }
  }, 300)
}

function delayedHideSearch() {
  window.setTimeout(() => {
    showSearchResults.value = false
  }, 180)
}

function navigateToSearch(item: SearchResultItem) {
  showSearchResults.value = false
  searchQuery.value = ''

  if (item.url?.startsWith('/workspace/')) {
    router.push(item.url)
    return
  }

  const fallbackRoutes: Record<string, string> = {
    article: '/workspace/articles',
    keyword: '/workspace/keywords',
    asset: '/workspace/assets',
    media: '/workspace/publish'
  }

  const fallback = fallbackRoutes[item.type.toLowerCase()]
  if (fallback) router.push(fallback)
}

async function loadUnreadCount() {
  try {
    unreadCount.value = await getUnreadNotificationCount()
  } catch {
    unreadCount.value = 0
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

async function toggleNotificationPanel() {
  showUserMenu.value = false
  showNotificationPanel.value = !showNotificationPanel.value

  if (showNotificationPanel.value) {
    await loadNotifications()
  }
}

async function handleNotificationClick(notification: Notification) {
  if (!notification.isRead) {
    try {
      await markNotificationAsRead(notification.id)
      notification.isRead = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch {
      // 已读状态失败不阻塞用户查看通知。
    }
  }

  if (notification.actionUrl) {
    showNotificationPanel.value = false
    router.push(notification.actionUrl)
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
    // 批量已读失败时保留当前状态。
  }
}

function formatDate(date?: string) {
  if (!date) return ''
  return date.replace('T', ' ').slice(0, 16)
}

function toggleUserMenu() {
  showNotificationPanel.value = false
  showUserMenu.value = !showUserMenu.value
}

function handleLogout() {
  showUserMenu.value = false
  authStore.logout()
  router.replace('/login')
}

function openAiAdvisor() {
  window.dispatchEvent(new CustomEvent('open-assistant'))
}

watch(
  () => route.fullPath,
  () => {
    showNotificationPanel.value = false
    showUserMenu.value = false
    showSearchResults.value = false
  }
)

onMounted(() => {
  loadUnreadCount()
  notificationCheckTimer = window.setInterval(loadUnreadCount, 60000)
  document.addEventListener('pointerdown', handleDocumentPointerDown, true)
  window.addEventListener('keydown', handleGlobalShortcut)
})

onUnmounted(() => {
  if (searchTimer) clearTimeout(searchTimer)
  if (notificationCheckTimer) clearInterval(notificationCheckTimer)
  document.removeEventListener('pointerdown', handleDocumentPointerDown, true)
  window.removeEventListener('keydown', handleGlobalShortcut)
})
</script>

<style scoped>
.lq-topbar {
  position: relative;
  z-index: 30;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  height: 64px;
  flex: 0 0 64px;
  gap: 20px;
  padding: 0 20px 0 24px;
  border-bottom: 1px solid #e2e8f0;
  background: #ffffff;
  color: #172033;
}

.lq-topbar button,
.lq-topbar input {
  font: inherit;
}

.lq-topbar svg {
  display: block;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.lq-topbar__leading,
.lq-topbar__actions {
  display: flex;
  align-items: center;
}

.lq-topbar__leading {
  min-width: 0;
  gap: 10px;
}

.lq-topbar__title {
  min-width: 0;
  margin: 0;
  overflow: hidden;
  color: #172033;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: -0.01em;
  line-height: 1.3;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-topbar__menu {
  display: none;
  place-items: center;
  width: 40px;
  height: 40px;
  padding: 0;
  border: 1px solid #e2e8f0;
  border-radius: 9px;
  background: #ffffff;
  color: #64748b;
  cursor: pointer;
}

.lq-topbar__menu svg {
  width: 20px;
  height: 20px;
}

.lq-topbar__actions {
  min-width: 0;
  justify-content: flex-end;
  gap: 8px;
}

.lq-search {
  position: relative;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  width: clamp(190px, 18vw, 280px);
  height: 40px;
  gap: 8px;
  padding: 0 12px;
  border: 1px solid #dbe3ee;
  border-radius: 9px;
  background: #f8fafc;
  transition:
    border-color 150ms ease,
    box-shadow 150ms ease,
    background-color 150ms ease;
}

.lq-search:focus-within {
  border-color: #93b4f7;
  background: #ffffff;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.08);
}

.lq-search__icon {
  width: 18px;
  height: 18px;
  flex: 0 0 18px;
  color: #8b98aa;
}

.lq-search input {
  min-width: 0;
  height: 100%;
  flex: 1;
  padding: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: #172033;
  font-size: 13px;
}

.lq-search input::placeholder {
  color: #9aa7b8;
}

.lq-search input::-webkit-search-cancel-button {
  cursor: pointer;
}

.lq-search-panel {
  position: absolute;
  z-index: 100;
  top: calc(100% + 9px);
  right: 0;
  width: 360px;
  max-height: min(520px, calc(100vh - 90px));
  padding: 8px;
  overflow-y: auto;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 18px 42px rgba(15, 23, 42, 0.13);
}

.lq-search-group label {
  display: block;
  padding: 9px 10px 5px;
  color: #8a98ab;
  font-size: 11px;
  font-weight: 700;
}

.lq-search-group button {
  display: block;
  width: 100%;
  padding: 9px 10px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #334155;
  text-align: left;
  cursor: pointer;
}

.lq-search-group button:hover {
  background: #f5f7fa;
}

.lq-search-group strong,
.lq-search-group small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-search-group strong {
  font-size: 13px;
  font-weight: 650;
}

.lq-search-group small {
  margin-top: 3px;
  color: #8a98ab;
  font-size: 11.5px;
}

.lq-ai-button,
.lq-icon-button,
.lq-user-trigger {
  box-sizing: border-box;
  height: 40px;
  border: 1px solid #dbe3ee;
  border-radius: 9px;
  background: #ffffff;
  color: #536177;
  cursor: pointer;
  transition:
    border-color 150ms ease,
    background-color 150ms ease,
    color 150ms ease;
}

.lq-ai-button:hover,
.lq-icon-button:hover,
.lq-icon-button.is-active,
.lq-user-trigger:hover,
.lq-user-trigger.is-active {
  border-color: #c7d6ee;
  background: #f5f8fd;
  color: #1d4ed8;
}

.lq-ai-button {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 0 12px;
  border-color: #dbe7ff;
  background: #eff5ff;
  color: #1d4ed8;
  font-size: 13px;
  font-weight: 650;
}

.lq-ai-button svg {
  width: 17px;
  height: 17px;
}

.lq-popover {
  position: relative;
}

.lq-icon-button {
  position: relative;
  display: grid;
  place-items: center;
  width: 40px;
  padding: 0;
}

.lq-icon-button svg {
  width: 19px;
  height: 19px;
}

.lq-icon-button em {
  position: absolute;
  top: -5px;
  right: -5px;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  border: 2px solid #ffffff;
  border-radius: 9px;
  background: #dc2626;
  color: #ffffff;
  font-size: 9px;
  font-style: normal;
  font-weight: 750;
  line-height: 14px;
  text-align: center;
}

.lq-user-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  max-width: 172px;
  padding: 0 9px 0 5px;
}

.lq-user-trigger__avatar,
.lq-user-menu__identity > span {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  border-radius: 8px;
  background: #2563eb;
  color: #ffffff;
  font-size: 11px;
  font-weight: 750;
}

.lq-user-trigger strong {
  min-width: 0;
  overflow: hidden;
  color: #334155;
  font-size: 12.5px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-user-trigger > svg {
  width: 14px;
  height: 14px;
  flex: 0 0 14px;
  color: #94a3b8;
}

.lq-notification-panel,
.lq-user-menu {
  position: absolute;
  z-index: 100;
  top: calc(100% + 9px);
  right: 0;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  background: #ffffff;
  box-shadow: 0 18px 42px rgba(15, 23, 42, 0.13);
}

.lq-notification-panel {
  width: 380px;
  max-height: min(520px, calc(100vh - 90px));
  border-radius: 12px;
}

.lq-popover-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 50px;
  padding: 0 16px;
  border-bottom: 1px solid #eef2f7;
}

.lq-popover-head > strong {
  color: #172033;
  font-size: 14px;
  font-weight: 700;
}

.lq-popover-head > div {
  display: flex;
  align-items: center;
  gap: 10px;
}

.lq-popover-head span {
  color: #94a3b8;
  font-size: 11.5px;
}

.lq-popover-head button {
  padding: 4px;
  border: 0;
  background: transparent;
  color: #2563eb;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.lq-notification-list {
  max-height: 430px;
  overflow-y: auto;
}

.lq-notification-list > button {
  display: flex;
  align-items: flex-start;
  gap: 11px;
  width: 100%;
  padding: 13px 16px;
  border: 0;
  border-bottom: 1px solid #f1f5f9;
  background: #ffffff;
  color: #334155;
  text-align: left;
  cursor: pointer;
}

.lq-notification-list > button:hover {
  background: #f8fafc;
}

.lq-notification-list > button.is-unread {
  background: #f5f8ff;
}

.lq-notification-dot {
  width: 7px;
  height: 7px;
  margin-top: 6px;
  flex: 0 0 7px;
  border-radius: 50%;
  background: #cbd5e1;
}

.lq-notification-list > button.is-unread .lq-notification-dot {
  background: #2563eb;
}

.lq-notification-copy {
  min-width: 0;
  flex: 1;
}

.lq-notification-copy strong,
.lq-notification-copy small,
.lq-notification-copy time {
  display: block;
}

.lq-notification-copy strong {
  overflow: hidden;
  font-size: 13px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-notification-copy small {
  display: -webkit-box;
  margin-top: 4px;
  overflow: hidden;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.lq-notification-copy time {
  margin-top: 5px;
  color: #a0acbc;
  font-size: 10.5px;
}

.lq-panel-state {
  padding: 34px 16px;
  color: #94a3b8;
  font-size: 13px;
  text-align: center;
}

.lq-user-menu {
  width: 220px;
  padding: 8px;
  border-radius: 11px;
}

.lq-user-menu__identity {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 8px 12px;
  border-bottom: 1px solid #f1f5f9;
}

.lq-user-menu__identity > span {
  width: 34px;
  height: 34px;
  flex-basis: 34px;
}

.lq-user-menu__identity div {
  min-width: 0;
}

.lq-user-menu__identity strong,
.lq-user-menu__identity small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-user-menu__identity strong {
  color: #172033;
  font-size: 13px;
  font-weight: 650;
}

.lq-user-menu__identity small {
  margin-top: 3px;
  color: #8a98ab;
  font-size: 11px;
}

.lq-user-menu > button {
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  min-height: 38px;
  margin-top: 6px;
  padding: 6px 9px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #64748b;
  font-size: 13px;
  text-align: left;
  cursor: pointer;
}

.lq-user-menu > button svg {
  width: 17px;
  height: 17px;
}

.lq-user-menu > button.is-danger:hover {
  background: #fff1f2;
  color: #dc2626;
}

@media (max-width: 1100px) {
  .lq-ai-button {
    width: 40px;
    padding: 0;
    justify-content: center;
  }

  .lq-ai-button span,
  .lq-user-trigger strong,
  .lq-user-trigger > svg {
    display: none;
  }

  .lq-user-trigger {
    width: 40px;
    padding: 4px;
  }
}

@media (max-width: 900px) {
  .lq-topbar {
    padding: 0 14px;
  }

  .lq-topbar__menu {
    display: grid;
  }

  .lq-search {
    width: 180px;
  }
}

@media (max-width: 720px) {
  .lq-topbar {
    gap: 10px;
    padding: 0 12px;
  }

  .lq-topbar__actions {
    gap: 6px;
  }

  .lq-search,
  .lq-ai-button {
    display: none;
  }

  .lq-notification-panel {
    position: fixed;
    top: 70px;
    right: 12px;
    left: 12px;
    width: auto;
    max-height: calc(100vh - 84px);
  }
}

@media (max-width: 480px) {
  .lq-topbar__title {
    max-width: 120px;
    font-size: 14px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .lq-search,
  .lq-ai-button,
  .lq-icon-button,
  .lq-user-trigger {
    transition: none;
  }
}
</style>

<template>
  <header class="workspace-topbar">
    <div class="workspace-topbar__leading">
      <button
        class="workspace-topbar__mobile-menu"
        type="button"
        aria-label="打开导航"
        @click="emit('open-mobile')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 7h16"></path>
          <path d="M4 12h16"></path>
          <path d="M4 17h16"></path>
        </svg>
      </button>

      <div class="workspace-breadcrumb" aria-label="面包屑">
        <span>工作台</span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="m9 6 6 6-6 6"></path>
        </svg>
        <strong>{{ activeSection.label }}</strong>
      </div>
    </div>

    <div class="workspace-topbar__tenant" :title="workspaceName">
      <span
        class="workspace-topbar__tenant-logo"
        :class="{ 'is-platform-fallback': !workspaceLogoSrc }"
        aria-hidden="true"
      >
        <img
          :src="workspaceLogoSrc || OFFICIAL_LOGO_SRC"
          alt=""
          @error="handleWorkspaceLogoError"
        />
      </span>
      <span>{{ workspaceName }}</span>
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="m7 10 5 5 5-5"></path>
      </svg>
    </div>

    <div class="workspace-topbar__actions">
      <div class="workspace-search">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="11" cy="11" r="7"></circle>
          <path d="m20 20-4-4"></path>
        </svg>
        <input
          ref="searchInputRef"
          v-model="searchQuery"
          type="search"
          placeholder="搜索文章、关键词或媒体"
          aria-label="全局搜索"
          @input="handleSearch"
          @focus="showSearchResults = true"
          @blur="delayedHideSearch"
        />
        <kbd>Ctrl K</kbd>

        <div
          v-if="showSearchResults && (searchLoading || searchResults.total > 0 || searchQuery)"
          class="workspace-search__panel"
        >
          <div v-if="searchLoading" class="workspace-panel-state">搜索中...</div>
          <div v-else-if="searchResults.total === 0 && searchQuery" class="workspace-panel-state">
            暂无匹配结果
          </div>
          <template v-else>
            <div v-if="searchResults.articles?.length" class="workspace-search__group">
              <label>文章</label>
              <button
                v-for="item in searchResults.articles"
                :key="item.id"
                type="button"
                @mousedown.prevent="navigateToSearch(item)"
              >
                <strong>{{ item.title }}</strong>
                <small>{{ item.description }}</small>
              </button>
            </div>

            <div v-if="searchResults.keywords?.length" class="workspace-search__group">
              <label>关键词</label>
              <button
                v-for="item in searchResults.keywords"
                :key="item.id"
                type="button"
                @mousedown.prevent="navigateToSearch(item)"
              >
                <strong>{{ item.title }}</strong>
                <small>{{ item.description }}</small>
              </button>
            </div>

            <div v-if="searchResults.media?.length" class="workspace-search__group">
              <label>媒体</label>
              <button
                v-for="item in searchResults.media"
                :key="item.id"
                type="button"
                @mousedown.prevent="navigateToSearch(item)"
              >
                <strong>{{ item.title }}</strong>
                <small>{{ item.description }}</small>
              </button>
            </div>
          </template>
        </div>
      </div>

      <div ref="notificationPopoverRef" class="workspace-topbar__popover">
        <button
          class="workspace-icon-button"
          :class="{ 'is-active': showNotificationPanel }"
          type="button"
          title="通知中心"
          aria-label="通知中心"
          @click="toggleNotificationPanel"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M10.3 21a2 2 0 0 0 3.4 0"></path>
            <path d="M4 17h16c-1.4-1.5-2-3.2-2-8a6 6 0 0 0-12 0c0 4.8-.7 6.5-2 8Z"></path>
          </svg>
          <em v-if="unreadCount > 0">{{ unreadCount > 99 ? '99+' : unreadCount }}</em>
        </button>

        <div v-if="showNotificationPanel" class="workspace-notification-panel">
          <div class="workspace-popover__head">
            <div>
              <strong>通知中心</strong>
              <small>{{ unreadCount > 0 ? `${unreadCount} 条未读` : '暂无未读通知' }}</small>
            </div>
            <button
              v-if="unreadCount > 0"
              type="button"
              @click="handleMarkAllRead"
            >
              全部已读
            </button>
          </div>

          <div class="workspace-notification-list">
            <div v-if="notificationLoading" class="workspace-panel-state">加载中...</div>
            <div v-else-if="notifications.length === 0" class="workspace-panel-state">
              暂无通知
            </div>
            <button
              v-for="notification in notifications"
              :key="notification.id"
              type="button"
              :class="{ 'is-unread': !notification.isRead }"
              @click="handleNotificationClick(notification)"
            >
              <span class="workspace-notification-list__dot"></span>
              <span>
                <strong>{{ notification.title }}</strong>
                <small>{{ notification.content }}</small>
                <time>{{ formatDate(notification.createdAt) }}</time>
              </span>
            </button>
          </div>
        </div>
      </div>

      <button
        v-if="isTenantAdmin"
        class="workspace-icon-button workspace-topbar__settings"
        type="button"
        title="系统设置"
        aria-label="系统设置"
        @click="router.push('/workspace/settings')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7Z"></path>
          <path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-2.2 3.8-.1-.1a1.7 1.7 0 0 0-1.8-.7 1.7 1.7 0 0 0-1.2 1.4v.1h-5v-.1A1.7 1.7 0 0 0 8.3 20a1.7 1.7 0 0 0-1.8.7l-.1.1L4.2 17l.1-.1A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.5-.7H3v-4.6h.1A1.7 1.7 0 0 0 4.6 9a1.7 1.7 0 0 0-.3-1.9L4.2 7l2.2-3.8.1.1A1.7 1.7 0 0 0 8.3 4a1.7 1.7 0 0 0 1.2-1.4v-.1h5v.1A1.7 1.7 0 0 0 15.7 4a1.7 1.7 0 0 0 1.8-.7l.1-.1L19.8 7l-.1.1A1.7 1.7 0 0 0 19.4 9a1.7 1.7 0 0 0 1.5.7h.1v4.6h-.1a1.7 1.7 0 0 0-1.5.7Z"></path>
        </svg>
      </button>

      <div ref="userPopoverRef" class="workspace-topbar__popover">
        <button
          class="workspace-user-trigger"
          :class="{ 'is-active': showUserMenu }"
          type="button"
          :aria-expanded="showUserMenu"
          @click="toggleUserMenu"
        >
          <span class="workspace-user-trigger__avatar">{{ userAvatar }}</span>
          <span class="workspace-user-trigger__copy">
            <strong>{{ displayName }}</strong>
            <small>{{ userRoleLabel }}</small>
          </span>
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m7 10 5 5 5-5"></path>
          </svg>
        </button>

        <div v-if="showUserMenu" class="workspace-user-menu">
          <div class="workspace-user-menu__identity">
            <span>{{ userAvatar }}</span>
            <div>
              <strong>{{ displayName }}</strong>
              <small>{{ userRoleLabel }}</small>
            </div>
          </div>
          <button
            v-if="isTenantAdmin"
            type="button"
            @click="navigateUserMenu('/workspace/members')"
          >
            成员权限
          </button>
          <button
            v-if="isTenantAdmin"
            type="button"
            @click="navigateUserMenu('/workspace/wallet')"
          >
            套餐与额度
          </button>
          <button class="is-danger" type="button" @click="handleLogout">退出登录</button>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { search as searchApi, type SearchResponse } from '@/api/search'
import {
  getNotifications,
  getUnreadNotificationCount,
  markAllNotificationsAsRead,
  markNotificationAsRead,
  type Notification
} from '@/api/notification'
import { useAuthStore } from '@/stores/auth'
import {
  getActiveWorkspaceSection,
  normalizeWorkspaceRole,
  type WorkspaceRole
} from '@/config/workspace-navigation'

defineProps<{
  workspaceName: string
  workspaceLogoSrc: string
}>()

const emit = defineEmits<{
  (event: 'open-mobile'): void
}>()

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const OFFICIAL_LOGO_SRC = '/lingque-official-logo-v4.png'
const activeSection = computed(() => getActiveWorkspaceSection(route.path, route.query))
const currentRole = computed(() => normalizeWorkspaceRole(authStore.userRole))
const isTenantAdmin = computed(() => currentRole.value === 'TENANT_ADMIN')

const displayName = computed(() => authStore.displayName || '灵雀用户')
const userAvatar = computed(() => displayName.value.slice(0, 2).toUpperCase())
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
let searchTimer: ReturnType<typeof setTimeout> | null = null

const showNotificationPanel = ref(false)
const notificationPopoverRef = ref<HTMLElement | null>(null)
const notifications = ref<Notification[]>([])
const notificationLoading = ref(false)
const unreadCount = ref(0)
let notificationCheckTimer: ReturnType<typeof setInterval> | null = null

const showUserMenu = ref(false)
const userPopoverRef = ref<HTMLElement | null>(null)

function handleWorkspaceLogoError(event: Event) {
  const image = event.target as HTMLImageElement
  image.parentElement?.classList.add('is-platform-fallback')
  image.src = OFFICIAL_LOGO_SRC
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
    showNotificationPanel.value
    && !notificationPopoverRef.value?.contains(target)
  ) {
    showNotificationPanel.value = false
  }

  if (
    showUserMenu.value
    && !userPopoverRef.value?.contains(target)
  ) {
    showUserMenu.value = false
  }
}

function handleSearch() {
  if (searchTimer) clearTimeout(searchTimer)

  if (!searchQuery.value.trim()) {
    searchResults.value = {
      keyword: '',
      articles: [],
      keywords: [],
      media: [],
      total: 0
    }
    searchLoading.value = false
    return
  }

  searchLoading.value = true
  searchTimer = setTimeout(async () => {
    try {
      searchResults.value = await searchApi(searchQuery.value.trim(), undefined, 5)
    } catch {
      searchResults.value = {
        keyword: '',
        articles: [],
        keywords: [],
        media: [],
        total: 0
      }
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
    // 批量已读失败时保留当前状态，等待下一次刷新。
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

function navigateUserMenu(path: string) {
  showUserMenu.value = false
  router.push(path)
}

function handleLogout() {
  showUserMenu.value = false
  authStore.logout()
  router.replace('/login')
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
  notificationCheckTimer = setInterval(loadUnreadCount, 60000)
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

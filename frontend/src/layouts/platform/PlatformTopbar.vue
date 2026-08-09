<template>
  <header class="platform-topbar">
    <div class="platform-topbar__leading">
      <button
        class="platform-topbar__mobile-menu"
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

      <div class="platform-breadcrumb">
        <span>平台管理</span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="m9 6 6 6-6 6"></path>
        </svg>
        <strong>{{ currentTitle }}</strong>
      </div>
    </div>

    <div class="platform-topbar__actions">
      <span class="platform-topbar__status">
        <i></i>
        平台服务正常
      </span>

      <div ref="userMenuRef" class="platform-user">
        <button
          class="platform-user__trigger"
          type="button"
          :aria-expanded="menuOpen"
          @click="menuOpen = !menuOpen"
        >
          <span class="platform-user__avatar">{{ avatar }}</span>
          <span class="platform-user__copy">
            <strong>{{ displayName }}</strong>
            <small>超级管理员</small>
          </span>
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m7 10 5 5 5-5"></path>
          </svg>
        </button>

        <div v-if="menuOpen" class="platform-user__menu">
          <div>
            <strong>{{ displayName }}</strong>
            <small>{{ authStore.user?.username }}</small>
          </div>
          <button type="button" @click="handleLogout">退出登录</button>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const emit = defineEmits<{
  (event: 'open-mobile'): void
}>()

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const menuOpen = ref(false)
const userMenuRef = ref<HTMLElement | null>(null)
const displayName = computed(() => authStore.displayName || '平台管理员')
const avatar = computed(() => displayName.value.slice(0, 1))
const currentTitle = computed(() => String(route.meta.title || '平台总览'))

function handleDocumentPointerDown(event: PointerEvent) {
  const target = event.target as Node | null
  if (
    menuOpen.value
    && target
    && !userMenuRef.value?.contains(target)
  ) {
    menuOpen.value = false
  }
}

function handleDismissKey(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    menuOpen.value = false
  }
}

function handleLogout() {
  menuOpen.value = false
  authStore.logout()
  router.replace('/login')
}

watch(
  () => route.fullPath,
  () => {
    menuOpen.value = false
  }
)

onMounted(() => {
  document.addEventListener('pointerdown', handleDocumentPointerDown, true)
  window.addEventListener('keydown', handleDismissKey)
})

onUnmounted(() => {
  document.removeEventListener('pointerdown', handleDocumentPointerDown, true)
  window.removeEventListener('keydown', handleDismissKey)
})
</script>

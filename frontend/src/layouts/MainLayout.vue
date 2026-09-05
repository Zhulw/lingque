<template>
  <div
    class="workspace-shell"
    :class="{ 'is-sidebar-collapsed': sidebarCollapsed }"
  >
    <WorkspaceSidebar
      :collapsed="sidebarCollapsed"
      :mobile-open="mobileSidebarOpen"
      :workspace-name="workspaceName"
      :workspace-logo-src="workspaceLogoSrc"
      @toggle-collapse="toggleSidebarCollapsed"
      @close-mobile="mobileSidebarOpen = false"
    />

    <button
      v-if="mobileSidebarOpen"
      class="workspace-mobile-backdrop"
      type="button"
      aria-label="关闭导航"
      @click="mobileSidebarOpen = false"
    ></button>

    <section class="workspace-main">
      <WorkspaceTopbar
        @open-mobile="mobileSidebarOpen = true"
      />

      <main ref="workspacePageRef" class="workspace-page">
        <router-view v-slot="{ Component, route: viewRoute }">
          <transition
            name="workspace-route"
            mode="out-in"
            @before-enter="resetWorkspacePageScroll"
          >
            <div
              :key="`${viewRoute.fullPath}-${brandReloadKey}`"
              class="workspace-route-view"
            >
              <component :is="Component" />
            </div>
          </transition>
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getCurrentTenant, type CurrentTenant } from '@/api/tenant'
import { getCurrentBrand, type BrandProfile } from '@/api/brand'
import { getFileObjectUrl } from '@/api/file'
import WorkspaceSidebar from '@/layouts/workspace/WorkspaceSidebar.vue'
import WorkspaceTopbar from '@/layouts/workspace/WorkspaceTopbar.vue'
import { useSettingsStore } from '@/stores/settings'

const route = useRoute()
const settingsStore = useSettingsStore()
const currentTenant = ref<CurrentTenant | null>(null)
const currentBrand = ref<BrandProfile | null>(null)
const workspaceLogoObjectUrl = ref('')
const mobileSidebarOpen = ref(false)
const workspacePageRef = ref<HTMLElement | null>(null)

const SIDEBAR_COLLAPSED_KEY = 'lingque_sidebar_collapsed'
const sidebarCollapsed = ref(localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === '1')

// 品牌切换后递增，强制当前路由页面重新挂载以加载新品牌数据
const brandReloadKey = ref(0)

function handleBrandChanged() {
  brandReloadKey.value += 1
}

const workspaceName = computed(() => {
  return currentBrand.value?.brandName
    || currentTenant.value?.shortName
    || currentTenant.value?.name
    || '当前企业空间'
})

const workspaceLogoSrc = computed(() => {
  return workspaceLogoObjectUrl.value
})

function toggleSidebarCollapsed() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem(SIDEBAR_COLLAPSED_KEY, sidebarCollapsed.value ? '1' : '0')
}

function resetWorkspacePageScroll() {
  if (!workspacePageRef.value) return
  workspacePageRef.value.scrollTop = 0
  workspacePageRef.value.scrollLeft = 0
}

function clearWorkspaceLogo() {
  if (workspaceLogoObjectUrl.value.startsWith('blob:')) {
    URL.revokeObjectURL(workspaceLogoObjectUrl.value)
  }
  workspaceLogoObjectUrl.value = ''
}

async function loadWorkspaceContext() {
  const [tenantResult, brandResult] = await Promise.allSettled([
    getCurrentTenant(),
    getCurrentBrand(),
    settingsStore.load()
  ])

  currentTenant.value = tenantResult.status === 'fulfilled' ? tenantResult.value : null
  currentBrand.value = brandResult.status === 'fulfilled' ? brandResult.value : null

  clearWorkspaceLogo()
  const logoUrl = currentBrand.value?.logoUrl
  if (!logoUrl) return

  try {
    workspaceLogoObjectUrl.value = await getFileObjectUrl(logoUrl)
  } catch {
    workspaceLogoObjectUrl.value = ''
  }
}

watch(
  () => route.fullPath,
  () => {
    mobileSidebarOpen.value = false
  }
)

onMounted(() => {
  loadWorkspaceContext()
  window.addEventListener('lingque:brand-changed', handleBrandChanged)
})
onUnmounted(() => {
  window.removeEventListener('lingque:brand-changed', handleBrandChanged)
  clearWorkspaceLogo()
})
</script>

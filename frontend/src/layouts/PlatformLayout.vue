<template>
  <div
    class="platform-shell"
    :class="{ 'is-sidebar-collapsed': sidebarCollapsed }"
  >
    <PlatformSidebar
      :collapsed="sidebarCollapsed"
      :mobile-open="mobileSidebarOpen"
      @toggle-collapse="toggleSidebarCollapsed"
      @close-mobile="mobileSidebarOpen = false"
    />

    <button
      v-if="mobileSidebarOpen"
      class="platform-mobile-backdrop"
      type="button"
      aria-label="关闭导航"
      @click="mobileSidebarOpen = false"
    ></button>

    <section class="platform-main">
      <PlatformTopbar @open-mobile="mobileSidebarOpen = true" />

      <main ref="platformPageRef" class="platform-page">
        <router-view v-slot="{ Component, route: viewRoute }">
          <transition
            name="platform-route"
            mode="out-in"
            @before-enter="resetPageScroll"
          >
            <div :key="viewRoute.fullPath" class="platform-route-view">
              <component :is="Component" />
            </div>
          </transition>
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PlatformSidebar from '@/layouts/platform/PlatformSidebar.vue'
import PlatformTopbar from '@/layouts/platform/PlatformTopbar.vue'

const route = useRoute()
const mobileSidebarOpen = ref(false)
const platformPageRef = ref<HTMLElement | null>(null)
const SIDEBAR_COLLAPSED_KEY = 'lingque_platform_sidebar_collapsed'
const sidebarCollapsed = ref(localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === '1')

function toggleSidebarCollapsed() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem(
    SIDEBAR_COLLAPSED_KEY,
    sidebarCollapsed.value ? '1' : '0'
  )
}

function resetPageScroll() {
  platformPageRef.value?.scrollTo({ top: 0, left: 0 })
}

watch(
  () => route.fullPath,
  () => {
    mobileSidebarOpen.value = false
  }
)
</script>

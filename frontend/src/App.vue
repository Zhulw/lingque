<template>
  <RouteProgress />
  <router-view />
  <FloatingAssistant
    v-if="showAssistant"
    ref="assistantRef"
    @request-page-data="handleRequestPageData"
  />
</template>

<script setup lang="ts">
import { computed, provide, ref } from 'vue'
import { useRoute } from 'vue-router'
import RouteProgress from '@/components/common/RouteProgress.vue'
import FloatingAssistant from '@/components/assistant/FloatingAssistant.vue'
import type { PageData } from '@/api/assistant'
import { getToken } from '@/api/request'

const route = useRoute()
const assistantRef = ref<InstanceType<typeof FloatingAssistant> | null>(null)
const showAssistant = computed(() => {
  // The assistant APIs require a tenant session. Mounting it on public pages
  // caused repeated 403 requests and exposed actions that could never work.
  return Boolean(getToken()) && !route.path.startsWith('/platform')
})

let currentPageDataCallback: (() => PageData | null) | null = null

function registerPageDataProvider(callback: () => PageData | null) {
  currentPageDataCallback = callback
}

function handleRequestPageData() {
  if (currentPageDataCallback) {
    const data = currentPageDataCallback()
    if (data && assistantRef.value) {
      assistantRef.value.setPageData(data)
    }
  }
}

provide('registerPageDataProvider', registerPageDataProvider)
</script>

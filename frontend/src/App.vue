<template>
  <router-view />
  <FloatingAssistant ref="assistantRef" @request-page-data="handleRequestPageData" />
  <NotificationCenter />
</template>

<script setup lang="ts">
import { ref, provide } from 'vue'
import FloatingAssistant from '@/components/assistant/FloatingAssistant.vue'
import NotificationCenter from '@/components/notification/NotificationCenter.vue'
import type { PageData } from '@/api/assistant'

const assistantRef = ref<InstanceType<typeof FloatingAssistant> | null>(null)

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
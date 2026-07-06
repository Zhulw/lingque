<template>
  <div>
    <div class="page-head">
      <div>
        <span>PLACEHOLDER</span>
        <h1>{{ title }}</h1>
        <p>此页面正在开发中，敬请期待。</p>
      </div>
    </div>
    <section class="panel">
      <div class="empty-state">
        <svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="12" r="10"></circle>
          <path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"></path>
          <path d="M12 17h.01"></path>
        </svg>
        <p>页面建设中...</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => route.meta?.title as string || '页面')
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px;
  color: #6d7f7b;
}

.empty-state svg {
  opacity: 0.5;
}

.empty-state p {
  margin-top: 16px;
  font-size: 16px;
}
</style>
<template>
  <div class="page-head">
    <div>
      <span>RUN REPORT</span>
      <h1>{{ overview?.name || '检测报告' }}</h1>
      <p>{{ overview?.brandName || '-' }} · {{ overview?.industry || '-' }}</p>
    </div>

    <div class="page-actions">
      <button class="btn btn-soft" type="button" @click="emit('back')">
        返回列表
      </button>

      <button class="btn btn-dark" type="button" :disabled="loading" @click="emit('refresh')">
        {{ loading ? '刷新中...' : '刷新报告' }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { VisibilityRunReport } from '@/api/visibility'

defineProps<{
  overview?: VisibilityRunReport['overview'] | null
  loading?: boolean
}>()

const emit = defineEmits<{
  back: []
  refresh: []
}>()
</script>
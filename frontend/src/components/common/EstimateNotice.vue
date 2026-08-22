<template>
  <aside v-if="visible" class="estimate-notice" :class="{ 'is-long': isLong }">
    <span class="estimate-notice__spark">⏱</span>
    <div>
      <strong>{{ formatted }}</strong>
      <small>{{ hint }}</small>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { toRef } from 'vue'
import type { EstimateNotice } from '@/composables/useEstimate'

const props = defineProps<{
  visible: boolean
  formatted: string
  hint: string
  isLong?: boolean
}>()

const visible = toRef(props, 'visible')
</script>

<style scoped>
.estimate-notice {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  border: 1px solid rgba(15, 76, 80, 0.12);
  border-radius: 999px;
  background: rgba(31, 175, 151, 0.06);
  color: #0e6c5e;
  font-size: 12px;
}

.estimate-notice__spark {
  font-size: 14px;
}

.estimate-notice strong {
  font-weight: 700;
  margin-right: 6px;
}

.estimate-notice small {
  color: #5d736f;
}

.estimate-notice.is-long {
  border-color: rgba(217, 119, 6, 0.18);
  background: rgba(217, 119, 6, 0.06);
  color: #b45309;
}

.estimate-notice.is-long small {
  color: #8a5b11;
}
</style>

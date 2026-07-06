<template>
  <span class="run-status-badge" :class="statusClass(status)">
    {{ statusText(status) }}
  </span>
</template>

<script setup lang="ts">
import { statusClass, statusText } from '../../utils'

defineProps<{
  status: string
}>()
</script>

<style scoped>
.run-status-badge {
  display: inline-flex;             
  align-items: center;
  justify-content: center;
  min-width: 64px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
}

.run-status-badge.success {
  background: #dcfce7;
  color: #166534;
}

.run-status-badge.danger {
  background: #fee2e2;
  color: #991b1b;
}

.run-status-badge.gold {
  background: #fef3c7;
  color: #92400e;
}

.run-status-badge.neutral {
  background: #f1f5f9;
  color: #475569;
}
</style>
<template>
  <div class="run-status-tabs">
    <button
      v-for="item in options"
      :key="item.value"
      type="button"
      class="status-tab"
      :class="{ active: modelValue === item.value }"
      @click="selectStatus(item.value)"
    >
      {{ item.label }}
    </button>
  </div>
</template>

<script setup lang="ts">
type StatusOption = {
  label: string
  value: string
}

defineProps<{
  modelValue: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: string): void
  (event: 'change'): void
}>()

const options: StatusOption[] = [
  { label: '全部状态', value: '' },
  { label: '待开始', value: 'pending' },
  { label: '检测中', value: 'running' },
  { label: '已完成', value: 'completed' },
  { label: '部分失败', value: 'partial_failed' },
  { label: '失败', value: 'failed' }
]

function selectStatus(value: string) {
  emit('update:modelValue', value)
  emit('change')
}
</script>

<style scoped>
.run-status-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.status-tab {
  height: 32px;
  padding: 0 14px;
  border: 1px solid #e6dccb;
  border-radius: 999px;
  background: #ffffff;
  color: #475569;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.status-tab:hover {
  border-color: #cbd5e1;
  background: #f8fafc;
}

.status-tab.active {
  border-color: #0f172a;
  background: #0f172a;
  color: #ffffff;
}
</style>
<template>
  <div class="filters">
    <input
      :value="modelValue"
      placeholder="搜索文章标题"
      @input="updateKeyword"
      @keyup.enter="$emit('search')"
    />

    <select :value="publishStatus" @change="updateStatus">
      <option value="">全部状态</option>
      <option value="unpublished">未发布</option>
      <option value="published">已发布</option>
    </select>

    <button class="secondary-btn" type="button" @click="$emit('search')">查询</button>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  modelValue: string
  publishStatus: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: string): void
  (event: 'update:publishStatus', value: string): void
  (event: 'search'): void
}>()

function updateKeyword(event: Event) {
  emit('update:modelValue', (event.target as HTMLInputElement).value)
}

function updateStatus(event: Event) {
  emit('update:publishStatus', (event.target as HTMLSelectElement).value)
  emit('search')
}
</script>

<style scoped>
.filters {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 160px auto;
  gap: 12px;
  margin-bottom: 18px;
}

input,
select {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
}

.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  text-decoration: none;
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

@media (max-width: 900px) {
  .filters {
    grid-template-columns: 1fr;
  }
}
</style>

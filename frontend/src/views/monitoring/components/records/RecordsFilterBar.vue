<template>
  <div class="filters">
    <input
      :value="keyword"
      placeholder="搜索文章标题"
      @input="updateKeyword"
      @keyup.enter="$emit('search')"
    />

    <select :value="channel" @change="updateChannel">
      <option value="">全部渠道</option>
      <option value="SITE">站内知识库</option>
    </select>

    <select :value="status" @change="updateStatus">
      <option value="">全部状态</option>
      <option value="success">发布成功</option>
      <option value="failed">发布失败</option>
    </select>

    <button class="secondary-btn" type="button" @click="$emit('search')">查询</button>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  keyword: string
  channel: string
  status: string
}>()

const emit = defineEmits<{
  (event: 'update:keyword', value: string): void
  (event: 'update:channel', value: string): void
  (event: 'update:status', value: string): void
  (event: 'search'): void
}>()

function updateKeyword(event: Event) {
  emit('update:keyword', (event.target as HTMLInputElement).value)
}

function updateChannel(event: Event) {
  emit('update:channel', (event.target as HTMLSelectElement).value)
  emit('search')
}

function updateStatus(event: Event) {
  emit('update:status', (event.target as HTMLSelectElement).value)
  emit('search')
}
</script>

<style scoped>
.filters {
  display: grid;
  grid-template-columns: minmax(280px, 1fr) 180px 160px auto;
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

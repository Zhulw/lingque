<template>
  <aside class="category-sidebar">
    <h2>素材分类</h2>

    <label class="category-search">
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="11" cy="11" r="6.5" />
        <path d="m16 16 4 4" />
      </svg>
      <input v-model="categoryKeyword" placeholder="搜索分类" />
    </label>

    <nav aria-label="素材分类">
      <button
        v-for="item in visibleItems"
        :key="item.value"
        type="button"
        :class="{ active: modelValue === item.value }"
        @click="$emit('update:modelValue', item.value)"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M3.5 6.5h6l1.8 2h9.2v9.7a1.8 1.8 0 0 1-1.8 1.8H5.3a1.8 1.8 0 0 1-1.8-1.8Z" />
        </svg>
        <span>{{ item.label }}</span>
        <small>{{ item.count }}</small>
      </button>
    </nav>
  </aside>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { AssetSummary } from '@/api/assets'

const props = defineProps<{
  modelValue: string
  summary: AssetSummary
}>()

defineEmits<{
  (event: 'update:modelValue', value: string): void
}>()

const categoryKeyword = ref('')

const items = computed(() => [
  { value: '', label: '全部素材', count: props.summary.total },
  {
    value: 'source_material',
    label: '企业资料',
    count: Number(props.summary.roleCounts.source_material || 0) + Number(props.summary.roleCounts.company || 0)
  },
  { value: 'product', label: '产品素材', count: Number(props.summary.roleCounts.product || 0) },
  { value: 'case', label: '客户案例', count: Number(props.summary.roleCounts.case || 0) },
  { value: 'proof', label: '资质证明', count: Number(props.summary.roleCounts.proof || 0) },
  {
    value: 'article_image',
    label: '文章配图',
    count: Number(props.summary.roleCounts.article_image || 0) + Number(props.summary.roleCounts.cover || 0)
  }
])

const visibleItems = computed(() => {
  const keyword = categoryKeyword.value.trim()
  return keyword ? items.value.filter((item) => item.label.includes(keyword)) : items.value
})
</script>

<style scoped>
.category-sidebar {
  min-height: 620px;
  padding: 22px 16px;
  border-right: 1px solid #e7ebef;
  background: #fbfcfd;
}

h2 {
  margin: 0 4px 18px;
  color: #172033;
  font-size: 16px;
}

.category-search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 11px;
  border: 1px solid #dce3e8;
  border-radius: 9px;
  background: #fff;
}

.category-search svg,
nav button svg {
  width: 17px;
  height: 17px;
  flex: 0 0 auto;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.category-search {
  color: #8b98a7;
}

.category-search input {
  width: 100%;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: #172033;
  font: inherit;
  font-size: 13px;
}

nav {
  display: grid;
  gap: 4px;
  margin-top: 14px;
}

nav button {
  display: grid;
  grid-template-columns: 19px minmax(0, 1fr) auto;
  align-items: center;
  gap: 9px;
  min-height: 42px;
  padding: 0 11px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: #526071;
  text-align: left;
  cursor: pointer;
}

nav button:hover {
  background: #f2f6f7;
  color: #0f766e;
}

nav button.active {
  border-color: #d7e9e6;
  background: #eaf5f3;
  color: #0f766e;
  font-weight: 700;
}

nav button small {
  color: #8592a2;
  font-size: 12px;
}

@media (max-width: 820px) {
  .category-sidebar {
    min-height: auto;
    border-right: 0;
    border-bottom: 1px solid #e7ebef;
  }

  nav {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  nav { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>

<template>
  <section class="knowledge-table-card">
    <div class="table-toolbar">
      <label class="search-field">
        <span aria-hidden="true">⌕</span>
        <input
          :value="modelValue.keyword"
          placeholder="搜索知识标题"
          @input="updateFilter('keyword', ($event.target as HTMLInputElement).value)"
          @keyup.enter="$emit('search')"
        />
      </label>

      <select
        :value="modelValue.category"
        aria-label="知识分类"
        @change="updateAndSearch('category', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部分类</option>
        <option v-for="option in categoryOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>

      <select
        :value="modelValue.status"
        aria-label="知识状态"
        @change="updateAndSearch('status', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部状态</option>
        <option value="active">启用</option>
        <option value="inactive">停用</option>
      </select>

      <button class="filter-btn" type="button" @click="$emit('search')">筛选</button>
      <button class="refresh-btn" type="button" aria-label="刷新知识条目" @click="$emit('refresh')">↻</button>
    </div>

    <div class="table-shell">
      <table>
        <thead>
          <tr>
            <th>知识标题</th>
            <th>分类</th>
            <th>来源与证据</th>
            <th>状态</th>
            <th>使用情况</th>
            <th>更新时间</th>
            <th class="actions-column">操作</th>
          </tr>
        </thead>
        <tbody v-if="!loading && pagedItems.length">
          <tr v-for="item in pagedItems" :key="item.id">
            <td class="title-cell">
              <button type="button" :title="item.title" @click="$emit('view', item)">
                {{ item.title }}
              </button>
            </td>
            <td><span class="category-chip">{{ categoryLabel(item.category) }}</span></td>
            <td>
              <span class="evidence-count" :title="item.sourceName || sourceLabel(item.sourceType)">
                {{ item.evidenceCount ?? 0 }} 份证据
              </span>
            </td>
            <td>
              <span class="status-chip" :class="item.status === 'active' ? 'active' : 'inactive'">
                {{ statusLabel(item.status) }}
              </span>
            </td>
            <td>{{ item.citationCount ?? 0 }} 次引用</td>
            <td class="date-cell">{{ formatDate(item.updatedAt) }}</td>
            <td class="actions-cell">
              <button class="action-btn primary" type="button" @click="$emit('view', item)">查看</button>
              <button class="action-btn" type="button" @click="$emit('edit', item)">编辑</button>
              <button class="action-btn" type="button" @click="$emit('toggle-status', item)">
                {{ item.status === 'active' ? '停用' : '启用' }}
              </button>
              <details class="row-more">
                <summary aria-label="更多操作">•••</summary>
                <div class="row-menu">
                  <button type="button" @click="$emit('delete', item)">删除</button>
                </div>
              </details>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-if="loading" class="table-state">知识条目加载中...</div>
      <div v-else-if="items.length === 0" class="table-state">暂无知识条目</div>
    </div>

    <footer v-if="items.length" class="table-footer">
      <span>共 {{ items.length }} 条</span>
      <div class="pager">
        <button type="button" :disabled="currentPage === 1" @click="currentPage -= 1">上一页</button>
        <span>{{ currentPage }} / {{ totalPages }}</span>
        <button type="button" :disabled="currentPage === totalPages" @click="currentPage += 1">下一页</button>
      </div>
    </footer>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { BrandKnowledgeItem } from '@/api/knowledge'
import {
  categoryLabel,
  categoryOptions,
  sourceLabel,
  statusLabel,
  type BrandKnowledgeFilters
} from '../utils'

const props = defineProps<{
  modelValue: BrandKnowledgeFilters
  items: BrandKnowledgeItem[]
  loading: boolean
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: BrandKnowledgeFilters): void
  (event: 'search'): void
  (event: 'refresh'): void
  (event: 'view', item: BrandKnowledgeItem): void
  (event: 'edit', item: BrandKnowledgeItem): void
  (event: 'toggle-status', item: BrandKnowledgeItem): void
  (event: 'delete', item: BrandKnowledgeItem): void
}>()

const pageSize = 10
const currentPage = ref(1)
const totalPages = computed(() => Math.max(1, Math.ceil(props.items.length / pageSize)))
const pagedItems = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return props.items.slice(start, start + pageSize)
})

watch(
  () => [props.items.length, props.modelValue.keyword, props.modelValue.category, props.modelValue.status],
  () => {
    if (currentPage.value > totalPages.value) currentPage.value = totalPages.value
    if (props.modelValue.keyword || props.modelValue.category || props.modelValue.status) currentPage.value = 1
  }
)

function updateFilter(key: keyof BrandKnowledgeFilters, value: string) {
  emit('update:modelValue', { ...props.modelValue, [key]: value })
}

function updateAndSearch(key: keyof BrandKnowledgeFilters, value: string) {
  updateFilter(key, value)
  emit('search')
}

function formatDate(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 16).replace('T', ' ')
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(date)
}
</script>

<style scoped>
.knowledge-table-card {
  overflow: visible;
  border: 1px solid #e3e8ef;
  border-radius: 14px;
  background: #ffffff;
}

.table-toolbar {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 168px 136px auto 42px;
  gap: 10px;
  padding: 16px;
  border-bottom: 1px solid #edf0f4;
}

.search-field {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
  padding: 0 12px;
  border: 1px solid #dbe1e8;
  border-radius: 9px;
  background: #ffffff;
  color: #7b8798;
}

.search-field:focus-within,
select:focus {
  border-color: #8ea8a2;
  box-shadow: 0 0 0 3px rgba(15, 118, 110, 0.08);
}

.search-field input {
  min-width: 0;
  width: 100%;
  height: 38px;
  padding: 0;
  border: 0;
  outline: 0;
  color: #172033;
  font: inherit;
}

select {
  height: 40px;
  padding: 0 12px;
  border: 1px solid #dbe1e8;
  border-radius: 9px;
  outline: 0;
  background: #ffffff;
  color: #334155;
  font: inherit;
}

.filter-btn,
.refresh-btn {
  height: 40px;
  border: 1px solid #d7dfe7;
  border-radius: 9px;
  background: #ffffff;
  color: #334155;
  font-weight: 650;
  cursor: pointer;
}

.filter-btn {
  padding: 0 17px;
}

.refresh-btn {
  font-size: 18px;
}

.filter-btn:hover,
.refresh-btn:hover {
  border-color: #9aaba8;
  color: #0f766e;
}

.table-shell {
  position: relative;
  min-height: 194px;
  overflow-x: auto;
}

table {
  width: 100%;
  min-width: 1040px;
  border-collapse: collapse;
  table-layout: fixed;
}

th,
td {
  padding: 13px 16px;
  border-bottom: 1px solid #edf0f4;
  text-align: left;
  vertical-align: middle;
  font-size: 13px;
}

th {
  background: #f8fafb;
  color: #667085;
  font-size: 12px;
  font-weight: 650;
  white-space: nowrap;
}

th:nth-child(1) { width: 25%; }
th:nth-child(2) { width: 12%; }
th:nth-child(3) { width: 13%; }
th:nth-child(4) { width: 9%; }
th:nth-child(5) { width: 11%; }
th:nth-child(6) { width: 15%; }
th:nth-child(7) { width: 230px; }

tbody tr:hover {
  background: #fbfcfc;
}

.title-cell button {
  display: block;
  width: 100%;
  overflow: hidden;
  padding: 0;
  border: 0;
  background: transparent;
  color: #172033;
  font-weight: 650;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
}

.title-cell button:hover,
.action-btn.primary {
  color: #0f766e;
}

.category-chip,
.status-chip {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 8px;
  border-radius: 999px;
  white-space: nowrap;
  font-size: 11px;
  font-weight: 650;
}

.category-chip {
  background: #f1f4f6;
  color: #475569;
}

.status-chip.active {
  background: #e9f7f3;
  color: #087463;
}

.status-chip.inactive {
  background: #f1f3f5;
  color: #697386;
}

.evidence-count {
  color: #475569;
  white-space: nowrap;
}

.date-cell {
  color: #667085;
  white-space: nowrap;
}

.actions-column {
  text-align: right;
}

.actions-cell {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  white-space: nowrap;
}

.action-btn {
  padding: 2px 0;
  border: 0;
  background: transparent;
  color: #475569;
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
}

.action-btn:hover {
  color: #0f766e;
}

.row-more {
  position: relative;
}

.row-more summary {
  width: 28px;
  color: #667085;
  cursor: pointer;
  list-style: none;
  text-align: center;
}

.row-more summary::-webkit-details-marker {
  display: none;
}

.row-menu {
  position: absolute;
  z-index: 8;
  top: 26px;
  right: 0;
  min-width: 88px;
  padding: 5px;
  border: 1px solid #e2e7ec;
  border-radius: 9px;
  background: #ffffff;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.12);
}

tbody tr:last-child .row-menu {
  top: auto;
  bottom: 26px;
}

.row-menu button {
  width: 100%;
  padding: 8px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: #c2414b;
  text-align: left;
  cursor: pointer;
}

.row-menu button:hover {
  background: #fff1f2;
}

.table-state {
  display: grid;
  min-height: 194px;
  place-items: center;
  color: #7b8798;
  font-size: 13px;
}

.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 52px;
  padding: 0 16px;
  color: #667085;
  font-size: 12px;
}

.pager {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pager button {
  padding: 6px 10px;
  border: 1px solid #dfe4ea;
  border-radius: 7px;
  background: #ffffff;
  color: #475569;
  cursor: pointer;
}

.pager button:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

@media (max-width: 900px) {
  .table-toolbar {
    grid-template-columns: 1fr 1fr;
  }

  .search-field {
    grid-column: 1 / -1;
  }
}

@media (max-width: 560px) {
  .table-toolbar {
    grid-template-columns: 1fr;
  }

  .search-field {
    grid-column: auto;
  }

  .refresh-btn {
    display: none;
  }
}
</style>

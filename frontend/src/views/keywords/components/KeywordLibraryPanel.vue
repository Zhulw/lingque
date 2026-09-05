<template>
  <section class="library-card">
    <div class="panel-head">
      <div>
        <h2>正式词条库</h2>
        <p>内容生成、AI 可见度监测和回测统一使用这里的关键词与用户问题。</p>
      </div>
      <button class="button button-primary" type="button" @click="$emit('create')">新增词条</button>
    </div>

    <div class="filters">
      <input
        :value="modelValue.keyword"
        placeholder="搜索词条或主题"
        @input="updateFilter('keyword', ($event.target as HTMLInputElement).value)"
        @keyup.enter="$emit('search')"
      />
      <select
        :value="modelValue.itemType"
        aria-label="资产类型"
        @change="updateAndSearch('itemType', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部资产</option>
        <option value="keyword">关键词</option>
        <option value="question">用户问题</option>
      </select>
      <select
        :value="modelValue.keywordType"
        aria-label="词类"
        @change="updateAndSearch('keywordType', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部词类</option>
        <option v-for="option in keywordTypeOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>
      <select
        :value="modelValue.status"
        aria-label="状态"
        @change="updateAndSearch('status', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部状态</option>
        <option value="active">启用</option>
        <option value="inactive">停用</option>
      </select>
      <button class="button button-secondary" type="button" @click="$emit('search')">查询</button>
    </div>

    <div v-if="loading" class="state">加载中…</div>
    <div v-else-if="items.length === 0" class="state state-empty">
      <strong>还没有正式词条</strong>
      <span>可以手动新增、CSV 导入，或用 AI 扩展后批量加入。</span>
      <button class="button button-secondary" type="button" @click="$emit('create')">新增第一条</button>
    </div>

    <div v-else class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>词条</th>
            <th>类型</th>
            <th>意图 / 场景</th>
            <th>用途</th>
            <th>状态</th>
            <th class="actions-col">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in items" :key="item.id">
            <td class="text-cell">
              <strong>{{ item.text }}</strong>
              <small v-if="item.clusterName">{{ item.clusterName }}</small>
            </td>
            <td>
              <span class="tag">{{ itemTypeLabel(item.itemType) }}</span>
              <span class="tag tag-soft">{{ item.itemType === 'question' ? questionTypeLabel(item.questionType) : keywordTypeLabel(item.keywordType) }}</span>
            </td>
            <td class="muted-cell">
              <span>{{ item.intent || '未标记意图' }}</span>
              <small>{{ item.scenario || '未设置场景' }}</small>
            </td>
            <td class="usage-cell">
              <span v-if="item.useForGeneration">生成</span>
              <span v-if="item.useForDiagnosis">监测</span>
              <span v-if="item.useForRecheck">回测</span>
            </td>
            <td><span class="status" :class="`status-${item.status}`">{{ item.status === 'active' ? '启用' : '停用' }}</span></td>
            <td class="actions-col">
              <button class="link-button" type="button" @click="$emit('edit', item)">编辑</button>
              <button class="link-button danger" type="button" @click="$emit('delete', item)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { KeywordQuestionItem } from '@/api/keyword'
import { itemTypeLabel, keywordTypeLabel, keywordTypeOptions, questionTypeLabel, type KeywordFilters } from '../utils'

const props = defineProps<{
  modelValue: KeywordFilters
  items: KeywordQuestionItem[]
  loading: boolean
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: KeywordFilters): void
  (event: 'search'): void
  (event: 'create'): void
  (event: 'edit', item: KeywordQuestionItem): void
  (event: 'delete', item: KeywordQuestionItem): void
}>()

function updateFilter(key: keyof KeywordFilters, value: string) {
  const next = { ...props.modelValue, [key]: value }
  emit('update:modelValue', next)
}

function updateAndSearch(key: keyof KeywordFilters, value: string) {
  updateFilter(key, value)
  emit('search')
}
</script>

<style scoped>
.library-card { padding: 22px 24px 24px; border: 1px solid #e2e8f0; border-radius: 16px; background: #fff; box-shadow: 0 8px 26px rgba(15, 23, 42, .04); }
.panel-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 18px; }
h2 { margin: 0; color: #172033; font-size: 18px; }
.panel-head p { margin: 6px 0 0; color: #7b8798; font-size: 12px; line-height: 1.5; }
.filters { display: grid; grid-template-columns: minmax(240px, 1.4fr) 140px 150px 130px auto; gap: 10px; margin-bottom: 18px; }
input, select { width: 100%; box-sizing: border-box; border: 1px solid #d8dee8; border-radius: 8px; padding: 10px 11px; background: #fff; color: #172033; font: inherit; font-size: 13px; outline: none; }
input:focus, select:focus { border-color: #6366f1; box-shadow: 0 0 0 3px rgba(99, 102, 241, .1); }
.button { border: 0; border-radius: 8px; padding: 9px 14px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; white-space: nowrap; }
.button-primary { background: #4f46e5; color: #fff; }
.button-secondary { border: 1px solid #c7d2fe; background: #fff; color: #4f46e5; }
.button-secondary:hover { background: #eef2ff; }
.state { padding: 44px 20px; text-align: center; color: #94a3b8; font-size: 13px; }
.state-empty { display: flex; flex-direction: column; align-items: center; gap: 9px; border: 1px dashed #d8dee8; border-radius: 10px; }
.state-empty strong { color: #334155; font-size: 15px; }
.state-empty .button { margin-top: 5px; }
.table-wrap { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; min-width: 780px; }
th { padding: 10px 12px; border-bottom: 1px solid #e2e8f0; color: #8490a2; font-size: 11px; font-weight: 700; text-align: left; }
td { padding: 13px 12px; border-bottom: 1px solid #edf0f4; color: #334155; font-size: 12px; vertical-align: middle; }
tbody tr:hover { background: #fafbff; }
.text-cell { max-width: 270px; }
.text-cell strong { display: block; overflow: hidden; color: #172033; font-size: 13px; font-weight: 700; text-overflow: ellipsis; white-space: nowrap; }
small { display: block; margin-top: 4px; color: #94a3b8; font-size: 11px; }
.tag, .status, .usage-cell span { display: inline-flex; align-items: center; border-radius: 999px; padding: 4px 7px; margin: 2px 3px 2px 0; background: #eef2ff; color: #4338ca; font-size: 11px; white-space: nowrap; }
.tag-soft { background: #f1f5f9; color: #64748b; }
.muted-cell span { display: block; color: #475569; }
.usage-cell span { background: #f0fdf4; color: #15803d; }
.status-active { background: #ecfdf5; color: #047857; }
.status-inactive { background: #f1f5f9; color: #64748b; }
.actions-col { width: 100px; white-space: nowrap; }
.link-button { border: 0; padding: 3px 5px; background: transparent; color: #4f46e5; font: inherit; font-size: 12px; cursor: pointer; }
.link-button.danger { color: #dc2626; }
.link-button:hover { text-decoration: underline; }
@media (max-width: 900px) { .filters { grid-template-columns: 1fr 1fr; } .filters input { grid-column: 1 / -1; } }
</style>

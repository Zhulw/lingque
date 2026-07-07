<template>
  <section class="library-card">
    <div class="card-head">
      <div>
        <h2>关键词与问题资产</h2>
        <p>建议优先补充“用户真实问题”和“GEO 内容创作场景”相关条目。</p>
      </div>
      <button class="ghost-btn" type="button" @click="$emit('refresh')">刷新</button>
    </div>

    <KeywordTemplateGuide
      v-if="showTemplatePanel"
      :has-items="items.length > 0"
      :onboarding-saving="onboardingSaving"
      :template-error="templateError"
      :template-notice="templateNotice"
      :selected-industry-code="selectedIndustryCode"
      :selected-sub-industry-code="selectedSubIndustryCode"
      :selected-target-audience="selectedTargetAudience"
      :selected-template-ids="selectedTemplateIds"
      :industry-options="industryOptions"
      :sub-industry-options="subIndustryOptions"
      :audience-options="audienceOptions"
      :template-loading="templateLoading"
      :templates="templates"
      :grouped-templates="groupedTemplates"
      :importing-templates="importingTemplates"
      @close="$emit('close-template')"
      @dismiss="$emit('dismiss-template')"
      @select-industry="$emit('select-industry', $event)"
      @select-sub-industry="$emit('select-sub-industry', $event)"
      @select-audience="$emit('select-audience', $event)"
      @select-all="$emit('select-all-templates')"
      @clear-selection="$emit('clear-template-selection')"
      @toggle-template="$emit('toggle-template', $event)"
      @import="$emit('import-templates')"
    />

    <template v-else>
      <div class="filters">
        <input
          :value="modelValue.keyword"
          placeholder="搜索关键词、问题或主题簇"
          @input="updateFilter('keyword', ($event.target as HTMLInputElement).value)"
          @keyup.enter="$emit('search')"
        />

        <select
          :value="modelValue.itemType"
          @change="updateAndSearch('itemType', ($event.target as HTMLSelectElement).value)"
        >
          <option value="">全部类型</option>
          <option value="keyword">关键词</option>
          <option value="question">用户问题</option>
        </select>

        <select
          :value="modelValue.keywordType"
          @change="updateAndSearch('keywordType', ($event.target as HTMLSelectElement).value)"
        >
          <option value="">全部词类</option>
          <option v-for="option in keywordTypeOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>

        <select
          :value="modelValue.status"
          @change="updateAndSearch('status', ($event.target as HTMLSelectElement).value)"
        >
          <option value="">全部状态</option>
          <option value="active">启用</option>
          <option value="inactive">停用</option>
        </select>

        <button class="secondary-btn" type="button" @click="$emit('search')">查询</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>

      <div v-else-if="items.length === 0" class="empty empty-guide">
        <h3>还没有关键词与问题资产</h3>
        <p>从行业模板库快速构建第一批 GEO 问题资产，也可以手动新增。</p>
        <div>
          <button class="primary-btn" type="button" @click="$emit('open-template')">从行业模板开始</button>
          <button class="secondary-btn" type="button" @click="$emit('create')">手动新增</button>
        </div>
      </div>

      <div v-else class="item-grid">
        <article v-for="item in items" :key="item.id" class="question-item">
          <div class="item-top">
            <span class="pill">{{ itemTypeLabel(item.itemType) }}</span>
            <span class="pill soft">{{ keywordTypeLabel(item.keywordType) }}</span>
            <span class="priority">P{{ item.priority }}</span>
          </div>

          <h3>{{ item.text }}</h3>

          <div class="item-info">
            <span>意图：{{ item.intent || '-' }}</span>
            <span>主题簇：{{ item.clusterName || '-' }}</span>
            <span>场景：{{ item.scenario || '-' }}</span>
          </div>

          <div class="metrics">
            <span>搜索量 {{ item.searchVolume || 0 }}</span>
            <span>竞争度 {{ formatNumber(item.competition) }}</span>
            <span>趋势 {{ formatTrend(item.trend) }}</span>
          </div>

          <div class="item-actions">
            <button class="link-btn" type="button" @click="$emit('edit', item)">编辑</button>
            <button class="link-btn danger" type="button" @click="$emit('delete', item)">删除</button>
          </div>
        </article>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import type { KeywordQuestionItem, KeywordQuestionTemplate } from '@/api/knowledge'
import KeywordTemplateGuide from './KeywordTemplateGuide.vue'
import {
  formatNumber,
  formatTrend,
  itemTypeLabel,
  keywordTypeLabel,
  keywordTypeOptions,
  type KeywordFilters
} from '../utils'

const props = defineProps<{
  modelValue: KeywordFilters
  items: KeywordQuestionItem[]
  loading: boolean
  showTemplatePanel: boolean
  onboardingSaving: boolean
  templateError: string
  templateNotice: string
  selectedIndustryCode: string
  selectedSubIndustryCode: string
  selectedTargetAudience: string
  selectedTemplateIds: string[]
  industryOptions: Array<{ industryCode: string; industryName: string; subCount: number; templateCount: number }>
  subIndustryOptions: Array<{ subIndustryCode: string; subIndustryName: string; templateCount: number }>
  audienceOptions: string[]
  templateLoading: boolean
  templates: KeywordQuestionTemplate[]
  groupedTemplates: Array<{ key: string; title: string; items: KeywordQuestionTemplate[] }>
  importingTemplates: boolean
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: KeywordFilters): void
  (event: 'search'): void
  (event: 'refresh'): void
  (event: 'open-template'): void
  (event: 'close-template'): void
  (event: 'dismiss-template'): void
  (event: 'select-industry', code: string): void
  (event: 'select-sub-industry', code: string): void
  (event: 'select-audience', audience: string): void
  (event: 'select-all-templates'): void
  (event: 'clear-template-selection'): void
  (event: 'toggle-template', id: string): void
  (event: 'import-templates'): void
  (event: 'create'): void
  (event: 'edit', item: KeywordQuestionItem): void
  (event: 'delete', item: KeywordQuestionItem): void
}>()

function updateFilter(key: keyof KeywordFilters, value: string) {
  emit('update:modelValue', {
    ...props.modelValue,
    [key]: value
  })
}

function updateAndSearch(key: keyof KeywordFilters, value: string) {
  updateFilter(key, value)
  emit('search')
}
</script>

<style scoped>
.library-card {
  padding: 24px;
  margin-top: 18px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

h2,
h3,
p {
  margin: 0;
}

.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.filters {
  display: grid;
  grid-template-columns: minmax(280px, 1.4fr) 150px 170px 150px auto;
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
  color: #111827;
}

.empty {
  padding: 28px;
  text-align: center;
  color: #64748b;
}

.empty-guide h3 {
  margin-bottom: 8px;
  font-size: 18px;
}

.empty-guide p {
  margin-bottom: 16px;
  color: #64748b;
}

.empty-guide div {
  display: flex;
  justify-content: center;
  gap: 12px;
}

.item-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(280px, 1fr));
  gap: 16px;
}

.question-item {
  padding: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #f9fafb;
}

.item-top,
.item-info,
.metrics,
.item-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pill,
.priority {
  padding: 6px 10px;
  border-radius: 999px;
  background: #dcfce7;
  color: #166534;
  font-size: 12px;
  font-weight: 800;
}

.pill.soft {
  background: #eef2ff;
  color: #3730a3;
}

.priority {
  background: #fff7ed;
  color: #c2410c;
}

.question-item h3 {
  margin-top: 14px;
  font-size: 18px;
  line-height: 1.5;
}

.item-info,
.metrics {
  margin-top: 14px;
  color: #64748b;
  font-size: 13px;
}

.item-actions {
  margin-top: 14px;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

.link-btn {
  background: transparent;
  color: #2563eb;
}

.link-btn.danger {
  color: #dc2626;
}

@media (max-width: 1100px) {
  .card-head {
    flex-direction: column;
  }

  .filters,
  .item-grid {
    grid-template-columns: 1fr;
  }
}
</style>

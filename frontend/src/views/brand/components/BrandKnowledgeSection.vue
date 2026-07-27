<template>
  <section class="knowledge-card">
    <div class="card-head">
      <div>
        <h2>知识条目</h2>
        <p>维护可直接被 AI 检索与引用的企业事实，建议优先完善企业、产品、优势、案例、资质和 FAQ。</p>
      </div>
      <div style="display: flex; gap: 8px; align-items: center;">
        <button class="ghost-btn" type="button" @click="$emit('crawl')">网页采集</button>
        <button class="ghost-btn" type="button" @click="$emit('refresh')">刷新</button>
      </div>
    </div>

    <div class="filters">
      <input
        :value="modelValue.keyword"
        placeholder="搜索标题或内容"
        @input="updateFilter('keyword', ($event.target as HTMLInputElement).value)"
        @keyup.enter="$emit('search')"
      />
      <select
        :value="modelValue.category"
        @change="updateAndSearch('category', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部分类</option>
        <option v-for="item in categoryOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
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

    <div v-else-if="items.length === 0" class="empty">
      暂无品牌知识项。点击“新增知识项”，先补充企业介绍、产品服务和 FAQ。
    </div>

    <div v-else class="item-grid">
      <article v-for="item in items" :key="item.id" class="knowledge-item">
        <div class="item-top">
          <span class="pill">{{ categoryLabel(item.category) }}</span>
          <span class="pill soft">{{ statusLabel(item.status) }}</span>
        </div>
        <h3>{{ item.title }}</h3>
        <p>{{ item.content }}</p>
        <div class="item-meta">
          <span>{{ item.sourceName || sourceLabel(item.sourceType) }}</span>
          <span>可信度 {{ item.confidenceScore ?? 80 }}</span>
          <button
            class="link-btn citation-link"
            type="button"
            @click="toggleCitations(item)"
          >
            被引用 {{ item.citationCount ?? 0 }} 次
          </button>
        </div>

        <div v-if="expandedCitationItemId === item.id" class="item-citations">
          <div v-if="citationLoadingItemId === item.id" class="citation-empty">引用文章加载中...</div>
          <div v-else-if="(citations[item.id] || []).length === 0" class="citation-empty">暂无文章引用该知识项</div>
          <div v-else class="citation-list">
            <div
              v-for="article in citations[item.id]"
              :key="article.id"
              class="citation-row"
            >
              <strong>{{ article.title || '未命名文章' }}</strong>
              <span>{{ article.status }} · {{ article.sourceType }}</span>
            </div>
          </div>
        </div>

        <div class="item-evidence">
          <button class="evidence-toggle" type="button" @click="$emit('toggle-relations', item)">
            支撑资料 {{ relationCount(item.id) }} 个
            <span>{{ expandedRelationItemId === item.id ? '收起' : '查看' }}</span>
          </button>

          <div v-if="expandedRelationItemId === item.id" class="evidence-panel">
            <div v-if="relationLoadingItemId === item.id" class="evidence-empty">支撑资料加载中...</div>

            <div v-else-if="relations(item.id).length === 0" class="evidence-empty">
              暂无支撑资料，可在下方企业资料库中选择资料并关联到该知识项。
            </div>

            <article v-else v-for="relation in relations(item.id)" :key="relation.id" class="evidence-row">
              <div class="evidence-file-icon">{{ (relation.fileType || relation.assetType || 'FILE').toUpperCase().slice(0, 4) }}</div>
              <div class="evidence-main">
                <strong>{{ relation.assetTitle || relation.originalName || relation.fileName }}</strong>
                <span>{{ relation.assetType || '资料' }} · 证据强度 {{ relation.evidenceStrength }}/5</span>
                <p v-if="relation.remark">{{ relation.remark }}</p>
              </div>
              <div class="evidence-actions">
                <button class="link-btn" type="button" @click="$emit('open-relation', relation)">打开</button>
                <button class="link-btn danger" type="button" @click="$emit('remove-relation', item.id, relation.id)">解除</button>
              </div>
            </article>
          </div>
        </div>

        <div class="item-actions">
          <button class="link-btn" type="button" @click="$emit('edit', item)">编辑</button>
          <button class="link-btn danger" type="button" @click="$emit('delete', item)">删除</button>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import { getKnowledgeItemCitations, type BrandKnowledgeAssetRelation, type BrandKnowledgeItem, type KnowledgeItemCitation } from '@/api/knowledge'
import { ref } from 'vue'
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
  expandedRelationItemId: string
  relationLoadingItemId: string
  relations: (itemId: string) => BrandKnowledgeAssetRelation[]
  relationCount: (itemId: string) => number
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: BrandKnowledgeFilters): void
  (event: 'search'): void
  (event: 'refresh'): void
  (event: 'crawl'): void
  (event: 'toggle-relations', item: BrandKnowledgeItem): void
  (event: 'open-relation', relation: BrandKnowledgeAssetRelation): void
  (event: 'remove-relation', itemId: string, relationId: string): void
  (event: 'edit', item: BrandKnowledgeItem): void
  (event: 'delete', item: BrandKnowledgeItem): void
}>()

const expandedCitationItemId = ref<string>('')
const citationLoadingItemId = ref<string>('')
const citations = ref<Record<string, KnowledgeItemCitation[]>>({})

async function toggleCitations(item: BrandKnowledgeItem) {
  const itemId = item.id
  if (expandedCitationItemId.value === itemId) {
    expandedCitationItemId.value = ''
    return
  }
  expandedCitationItemId.value = itemId
  if (citations.value[itemId]) {
    return
  }
  citationLoadingItemId.value = itemId
  try {
    citations.value[itemId] = await getKnowledgeItemCitations(itemId)
  } catch (error: any) {
    console.warn('加载知识项引用失败', error)
    citations.value[itemId] = []
  } finally {
    citationLoadingItemId.value = ''
  }
}

function updateFilter(key: keyof BrandKnowledgeFilters, value: string) {
  emit('update:modelValue', {
    ...props.modelValue,
    [key]: value
  })
}

function updateAndSearch(key: keyof BrandKnowledgeFilters, value: string) {
  updateFilter(key, value)
  emit('search')
}
</script>

<style scoped>
.knowledge-card {
  padding: 24px;
  background: #ffffff;
  border: 1px solid #e2e6f2;
  border-radius: 18px;
  box-shadow: 0 12px 32px rgba(34, 45, 84, 0.045);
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
  grid-template-columns: minmax(260px, 1.4fr) 180px 160px auto;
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
  color: #172033;
  transition:
    border-color 160ms ease,
    box-shadow 160ms ease;
}

input:focus,
select:focus {
  border-color: #9ca5ff;
  outline: none;
  box-shadow: 0 0 0 3px rgba(79, 91, 255, 0.09);
}

.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef0ff;
  color: #4652e8;
}

.ghost-btn {
  padding: 10px 14px;
  border: 1px solid #e0e4ef;
  background: #ffffff;
  color: #58647a;
}

.link-btn {
  background: transparent;
  color: #2563eb;
}

.link-btn.danger {
  color: #dc2626;
}

.empty {
  padding: 36px;
  text-align: center;
  color: #64748b;
}

.item-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(260px, 1fr));
  gap: 16px;
}

.knowledge-item {
  padding: 18px;
  border: 1px solid #e3e7f1;
  border-radius: 16px;
  background: #fafbfe;
  transition:
    border-color 160ms ease,
    box-shadow 160ms ease,
    transform 160ms ease;
}

.knowledge-item:hover {
  border-color: #d1d6f5;
  box-shadow: 0 10px 24px rgba(50, 61, 105, 0.055);
  transform: translateY(-1px);
}

.item-top,
.item-meta,
.item-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #eef0ff;
  color: #4f5bdf;
  font-size: 12px;
  font-weight: 800;
}

.pill.soft {
  background: #eef2ff;
  color: #3730a3;
}

.knowledge-item h3 {
  margin-top: 14px;
  font-size: 18px;
}

.knowledge-item p {
  margin-top: 10px;
  color: #334155;
  line-height: 1.75;
  white-space: pre-wrap;
}

.item-meta {
  margin-top: 14px;
  color: #64748b;
  font-size: 12px;
}

.item-actions {
  margin-top: 14px;
}

.item-evidence {
  margin-top: 12px;
  border-top: 1px solid #eef2f7;
  padding-top: 12px;
}

.citation-link {
  padding: 0;
  font-size: 12px;
}

.item-citations {
  margin-top: 12px;
  border-top: 1px solid #eef2f7;
  padding-top: 12px;
}

.citation-empty {
  padding: 12px;
  background: #f8fafc;
  border-radius: 12px;
  color: #64748b;
  font-size: 13px;
}

.citation-list {
  display: grid;
  gap: 8px;
}

.citation-row {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
}

.citation-row strong {
  font-size: 13px;
  color: #111827;
}

.citation-row span {
  font-size: 12px;
  color: #64748b;
}

.evidence-toggle {
  width: 100%;
  border: 1px solid #dbe3ea;
  background: #f8fafc;
  color: #4f5bdf;
  border-radius: 12px;
  padding: 9px 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 900;
  cursor: pointer;
}

.evidence-toggle span {
  color: #64748b;
  font-size: 12px;
}

.evidence-panel {
  margin-top: 10px;
  display: grid;
  gap: 10px;
}

.evidence-empty {
  padding: 12px;
  background: #f8fafc;
  border-radius: 12px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.evidence-row {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  background: #ffffff;
}

.evidence-file-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: #eef0ff;
  color: #4f5bdf;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 900;
}

.evidence-main {
  min-width: 0;
  display: grid;
  gap: 4px;
}

.evidence-main strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #0f172a;
  font-size: 13px;
}

.evidence-main span {
  color: #64748b;
  font-size: 12px;
}

.evidence-main p {
  margin: 2px 0 0;
  color: #475569;
  font-size: 12px;
  line-height: 1.5;
}

.evidence-actions {
  display: flex;
  gap: 6px;
  align-items: center;
}

@media (max-width: 1100px) {
  .item-grid,
  .filters {
    grid-template-columns: 1fr;
  }

  .card-head {
    flex-direction: column;
  }
}
</style>

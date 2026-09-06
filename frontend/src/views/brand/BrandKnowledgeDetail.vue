<template>
  <div class="detail-page">
    <button class="back-btn" type="button" @click="goBack">← 返回企业知识库</button>

    <div v-if="loading" class="page-state">知识详情加载中...</div>
    <div v-else-if="errorText || !item" class="page-state error">
      <span>{{ errorText || '知识条目不存在' }}</span>
      <button type="button" @click="loadDetail">重新加载</button>
    </div>

    <template v-else>
      <header class="detail-header">
        <h1>{{ item.title }}</h1>
        <div class="header-actions">
          <button class="secondary-btn" type="button" @click="openEditDialog">编辑</button>
          <button class="primary-btn" type="button" @click="toggleStatus">
            {{ item.status === 'active' ? '停用' : '启用' }}
          </button>
        </div>
      </header>

      <div class="detail-layout">
        <main class="detail-main">
          <section class="panel content-panel">
            <h2>知识内容</h2>
            <div class="knowledge-content">{{ item.content }}</div>
          </section>

          <section class="panel">
            <h2>条目信息</h2>
            <dl class="fact-grid">
              <div>
                <dt>分类</dt>
                <dd>{{ categoryLabel(item.category) }}</dd>
              </div>
              <div>
                <dt>状态</dt>
                <dd><span class="status-chip" :class="item.status">{{ statusLabel(item.status) }}</span></dd>
              </div>
              <div>
                <dt>来源</dt>
                <dd>{{ item.sourceName || sourceLabel(item.sourceType) }}</dd>
              </div>
              <div>
                <dt>可信度</dt>
                <dd>{{ item.confidenceScore ?? 80 }}</dd>
              </div>
              <div>
                <dt>版本</dt>
                <dd>v{{ item.version ?? 1 }}</dd>
              </div>
              <div>
                <dt>更新时间</dt>
                <dd>{{ formatDate(item.updatedAt) }}</dd>
              </div>
            </dl>

            <div v-if="tags.length" class="tag-list">
              <span v-for="tag in tags" :key="tag">{{ tag }}</span>
            </div>

            <a
              v-if="item.sourceUrl"
              class="source-link"
              :href="item.sourceUrl"
              target="_blank"
              rel="noopener noreferrer"
            >
              查看来源链接 ↗
            </a>
          </section>
        </main>

        <aside class="detail-side">
          <section class="panel">
            <div class="panel-heading">
              <h2>资料与证据</h2>
              <button type="button" @click="openAssets">管理</button>
            </div>

            <div v-if="relationsLoading" class="mini-state">加载中...</div>
            <div v-else-if="relations.length === 0" class="mini-state">暂无关联证据</div>
            <div v-else class="evidence-list">
              <button
                v-for="relation in relations"
                :key="relation.id"
                type="button"
                @click="openRelation(relation)"
              >
                <span class="file-badge">{{ fileBadge(relation) }}</span>
                <strong>{{ relation.assetTitle || relation.originalName || relation.fileName || '未命名资料' }}</strong>
                <span>打开</span>
              </button>
            </div>
          </section>

          <section class="panel">
            <h2>使用情况</h2>
            <div class="usage-count">{{ item.citationCount ?? citations.length }}<span>次引用</span></div>

            <div v-if="citationsLoading" class="mini-state">加载中...</div>
            <div v-else-if="citations.length === 0" class="mini-state">暂无内容引用</div>
            <div v-else class="citation-list">
              <div v-for="citation in citations" :key="citation.id">
                <strong>{{ citation.title || '未命名文章' }}</strong>
                <span>{{ citation.status }}</span>
              </div>
            </div>
          </section>
        </aside>
      </div>
    </template>

    <BrandKnowledgeDialog
      v-model="showDialog"
      :editing="true"
      :initial-form="editForm"
      :reset-key="dialogResetKey"
      :saving="saving"
      :error-message="dialogError"
      @submit="saveItem"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  getKnowledgeItemAssetRelations,
  type AssetRelation
} from '@/api/assets'
import { getFileObjectUrl } from '@/api/file'
import {
  getBrandKnowledgeItem,
  getKnowledgeItemCitations,
  updateBrandKnowledgeItem,
  type BrandKnowledgeItem,
  type BrandKnowledgeItemRequest,
  type KnowledgeItemCitation
} from '@/api/knowledge'
import { notifyError, notifySuccess } from '@/utils/feedback'
import { categoryLabel, createKnowledgeForm, sourceLabel, statusLabel } from './utils'

const BrandKnowledgeDialog = defineAsyncComponent(() => import('./components/BrandKnowledgeDialog.vue'))

const route = useRoute()
const router = useRouter()

const item = ref<BrandKnowledgeItem | null>(null)
const relations = ref<AssetRelation[]>([])
const citations = ref<KnowledgeItemCitation[]>([])
const loading = ref(false)
const relationsLoading = ref(false)
const citationsLoading = ref(false)
const errorText = ref('')
const showDialog = ref(false)
const saving = ref(false)
const dialogError = ref('')
const dialogResetKey = ref(0)
const editForm = ref<BrandKnowledgeItemRequest>(createKnowledgeForm())
const objectUrls = ref<string[]>([])

const itemId = computed(() => String(route.params.id || ''))
const tags = computed(() => String(item.value?.tags || '')
  .split(/[,，]/)
  .map((tag) => tag.trim())
  .filter(Boolean))

onMounted(loadDetail)
watch(itemId, loadDetail)
onUnmounted(() => objectUrls.value.forEach((url) => URL.revokeObjectURL(url)))

async function loadDetail() {
  if (!itemId.value) return
  loading.value = true
  errorText.value = ''

  try {
    item.value = await getBrandKnowledgeItem(itemId.value)
    void loadRelations()
    void loadCitations()
  } catch (error) {
    item.value = null
    errorText.value = error instanceof Error ? error.message : '知识详情加载失败'
  } finally {
    loading.value = false
  }
}

async function loadRelations() {
  relationsLoading.value = true
  try {
    relations.value = await getKnowledgeItemAssetRelations(itemId.value)
  } catch {
    relations.value = []
  } finally {
    relationsLoading.value = false
  }
}

async function loadCitations() {
  citationsLoading.value = true
  try {
    citations.value = await getKnowledgeItemCitations(itemId.value)
  } catch {
    citations.value = []
  } finally {
    citationsLoading.value = false
  }
}

function goBack() {
  void router.push({ name: 'Brand' })
}

function openAssets() {
  void router.push({ name: 'Assets', query: { knowledgeItemId: itemId.value } })
}

function openEditDialog() {
  if (!item.value) return
  editForm.value = toRequest(item.value)
  dialogError.value = ''
  dialogResetKey.value += 1
  showDialog.value = true
}

async function saveItem(payload: BrandKnowledgeItemRequest) {
  if (!item.value) return
  saving.value = true
  dialogError.value = ''
  try {
    item.value = await updateBrandKnowledgeItem(item.value.id, payload)
    showDialog.value = false
    notifySuccess('知识条目已更新')
  } catch (error) {
    dialogError.value = error instanceof Error ? error.message : '知识条目保存失败'
  } finally {
    saving.value = false
  }
}

async function toggleStatus() {
  if (!item.value) return
  const nextStatus = item.value.status === 'active' ? 'inactive' : 'active'
  try {
    item.value = await updateBrandKnowledgeItem(item.value.id, {
      ...toRequest(item.value),
      status: nextStatus
    })
    notifySuccess(nextStatus === 'active' ? '知识条目已启用' : '知识条目已停用')
  } catch (error) {
    notifyError(error, nextStatus === 'active' ? '启用知识条目失败' : '停用知识条目失败')
  }
}

function toRequest(value: BrandKnowledgeItem): BrandKnowledgeItemRequest {
  return {
    brandProfileId: value.brandProfileId,
    category: value.category,
    title: value.title,
    content: value.content,
    sourceType: value.sourceType || 'manual',
    sourceName: value.sourceName || '',
    sourceUrl: value.sourceUrl || '',
    tags: value.tags || '',
    confidenceScore: Number(value.confidenceScore ?? 80),
    status: value.status || 'active',
    sortOrder: value.sortOrder || 0
  }
}

async function openRelation(relation: AssetRelation) {
  if (!relation.fileUrl) return
  try {
    const url = await getFileObjectUrl(relation.fileUrl)
    objectUrls.value.push(url)
    window.open(url, '_blank', 'noopener,noreferrer')
  } catch (error) {
    notifyError(error, '资料打开失败')
  }
}

function fileBadge(relation: AssetRelation) {
  return String(relation.fileType || relation.assetType || 'FILE').toUpperCase().slice(0, 4)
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
.detail-page {
  min-height: 100%;
  padding: 26px 32px 48px;
  background: #f6f8f9;
  color: #172033;
}

.back-btn {
  padding: 0;
  border: 0;
  background: transparent;
  color: #64748b;
  font-size: 13px;
  cursor: pointer;
}

.back-btn:hover {
  color: #0f766e;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-top: 18px;
}

h1,
h2,
dl,
dd {
  margin: 0;
}

h1 {
  color: #111827;
  font-size: 26px;
  line-height: 1.3;
  letter-spacing: -0.02em;
}

h2 {
  color: #172033;
  font-size: 15px;
}

.header-actions {
  display: flex;
  gap: 10px;
  flex: 0 0 auto;
}

.primary-btn,
.secondary-btn {
  height: 38px;
  padding: 0 16px;
  border-radius: 9px;
  font-weight: 650;
  cursor: pointer;
}

.secondary-btn {
  border: 1px solid #d6dde5;
  background: #ffffff;
  color: #334155;
}

.primary-btn {
  border: 1px solid #0f766e;
  background: #0f766e;
  color: #ffffff;
}

.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  align-items: start;
  gap: 16px;
  margin-top: 22px;
}

.detail-main,
.detail-side {
  display: grid;
  gap: 16px;
}

.panel {
  padding: 20px;
  border: 1px solid #e2e7ec;
  border-radius: 14px;
  background: #ffffff;
}

.content-panel {
  min-height: 280px;
}

.knowledge-content {
  margin-top: 18px;
  color: #334155;
  font-size: 14px;
  line-height: 1.9;
  white-space: pre-wrap;
}

.fact-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px 24px;
  margin-top: 18px;
}

.fact-grid dt {
  margin-bottom: 6px;
  color: #7b8798;
  font-size: 11px;
}

.fact-grid dd {
  overflow: hidden;
  color: #334155;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-chip {
  display: inline-flex;
  align-items: center;
  min-height: 23px;
  padding: 0 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 650;
}

.status-chip.active {
  background: #e9f7f3;
  color: #087463;
}

.status-chip.inactive {
  background: #f1f3f5;
  color: #697386;
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 18px;
}

.tag-list span {
  padding: 5px 8px;
  border-radius: 7px;
  background: #f1f4f6;
  color: #526071;
  font-size: 11px;
}

.source-link {
  display: inline-block;
  margin-top: 18px;
  color: #0f766e;
  font-size: 12px;
  font-weight: 650;
  text-decoration: none;
}

.panel-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel-heading button {
  padding: 0;
  border: 0;
  background: transparent;
  color: #0f766e;
  font-size: 12px;
  cursor: pointer;
}

.evidence-list,
.citation-list {
  display: grid;
  gap: 8px;
  margin-top: 14px;
}

.evidence-list button {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px;
  border: 1px solid #e6eaee;
  border-radius: 9px;
  background: #ffffff;
  color: #64748b;
  text-align: left;
  cursor: pointer;
}

.evidence-list button:hover {
  border-color: #adc4bf;
}

.evidence-list strong {
  overflow: hidden;
  color: #334155;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.evidence-list button > span:last-child {
  font-size: 11px;
}

.file-badge {
  display: grid;
  width: 34px;
  height: 30px;
  place-items: center;
  border-radius: 7px;
  background: #eef4f3;
  color: #0f766e;
  font-size: 9px;
  font-weight: 750;
}

.usage-count {
  margin-top: 16px;
  color: #172033;
  font-size: 28px;
  font-weight: 700;
}

.usage-count span {
  margin-left: 7px;
  color: #7b8798;
  font-size: 12px;
  font-weight: 500;
}

.citation-list div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 0;
  border-top: 1px solid #edf0f4;
}

.citation-list strong {
  overflow: hidden;
  color: #475569;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.citation-list span {
  color: #7b8798;
  font-size: 11px;
}

.mini-state {
  padding: 24px 0 8px;
  color: #8a94a3;
  font-size: 12px;
  text-align: center;
}

.page-state {
  display: grid;
  min-height: 340px;
  place-items: center;
  color: #64748b;
}

.page-state.error {
  align-content: center;
  gap: 12px;
}

.page-state button {
  padding: 8px 12px;
  border: 1px solid #d7dfe7;
  border-radius: 8px;
  background: #ffffff;
  color: #334155;
  cursor: pointer;
}

@media (max-width: 1040px) {
  .detail-layout {
    grid-template-columns: 1fr;
  }

  .detail-side {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .detail-page {
    padding: 20px 16px 36px;
  }

  .detail-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .fact-grid,
  .detail-side {
    grid-template-columns: 1fr;
  }
}
</style>

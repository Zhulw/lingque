<template>
  <section class="asset-library">
    <div class="library-head">
      <div>
        <div class="eyebrow">SOURCE FILES</div>
        <h2>企业资料库</h2>
        <p>统一管理品牌手册、产品文档、案例图片和资质证明，并将资料关联到知识条目，形成可追溯的企业知识依据。</p>
      </div>

      <div class="head-actions">
        <input
          ref="fileInputRef"
          class="hidden-file-input"
          type="file"
          multiple
          accept="image/*,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.md,.csv"
          @change="handleUploadChange"
        />

        <button
          v-if="selectedIds.length > 0"
          class="btn danger"
          type="button"
          @click="handleBatchDelete"
        >
          删除已选 {{ selectedIds.length }} 项
        </button>

        <button class="btn secondary" type="button" @click="loadAssets">刷新</button>

        <button class="btn primary" type="button" :disabled="uploading" @click="fileInputRef?.click()">
          {{ uploading ? '上传中...' : '上传资料' }}
        </button>
      </div>
    </div>

    <div class="library-toolbar">
      <div class="tabs">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          :class="{ active: activeTab === tab.value }"
          @click="switchTab(tab.value)"
        >
          {{ tab.label }}
          <span>{{ tabCount(tab.value) }}</span>
        </button>
      </div>

      <div class="toolbar-right">
        <input v-model="keyword" class="search-input" placeholder="搜索资料名称" />
        <button class="view-btn" :class="{ active: viewMode === 'grid' }" type="button" @click="viewMode = 'grid'">网格</button>
        <button class="view-btn" :class="{ active: viewMode === 'list' }" type="button" @click="viewMode = 'list'">列表</button>
      </div>
    </div>

    <div class="select-bar">
      <label>
        <input type="checkbox" :checked="isAllCurrentPageSelected" @change="toggleSelectCurrentPage" />
        <span>选择当前页</span>
      </label>
      <span>共 {{ filteredAssets.length }} 项</span>
    </div>

    <div v-if="errorText" class="error-text">{{ errorText }}</div>
    <div v-if="loading" class="empty">资料加载中...</div>

    <div v-else-if="pagedAssets.length === 0" class="empty">
      暂无资料。点击“上传资料”，先上传品牌手册、产品图或资质证明。
    </div>

    <div v-else class="library-body">
      <div class="asset-main">
        <div v-if="viewMode === 'grid'" class="asset-grid">
          <article
            v-for="asset in pagedAssets"
            :key="asset.id"
            class="asset-card"
            :class="{ selected: isSelected(asset.id), active: selectedAsset?.id === asset.id }"
            @click="selectAsset(asset)"
          >
            <label class="asset-check" @click.stop>
              <input type="checkbox" :checked="isSelected(asset.id)" @change="toggleSelection(asset.id)" />
            </label>

            <div class="asset-thumb" :class="{ image: isImage(asset) }">
              <img
                v-if="isImage(asset) && previewUrls[asset.id]"
                :src="previewUrls[asset.id]"
                :alt="asset.title || asset.originalName || asset.fileName"
              />
              <button v-else-if="isImage(asset)" type="button" @click.stop="loadPreview(asset)">加载预览</button>
              <span v-else>{{ fileBadge(asset) }}</span>
            </div>

            <div class="asset-meta">
              <strong :title="asset.title || asset.originalName || asset.fileName">
                {{ asset.title || asset.originalName || asset.fileName }}
              </strong>
              <span>{{ typeLabel(asset) }} · {{ formatSize(asset.fileSize) }}</span>
            </div>

            <div class="asset-actions">
              <button type="button" @click.stop="openAsset(asset)">打开</button>
              <button class="danger-text" type="button" @click.stop="deleteAsset(asset)">删除</button>
            </div>
          </article>
        </div>

        <div v-else class="asset-list">
          <article
            v-for="asset in pagedAssets"
            :key="asset.id"
            class="asset-row"
            :class="{ selected: isSelected(asset.id), active: selectedAsset?.id === asset.id }"
            @click="selectAsset(asset)"
          >
            <label @click.stop>
              <input type="checkbox" :checked="isSelected(asset.id)" @change="toggleSelection(asset.id)" />
            </label>

            <div class="file-icon">{{ fileBadge(asset) }}</div>

            <div class="row-main">
              <strong>{{ asset.title || asset.originalName || asset.fileName }}</strong>
              <span>{{ typeLabel(asset) }} · {{ formatSize(asset.fileSize) }} · {{ asset.storageType }}</span>
            </div>

            <div class="row-actions">
              <button type="button" @click.stop="openAsset(asset)">打开</button>
              <button class="danger-text" type="button" @click.stop="deleteAsset(asset)">删除</button>
            </div>
          </article>
        </div>

        <div class="pager">
          <span>第 {{ pageNo }} / {{ totalPages }} 页</span>
          <div>
            <button class="btn secondary" type="button" :disabled="pageNo <= 1" @click="pageNo -= 1">上一页</button>
            <button class="btn secondary" type="button" :disabled="pageNo >= totalPages" @click="pageNo += 1">下一页</button>
          </div>
        </div>
      </div>

      <aside class="detail-panel">
        <div v-if="!selectedAsset" class="detail-empty">
          点击左侧资料，查看详情并关联知识项。
        </div>

        <template v-else>
          <div class="detail-head">
            <div>
              <div class="eyebrow">ASSET DETAIL</div>
              <h3>{{ selectedAsset.title || selectedAsset.originalName || selectedAsset.fileName }}</h3>
            </div>
            <button class="close-btn" type="button" @click="selectedAsset = null">×</button>
          </div>

          <div class="detail-info">
            <div><span>类型</span><strong>{{ typeLabel(selectedAsset) }}</strong></div>
            <div><span>大小</span><strong>{{ formatSize(selectedAsset.fileSize) }}</strong></div>
            <div><span>存储</span><strong>{{ selectedAsset.storageType }}</strong></div>
            <div><span>文件格式</span><strong>{{ selectedAsset.fileType }}</strong></div>
          </div>

          <div class="detail-actions">
            <button class="btn secondary" type="button" @click="openAsset(selectedAsset)">打开文件</button>
            <button class="btn secondary" type="button" @click="refreshRelations">刷新关联</button>
          </div>

          <div class="relation-block">
            <h4>关联知识项</h4>

            <div v-if="relationLoading" class="mini-empty">关联加载中...</div>
            <div v-else-if="relations.length === 0" class="mini-empty">暂无关联知识项。</div>

            <div v-else class="relation-list">
              <article v-for="relation in relations" :key="relation.id" class="relation-row">
                <div>
                  <strong>{{ relation.knowledgeTitle }}</strong>
                  <span>{{ categoryLabel(relation.knowledgeCategory) }} · 证据强度 {{ relation.evidenceStrength }}/5</span>
                  <p v-if="relation.remark">{{ relation.remark }}</p>
                </div>
                <button class="danger-text" type="button" @click="removeRelation(relation.id)">解除</button>
              </article>
            </div>
          </div>

          <div class="relation-form">
            <h4>新增关联</h4>

            <select v-model="relationForm.knowledgeItemId">
              <option value="">选择知识项</option>
              <option v-for="item in availableKnowledgeItems" :key="item.id" :value="item.id">
                {{ categoryLabel(item.category) }}｜{{ item.title }}
              </option>
            </select>

            <div class="form-grid">
              <select v-model="relationForm.relationType">
                <option value="evidence">证据</option>
                <option value="supplement">补充说明</option>
                <option value="case_source">案例来源</option>
                <option value="product_source">产品来源</option>
                <option value="proof_source">证明来源</option>
              </select>

              <select v-model.number="relationForm.evidenceStrength">
                <option :value="1">证据强度 1</option>
                <option :value="2">证据强度 2</option>
                <option :value="3">证据强度 3</option>
                <option :value="4">证据强度 4</option>
                <option :value="5">证据强度 5</option>
              </select>
            </div>

            <textarea v-model="relationForm.remark" rows="3" placeholder="备注：例如该图片作为案例截图证据" />

            <button class="btn primary full" type="button" :disabled="relationSaving || !relationForm.knowledgeItemId" @click="addRelation">
              {{ relationSaving ? '关联中...' : '关联知识项' }}
            </button>
          </div>
        </template>
      </aside>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import {
  createAssetRelation,
  createBrandKnowledgeAsset,
  deleteAssetRelation,
  deleteBrandKnowledgeAsset,
  getAssetRelations,
  getBrandKnowledgeAssets,
  getBrandKnowledgeItems,
  type BrandKnowledgeAsset,
  type BrandKnowledgeAssetRelation,
  type BrandKnowledgeItem
} from '@/api/knowledge'
import { getFileObjectUrl, uploadFile } from '@/api/file'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

const props = defineProps<{
  brandProfileId?: string | number | null
}>()

const tabs = [
  { value: 'all', label: '全部' },
  { value: 'image', label: '图片' },
  { value: 'document', label: '文档' },
  { value: 'proof', label: '证明' },
  { value: 'product', label: '产品' },
  { value: 'case', label: '案例' }
] as const

type TabValue = typeof tabs[number]['value']
type ViewMode = 'grid' | 'list'

const assets = ref<BrandKnowledgeAsset[]>([])
const knowledgeItems = ref<BrandKnowledgeItem[]>([])
const relations = ref<BrandKnowledgeAssetRelation[]>([])

const loading = ref(false)
const uploading = ref(false)
const relationLoading = ref(false)
const relationSaving = ref(false)
const errorText = ref('')

const keyword = ref('')
const activeTab = ref<TabValue>('all')
const viewMode = ref<ViewMode>('grid')
const pageNo = ref(1)
const pageSize = 24

const selectedIds = ref<string[]>([])
const selectedAsset = ref<BrandKnowledgeAsset | null>(null)
const fileInputRef = ref<HTMLInputElement | null>(null)

const objectUrls = ref<string[]>([])
const previewUrls = ref<Record<string, string>>({})
const previewLoadingIds = new Set<string>()

const relationForm = ref({
  knowledgeItemId: '',
  relationType: 'evidence',
  evidenceStrength: 3,
  remark: ''
})

const filteredAssets = computed(() => {
  const q = keyword.value.trim().toLowerCase()

  return assets.value.filter(asset => {
    const matchTab = activeTab.value === 'all'
      || (activeTab.value === 'document' && !isImage(asset))
      || asset.assetType === activeTab.value

    const name = `${asset.title || ''} ${asset.originalName || ''} ${asset.fileName || ''}`.toLowerCase()
    const matchKeyword = !q || name.includes(q)

    return matchTab && matchKeyword
  })
})

const totalPages = computed(() => Math.max(1, Math.ceil(filteredAssets.value.length / pageSize)))

const pagedAssets = computed(() => {
  const start = (pageNo.value - 1) * pageSize
  return filteredAssets.value.slice(start, start + pageSize)
})

const isAllCurrentPageSelected = computed(() => {
  if (pagedAssets.value.length === 0) return false
  return pagedAssets.value.every(asset => selectedIds.value.includes(asset.id))
})

const availableKnowledgeItems = computed(() => {
  const linkedIds = new Set(relations.value.map(item => item.knowledgeItemId))
  return knowledgeItems.value.filter(item => !linkedIds.has(item.id))
})

onMounted(async () => {
  await Promise.all([loadAssets(), loadKnowledgeItems()])
})

onUnmounted(() => {
  objectUrls.value.forEach(url => URL.revokeObjectURL(url))
  Object.values(previewUrls.value).forEach(url => URL.revokeObjectURL(url))
})

watch(() => props.brandProfileId, async () => {
  selectedIds.value = []
  selectedAsset.value = null
  relations.value = []
  pageNo.value = 1
  await Promise.all([loadAssets(), loadKnowledgeItems()])
})

watch([activeTab, keyword], () => {
  pageNo.value = 1
  selectedIds.value = []
  void loadCurrentPageImagePreviews()
})

watch([pageNo, viewMode], () => {
  void loadCurrentPageImagePreviews()
})

async function loadAssets() {
  loading.value = true
  errorText.value = ''

  try {
    assets.value = await getBrandKnowledgeAssets({
      brandProfileId: props.brandProfileId ? String(props.brandProfileId) : undefined
    })
    selectedIds.value = selectedIds.value.filter(id => assets.value.some(asset => asset.id === id))
    await nextTick()
    await loadCurrentPageImagePreviews()
  } catch (error: any) {
    assets.value = []
    selectedIds.value = []
    errorText.value = error?.message || '资料加载失败'
  } finally {
    loading.value = false
  }
}

async function loadKnowledgeItems() {
  try {
    knowledgeItems.value = await getBrandKnowledgeItems({ status: 'active' })
  } catch {
    knowledgeItems.value = []
  }
}

async function handleUploadChange(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files || [])
  if (files.length === 0) return

  if (files.length > 20) {
    errorText.value = '单次最多上传 20 个文件'
    input.value = ''
    return
  }

  uploading.value = true
  errorText.value = ''

  let success = 0
  const failed: string[] = []

  try {
    for (const file of files) {
      try {
        if (file.size > 20 * 1024 * 1024) {
          failed.push(`${file.name}：超过20MB`)
          continue
        }

        const uploaded = await uploadFile(file)
        const assetType = isImageType(uploaded.fileType) ? 'image' : 'document'

        await createBrandKnowledgeAsset({
          brandProfileId: props.brandProfileId ? String(props.brandProfileId) : undefined,
          fileId: String(uploaded.id),
          assetType,
          assetRole: 'source_material',
          title: uploaded.originalName || uploaded.fileName,
          sortOrder: 0
        })

        success += 1
      } catch (error: any) {
        failed.push(`${file.name}：${error?.message || '上传失败'}`)
      }
    }

    await loadAssets()

    if (failed.length > 0) {
      errorText.value = `成功 ${success} 个，失败 ${failed.length} 个：${failed.join('；')}`
    }
  } finally {
    uploading.value = false
    input.value = ''
  }
}

async function selectAsset(asset: BrandKnowledgeAsset) {
  selectedAsset.value = asset
  relationForm.value.knowledgeItemId = ''
  relationForm.value.remark = ''
  await refreshRelations()
}

async function refreshRelations() {
  if (!selectedAsset.value) return

  relationLoading.value = true
  errorText.value = ''

  try {
    relations.value = await getAssetRelations(selectedAsset.value.id)
  } catch (error: any) {
    relations.value = []
    errorText.value = error?.message || '关联关系加载失败'
  } finally {
    relationLoading.value = false
  }
}

async function addRelation() {
  if (!selectedAsset.value || !relationForm.value.knowledgeItemId) return

  relationSaving.value = true
  errorText.value = ''

  try {
    await createAssetRelation({
      brandProfileId: props.brandProfileId ? String(props.brandProfileId) : undefined,
      assetId: selectedAsset.value.id,
      knowledgeItemId: relationForm.value.knowledgeItemId,
      relationType: relationForm.value.relationType,
      evidenceStrength: relationForm.value.evidenceStrength,
      remark: relationForm.value.remark || undefined
    })

    relationForm.value.knowledgeItemId = ''
    relationForm.value.remark = ''
    await refreshRelations()
  } catch (error: any) {
    errorText.value = error?.message || '关联失败'
  } finally {
    relationSaving.value = false
  }
}

async function removeRelation(id: string) {
  const confirmed = await confirmAction('确定解除该资料和知识项的关联吗？', {
    title: '解除资料关联',
    confirmButtonText: '解除关联'
  })
  if (!confirmed) return

  try {
    await deleteAssetRelation(id)
    await refreshRelations()
    notifySuccess('资料关联已解除')
  } catch (error) {
    notifyError(error, '解除资料关联失败')
  }
}

function switchTab(tab: TabValue) {
  activeTab.value = tab
}

function tabCount(tab: TabValue) {
  if (tab === 'all') return assets.value.length
  if (tab === 'document') return assets.value.filter(asset => !isImage(asset)).length
  return assets.value.filter(asset => asset.assetType === tab).length
}

function isImage(asset: BrandKnowledgeAsset) {
  return asset.assetType === 'image' || isImageType(asset.fileType)
}

function isImageType(fileType?: string) {
  return ['jpg', 'jpeg', 'png', 'webp', 'gif'].includes(String(fileType || '').toLowerCase())
}

function isSelected(id: string) {
  return selectedIds.value.includes(id)
}

function toggleSelection(id: string) {
  if (selectedIds.value.includes(id)) {
    selectedIds.value = selectedIds.value.filter(item => item !== id)
  } else {
    selectedIds.value = [...selectedIds.value, id]
  }
}

function toggleSelectCurrentPage() {
  if (isAllCurrentPageSelected.value) {
    const current = new Set(pagedAssets.value.map(asset => asset.id))
    selectedIds.value = selectedIds.value.filter(id => !current.has(id))
    return
  }

  selectedIds.value = Array.from(new Set([
    ...selectedIds.value,
    ...pagedAssets.value.map(asset => asset.id)
  ]))
}

async function loadCurrentPageImagePreviews() {
  if (viewMode.value !== 'grid') return

  const targets = pagedAssets.value.filter(asset => {
    return isImage(asset)
      && !!asset.fileUrl
      && !previewUrls.value[asset.id]
      && !previewLoadingIds.has(asset.id)
  })

  if (targets.length === 0) return

  const concurrency = 4
  let index = 0

  const workers = Array.from({ length: Math.min(concurrency, targets.length) }, async () => {
    while (index < targets.length) {
      const asset = targets[index++]
      await loadPreview(asset)
    }
  })

  await Promise.all(workers)
}

async function loadPreview(asset: BrandKnowledgeAsset) {
  if (previewUrls.value[asset.id] || previewLoadingIds.has(asset.id)) return

  const previewUrl = asset.thumbnailUrl || asset.fileUrl
  if (!previewUrl) return

  previewLoadingIds.add(asset.id)

  try {
    const url = await getFileObjectUrl(previewUrl)
    previewUrls.value = { ...previewUrls.value, [asset.id]: url }
  } catch (error: any) {
    errorText.value = error?.message || '图片预览加载失败'
  } finally {
    previewLoadingIds.delete(asset.id)
  }
}

async function openAsset(asset: BrandKnowledgeAsset) {
  if (!asset.fileUrl) {
    errorText.value = '文件地址不存在'
    return
  }

  try {
    const url = await getFileObjectUrl(asset.fileUrl)
    objectUrls.value.push(url)
    window.open(url, '_blank', 'noopener,noreferrer')
  } catch (error: any) {
    errorText.value = error?.message || '文件打开失败'
  }
}

async function deleteAsset(asset: BrandKnowledgeAsset) {
  const assetName = asset.title || asset.originalName || asset.fileName
  const confirmed = await confirmAction(
    `确定要删除资料「${assetName}」吗？删除后无法恢复。`,
    { title: '删除企业资料', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    await deleteBrandKnowledgeAsset(asset.id)
    selectedIds.value = selectedIds.value.filter(id => id !== asset.id)

    if (selectedAsset.value?.id === asset.id) {
      selectedAsset.value = null
      relations.value = []
    }

    await loadAssets()
    notifySuccess('企业资料已删除')
  } catch (error) {
    notifyError(error, '删除企业资料失败')
  }
}

async function handleBatchDelete() {
  if (selectedIds.value.length === 0) return
  const confirmed = await confirmAction(
    `确定要删除已选的 ${selectedIds.value.length} 个资料吗？删除后无法恢复。`,
    { title: '批量删除企业资料', confirmButtonText: '全部删除', tone: 'error' }
  )
  if (!confirmed) return

  const ids = [...selectedIds.value]
  try {
    for (const id of ids) {
      await deleteBrandKnowledgeAsset(id)
    }

    if (selectedAsset.value && ids.includes(selectedAsset.value.id)) {
      selectedAsset.value = null
      relations.value = []
    }

    selectedIds.value = []
    await loadAssets()
    notifySuccess(`已删除 ${ids.length} 个企业资料`)
  } catch (error) {
    await loadAssets()
    notifyError(error, '批量删除未全部完成，请刷新后核对')
  }
}

function fileBadge(asset: BrandKnowledgeAsset) {
  return String(asset.fileType || 'FILE').toUpperCase().slice(0, 4)
}

function typeLabel(asset: BrandKnowledgeAsset) {
  if (isImage(asset)) return '图片资料'

  const map: Record<string, string> = {
    document: '文档资料',
    proof: '证明材料',
    product: '产品资料',
    case: '案例资料'
  }

  return map[asset.assetType] || '资料'
}

function categoryLabel(value?: string) {
  const map: Record<string, string> = {
    company: '企业事实',
    product: '产品服务',
    case: '客户案例',
    proof: '资质证明',
    faq: '常见问答',
    term: '术语口径',
    tone: '品牌口径',
    risk_rule: '风险表达'
  }

  return map[String(value || '')] || value || '知识项'
}

function formatSize(size?: number) {
  const n = Number(size || 0)
  if (n <= 0) return '0 KB'
  if (n < 1024 * 1024) return `${Math.ceil(n / 1024)} KB`
  return `${(n / 1024 / 1024).toFixed(1)} MB`
}
</script>

<style scoped>
.asset-library {
  margin: 0;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e2e6f2;
  border-radius: 18px;
  box-shadow: 0 12px 32px rgba(34, 45, 84, 0.045);
}

.library-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: flex-start;
}

.library-head h2 {
  margin: 4px 0 8px;
  color: #172033;
}

.library-head p {
  margin: 0;
  color: #64748b;
  line-height: 1.7;
}

.eyebrow {
  font-size: 12px;
  font-weight: 900;
  color: #6f5df6;
  letter-spacing: 0.08em;
}

.head-actions,
.toolbar-right,
.pager div,
.detail-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.hidden-file-input {
  display: none;
}

.btn {
  border: 1px solid #dfe3ef;
  border-radius: 11px;
  padding: 9px 13px;
  font-weight: 800;
  cursor: pointer;
  background: #ffffff;
}

.btn.primary {
  background: #be123c;
  border-color: #be123c;
  color: #ffffff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.17);
}

.btn.secondary {
  background: #f8fafc;
  color: #334155;
}

.btn.danger {
  background: #fff5f5;
  border-color: #fecaca;
  color: #b91c1c;
}

.btn.full {
  width: 100%;
  justify-content: center;
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.library-toolbar {
  margin: 20px 0 12px;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tabs button,
.view-btn {
  border: 1px solid #e0e4ef;
  background: #f8f9fc;
  color: #58647a;
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 800;
  cursor: pointer;
}

.tabs button.active,
.view-btn.active {
  background: #be123c;
  border-color: #be123c;
  color: #ffffff;
}

.tabs span {
  margin-left: 6px;
  opacity: 0.8;
}

.search-input {
  width: 220px;
  border: 1px solid #dbe3ea;
  border-radius: 12px;
  padding: 9px 12px;
  outline: none;
}

.search-input:focus {
  border-color: #9ca5ff;
  box-shadow: 0 0 0 3px rgba(79, 91, 255, 0.09);
}

.select-bar {
  display: flex;
  justify-content: space-between;
  color: #64748b;
  font-size: 13px;
  margin-bottom: 14px;
}

.select-bar label {
  display: flex;
  align-items: center;
  gap: 6px;
}

.empty,
.detail-empty,
.mini-empty {
  padding: 34px;
  text-align: center;
  color: #64748b;
  background: #f8fafc;
  border-radius: 16px;
}

.mini-empty {
  padding: 16px;
  font-size: 13px;
}

.error-text {
  margin: 10px 0;
  color: #b91c1c;
  font-size: 13px;
}

.library-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 18px;
  align-items: flex-start;
}

.asset-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(168px, 1fr));
  gap: 14px;
}

.asset-card {
  position: relative;
  overflow: hidden;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.05);
  cursor: pointer;
  transition:
    border-color 160ms ease,
    box-shadow 160ms ease,
    transform 160ms ease;
}

.asset-card:hover {
  border-color: #d1d6f5;
  box-shadow: 0 12px 28px rgba(50, 61, 105, 0.075);
  transform: translateY(-1px);
}

.asset-card.selected,
.asset-row.selected {
  border-color: #7781f7;
  box-shadow: 0 0 0 2px rgba(79, 91, 255, 0.12);
}

.asset-card.active,
.asset-row.active {
  border-color: #7781f7;
}

.asset-check {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 2;
  background: rgba(255, 255, 255, 0.92);
  border-radius: 8px;
  padding: 4px;
}

.asset-thumb {
  height: 132px;
  background: #f1f5f9;
  color: #5360e9;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 900;
}

.asset-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.asset-thumb button {
  border: 0;
  background: #fce8ec;
  color: #0369a1;
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 800;
  cursor: pointer;
}

.asset-meta {
  padding: 12px;
  display: grid;
  gap: 5px;
}

.asset-meta strong,
.row-main strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #0f172a;
}

.asset-meta span,
.row-main span {
  color: #64748b;
  font-size: 12px;
}

.asset-actions,
.row-actions {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  padding: 0 12px 12px;
}

.asset-actions button,
.row-actions button {
  border: 0;
  background: transparent;
  color: #4f5bdf;
  font-weight: 800;
  cursor: pointer;
}

.danger-text {
  border: 0;
  background: transparent;
  color: #b91c1c !important;
  font-weight: 800;
  cursor: pointer;
}

.asset-list {
  display: grid;
  gap: 10px;
}

.asset-row {
  display: grid;
  grid-template-columns: 24px 48px minmax(0, 1fr) auto;
  gap: 14px;
  align-items: center;
  padding: 14px;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #f8fafc;
  cursor: pointer;
}

.file-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: #eef0ff;
  color: #4f5bdf;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 900;
}

.row-main {
  min-width: 0;
  display: grid;
  gap: 4px;
}

.row-actions {
  padding: 0;
}

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  color: #64748b;
  font-size: 13px;
}

.detail-panel {
  position: sticky;
  top: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 20px;
  background: #fbfdff;
  padding: 18px;
  min-height: 360px;
}

.detail-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.detail-head h3 {
  margin: 4px 0 0;
  font-size: 17px;
  line-height: 1.4;
  color: #0f172a;
  word-break: break-all;
}

.close-btn {
  border: 0;
  background: #f1f5f9;
  border-radius: 10px;
  width: 30px;
  height: 30px;
  cursor: pointer;
  font-size: 20px;
  color: #475569;
}

.detail-info {
  margin: 16px 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.detail-info div {
  padding: 12px;
  background: #ffffff;
  border: 1px solid #f0e9dd;
  border-radius: 14px;
  display: grid;
  gap: 5px;
}

.detail-info span {
  color: #64748b;
  font-size: 12px;
}

.detail-info strong {
  color: #0f172a;
  font-size: 13px;
}

.relation-block,
.relation-form {
  margin-top: 18px;
}

.relation-block h4,
.relation-form h4 {
  margin: 0 0 10px;
  color: #0f172a;
}

.relation-list {
  display: grid;
  gap: 10px;
}

.relation-row {
  padding: 12px;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  background: #ffffff;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 10px;
}

.relation-row strong {
  display: block;
  color: #0f172a;
  margin-bottom: 4px;
}

.relation-row span {
  color: #64748b;
  font-size: 12px;
}

.relation-row p {
  margin: 8px 0 0;
  color: #475569;
  font-size: 12px;
  line-height: 1.5;
}

.relation-form {
  display: grid;
  gap: 10px;
}

.relation-form select,
.relation-form textarea {
  width: 100%;
  border: 1px solid #dbe3ea;
  border-radius: 12px;
  padding: 10px 12px;
  background: #ffffff;
  outline: none;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

@media (max-width: 1180px) {
  .library-body {
    grid-template-columns: 1fr;
  }

  .detail-panel {
    position: static;
  }
}

@media (max-width: 900px) {
  .library-head,
  .library-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .head-actions,
  .toolbar-right {
    flex-wrap: wrap;
  }

  .search-input {
    width: 100%;
  }
}
</style>

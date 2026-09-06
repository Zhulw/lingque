import { computed, nextTick, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  batchDeleteAssets,
  createAssetRelation,
  deleteAsset,
  deleteAssetRelation,
  getAssetPage,
  getAssetRelations,
  getAssetSummary,
  updateAsset,
  uploadAsset,
  type Asset,
  type AssetRelation,
  type AssetRole,
  type AssetSummary,
  type AssetUpdateRequest
} from '@/api/assets'
import { getCurrentBrand } from '@/api/brand'
import { getFileObjectUrl } from '@/api/file'
import { getBrandKnowledgeItems, type BrandKnowledgeItem } from '@/api/knowledge'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

const emptySummary = (): AssetSummary => ({
  total: 0,
  imageCount: 0,
  documentCount: 0,
  videoCount: 0,
  roleCounts: {}
})

export function useAssetsPage() {
  const route = useRoute()
  const items = ref<Asset[]>([])
  const summary = ref<AssetSummary>(emptySummary())
  const knowledgeItems = ref<BrandKnowledgeItem[]>([])
  const currentBrandId = ref<string>()
  const loading = ref(false)
  const uploading = ref(false)
  const saving = ref(false)
  const relationLoading = ref(false)
  const errorText = ref('')
  const pageNo = ref(1)
  const pageSize = ref(24)
  const total = ref(0)
  const selectedIds = ref<string[]>([])
  const selectedAsset = ref<Asset | null>(null)
  const relations = ref<AssetRelation[]>([])
  const previewUrls = ref<Record<string, string>>({})
  const objectUrls = ref<string[]>([])
  const previewLoadingIds = new Set<string>()
  let loadSequence = 0

  const filters = reactive({
    keyword: '',
    assetType: '',
    assetRole: '',
    knowledgeItemId: String(route.query.knowledgeItemId || '')
  })
  const viewMode = ref<'grid' | 'list'>('grid')
  const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
  const selectedCount = computed(() => selectedIds.value.length)

  async function initialize() {
    try {
      const profile = await getCurrentBrand()
      currentBrandId.value = profile?.id ? String(profile.id) : undefined
    } catch {
      currentBrandId.value = undefined
    }

    await Promise.all([loadAssets(), loadSummary(), loadKnowledgeItems()])
  }

  async function loadAssets() {
    const sequence = ++loadSequence
    loading.value = true
    errorText.value = ''
    try {
      const result = await getAssetPage({
        pageNo: pageNo.value,
        pageSize: pageSize.value,
        keyword: filters.keyword.trim() || undefined,
        assetType: filters.assetType || undefined,
        assetRole: filters.assetRole || undefined,
        brandProfileId: currentBrandId.value,
        knowledgeItemId: filters.knowledgeItemId || undefined
      })
      if (sequence !== loadSequence) return
      clearPreviewUrls()
      items.value = result.records || []
      total.value = Number(result.total || 0)
      selectedIds.value = selectedIds.value.filter((id) => items.value.some((asset) => asset.id === id))
      await nextTick()
      if (viewMode.value === 'grid') void loadImagePreviews(items.value)
    } catch (error) {
      if (sequence !== loadSequence) return
      items.value = []
      total.value = 0
      errorText.value = error instanceof Error ? error.message : '素材加载失败'
    } finally {
      if (sequence === loadSequence) loading.value = false
    }
  }

  async function loadSummary() {
    try {
      summary.value = await getAssetSummary()
    } catch {
      summary.value = emptySummary()
    }
  }

  async function loadKnowledgeItems() {
    try {
      knowledgeItems.value = await getBrandKnowledgeItems({ status: 'active' })
    } catch {
      knowledgeItems.value = []
    }
  }

  function search() {
    pageNo.value = 1
    selectedIds.value = []
    void loadAssets()
  }

  function setAssetRole(value: string) {
    filters.assetRole = value
    search()
  }

  function setAssetType(value: string) {
    filters.assetType = value
    search()
  }

  function changePage(value: number) {
    pageNo.value = Math.min(Math.max(1, value), totalPages.value)
    selectedIds.value = []
    void loadAssets()
  }

  function setViewMode(value: 'grid' | 'list') {
    viewMode.value = value
    if (value === 'grid') void loadImagePreviews(items.value)
  }

  function toggleSelection(id: string) {
    selectedIds.value = selectedIds.value.includes(id)
      ? selectedIds.value.filter((value) => value !== id)
      : [...selectedIds.value, id]
  }

  async function uploadFiles(fileList: FileList | File[]) {
    const files = Array.from(fileList)
    if (files.length === 0) return
    if (files.length > 20) {
      notifyError('单次最多上传 20 个文件', '上传失败')
      return
    }

    uploading.value = true
    const failures: string[] = []
    let success = 0
    const assetRole = (filters.assetRole || 'source_material') as AssetRole
    try {
      for (const file of files) {
        if (file.size > 20 * 1024 * 1024) {
          failures.push(`${file.name}：超过 20MB`)
          continue
        }
        try {
          await uploadAsset(file, {
            brandProfileId: currentBrandId.value,
            assetRole,
            title: file.name
          })
          success += 1
        } catch (error) {
          failures.push(`${file.name}：${error instanceof Error ? error.message : '上传失败'}`)
        }
      }

      pageNo.value = 1
      await Promise.all([loadAssets(), loadSummary()])
      if (success) notifySuccess(`已上传 ${success} 个素材`)
      if (failures.length) notifyError(failures.join('；'), '部分素材上传失败')
    } finally {
      uploading.value = false
    }
  }

  async function showDetail(asset: Asset) {
    selectedAsset.value = asset
    relations.value = []
    relationLoading.value = true
    try {
      relations.value = await getAssetRelations(asset.id)
    } catch (error) {
      notifyError(error, '素材关联信息加载失败')
    } finally {
      relationLoading.value = false
    }
  }

  function closeDetail() {
    selectedAsset.value = null
    relations.value = []
  }

  async function saveAsset(asset: Asset, payload: AssetUpdateRequest) {
    saving.value = true
    try {
      const updated = await updateAsset(asset.id, payload)
      selectedAsset.value = updated
      items.value = items.value.map((item) => item.id === updated.id ? updated : item)
      await loadSummary()
      notifySuccess('素材信息已保存')
    } catch (error) {
      notifyError(error, '素材保存失败')
    } finally {
      saving.value = false
    }
  }

  async function removeAsset(asset: Asset) {
    const confirmed = await confirmAction(`确定删除素材「${asset.title || asset.originalName}」吗？`, {
      title: '删除素材',
      confirmButtonText: '删除',
      tone: 'error'
    })
    if (!confirmed) return

    try {
      await deleteAsset(asset.id)
      if (selectedAsset.value?.id === asset.id) closeDetail()
      selectedIds.value = selectedIds.value.filter((id) => id !== asset.id)
      if (items.value.length === 1 && pageNo.value > 1) pageNo.value -= 1
      await Promise.all([loadAssets(), loadSummary()])
      notifySuccess('素材已删除')
    } catch (error) {
      notifyError(error, '素材删除失败')
    }
  }

  async function removeSelected() {
    if (selectedIds.value.length === 0) return
    const confirmed = await confirmAction(`确定删除已选的 ${selectedIds.value.length} 个素材吗？`, {
      title: '批量删除素材',
      confirmButtonText: '全部删除',
      tone: 'error'
    })
    if (!confirmed) return

    try {
      const deleted = await batchDeleteAssets(selectedIds.value)
      if (selectedAsset.value && selectedIds.value.includes(selectedAsset.value.id)) closeDetail()
      selectedIds.value = []
      await Promise.all([loadAssets(), loadSummary()])
      notifySuccess(`已删除 ${deleted} 个素材`)
    } catch (error) {
      notifyError(error, '批量删除失败')
    }
  }

  async function linkKnowledge(knowledgeItemId: string) {
    if (!selectedAsset.value) return
    relationLoading.value = true
    try {
      await createAssetRelation(selectedAsset.value.id, {
        knowledgeItemId,
        relationType: 'evidence',
        evidenceStrength: 3
      })
      relations.value = await getAssetRelations(selectedAsset.value.id)
      selectedAsset.value = { ...selectedAsset.value, knowledgeCount: relations.value.length }
      items.value = items.value.map((item) => item.id === selectedAsset.value?.id ? selectedAsset.value : item) as Asset[]
      notifySuccess('已关联知识条目')
    } catch (error) {
      notifyError(error, '关联知识条目失败')
    } finally {
      relationLoading.value = false
    }
  }

  async function unlinkKnowledge(relation: AssetRelation) {
    if (!selectedAsset.value) return
    const confirmed = await confirmAction('确定解除这个素材与知识条目的关联吗？', {
      title: '解除关联',
      confirmButtonText: '解除'
    })
    if (!confirmed) return

    relationLoading.value = true
    try {
      await deleteAssetRelation(selectedAsset.value.id, relation.id)
      relations.value = relations.value.filter((item) => item.id !== relation.id)
      selectedAsset.value = { ...selectedAsset.value, knowledgeCount: relations.value.length }
      items.value = items.value.map((item) => item.id === selectedAsset.value?.id ? selectedAsset.value : item) as Asset[]
      notifySuccess('素材关联已解除')
    } catch (error) {
      notifyError(error, '解除素材关联失败')
    } finally {
      relationLoading.value = false
    }
  }

  async function openAsset(asset: Asset) {
    if (!asset.fileUrl) return
    try {
      const url = await getFileObjectUrl(asset.fileUrl)
      objectUrls.value.push(url)
      window.open(url, '_blank', 'noopener,noreferrer')
    } catch (error) {
      notifyError(error, '文件打开失败')
    }
  }

  async function loadImagePreviews(targets: Asset[]) {
    const images = targets.filter((asset) => isImage(asset) && !previewUrls.value[asset.id] && !previewLoadingIds.has(asset.id))
    let index = 0
    const workers = Array.from({ length: Math.min(4, images.length) }, async () => {
      while (index < images.length) {
        const asset = images[index++]
        const source = asset.thumbnailUrl || asset.fileUrl
        if (!source) continue
        previewLoadingIds.add(asset.id)
        try {
          const url = await getFileObjectUrl(source)
          previewUrls.value = { ...previewUrls.value, [asset.id]: url }
        } catch {
          // 单张预览失败不影响素材列表。
        } finally {
          previewLoadingIds.delete(asset.id)
        }
      }
    })
    await Promise.all(workers)
  }

  function isImage(asset: Asset) {
    return asset.assetType === 'image' || ['jpg', 'jpeg', 'png', 'webp', 'gif'].includes(String(asset.fileType).toLowerCase())
  }

  function clearPreviewUrls() {
    Object.values(previewUrls.value).forEach((url) => URL.revokeObjectURL(url))
    previewUrls.value = {}
    previewLoadingIds.clear()
  }

  function cleanup() {
    clearPreviewUrls()
    objectUrls.value.forEach((url) => URL.revokeObjectURL(url))
  }

  onUnmounted(cleanup)

  return {
    items,
    summary,
    knowledgeItems,
    loading,
    uploading,
    saving,
    relationLoading,
    errorText,
    pageNo,
    pageSize,
    total,
    totalPages,
    filters,
    viewMode,
    selectedIds,
    selectedCount,
    selectedAsset,
    relations,
    previewUrls,
    initialize,
    loadAssets,
    loadSummary,
    search,
    setAssetRole,
    setAssetType,
    changePage,
    setViewMode,
    toggleSelection,
    uploadFiles,
    showDetail,
    closeDetail,
    saveAsset,
    removeAsset,
    removeSelected,
    linkKnowledge,
    unlinkKnowledge,
    openAsset
  }
}

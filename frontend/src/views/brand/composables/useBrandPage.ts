import { computed, reactive, ref } from 'vue'
import {
  createBrand,
  getCurrentBrand,
  updateBrand,
  type BrandProfile
} from '@/api/brand'
import { getFileObjectUrl, uploadFile } from '@/api/file'
import {
  createBrandKnowledgeItem,
  deleteAssetRelation,
  deleteBrandKnowledgeItem,
  getBrandKnowledgeItems,
  getBrandKnowledgeSummary,
  getItemRelations,
  updateBrandKnowledgeItem,
  type BrandKnowledgeAssetRelation,
  type BrandKnowledgeItem,
  type BrandKnowledgeItemRequest,
  type BrandKnowledgeSummary
} from '@/api/knowledge'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'
import {
  createKnowledgeForm,
  defaultProfileForm,
  emptySummary,
  getCompletenessText,
  categoryOptions,
  type BrandKnowledgeFilters,
  type BrandProfileForm
} from '../utils'

export function useBrandPage() {
  const summary = ref<BrandKnowledgeSummary>({ ...emptySummary })
  const items = ref<BrandKnowledgeItem[]>([])
  const loading = ref(false)
  const itemRelationMap = ref<Record<string, BrandKnowledgeAssetRelation[]>>({})
  const expandedRelationItemId = ref('')
  const relationLoadingItemId = ref('')
  const relationObjectUrls = ref<string[]>([])

  const saving = ref(false)
  const showDialog = ref(false)
  const editingItem = ref<BrandKnowledgeItem | null>(null)
  const errorText = ref('')
  const knowledgeInitialForm = ref<BrandKnowledgeItemRequest>(createKnowledgeForm())
  const knowledgeResetKey = ref(0)

  const currentProfile = ref<BrandProfile | null>(null)
  const showProfileDialog = ref(false)
  const profileSaving = ref(false)
  const profileError = ref('')
  const profileLogoUploading = ref(false)
  const profileLogoPreviewUrl = ref('')
  const profileInitialForm = ref<BrandProfileForm>({ ...defaultProfileForm })
  const profileResetKey = ref(0)

  const showCrawlDialog = ref(false)

  const filters = reactive<BrandKnowledgeFilters>({
    keyword: '',
    category: '',
    status: ''
  })

  const profileAvatar = computed(() => {
    const name = currentProfile.value?.brandName || currentProfile.value?.companyName || '品牌'
    return name.slice(0, 2)
  })

  const categoryCards = computed(() => [
    { ...categoryOptions[0], count: summary.value.companyCount },
    { ...categoryOptions[1], count: summary.value.productCount },
    { ...categoryOptions[2], count: summary.value.caseCount },
    { ...categoryOptions[3], count: summary.value.proofCount },
    { ...categoryOptions[4], count: summary.value.faqCount },
    { ...categoryOptions[5], count: summary.value.termCount }
  ])

  const completenessText = computed(() => getCompletenessText(summary.value.completeness))

  async function loadAll() {
    await Promise.all([loadProfile(), loadSummary(), loadItems()])
  }

  async function loadProfile() {
    try {
      currentProfile.value = await getCurrentBrand()
      await setProfileLogoPreview(currentProfile.value?.logoUrl)
    } catch {
      currentProfile.value = null
      clearProfileLogoPreview()
    }
  }

  async function loadSummary() {
    try {
      summary.value = await getBrandKnowledgeSummary()
    } catch {
      summary.value = { ...emptySummary }
    }
  }

  async function loadItems() {
    loading.value = true

    try {
      items.value = await getBrandKnowledgeItems({
        keyword: filters.keyword || undefined,
        category: filters.category || undefined,
        status: filters.status || undefined
      })
      await loadItemRelationsForCurrentItems()
    } catch {
      items.value = []
      itemRelationMap.value = {}
    } finally {
      loading.value = false
    }
  }

  async function loadItemRelationsForCurrentItems() {
    if (items.value.length === 0) {
      itemRelationMap.value = {}
      return
    }

    const pairs = await Promise.all(items.value.map(async (item) => {
      try {
        return [item.id, await getItemRelations(item.id)] as const
      } catch {
        return [item.id, []] as const
      }
    }))

    itemRelationMap.value = Object.fromEntries(pairs)
  }

  async function loadItemRelations(itemId: string) {
    relationLoadingItemId.value = itemId

    try {
      itemRelationMap.value = {
        ...itemRelationMap.value,
        [itemId]: await getItemRelations(itemId)
      }
    } finally {
      relationLoadingItemId.value = ''
    }
  }

  async function toggleItemRelations(item: BrandKnowledgeItem) {
    if (expandedRelationItemId.value === item.id) {
      expandedRelationItemId.value = ''
      return
    }

    expandedRelationItemId.value = item.id
    await loadItemRelations(item.id)
  }

  function itemRelations(itemId: string) {
    return itemRelationMap.value[itemId] || []
  }

  function itemRelationCount(itemId: string) {
    return itemRelations(itemId).length
  }

  async function openRelationFile(relation: BrandKnowledgeAssetRelation) {
    if (!relation.fileUrl) {
      errorText.value = '文件地址不存在'
      return
    }

    try {
      const url = await getFileObjectUrl(relation.fileUrl)
      relationObjectUrls.value.push(url)
      window.open(url, '_blank', 'noopener,noreferrer')
    } catch (error) {
      errorText.value = error instanceof Error ? error.message : '文件打开失败'
    }
  }

  async function removeItemRelation(itemId: string, relationId: string) {
    const confirmed = await confirmAction('确定解除该知识项和资料的关联吗？', {
      title: '解除资料关联',
      confirmButtonText: '解除关联'
    })
    if (!confirmed) return

    try {
      await deleteAssetRelation(relationId)
      await loadItemRelations(itemId)
      notifySuccess('资料关联已解除')
    } catch (error) {
      notifyError(error, '解除资料关联失败')
    }
  }

  function toggleCategory(category: string) {
    filters.category = filters.category === category ? '' : category
    void loadItems()
  }

  function updateFilters(nextFilters: BrandKnowledgeFilters) {
    Object.assign(filters, nextFilters)
  }

  function openProfileDialog() {
    profileError.value = ''
    profileInitialForm.value = {
      brandName: currentProfile.value?.brandName || '',
      companyName: currentProfile.value?.companyName || '',
      logoFileId: currentProfile.value?.logoFileId,
      logoUrl: currentProfile.value?.logoUrl || '',
      website: currentProfile.value?.website || '',
      industry: currentProfile.value?.industry || '',
      mainProducts: currentProfile.value?.mainProducts || '',
      targetCustomers: currentProfile.value?.targetCustomers || '',
      coreAdvantages: currentProfile.value?.coreAdvantages || '',
      competitors: currentProfile.value?.competitors || '',
      brandTone: currentProfile.value?.brandTone || '',
      forbiddenWords: currentProfile.value?.forbiddenWords || '',
      brandVoice: currentProfile.value?.brandVoice || ''
    }
    profileResetKey.value += 1
    showProfileDialog.value = true
  }

  function closeProfileDialog() {
    showProfileDialog.value = false
    profileError.value = ''
  }

  async function handleProfileLogoChange(file: File) {
    if (!file.type.startsWith('image/')) {
      profileError.value = '只能上传图片类型的Logo'
      return
    }

    if (file.size > 5 * 1024 * 1024) {
      profileError.value = 'Logo文件不能超过5MB'
      return
    }

    profileLogoUploading.value = true
    profileError.value = ''

    try {
      const uploaded = await uploadFile(file)
      profileInitialForm.value = {
        ...profileInitialForm.value,
        logoFileId: Number(uploaded.id),
        logoUrl: uploaded.fileUrl
      }
      clearProfileLogoPreview()
      profileLogoPreviewUrl.value = URL.createObjectURL(file)
    } catch (error) {
      profileError.value = error instanceof Error ? error.message : 'Logo上传失败'
    } finally {
      profileLogoUploading.value = false
    }
  }

  async function handleSaveProfile(payload: BrandProfileForm) {
    const isEditing = !!currentProfile.value?.id
    const profilePayload = {
      ...payload,
      logoFileId: profileInitialForm.value.logoFileId,
      logoUrl: profileInitialForm.value.logoUrl
    }

    if (!profilePayload.brandName.trim()) {
      profileError.value = '品牌名称不能为空'
      return
    }

    profileSaving.value = true
    profileError.value = ''

    try {
      if (currentProfile.value?.id) {
        currentProfile.value = await updateBrand(currentProfile.value.id, profilePayload)
      } else {
        currentProfile.value = await createBrand(profilePayload)
      }
      showProfileDialog.value = false
      await setProfileLogoPreview(currentProfile.value?.logoUrl)
      await loadSummary()
      notifySuccess(isEditing ? '品牌档案已更新' : '品牌档案已创建')
    } catch (error) {
      profileError.value = error instanceof Error ? error.message : '品牌档案保存失败'
    } finally {
      profileSaving.value = false
    }
  }

  function openCreateDialog() {
    editingItem.value = null
    errorText.value = ''
    knowledgeInitialForm.value = createKnowledgeForm(filters.category)
    knowledgeResetKey.value += 1
    showDialog.value = true
  }

  function openEditDialog(item: BrandKnowledgeItem) {
    editingItem.value = item
    errorText.value = ''
    knowledgeInitialForm.value = {
      brandProfileId: item.brandProfileId,
      category: item.category,
      title: item.title,
      content: item.content,
      sourceType: item.sourceType || 'manual',
      sourceName: item.sourceName || '',
      confidenceScore: Number(item.confidenceScore ?? 80),
      status: item.status || 'active',
      sortOrder: item.sortOrder || 0
    }
    knowledgeResetKey.value += 1
    showDialog.value = true
  }

  function closeDialog() {
    showDialog.value = false
    errorText.value = ''
  }

  async function handleSave(payload: BrandKnowledgeItemRequest) {
    if (!payload.title.trim() || !payload.content.trim()) {
      errorText.value = '标题和内容不能为空'
      return
    }

    saving.value = true
    errorText.value = ''

    try {
      const isEditing = !!editingItem.value
      if (editingItem.value) {
        await updateBrandKnowledgeItem(editingItem.value.id, payload)
      } else {
        await createBrandKnowledgeItem(payload)
      }
      showDialog.value = false
      await loadAll()
      notifySuccess(isEditing ? '知识条目已更新' : '知识条目已创建')
    } catch (error) {
      errorText.value = error instanceof Error ? error.message : '保存失败'
    } finally {
      saving.value = false
    }
  }

  async function handleDelete(item: BrandKnowledgeItem) {
    const confirmed = await confirmAction(
      `确定要删除知识条目「${item.title}」吗？删除后无法恢复。`,
      { title: '删除知识条目', confirmButtonText: '删除', tone: 'error' }
    )
    if (!confirmed) return

    try {
      await deleteBrandKnowledgeItem(item.id)
      await loadAll()
      notifySuccess('知识条目已删除')
    } catch (error) {
      notifyError(error, '删除知识条目失败')
    }
  }

  function clearProfileLogoPreview() {
    if (profileLogoPreviewUrl.value && profileLogoPreviewUrl.value.startsWith('blob:')) {
      URL.revokeObjectURL(profileLogoPreviewUrl.value)
    }
    profileLogoPreviewUrl.value = ''
  }

  async function setProfileLogoPreview(logoUrl?: string) {
    clearProfileLogoPreview()
    if (!logoUrl) return

    try {
      profileLogoPreviewUrl.value = await getFileObjectUrl(logoUrl)
    } catch {
      profileLogoPreviewUrl.value = ''
    }
  }

  function cleanup() {
    clearProfileLogoPreview()
    relationObjectUrls.value.forEach((url) => URL.revokeObjectURL(url))
    relationObjectUrls.value = []
  }

  return {
    summary,
    items,
    loading,
    expandedRelationItemId,
    relationLoadingItemId,
    saving,
    showDialog,
    editingItem,
    errorText,
    knowledgeInitialForm,
    knowledgeResetKey,
    currentProfile,
    showProfileDialog,
    profileSaving,
    profileError,
    profileLogoUploading,
    profileLogoPreviewUrl,
    profileInitialForm,
    profileResetKey,
    showCrawlDialog,
    filters,
    profileAvatar,
    categoryCards,
    completenessText,
    loadAll,
    loadItems,
    itemRelations,
    itemRelationCount,
    toggleItemRelations,
    openRelationFile,
    removeItemRelation,
    toggleCategory,
    updateFilters,
    openProfileDialog,
    closeProfileDialog,
    handleProfileLogoChange,
    handleSaveProfile,
    openCreateDialog,
    openEditDialog,
    closeDialog,
    handleSave,
    handleDelete,
    cleanup
  }
}

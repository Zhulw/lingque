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
  deleteBrandKnowledgeItem,
  getBrandKnowledgeItems,
  getBrandKnowledgeSummary,
  updateBrandKnowledgeItem,
  type BrandKnowledgeItem,
  type BrandKnowledgeItemRequest,
  type BrandKnowledgeSummary
} from '@/api/knowledge'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'
import {
  createKnowledgeForm,
  defaultProfileForm,
  emptySummary,
  type BrandKnowledgeFilters,
  type BrandProfileForm
} from '../utils'

export function useBrandPage() {
  const summary = ref<BrandKnowledgeSummary>({ ...emptySummary })
  const items = ref<BrandKnowledgeItem[]>([])
  const loading = ref(false)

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
    } catch {
      items.value = []
    } finally {
      loading.value = false
    }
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
      sourceUrl: item.sourceUrl || '',
      tags: item.tags || '',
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

  async function toggleItemStatus(item: BrandKnowledgeItem) {
    const nextStatus = item.status === 'active' ? 'inactive' : 'active'
    try {
      await updateBrandKnowledgeItem(item.id, {
        brandProfileId: item.brandProfileId,
        category: item.category,
        title: item.title,
        content: item.content,
        sourceType: item.sourceType || 'manual',
        sourceName: item.sourceName || '',
        sourceUrl: item.sourceUrl || '',
        tags: item.tags || '',
        confidenceScore: Number(item.confidenceScore ?? 80),
        status: nextStatus,
        sortOrder: item.sortOrder || 0
      })
      await Promise.all([loadSummary(), loadItems()])
      notifySuccess(nextStatus === 'active' ? '知识条目已启用' : '知识条目已停用')
    } catch (error) {
      notifyError(error, nextStatus === 'active' ? '启用知识条目失败' : '停用知识条目失败')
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
  }

  return {
    summary,
    items,
    loading,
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
    loadAll,
    loadItems,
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
    toggleItemStatus,
    cleanup
  }
}

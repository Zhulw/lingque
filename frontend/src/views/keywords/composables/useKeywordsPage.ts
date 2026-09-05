import { reactive, ref } from 'vue'
import {
  createKeywordGroup,
  createKeywordQuestionItem,
  deleteKeywordGroup,
  deleteKeywordQuestionItem,
  expandKeywords,
  getKeywordGroup,
  getKeywordGroups,
  getKeywordQuestionItems,
  getKeywordQuestionSummary,
  importKeywordQuestionsCsv,
  previewKeywordGroup,
  updateKeywordGroup,
  updateKeywordQuestionItem,
  type KeywordExpandCandidate,
  type KeywordGroupDetail,
  type KeywordGroupPreview,
  type KeywordGroupRequest,
  type KeywordGroupSummary,
  type KeywordQuestionItem,
  type KeywordQuestionItemRequest
} from '@/api/keyword'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'
import {
  cloneTerms,
  createKeywordEditForm,
  createKeywordForm,
  createKeywordGroupForm,
  defaultExpandForm,
  emptySummary,
  parseSeedKeywords,
  type KeywordExpandForm,
  type KeywordFilters
} from '../utils'

export type KeywordPanel = 'groups' | 'items'

export function useKeywordsPage() {
  const activePanel = ref<KeywordPanel>('groups')

  const groups = ref<KeywordGroupSummary[]>([])
  const groupLoading = ref(false)
  const groupSaving = ref(false)
  const groupDialogVisible = ref(false)
  const editingGroup = ref<KeywordGroupSummary | null>(null)
  const groupInitialForm = ref<KeywordGroupRequest>(createKeywordGroupForm())
  const groupResetKey = ref(0)
  const groupError = ref('')
  const groupPreview = ref<KeywordGroupPreview | null>(null)
  const groupPreviewing = ref(false)
  const groupFilters = reactive({ keyword: '', status: '' })

  const summary = ref({ ...emptySummary })
  const items = ref<KeywordQuestionItem[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const showDialog = ref(false)
  const editingItem = ref<KeywordQuestionItem | null>(null)
  const errorText = ref('')
  const keywordInitialForm = ref<KeywordQuestionItemRequest>(createKeywordForm())
  const keywordResetKey = ref(0)
  const filters = reactive<KeywordFilters>({
    keyword: '',
    itemType: '',
    keywordType: '',
    status: ''
  })

  const csvDialogVisible = ref(false)
  const csvUploading = ref(false)
  const csvError = ref('')
  const csvNotice = ref('')

  const expandDialogVisible = ref(false)
  const expanding = ref(false)
  const expandError = ref('')
  const expandCandidates = ref<KeywordExpandCandidate[]>([])
  const selectedCandidateIds = ref<string[]>([])
  const importingCandidates = ref(false)
  const expandInitialForm = ref<KeywordExpandForm>({ ...defaultExpandForm })
  const expandResetKey = ref(0)

  async function loadAll() {
    await Promise.all([loadGroups(), loadSummary(), loadItems()])
  }

  async function loadGroups() {
    groupLoading.value = true
    try {
      groups.value = await getKeywordGroups({
        keyword: groupFilters.keyword || undefined,
        status: groupFilters.status || undefined
      })
    } catch (error) {
      groups.value = []
      notifyError(error, '关键词组加载失败')
    } finally {
      groupLoading.value = false
    }
  }

  async function loadSummary() {
    try {
      summary.value = await getKeywordQuestionSummary()
    } catch {
      summary.value = { ...emptySummary }
    }
  }

  async function loadItems() {
    loading.value = true
    try {
      items.value = await getKeywordQuestionItems({
        keyword: filters.keyword || undefined,
        itemType: filters.itemType || undefined,
        keywordType: filters.keywordType || undefined,
        status: filters.status || undefined
      })
    } catch (error) {
      items.value = []
      notifyError(error, '正式词条库加载失败')
    } finally {
      loading.value = false
    }
  }

  function setPanel(panel: KeywordPanel) {
    activePanel.value = panel
  }

  function updateFilters(nextFilters: KeywordFilters) {
    Object.assign(filters, nextFilters)
  }

  function updateGroupFilters(nextFilters: { keyword: string; status: string }) {
    Object.assign(groupFilters, nextFilters)
  }

  function openCreateGroup() {
    editingGroup.value = null
    groupError.value = ''
    groupPreview.value = null
    groupInitialForm.value = createKeywordGroupForm()
    groupResetKey.value += 1
    groupDialogVisible.value = true
  }

  async function openEditGroup(group: KeywordGroupSummary) {
    editingGroup.value = group
    groupError.value = ''
    groupPreview.value = null
    groupDialogVisible.value = true
    try {
      const detail = await getKeywordGroup(group.id)
      groupInitialForm.value = toGroupRequest(detail)
      groupResetKey.value += 1
    } catch (error) {
      groupDialogVisible.value = false
      notifyError(error, '关键词组详情加载失败')
    }
  }

  function closeGroupDialog() {
    groupDialogVisible.value = false
    groupError.value = ''
    groupPreview.value = null
  }

  async function handleGroupPreview(payload: KeywordGroupRequest) {
    groupPreviewing.value = true
    groupError.value = ''
    try {
      groupPreview.value = await previewKeywordGroup({
        terms: payload.terms,
        combinationRules: payload.combinationRules,
        limit: 60
      })
    } catch (error) {
      groupPreview.value = null
      groupError.value = error instanceof Error ? error.message : '组合预览失败'
    } finally {
      groupPreviewing.value = false
    }
  }

  async function handleGroupSave(payload: KeywordGroupRequest) {
    if (!payload.name.trim()) {
      groupError.value = '请输入关键词组名称'
      return
    }
    if (!payload.terms.core?.length) {
      groupError.value = '至少填写一个核心词'
      return
    }

    groupSaving.value = true
    groupError.value = ''
    try {
      if (editingGroup.value) {
        await updateKeywordGroup(editingGroup.value.id, payload)
        notifySuccess('关键词组已更新')
      } else {
        await createKeywordGroup(payload)
        notifySuccess('关键词组已创建')
      }
      closeGroupDialog()
      await loadGroups()
    } catch (error) {
      groupError.value = error instanceof Error ? error.message : '关键词组保存失败'
    } finally {
      groupSaving.value = false
    }
  }

  async function handleGroupDelete(group: KeywordGroupSummary) {
    const confirmed = await confirmAction(`确定要删除关键词组「${group.name}」吗？`, {
      title: '删除关键词组',
      confirmButtonText: '删除',
      tone: 'error'
    })
    if (!confirmed) return

    try {
      await deleteKeywordGroup(group.id)
      await loadGroups()
      notifySuccess('关键词组已删除')
    } catch (error) {
      notifyError(error, '删除关键词组失败')
    }
  }

  function openCsvImport() {
    csvDialogVisible.value = true
    csvError.value = ''
    csvNotice.value = ''
  }

  function closeCsvImport() {
    csvDialogVisible.value = false
    csvError.value = ''
    csvNotice.value = ''
  }

  async function handleCsvUpload(file: File) {
    csvUploading.value = true
    csvError.value = ''
    csvNotice.value = ''
    try {
      const result = await importKeywordQuestionsCsv(file)
      csvNotice.value = `导入完成：成功 ${result.importedCount} 条，跳过重复 ${result.skippedDuplicateCount} 条，共 ${result.totalRows} 行`
      await Promise.all([loadSummary(), loadItems()])
      return true
    } catch (error) {
      csvError.value = error instanceof Error ? error.message : 'CSV 导入失败，请检查文件格式或稍后重试'
      return false
    } finally {
      csvUploading.value = false
    }
  }

  function downloadCsvTemplate() {
    const header = 'text,itemType,keywordType,questionType,intent,clusterName,scenario,priority\n'
    const sample = '"GEO优化是什么","question","question","faq","概念了解","GEO基础","GEO内容创作",1\n'
    const blob = new Blob([header + sample], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '关键词问题导入模板.csv'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
  }

  function openExpandDialog() {
    expandDialogVisible.value = true
    expandError.value = ''
    expandCandidates.value = []
    selectedCandidateIds.value = []
    expandInitialForm.value = { ...defaultExpandForm }
    expandResetKey.value += 1
  }

  function closeExpandDialog() {
    expandDialogVisible.value = false
    expandError.value = ''
    expandCandidates.value = []
    selectedCandidateIds.value = []
  }

  async function handleExpand(payload: KeywordExpandForm) {
    const seeds = parseSeedKeywords(payload.seedKeywords)
    if (seeds.length === 0) {
      expandError.value = '请输入至少一个种子关键词'
      return
    }

    expanding.value = true
    expandError.value = ''
    expandCandidates.value = []
    selectedCandidateIds.value = []
    try {
      const result = await expandKeywords({ seedKeywords: seeds, count: payload.count, tone: payload.tone })
      expandCandidates.value = result || []
    } catch (error) {
      expandError.value = error instanceof Error ? error.message : '扩词失败，请稍后重试'
    } finally {
      expanding.value = false
    }
  }

  function toggleCandidate(text: string) {
    selectedCandidateIds.value = selectedCandidateIds.value.includes(text)
      ? selectedCandidateIds.value.filter((item) => item !== text)
      : [...selectedCandidateIds.value, text]
  }

  function selectAllCandidates() {
    selectedCandidateIds.value = expandCandidates.value.map((item) => item.text)
  }

  function clearCandidateSelection() {
    selectedCandidateIds.value = []
  }

  async function handleImportCandidates() {
    if (selectedCandidateIds.value.length === 0) return
    importingCandidates.value = true
    expandError.value = ''
    try {
      const selected = expandCandidates.value.filter((item) => selectedCandidateIds.value.includes(item.text))
      for (const candidate of selected) {
        await createKeywordQuestionItem({
          itemType: candidate.itemType || 'keyword',
          keywordType: candidate.keywordType || 'long_tail',
          questionType: candidate.itemType === 'question' ? 'faq' : undefined,
          text: candidate.text,
          intent: candidate.intent,
          clusterName: candidate.clusterName,
          scenario: candidate.scenario || 'GEO内容创作',
          priority: candidate.priority || 3,
          status: 'active',
          sourceType: 'ai_expand'
        })
      }
      closeExpandDialog()
      await Promise.all([loadSummary(), loadItems()])
      notifySuccess(`已导入 ${selected.length} 条 AI 候选词`)
    } catch (error) {
      expandError.value = error instanceof Error ? error.message : '导入候选词失败'
    } finally {
      importingCandidates.value = false
    }
  }

  function openCreateDialog() {
    editingItem.value = null
    errorText.value = ''
    keywordInitialForm.value = createKeywordForm()
    keywordResetKey.value += 1
    showDialog.value = true
  }

  function openEditDialog(item: KeywordQuestionItem) {
    editingItem.value = item
    errorText.value = ''
    keywordInitialForm.value = createKeywordEditForm(item)
    keywordResetKey.value += 1
    showDialog.value = true
  }

  function closeDialog() {
    showDialog.value = false
    errorText.value = ''
  }

  async function handleSave(payload: KeywordQuestionItemRequest) {
    if (!payload.text.trim()) {
      errorText.value = '关键词或问题不能为空'
      return
    }

    saving.value = true
    errorText.value = ''
    try {
      const isEditing = !!editingItem.value
      if (editingItem.value) {
        await updateKeywordQuestionItem(editingItem.value.id, payload)
      } else {
        await createKeywordQuestionItem(payload)
      }
      closeDialog()
      await Promise.all([loadSummary(), loadItems()])
      notifySuccess(isEditing ? '正式词条已更新' : '正式词条已创建')
    } catch (error) {
      errorText.value = error instanceof Error ? error.message : '保存失败'
    } finally {
      saving.value = false
    }
  }

  async function handleDelete(item: KeywordQuestionItem) {
    const confirmed = await confirmAction(`确定要删除「${item.text}」吗？删除后无法恢复。`, {
      title: '删除正式词条',
      confirmButtonText: '删除',
      tone: 'error'
    })
    if (!confirmed) return

    try {
      await deleteKeywordQuestionItem(item.id)
      await Promise.all([loadSummary(), loadItems()])
      notifySuccess('正式词条已删除')
    } catch (error) {
      notifyError(error, '删除正式词条失败')
    }
  }

  function toGroupRequest(detail: KeywordGroupDetail): KeywordGroupRequest {
    return {
      name: detail.name || '',
      businessType: detail.businessType || '',
      coreBusiness: detail.coreBusiness || '',
      description: detail.description || '',
      status: detail.status || 'draft',
      terms: cloneTerms(detail.terms),
      combinationRules: [...(detail.combinationRules || [])]
    }
  }

  return {
    activePanel,
    setPanel,
    groups,
    groupLoading,
    groupSaving,
    groupDialogVisible,
    editingGroup,
    groupInitialForm,
    groupResetKey,
    groupError,
    groupPreview,
    groupPreviewing,
    groupFilters,
    loadGroups,
    updateGroupFilters,
    openCreateGroup,
    openEditGroup,
    closeGroupDialog,
    handleGroupPreview,
    handleGroupSave,
    handleGroupDelete,
    summary,
    items,
    loading,
    saving,
    showDialog,
    editingItem,
    errorText,
    keywordInitialForm,
    keywordResetKey,
    filters,
    loadAll,
    loadItems,
    updateFilters,
    csvDialogVisible,
    csvUploading,
    csvError,
    csvNotice,
    openCsvImport,
    closeCsvImport,
    handleCsvUpload,
    downloadCsvTemplate,
    expandDialogVisible,
    expanding,
    expandError,
    expandCandidates,
    selectedCandidateIds,
    importingCandidates,
    expandInitialForm,
    expandResetKey,
    openExpandDialog,
    closeExpandDialog,
    handleExpand,
    toggleCandidate,
    selectAllCandidates,
    clearCandidateSelection,
    handleImportCandidates,
    openCreateDialog,
    openEditDialog,
    closeDialog,
    handleSave,
    handleDelete
  }
}

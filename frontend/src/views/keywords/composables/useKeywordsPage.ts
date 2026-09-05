import { computed, reactive, ref } from 'vue'
import {
  createKeywordQuestionItem,
  deleteKeywordQuestionItem,
  dismissKeywordOnboarding,
  expandKeywords,
  getKeywordOnboarding,
  getKeywordQuestionItems,
  getKeywordQuestionSummary,
  getKeywordTemplateIndustries,
  getKeywordTemplates,
  importKeywordQuestionsCsv,
  importKeywordTemplates,
  updateKeywordQuestionItem,
  type KeywordExpandCandidate,
  type KeywordOnboardingState,
  type KeywordQuestionItem,
  type KeywordQuestionItemRequest,
  type KeywordQuestionTemplate,
  type KeywordTemplateIndustry
} from '@/api/knowledge'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'
import {
  createKeywordEditForm,
  createKeywordForm,
  defaultExpandForm,
  emptySummary,
  parseSeedKeywords,
  templateGroupTitle,
  type KeywordExpandForm,
  type KeywordFilters
} from '../utils'

export function useKeywordsPage() {
  const summary = ref({ ...emptySummary })
  const items = ref<KeywordQuestionItem[]>([])
  const loading = ref(false)
  const saving = ref(false)
  const showDialog = ref(false)
  const editingItem = ref<KeywordQuestionItem | null>(null)
  const errorText = ref('')
  const keywordInitialForm = ref<KeywordQuestionItemRequest>(createKeywordForm())
  const keywordResetKey = ref(0)

  const onboardingState = ref<KeywordOnboardingState | null>(null)
  const industries = ref<KeywordTemplateIndustry[]>([])
  const templates = ref<KeywordQuestionTemplate[]>([])
  const templatePanelOpen = ref(false)
  const templateLoading = ref(false)
  const importingTemplates = ref(false)
  const onboardingSaving = ref(false)
  const templateError = ref('')
  const templateNotice = ref('')
  const selectedIndustryCode = ref('')
  const selectedSubIndustryCode = ref('')
  const selectedTargetAudience = ref('')
  const selectedTemplateIds = ref<string[]>([])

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

  const filters = reactive<KeywordFilters>({
    keyword: '',
    itemType: '',
    keywordType: '',
    status: ''
  })

  const showTemplatePanel = computed(() => {
    if (templatePanelOpen.value) return true
    return Boolean(onboardingState.value?.shouldShowGuide) && items.value.length === 0 && !loading.value
  })

  const industryOptions = computed(() => {
    const map = new Map<string, { industryCode: string; industryName: string; subCount: number; templateCount: number }>()
    for (const row of industries.value) {
      const current = map.get(row.industryCode)
      const count = Number(row.templateCount || 0)
      if (current) {
        current.subCount += 1
        current.templateCount += count
      } else {
        map.set(row.industryCode, {
          industryCode: row.industryCode,
          industryName: row.industryName,
          subCount: 1,
          templateCount: count
        })
      }
    }
    return Array.from(map.values())
  })

  const subIndustryOptions = computed(() => {
    const map = new Map<string, { subIndustryCode: string; subIndustryName: string; templateCount: number }>()
    for (const row of industries.value.filter((item) => item.industryCode === selectedIndustryCode.value)) {
      const current = map.get(row.subIndustryCode)
      const count = Number(row.templateCount || 0)
      if (current) {
        current.templateCount += count
      } else {
        map.set(row.subIndustryCode, {
          subIndustryCode: row.subIndustryCode,
          subIndustryName: row.subIndustryName,
          templateCount: count
        })
      }
    }
    return Array.from(map.values())
  })

  const audienceOptions = computed(() => {
    const set = new Set<string>()
    for (const row of industries.value) {
      if (
        row.industryCode === selectedIndustryCode.value &&
        row.subIndustryCode === selectedSubIndustryCode.value &&
        row.targetAudience
      ) {
        set.add(row.targetAudience)
      }
    }
    return Array.from(set)
  })

  const groupedTemplates = computed(() => {
    const groups: Record<string, { key: string; title: string; items: KeywordQuestionTemplate[] }> = {}

    for (const tpl of templates.value) {
      const key = tpl.itemType === 'keyword' ? `keyword:${tpl.keywordType || 'other'}` : `question:${tpl.questionType || 'other'}`
      if (!groups[key]) {
        groups[key] = {
          key,
          title: templateGroupTitle(tpl),
          items: []
        }
      }
      groups[key].items.push(tpl)
    }

    return Object.values(groups)
  })

  async function loadAll() {
    await Promise.all([loadSummary(), loadItems(), loadOnboarding(), loadTemplateIndustries()])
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
    } catch (error: unknown) {
      items.value = []
      notifyError(error, '关键词问题列表加载失败')
    } finally {
      loading.value = false
    }
  }

  async function loadOnboarding() {
    try {
      onboardingState.value = await getKeywordOnboarding()
    } catch {
      onboardingState.value = null
    }
  }

  async function loadTemplateIndustries() {
    try {
      industries.value = await getKeywordTemplateIndustries()
    } catch {
      industries.value = []
    }
  }

  function updateFilters(nextFilters: KeywordFilters) {
    Object.assign(filters, nextFilters)
  }

  function filterByCluster(cluster: string) {
    filters.keyword = filters.keyword === cluster ? '' : cluster
    void loadItems()
  }

  function openTemplateGuide() {
    templatePanelOpen.value = true
    templateNotice.value = ''
    templateError.value = ''
    if (industries.value.length === 0) {
      void loadTemplateIndustries()
    }
  }

  function closeTemplateGuide() {
    templatePanelOpen.value = false
    templateNotice.value = ''
    templateError.value = ''
  }

  async function handleDismissGuide() {
    onboardingSaving.value = true
    templateError.value = ''
    try {
      onboardingState.value = await dismissKeywordOnboarding()
      templatePanelOpen.value = false
    } catch (error) {
      templateError.value = error instanceof Error ? error.message : '暂时无法关闭引导'
    } finally {
      onboardingSaving.value = false
    }
  }

  function selectIndustry(code: string) {
    selectedIndustryCode.value = code
    selectedSubIndustryCode.value = ''
    selectedTargetAudience.value = ''
    templates.value = []
    selectedTemplateIds.value = []
    templateNotice.value = ''
    templateError.value = ''
  }

  function selectSubIndustry(code: string) {
    selectedSubIndustryCode.value = code
    selectedTargetAudience.value = ''
    templates.value = []
    selectedTemplateIds.value = []
    templateNotice.value = ''
    templateError.value = ''
  }

  async function selectAudience(audience: string) {
    selectedTargetAudience.value = audience
    selectedTemplateIds.value = []
    templateNotice.value = ''
    await loadTemplates()
  }

  async function loadTemplates() {
    if (!selectedIndustryCode.value || !selectedSubIndustryCode.value || !selectedTargetAudience.value) {
      templates.value = []
      return
    }

    templateLoading.value = true
    templateError.value = ''

    try {
      templates.value = await getKeywordTemplates({
        industryCode: selectedIndustryCode.value,
        subIndustryCode: selectedSubIndustryCode.value,
        targetAudience: selectedTargetAudience.value
      })
      selectedTemplateIds.value = templates.value
        .filter((item) => item.priority === 1 || item.useForDiagnosis)
        .map((item) => item.id)
    } catch (error) {
      templates.value = []
      templateError.value = error instanceof Error ? error.message : '加载行业模板失败'
    } finally {
      templateLoading.value = false
    }
  }

  function toggleTemplate(id: string) {
    if (selectedTemplateIds.value.includes(id)) {
      selectedTemplateIds.value = selectedTemplateIds.value.filter((item) => item !== id)
    } else {
      selectedTemplateIds.value = [...selectedTemplateIds.value, id]
    }
  }

  function selectAllTemplates() {
    selectedTemplateIds.value = templates.value.map((item) => item.id)
  }

  function clearTemplateSelection() {
    selectedTemplateIds.value = []
  }

  async function handleImportTemplates() {
    if (selectedTemplateIds.value.length === 0) {
      templateError.value = '请至少选择一条关键词或问题'
      return
    }

    importingTemplates.value = true
    templateError.value = ''
    templateNotice.value = ''

    try {
      const result = await importKeywordTemplates({
        industryCode: selectedIndustryCode.value,
        subIndustryCode: selectedSubIndustryCode.value,
        targetAudience: selectedTargetAudience.value,
        templateIds: selectedTemplateIds.value,
        useForGeneration: true,
        useForDiagnosis: true,
        useForRecheck: true
      })

      templateNotice.value = `已导入 ${result.importedCount} 条，自动跳过 ${result.skippedDuplicateCount} 条重复资产。`
      templatePanelOpen.value = false
      selectedTemplateIds.value = []
      templates.value = []
      await loadAll()
    } catch (error) {
      templateError.value = error instanceof Error ? error.message : '导入失败'
    } finally {
      importingTemplates.value = false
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
      await loadAll()
      return true
    } catch (error) {
      csvError.value = error instanceof Error ? error.message : 'CSV 导入失败，请检查文件格式或稍后重试'
      return false
    } finally {
      csvUploading.value = false
    }
  }

  function downloadCsvTemplate() {
    const header = 'text,itemType,keywordType,intent,clusterName,scenario,priority\n'
    const sample = '"GEO优化是什么","question","question","概念了解","GEO基础","GEO内容创作",1\n'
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
      const result = await expandKeywords({
        seedKeywords: seeds,
        count: payload.count,
        tone: payload.tone
      })
      expandCandidates.value = result || []
    } catch (error) {
      expandError.value = error instanceof Error ? error.message : '扩词失败，请稍后重试'
    } finally {
      expanding.value = false
    }
  }

  function toggleCandidate(text: string) {
    if (selectedCandidateIds.value.includes(text)) {
      selectedCandidateIds.value = selectedCandidateIds.value.filter((item) => item !== text)
    } else {
      selectedCandidateIds.value = [...selectedCandidateIds.value, text]
    }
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
          text: candidate.text,
          intent: candidate.intent,
          clusterName: candidate.clusterName,
          scenario: candidate.scenario || 'GEO内容创作',
          priority: candidate.priority || 3,
          status: 'active',
          sourceType: 'ai_expand'
        })
      }
      selectedCandidateIds.value = []
      expandCandidates.value = []
      expandDialogVisible.value = false
      await loadAll()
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
      showDialog.value = false
      await loadAll()
      notifySuccess(isEditing ? '关键词或问题已更新' : '关键词或问题已创建')
    } catch (error) {
      errorText.value = error instanceof Error ? error.message : '保存失败'
    } finally {
      saving.value = false
    }
  }

  async function handleDelete(item: KeywordQuestionItem) {
    const confirmed = await confirmAction(
      `确定要删除「${item.text}」吗？删除后无法恢复。`,
      { title: '删除关键词或问题', confirmButtonText: '删除', tone: 'error' }
    )
    if (!confirmed) return

    try {
      await deleteKeywordQuestionItem(item.id)
      await loadAll()
      notifySuccess('关键词或问题已删除')
    } catch (error) {
      notifyError(error, '删除关键词或问题失败')
    }
  }

  return {
    summary,
    items,
    loading,
    saving,
    showDialog,
    editingItem,
    errorText,
    keywordInitialForm,
    keywordResetKey,
    templates,
    templateLoading,
    importingTemplates,
    onboardingSaving,
    templateError,
    templateNotice,
    selectedIndustryCode,
    selectedSubIndustryCode,
    selectedTargetAudience,
    selectedTemplateIds,
    csvDialogVisible,
    csvUploading,
    csvError,
    csvNotice,
    expandDialogVisible,
    expanding,
    expandError,
    expandCandidates,
    selectedCandidateIds,
    importingCandidates,
    expandInitialForm,
    expandResetKey,
    filters,
    showTemplatePanel,
    industryOptions,
    subIndustryOptions,
    audienceOptions,
    groupedTemplates,
    loadAll,
    loadItems,
    updateFilters,
    filterByCluster,
    openTemplateGuide,
    closeTemplateGuide,
    handleDismissGuide,
    selectIndustry,
    selectSubIndustry,
    selectAudience,
    toggleTemplate,
    selectAllTemplates,
    clearTemplateSelection,
    handleImportTemplates,
    openCsvImport,
    closeCsvImport,
    handleCsvUpload,
    downloadCsvTemplate,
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

<template>
  <div class="keywords-page">
    <KeywordsHero
      @open-template="openTemplateGuide"
      @open-csv="openCsvImport"
      @open-expand="openExpandDialog"
      @create="openCreateDialog"
    />

    <KeywordStatsGrid :summary="summary" />

    <KeywordClusterCard
      :clusters="summary.topClusters"
      :active-keyword="filters.keyword"
      @filter="filterByCluster"
    />

    <KeywordLibraryPanel
      :model-value="filters"
      :items="items"
      :loading="loading"
      :show-template-panel="showTemplatePanel"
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
      @update:model-value="updateFilters"
      @search="loadItems"
      @refresh="loadAll"
      @open-template="openTemplateGuide"
      @close-template="closeTemplateGuide"
      @dismiss-template="handleDismissGuide"
      @select-industry="selectIndustry"
      @select-sub-industry="selectSubIndustry"
      @select-audience="selectAudience"
      @select-all-templates="selectAllTemplates"
      @clear-template-selection="clearTemplateSelection"
      @toggle-template="toggleTemplate"
      @import-templates="handleImportTemplates"
      @create="openCreateDialog"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <KeywordItemDialog
      v-model="showDialog"
      :editing="!!editingItem"
      :initial-form="keywordInitialForm"
      :reset-key="keywordResetKey"
      :saving="saving"
      :error-message="errorText"
      @submit="handleSave"
    />

    <CsvImportDialog
      v-model="csvDialogVisible"
      :uploading="csvUploading"
      :error-message="csvError"
      :notice="csvNotice"
      @submit="handleCsvUpload"
      @download-template="downloadCsvTemplate"
    />

    <KeywordExpandDialog
      v-model="expandDialogVisible"
      :initial-form="expandInitialForm"
      :reset-key="expandResetKey"
      :expanding="expanding"
      :error-message="expandError"
      :candidates="expandCandidates"
      :selected-candidate-ids="selectedCandidateIds"
      :importing-candidates="importingCandidates"
      @expand="handleExpand"
      @toggle-candidate="toggleCandidate"
      @select-all="selectAllCandidates"
      @clear-selection="clearCandidateSelection"
      @import-candidates="handleImportCandidates"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CsvImportDialog from './components/CsvImportDialog.vue'
import KeywordClusterCard from './components/KeywordClusterCard.vue'
import KeywordExpandDialog from './components/KeywordExpandDialog.vue'
import KeywordItemDialog from './components/KeywordItemDialog.vue'
import KeywordLibraryPanel from './components/KeywordLibraryPanel.vue'
import KeywordStatsGrid from './components/KeywordStatsGrid.vue'
import KeywordsHero from './components/KeywordsHero.vue'
import { useKeywordsPage } from './composables/useKeywordsPage'

const {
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
  handleCsvUpload,
  downloadCsvTemplate,
  openExpandDialog,
  handleExpand,
  toggleCandidate,
  selectAllCandidates,
  clearCandidateSelection,
  handleImportCandidates,
  openCreateDialog,
  openEditDialog,
  handleSave,
  handleDelete
} = useKeywordsPage()

const route = useRoute()
const router = useRouter()

onMounted(() => {
  if (route.query.search) {
    filters.keyword = String(route.query.search)
  }
  loadAll()
  if (route.query.action === 'create_keyword') {
    showDialog.value = true
    if (route.query.title) {
      keywordInitialForm.value.text = route.query.title as string
    }
    if (route.query.prompt) {
      keywordInitialForm.value.intent = route.query.prompt as string
    }
    router.replace({ path: route.path })
  }
})
</script>

<style scoped>
.keywords-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  color: #0f172a;
  box-sizing: border-box;
}
</style>

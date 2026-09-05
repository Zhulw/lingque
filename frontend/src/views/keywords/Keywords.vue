<template>
  <div class="keywords-page">
    <header class="page-header">
      <div>
        <span class="eyebrow"><i></i> KEYWORD WORKSPACE</span>
        <h1>关键词与目标</h1>
        <p>配置五类组合词，维护可直接用于内容生成与 AI 监测的正式词条。</p>
      </div>
      <div class="page-actions">
        <button class="button button-ghost" type="button" :disabled="groupLoading || loading" @click="loadAll">刷新</button>
        <button class="button button-secondary" type="button" @click="openCsvImport">CSV 导入</button>
        <button class="button button-secondary" type="button" @click="openExpandDialog">AI 扩展</button>
        <button
          class="button button-primary"
          type="button"
          @click="activePanel === 'groups' ? openCreateGroup() : openCreateDialog()"
        >
          {{ activePanel === 'groups' ? '新建词组' : '新增词条' }}
        </button>
      </div>
    </header>

    <div class="summary-line" aria-label="词库概览">
      <span><b>{{ groups.length }}</b> 个词组</span>
      <span><b>{{ summary.total }}</b> 条正式词条</span>
      <span><b>{{ summary.questionCount }}</b> 条用户问题</span>
      <span class="summary-note">组合配置与正式词条分开管理</span>
    </div>

    <nav class="workspace-tabs" aria-label="关键词工作区">
      <button type="button" :class="{ active: activePanel === 'groups' }" @click="setPanel('groups')">
        组合词组
        <small>{{ groups.length }}</small>
      </button>
      <button type="button" :class="{ active: activePanel === 'items' }" @click="setPanel('items')">
        正式词条库
        <small>{{ summary.total }}</small>
      </button>
    </nav>

    <section v-if="activePanel === 'groups'" class="groups-card">
      <div class="section-head">
        <div>
          <h2>五类组合词</h2>
          <p>地区、修饰、核心、行业、问答五类词按规则组合；这里的配置不会制造重复词条表。</p>
        </div>
        <div class="group-filters">
          <input
            v-model="groupFilters.keyword"
            placeholder="搜索词组"
            @keyup.enter="loadGroups"
          />
          <select v-model="groupFilters.status" aria-label="词组状态" @change="loadGroups">
            <option value="">全部状态</option>
            <option value="draft">草稿</option>
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
          <button class="button button-secondary" type="button" @click="loadGroups">查询</button>
        </div>
      </div>

      <div v-if="groupLoading" class="state">加载中…</div>
      <div v-else-if="groups.length === 0" class="state state-empty">
        <strong>还没有组合词组</strong>
        <span>先建立一组业务词，预览确认后再保存。</span>
        <button class="button button-primary" type="button" @click="openCreateGroup">新建第一组</button>
      </div>

      <div v-else class="group-list">
        <article v-for="group in groups" :key="group.id" class="group-row">
          <div class="group-main">
            <div class="group-title-line">
              <h3>{{ group.name }}</h3>
              <span class="status" :class="`status-${group.status}`">{{ groupStatusLabel(group.status) }}</span>
            </div>
            <p>{{ group.coreBusiness || group.businessType || '未填写业务范围' }}</p>
            <small v-if="group.businessType">{{ group.businessType }}</small>
          </div>
          <div class="group-counts">
            <span><b>{{ group.termCount }}</b><small>词类项</small></span>
            <span><b>{{ group.keywordCount }}</b><small>关键词</small></span>
            <span><b>{{ group.questionCount }}</b><small>问答词</small></span>
          </div>
          <div class="group-updated">更新于 {{ formatDate(group.updatedAt) }}</div>
          <div class="group-actions">
            <button class="link-button" type="button" @click="openEditGroup(group)">编辑</button>
            <button class="link-button danger" type="button" @click="handleGroupDelete(group)">删除</button>
          </div>
        </article>
      </div>
    </section>

    <KeywordLibraryPanel
      v-else
      :model-value="filters"
      :items="items"
      :loading="loading"
      @update:model-value="updateFilters"
      @search="loadItems"
      @create="openCreateDialog"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <KeywordGroupEditor
      v-model="groupDialogVisible"
      :editing="!!editingGroup"
      :initial-form="groupInitialForm"
      :reset-key="groupResetKey"
      :saving="groupSaving"
      :previewing="groupPreviewing"
      :error-message="groupError"
      :preview="groupPreview"
      @submit="handleGroupSave"
      @preview="handleGroupPreview"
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
import KeywordExpandDialog from './components/KeywordExpandDialog.vue'
import KeywordGroupEditor from './components/KeywordGroupEditor.vue'
import KeywordItemDialog from './components/KeywordItemDialog.vue'
import KeywordLibraryPanel from './components/KeywordLibraryPanel.vue'
import { useKeywordsPage } from './composables/useKeywordsPage'
import { groupStatusLabel } from './utils'

const {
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
  loadAll,
  loadGroups,
  handleGroupPreview,
  openCreateGroup,
  openEditGroup,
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
  loadItems,
  updateFilters,
  csvDialogVisible,
  csvUploading,
  csvError,
  csvNotice,
  openCsvImport,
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

function formatDate(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 16)
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

onMounted(() => {
  if (route.query.tab === 'items') setPanel('items')
  if (route.query.search) {
    filters.keyword = String(route.query.search)
    setPanel('items')
  }
  void loadAll()

  if (route.query.action === 'create_keyword') {
    setPanel('items')
    openCreateDialog()
    if (route.query.title) {
      keywordInitialForm.value.text = String(route.query.title)
      keywordResetKey.value += 1
    }
    if (route.query.prompt) {
      keywordInitialForm.value.intent = String(route.query.prompt)
      keywordResetKey.value += 1
    }
    void router.replace({ path: route.path })
  }
})
</script>

<style scoped>
.keywords-page { max-width: 1480px; margin: 0 auto; padding: 4px 0 36px; color: #172033; }
.page-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 24px; }
.eyebrow { display: inline-flex; align-items: center; gap: 7px; color: #4f46e5; font-size: 11px; font-weight: 800; letter-spacing: .12em; }
.eyebrow i { width: 7px; height: 7px; border-radius: 50%; background: #14b8a6; box-shadow: 0 0 0 3px rgba(20,184,166,.12); }
h1 { margin: 7px 0 5px; font-size: 25px; letter-spacing: -.02em; }
.page-header p { margin: 0; color: #7b8798; font-size: 13px; }
.page-actions { display: flex; flex-wrap: wrap; gap: 9px; }
.button { border: 0; border-radius: 8px; padding: 9px 13px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; white-space: nowrap; }
.button:disabled { cursor: not-allowed; opacity: .55; }
.button-primary { background: #4f46e5; color: #fff; }
.button-primary:hover:not(:disabled) { background: #4338ca; }
.button-secondary { border: 1px solid #c7d2fe; background: #fff; color: #4f46e5; }
.button-secondary:hover:not(:disabled) { background: #eef2ff; }
.button-ghost { border: 1px solid #dbe2ec; background: #fff; color: #475569; }
.button-ghost:hover:not(:disabled) { border-color: #c7d2fe; color: #4f46e5; }
.summary-line { display: flex; align-items: center; flex-wrap: wrap; gap: 18px; margin: 21px 0 14px; color: #64748b; font-size: 12px; }
.summary-line b { color: #172033; font-size: 16px; }
.summary-note { margin-left: auto; color: #94a3b8; }
.workspace-tabs { display: flex; gap: 25px; border-bottom: 1px solid #dfe5ee; }
.workspace-tabs button { position: relative; border: 0; padding: 11px 1px 13px; background: transparent; color: #7b8798; font: inherit; font-size: 14px; font-weight: 700; cursor: pointer; }
.workspace-tabs button::after { position: absolute; right: 0; bottom: -1px; left: 0; height: 2px; background: transparent; content: ''; }
.workspace-tabs button.active { color: #4f46e5; }
.workspace-tabs button.active::after { background: #4f46e5; }
.workspace-tabs small { display: inline-flex; min-width: 18px; justify-content: center; margin-left: 5px; border-radius: 999px; padding: 2px 5px; background: #f1f5f9; color: #64748b; font-size: 10px; }
.workspace-tabs button.active small { background: #eef2ff; color: #4f46e5; }
.groups-card { margin-top: 18px; padding: 22px 24px; border: 1px solid #e2e8f0; border-radius: 16px; background: #fff; box-shadow: 0 8px 26px rgba(15,23,42,.04); }
.section-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 18px; margin-bottom: 18px; }
.section-head h2 { margin: 0; font-size: 18px; }
.section-head p { margin: 6px 0 0; color: #7b8798; font-size: 12px; line-height: 1.5; }
.group-filters { display: flex; gap: 8px; }
.group-filters input, .group-filters select { width: 150px; box-sizing: border-box; border: 1px solid #d8dee8; border-radius: 8px; padding: 9px 10px; color: #172033; font: inherit; font-size: 12px; outline: none; }
.group-filters input:focus, .group-filters select:focus { border-color: #6366f1; box-shadow: 0 0 0 3px rgba(99,102,241,.1); }
.state { padding: 45px 20px; text-align: center; color: #94a3b8; font-size: 13px; }
.state-empty { display: flex; flex-direction: column; align-items: center; gap: 9px; border: 1px dashed #d8dee8; border-radius: 10px; }
.state-empty strong { color: #334155; font-size: 15px; }
.state-empty .button { margin-top: 5px; }
.group-list { border-top: 1px solid #edf0f4; }
.group-row { display: grid; grid-template-columns: minmax(240px, 1.5fr) 250px 130px 90px; align-items: center; gap: 18px; padding: 16px 4px; border-bottom: 1px solid #edf0f4; }
.group-row:hover { background: #fafbff; }
.group-title-line { display: flex; align-items: center; gap: 8px; }
.group-main h3 { margin: 0; color: #172033; font-size: 14px; }
.group-main p { margin: 5px 0 0; color: #475569; font-size: 12px; }
.group-main > small { color: #94a3b8; font-size: 11px; }
.status { display: inline-flex; border-radius: 999px; padding: 4px 7px; background: #f1f5f9; color: #64748b; font-size: 10px; white-space: nowrap; }
.status-active { background: #ecfdf5; color: #047857; }
.status-draft { background: #eef2ff; color: #4338ca; }
.status-inactive { background: #f1f5f9; color: #64748b; }
.group-counts { display: flex; gap: 22px; }
.group-counts span { min-width: 45px; }
.group-counts b { display: block; color: #172033; font-size: 16px; }
.group-counts small { display: block; margin-top: 3px; color: #94a3b8; font-size: 10px; }
.group-updated { color: #94a3b8; font-size: 11px; }
.group-actions { white-space: nowrap; }
.link-button { border: 0; padding: 3px 5px; background: transparent; color: #4f46e5; font: inherit; font-size: 12px; cursor: pointer; }
.link-button.danger { color: #dc2626; }
.link-button:hover { text-decoration: underline; }
@media (max-width: 1050px) { .group-row { grid-template-columns: minmax(200px, 1fr) 210px 100px 80px; gap: 10px; } }
@media (max-width: 820px) { .page-header, .section-head { flex-direction: column; } .page-actions, .group-filters { width: 100%; } .group-filters input, .group-filters select { flex: 1; width: auto; } .summary-note { width: 100%; margin-left: 0; } .group-row { grid-template-columns: 1fr auto; } .group-counts { grid-column: 1 / -1; } .group-updated { display: none; } .group-actions { grid-column: 2; grid-row: 1; } }
</style>

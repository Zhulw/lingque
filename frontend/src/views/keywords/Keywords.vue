<template>
  <div class="keywords-page">
    <header class="page-header">
      <div>
        <h1>关键词</h1>
        <p>先配置组合规则，再维护真正供内容生成和 AI 监测使用的词条。</p>
      </div>
      <div class="page-actions">
        <template v-if="activePanel === 'groups'">
          <button class="button button-primary" type="button" @click="createGroup">新建关键词组</button>
        </template>
        <template v-else>
          <button class="button button-ghost" type="button" @click="openCsvImport">CSV 导入</button>
          <button class="button button-ghost" type="button" @click="openExpandDialog">AI 扩展</button>
          <button class="button button-primary" type="button" @click="openCreateDialog">新增词条</button>
        </template>
      </div>
    </header>

    <nav class="page-tabs" aria-label="关键词数据类型">
      <button type="button" :class="{ active: activePanel === 'groups' }" @click="changePanel('groups')">
        关键词组 <span>{{ groups.length }}</span>
      </button>
      <button type="button" :class="{ active: activePanel === 'items' }" @click="changePanel('items')">
        正式词条 <span>{{ summary.total }}</span>
      </button>
    </nav>

    <section v-if="activePanel === 'groups'" class="data-card">
      <div class="toolbar">
        <div class="search-field">
          <span aria-hidden="true">⌕</span>
          <input v-model="groupFilters.keyword" placeholder="搜索关键词组" @keyup.enter="loadGroups" />
        </div>
        <select v-model="groupFilters.status" aria-label="关键词组状态" @change="loadGroups">
          <option value="">全部状态</option>
          <option value="draft">草稿</option>
          <option value="active">启用</option>
          <option value="inactive">停用</option>
        </select>
        <button class="button button-ghost" type="button" :disabled="groupLoading" @click="loadGroups">刷新</button>
      </div>

      <div v-if="groupLoading" class="state">加载中…</div>
      <div v-else-if="groups.length === 0" class="state state-empty">
        <strong>还没有关键词组</strong>
        <span>创建一组地区词、修饰词、核心词、行业词和问答词。</span>
        <button class="button button-primary" type="button" @click="createGroup">新建第一组</button>
      </div>
      <div v-else class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>词组名称</th>
              <th>业务范围</th>
              <th>词类项</th>
              <th>组合预览</th>
              <th>状态</th>
              <th>更新时间</th>
              <th class="actions-col">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="group in groups" :key="group.id">
              <td class="name-cell">
                <button type="button" @click="editGroup(group.id)">{{ group.name }}</button>
                <small v-if="group.businessType">{{ group.businessType }}</small>
              </td>
              <td>{{ group.coreBusiness || '-' }}</td>
              <td>{{ group.termCount }} 项</td>
              <td>
                <span class="count-pair">{{ group.keywordCount }} 关键词</span>
                <span class="count-pair">{{ group.questionCount }} 问题</span>
              </td>
              <td><span class="status" :class="`status-${group.status}`">{{ groupStatusLabel(group.status) }}</span></td>
              <td class="muted">{{ formatDate(group.updatedAt) }}</td>
              <td class="actions-col">
                <button class="link-button" type="button" @click="editGroup(group.id)">编辑</button>
                <button class="link-button danger" type="button" @click="handleGroupDelete(group)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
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
import KeywordItemDialog from './components/KeywordItemDialog.vue'
import KeywordLibraryPanel from './components/KeywordLibraryPanel.vue'
import { useKeywordsPage, type KeywordPanel } from './composables/useKeywordsPage'
import { groupStatusLabel } from './utils'

const route = useRoute()
const router = useRouter()

const {
  activePanel,
  setPanel,
  groups,
  groupLoading,
  groupFilters,
  loadAll,
  loadGroups,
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

function createGroup() {
  void router.push('/workspace/keywords/groups/new')
}

function editGroup(id: string) {
  void router.push(`/workspace/keywords/groups/${id}`)
}

function changePanel(panel: KeywordPanel) {
  setPanel(panel)
  void router.replace({ path: route.path, query: panel === 'items' ? { tab: 'items' } : {} })
}

function formatDate(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value.slice(0, 16) : date.toLocaleString('zh-CN', { hour12: false })
}

onMounted(() => {
  if (route.query.tab === 'items' || route.query.action === 'create_keyword') setPanel('items')
  if (route.query.search) filters.keyword = String(route.query.search)
  void loadAll()

  if (route.query.action === 'create_keyword') {
    openCreateDialog()
    if (route.query.title) keywordInitialForm.value.text = String(route.query.title)
    if (route.query.prompt) keywordInitialForm.value.intent = String(route.query.prompt)
    keywordResetKey.value += 1
    void router.replace({ path: route.path, query: { tab: 'items' } })
  }
})
</script>

<style scoped>
.keywords-page { max-width: 1480px; margin: 0 auto; padding: 4px 0 36px; color: #172033; }
.page-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 24px; margin-bottom: 22px; }
h1 { margin: 0 0 7px; font-size: 26px; letter-spacing: -.025em; }
.page-header p { margin: 0; color: #6b778a; font-size: 13px; }
.page-actions { display: flex; gap: 9px; }
.button { min-height: 38px; border: 0; border-radius: 9px; padding: 9px 14px; background: #fff; color: #475569; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; }
.button:disabled { cursor: not-allowed; opacity: .55; }
.button-primary { background: #2563eb; color: #fff; box-shadow: 0 6px 16px rgba(37,99,235,.16); }
.button-primary:hover:not(:disabled) { background: #1d4ed8; }
.button-ghost { border: 1px solid #dbe2ec; }
.button-ghost:hover:not(:disabled) { border-color: #93c5fd; color: #1d4ed8; }
.page-tabs { display: flex; gap: 24px; margin-bottom: 14px; border-bottom: 1px solid #dfe5ee; }
.page-tabs button { position: relative; border: 0; padding: 0 2px 12px; background: transparent; color: #7b8798; font: inherit; font-size: 14px; font-weight: 700; cursor: pointer; }
.page-tabs button::after { content: ''; position: absolute; right: 0; bottom: -1px; left: 0; height: 2px; border-radius: 2px; background: transparent; }
.page-tabs button.active { color: #172033; }
.page-tabs button.active::after { background: #2563eb; }
.page-tabs span { margin-left: 5px; color: #94a3b8; font-size: 12px; }
.data-card { overflow: hidden; border: 1px solid #e0e6ef; border-radius: 14px; background: #fff; box-shadow: 0 8px 24px rgba(15,23,42,.035); }
.toolbar { display: flex; gap: 10px; padding: 16px 18px; border-bottom: 1px solid #edf0f4; }
.search-field { position: relative; width: min(360px, 48vw); }
.search-field span { position: absolute; top: 9px; left: 11px; color: #94a3b8; font-size: 18px; }
.search-field input { padding-left: 34px; }
input, select { box-sizing: border-box; min-height: 38px; border: 1px solid #d8dee8; border-radius: 8px; padding: 9px 11px; background: #fff; color: #172033; font: inherit; font-size: 13px; outline: none; }
input:focus, select:focus { border-color: #60a5fa; box-shadow: 0 0 0 3px rgba(96,165,250,.12); }
select { min-width: 132px; }
.table-wrap { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 15px 18px; border-bottom: 1px solid #edf0f4; text-align: left; font-size: 13px; vertical-align: middle; }
th { background: #f8fafc; color: #64748b; font-size: 12px; font-weight: 700; white-space: nowrap; }
tbody tr:last-child td { border-bottom: 0; }
tbody tr:hover { background: #fbfdff; }
.name-cell button { display: block; border: 0; padding: 0; background: transparent; color: #172033; font: inherit; font-weight: 700; cursor: pointer; }
.name-cell button:hover { color: #2563eb; }
.name-cell small { display: block; margin-top: 5px; color: #94a3b8; }
.count-pair { display: inline-block; margin-right: 10px; color: #475569; white-space: nowrap; }
.status { display: inline-flex; border-radius: 999px; padding: 4px 9px; background: #f1f5f9; color: #64748b; font-size: 11px; font-weight: 700; }
.status-active { background: #ecfdf5; color: #047857; }
.status-draft { background: #fff7ed; color: #c2410c; }
.muted { color: #7b8798; white-space: nowrap; }
.actions-col { text-align: right; white-space: nowrap; }
.link-button { border: 0; padding: 4px 6px; background: transparent; color: #2563eb; font: inherit; font-size: 12px; font-weight: 700; cursor: pointer; }
.link-button.danger { color: #dc2626; }
.state { display: flex; min-height: 220px; align-items: center; justify-content: center; color: #94a3b8; font-size: 13px; }
.state-empty { flex-direction: column; gap: 9px; }
.state-empty strong { color: #334155; font-size: 16px; }
.state-empty span { margin-bottom: 5px; }
@media (max-width: 760px) {
  .page-header { flex-direction: column; }
  .page-actions { flex-wrap: wrap; }
  .toolbar { flex-wrap: wrap; }
  .search-field { width: 100%; }
}
</style>

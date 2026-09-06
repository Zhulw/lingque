<template>
  <div class="assets-page">
    <header class="page-header">
      <div class="title-row">
        <h1>素材库</h1>
        <button
          v-if="filters.knowledgeItemId"
          class="filter-chip"
          type="button"
          @click="clearKnowledgeFilter"
        >
          已筛选关联素材 ×
        </button>
      </div>
      <div class="page-actions">
        <button class="secondary-button" type="button" :disabled="loading" @click="refresh">刷新</button>
        <button class="primary-button" type="button" :disabled="uploading" @click="chooseFiles">
          {{ uploading ? '上传中...' : '上传素材' }}
        </button>
        <input
          ref="fileInput"
          class="file-input"
          type="file"
          multiple
          accept=".jpg,.jpeg,.png,.webp,.gif,.pdf,.txt,.md,.csv,.doc,.docx,.xls,.xlsx,.ppt,.pptx"
          @change="handleFileChange"
        />
      </div>
    </header>

    <div v-if="errorText" class="error-bar">
      <span>{{ errorText }}</span>
      <button type="button" @click="refresh">重试</button>
    </div>

    <section class="library-shell">
      <AssetCategorySidebar
        :model-value="filters.assetRole"
        :summary="summary"
        @update:model-value="setAssetRole"
      />

      <main class="library-main">
        <AssetToolbar
          :keyword="filters.keyword"
          :asset-type="filters.assetType"
          :asset-role="filters.assetRole"
          :view-mode="viewMode"
          :selected-count="selectedCount"
          :total="total"
          @update:keyword="filters.keyword = $event"
          @update:asset-type="setAssetType"
          @update:asset-role="setAssetRole"
          @update:view-mode="setViewMode"
          @search="search"
          @batch-delete="removeSelected"
        />

        <AssetGrid
          :items="items"
          :loading="loading"
          :view-mode="viewMode"
          :selected-ids="selectedIds"
          :preview-urls="previewUrls"
          @toggle="toggleSelection"
          @open="openAsset"
          @detail="showDetail"
          @upload="chooseFiles"
        />

        <footer v-if="total > 0" class="pagination">
          <span>第 {{ pageNo }} / {{ totalPages }} 页</span>
          <div>
            <button type="button" :disabled="pageNo <= 1 || loading" @click="changePage(pageNo - 1)">上一页</button>
            <button type="button" :disabled="pageNo >= totalPages || loading" @click="changePage(pageNo + 1)">下一页</button>
          </div>
        </footer>
      </main>
    </section>

    <AssetDetailDrawer
      :asset="selectedAsset"
      :preview-url="selectedAsset ? previewUrls[selectedAsset.id] : undefined"
      :relations="relations"
      :knowledge-items="knowledgeItems"
      :saving="saving"
      :relation-loading="relationLoading"
      @close="closeDetail"
      @save="saveAsset"
      @open="openAsset"
      @delete="removeAsset"
      @link="linkKnowledge"
      @unlink="unlinkKnowledge"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AssetCategorySidebar from './components/AssetCategorySidebar.vue'
import AssetDetailDrawer from './components/AssetDetailDrawer.vue'
import AssetGrid from './components/AssetGrid.vue'
import AssetToolbar from './components/AssetToolbar.vue'
import { useAssetsPage } from './composables/useAssetsPage'

const router = useRouter()
const fileInput = ref<HTMLInputElement | null>(null)

const {
  items,
  summary,
  knowledgeItems,
  loading,
  uploading,
  saving,
  relationLoading,
  errorText,
  pageNo,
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
} = useAssetsPage()

onMounted(initialize)

function chooseFiles() {
  fileInput.value?.click()
}

async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  if (input.files) await uploadFiles(input.files)
  input.value = ''
}

async function refresh() {
  await Promise.all([loadAssets(), loadSummary()])
}

function clearKnowledgeFilter() {
  filters.knowledgeItemId = ''
  void router.replace({ name: 'Assets' })
  search()
}
</script>

<style scoped>
.assets-page {
  min-height: 100%;
  padding: 28px 32px 44px;
  background: #f6f8f9;
  color: #172033;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  min-height: 44px;
}

.title-row, .page-actions { display: flex; align-items: center; gap: 10px; }
h1 { margin: 0; color: #111827; font-size: 26px; line-height: 1.2; letter-spacing: -.02em; }
.page-actions button { height: 38px; padding: 0 15px; border-radius: 9px; font-weight: 650; cursor: pointer; }
.secondary-button { border: 1px solid #d5dde5; background: #fff; color: #425064; }
.primary-button { border: 1px solid #0f766e; background: #0f766e; color: #fff; box-shadow: 0 7px 16px rgba(15, 118, 110, .14); }
.page-actions button:disabled { cursor: not-allowed; opacity: .55; }
.file-input { display: none; }
.filter-chip { height: 28px; padding: 0 10px; border: 1px solid #cde2de; border-radius: 999px; background: #edf7f5; color: #0f766e; font-size: 12px; cursor: pointer; }

.error-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
  padding: 10px 13px;
  border: 1px solid #f2d1d1;
  border-radius: 9px;
  background: #fff6f6;
  color: #a43a3a;
  font-size: 13px;
}

.error-bar button { border: 0; background: transparent; color: #9f1f1f; cursor: pointer; }
.library-shell { display: grid; grid-template-columns: 220px minmax(0, 1fr); min-height: 650px; margin-top: 16px; overflow: hidden; border: 1px solid #e0e6ea; border-radius: 14px; background: #fff; box-shadow: 0 12px 30px rgba(31, 46, 61, .04); }
.library-main { min-width: 0; }
.pagination { display: flex; align-items: center; justify-content: space-between; min-height: 60px; padding: 0 18px; border-top: 1px solid #e9edf1; color: #748192; font-size: 13px; }
.pagination div { display: flex; gap: 8px; }
.pagination button { height: 34px; padding: 0 12px; border: 1px solid #d7e0e5; border-radius: 8px; background: #fff; color: #425064; cursor: pointer; }
.pagination button:disabled { cursor: not-allowed; opacity: .45; }

@media (max-width: 900px) {
  .assets-page { padding: 20px 16px 32px; }
  .library-shell { grid-template-columns: 1fr; }
}

@media (max-width: 640px) {
  .page-header { align-items: flex-start; flex-direction: column; }
  .page-actions { width: 100%; }
  .page-actions button { flex: 1; }
}
</style>

<template>
  <div class="knowledge-page">
    <header class="page-header">
      <h1>企业知识库</h1>
      <div class="page-actions">
        <button class="text-btn" type="button" @click="showCrawlDialog = true">采集官网</button>
        <button class="secondary-btn" type="button" @click="openAssets">导入资料</button>
        <button class="primary-btn" type="button" @click="openCreateDialog">新增知识</button>
      </div>
    </header>

    <nav class="knowledge-tabs" aria-label="企业知识库功能">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        :class="{ active: activeTab === tab.value }"
        @click="selectTab(tab.value)"
      >
        <span>{{ tab.label }}</span>
        <small v-if="tab.value === 'knowledge'">{{ summary.total }}</small>
      </button>
    </nav>

    <BrandProfileCard
      v-if="activeTab === 'profile'"
      :profile="currentProfile"
      :avatar="profileAvatar"
      :logo-preview-url="profileLogoPreviewUrl"
      @edit="openProfileDialog"
    />

    <BrandKnowledgeSection
      v-else
      :model-value="filters"
      :items="items"
      :loading="loading"
      @update:model-value="updateFilters"
      @search="loadItems"
      @refresh="loadAll"
      @view="openKnowledgeDetail"
      @edit="openEditDialog"
      @toggle-status="toggleItemStatus"
      @delete="handleDelete"
    />

    <WebCrawlDialog
      v-model:visible="showCrawlDialog"
      :brand-profile-id="currentProfile?.id"
      @imported="loadAll"
    />

    <BrandProfileDialog
      v-model="showProfileDialog"
      :initial-form="profileInitialForm"
      :reset-key="profileResetKey"
      :has-profile="!!currentProfile"
      :avatar="profileAvatar"
      :logo-preview-url="profileLogoPreviewUrl"
      :logo-uploading="profileLogoUploading"
      :saving="profileSaving"
      :error-message="profileError"
      @logo-change="handleProfileLogoChange"
      @submit="handleSaveProfile"
    />

    <BrandKnowledgeDialog
      v-model="showDialog"
      :editing="!!editingItem"
      :initial-form="knowledgeInitialForm"
      :reset-key="knowledgeResetKey"
      :saving="saving"
      :error-message="errorText"
      @submit="handleSave"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { BrandKnowledgeItem } from '@/api/knowledge'
import BrandKnowledgeSection from './components/BrandKnowledgeSection.vue'
import BrandProfileCard from './components/BrandProfileCard.vue'
import { useBrandPage } from './composables/useBrandPage'

const BrandKnowledgeDialog = defineAsyncComponent(() => import('./components/BrandKnowledgeDialog.vue'))
const BrandProfileDialog = defineAsyncComponent(() => import('./components/BrandProfileDialog.vue'))
const WebCrawlDialog = defineAsyncComponent(() => import('./components/WebCrawlDialog.vue'))

const tabs = [
  { value: 'profile', label: '企业档案' },
  { value: 'knowledge', label: '知识条目' }
] as const

type KnowledgeTab = typeof tabs[number]['value']

const {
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
  handleProfileLogoChange,
  handleSaveProfile,
  openCreateDialog,
  openEditDialog,
  handleSave,
  handleDelete,
  toggleItemStatus,
  cleanup
} = useBrandPage()

const route = useRoute()
const router = useRouter()

const activeTab = computed<KnowledgeTab>(() => {
  const requested = String(route.query.tab || 'knowledge') as KnowledgeTab
  return tabs.some((tab) => tab.value === requested) ? requested : 'knowledge'
})

function selectTab(tab: KnowledgeTab) {
  const query = { ...route.query }
  if (tab === 'knowledge') delete query.tab
  else query.tab = tab
  void router.replace({ path: route.path, query })
}

function openKnowledgeDetail(item: BrandKnowledgeItem) {
  void router.push({ name: 'BrandKnowledgeDetail', params: { id: item.id } })
}

function openAssets() {
  void router.push({ name: 'Assets' })
}

function handleCreateKnowledgeAction() {
  if (route.query.action !== 'create_knowledge') return

  openCreateDialog()
  if (route.query.title) knowledgeInitialForm.value.title = String(route.query.title)
  if (route.query.prompt) knowledgeInitialForm.value.content = String(route.query.prompt)

  const query = { ...route.query }
  delete query.section
  delete query.action
  delete query.title
  delete query.prompt
  delete query.tab
  void router.replace({ path: route.path, query })
}

onMounted(async () => {
  await loadAll()
  handleCreateKnowledgeAction()

  if (route.query.section) {
    const query = { ...route.query }
    delete query.section
    void router.replace({ path: route.path, query })
  }
})

onUnmounted(cleanup)
</script>

<style scoped>
.knowledge-page {
  min-height: 100%;
  padding: 28px 32px 44px;
  background: #f6f8f9;
  color: #172033;
}

.knowledge-page > * + * {
  margin-top: 16px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  min-height: 44px;
}

h1 {
  margin: 0;
  color: #111827;
  font-size: 26px;
  line-height: 1.2;
  letter-spacing: -0.02em;
}

.page-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.page-actions button {
  height: 38px;
  padding: 0 15px;
  border-radius: 9px;
  font-weight: 650;
  cursor: pointer;
}

.text-btn {
  border: 0;
  background: transparent;
  color: #526071;
}

.secondary-btn {
  border: 1px solid #d5dde5;
  background: #ffffff;
  color: #334155;
}

.primary-btn {
  border: 1px solid #0f766e;
  background: #0f766e;
  color: #ffffff;
  box-shadow: 0 7px 16px rgba(15, 118, 110, 0.14);
}

.text-btn:hover,
.secondary-btn:hover {
  color: #0f766e;
}

.knowledge-tabs {
  display: flex;
  gap: 24px;
  border-bottom: 1px solid #dfe5ea;
}

.knowledge-tabs button {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 42px;
  padding: 0 2px;
  border: 0;
  background: transparent;
  color: #667085;
  font-size: 13px;
  font-weight: 650;
  cursor: pointer;
}

.knowledge-tabs button::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  border-radius: 2px;
  background: transparent;
  content: '';
}

.knowledge-tabs button.active {
  color: #0f766e;
}

.knowledge-tabs button.active::after {
  background: #0f766e;
}

.knowledge-tabs small {
  display: inline-grid;
  min-width: 20px;
  height: 20px;
  padding: 0 4px;
  box-sizing: border-box;
  place-items: center;
  border-radius: 999px;
  background: #eaf4f2;
  color: #0f766e;
  font-size: 10px;
}

@media (max-width: 720px) {
  .knowledge-page {
    padding: 20px 16px 32px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .page-actions {
    width: 100%;
  }

  .page-actions button {
    flex: 1;
    padding: 0 8px;
  }

  .knowledge-tabs {
    gap: 16px;
    overflow-x: auto;
  }

  .knowledge-tabs button {
    flex: 0 0 auto;
  }
}
</style>

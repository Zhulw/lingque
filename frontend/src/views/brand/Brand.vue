<template>
  <div class="knowledge-page">
    <BrandHero
      :summary="summary"
      @create="openCreateDialog"
      @crawl="showCrawlDialog = true"
    />

    <BrandProfileCard
      :profile="currentProfile"
      :avatar="profileAvatar"
      :logo-preview-url="profileLogoPreviewUrl"
      @edit="openProfileDialog"
    />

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

    <BrandKnowledgeSection
      v-if="activeTab === 'knowledge'"
      :model-value="filters"
      :items="items"
      :loading="loading"
      :expanded-relation-item-id="expandedRelationItemId"
      :relation-loading-item-id="relationLoadingItemId"
      :relations="itemRelations"
      :relation-count="itemRelationCount"
      @update:model-value="updateFilters"
      @search="loadItems"
      @refresh="loadAll"
      @toggle-relations="toggleItemRelations"
      @open-relation="openRelationFile"
      @remove-relation="removeItemRelation"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <BrandAssetLibrary
      v-else-if="activeTab === 'files'"
      :brand-profile-id="currentProfile?.id"
    />

    <BrandEeatEntry
      v-else
      :eeat-summary="eeatSummary"
      :loading="eeatLoading"
      @open="openEeat"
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
import { computed, defineAsyncComponent, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getEeatAssessments } from '@/api/eeat'
import BrandHero from './components/BrandHero.vue'
import BrandKnowledgeSection from './components/BrandKnowledgeSection.vue'
import BrandProfileCard from './components/BrandProfileCard.vue'
import BrandEeatEntry, { type BrandEeatSummary } from './components/BrandEeatEntry.vue'
import { useBrandPage } from './composables/useBrandPage'

const BrandAssetLibrary = defineAsyncComponent(() => import('@/components/brand/BrandAssetLibrary.vue'))
const BrandKnowledgeDialog = defineAsyncComponent(() => import('./components/BrandKnowledgeDialog.vue'))
const BrandProfileDialog = defineAsyncComponent(() => import('./components/BrandProfileDialog.vue'))
const WebCrawlDialog = defineAsyncComponent(() => import('./components/WebCrawlDialog.vue'))

const tabs = [
  { value: 'knowledge', label: '知识条目' },
  { value: 'files', label: '原始资料' },
  { value: 'evidence', label: '权威证据' }
] as const

type KnowledgeTab = typeof tabs[number]['value']

const {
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
  loadAll,
  loadItems,
  itemRelations,
  itemRelationCount,
  toggleItemRelations,
  openRelationFile,
  removeItemRelation,
  updateFilters,
  openProfileDialog,
  handleProfileLogoChange,
  handleSaveProfile,
  openCreateDialog,
  openEditDialog,
  handleSave,
  handleDelete,
  cleanup
} = useBrandPage()

const route = useRoute()
const router = useRouter()

const activeTab = computed<KnowledgeTab>(() => {
  const requested = String(route.query.tab || 'knowledge') as KnowledgeTab
  return tabs.some((tab) => tab.value === requested) ? requested : 'knowledge'
})

const eeatLoading = ref(false)
const eeatSummary = ref<BrandEeatSummary>({
  total: 0,
  avgScore: null,
  suggestions: 0,
  topDimension: null
})

function selectTab(tab: KnowledgeTab) {
  const query = { ...route.query }
  if (tab === 'knowledge') {
    delete query.tab
  } else {
    query.tab = tab
  }
  void router.replace({ path: route.path, query })
}

async function loadEeatSummary() {
  eeatLoading.value = true
  try {
    const page = await getEeatAssessments(1, 50)
    const assessments = page?.records || []
    if (!assessments.length) return

    const scores = assessments.map((item) => Number(item.overallScore) || 0)
    const dimensions = ['experience', 'expertise', 'authority', 'trust'] as const
    const dimensionLabels: Record<typeof dimensions[number], string> = {
      experience: '经验',
      expertise: '专业',
      authority: '权威',
      trust: '可信'
    }
    const strongestDimension = dimensions
      .map((dimension) => ({
        dimension,
        value: Math.max(...assessments.map((item) => Number(item[`${dimension}Score` as const]) || 0))
      }))
      .sort((a, b) => b.value - a.value)[0]

    eeatSummary.value = {
      total: assessments.length,
      avgScore: scores.reduce((sum, score) => sum + score, 0) / scores.length,
      suggestions: assessments.reduce((sum, item) => sum + (item.suggestionCount || 0), 0),
      topDimension: strongestDimension?.value ? dimensionLabels[strongestDimension.dimension] : null
    }
  } catch (error) {
    console.warn('加载 E-E-A-T 概览失败：', error)
  } finally {
    eeatLoading.value = false
  }
}

function openEeat() {
  void router.push('/workspace/eeat')
}

function handleCreateKnowledgeAction() {
  if (route.query.action !== 'create_knowledge') return

  if (route.query.title) {
    knowledgeInitialForm.value.title = String(route.query.title)
  }
  if (route.query.prompt) {
    knowledgeInitialForm.value.content = String(route.query.prompt)
  }
  showDialog.value = true

  const query = { ...route.query }
  delete query.section
  delete query.action
  delete query.title
  delete query.prompt
  delete query.tab
  void router.replace({ path: route.path, query })
}

onMounted(async () => {
  await Promise.all([loadAll(), loadEeatSummary()])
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
  padding: 24px 30px 44px;
  background: #f6f8f9;
  color: #0f172a;
}

.knowledge-page > * + * {
  margin-top: 14px;
}

.knowledge-tabs {
  display: inline-flex;
  gap: 4px;
  padding: 4px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #ffffff;
}

.knowledge-tabs button {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #64748b;
  font-size: 13px;
  font-weight: 650;
  cursor: pointer;
}

.knowledge-tabs button:hover {
  color: #0f172a;
}

.knowledge-tabs button.active {
  background: #eaf4f2;
  color: #0f766e;
}

.knowledge-tabs small {
  display: inline-grid;
  min-width: 20px;
  height: 20px;
  place-items: center;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.1);
  color: inherit;
  font-size: 10px;
}

@media (max-width: 720px) {
  .knowledge-page {
    padding: 18px 16px 32px;
  }

  .knowledge-tabs {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    width: 100%;
  }

  .knowledge-tabs button {
    justify-content: center;
  }
}
</style>

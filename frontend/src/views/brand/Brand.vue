<template>
  <div class="brand-page">
    <template v-if="currentSection === 'knowledge'">
      <BrandHero
        @create="openCreateDialog"
        @crawl="showCrawlDialog = true"
      />

      <BrandProfileCard
        :profile="currentProfile"
        :avatar="profileAvatar"
        :logo-preview-url="profileLogoPreviewUrl"
        @edit="openProfileDialog"
      />

      <BrandOverviewGrid
        :summary="summary"
        :completeness-text="completenessText"
        :category-cards="categoryCards"
        :active-category="filters.category"
        @toggle-category="toggleCategory"
      />

      <BrandKnowledgeSection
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
        @crawl="showCrawlDialog = true"
        @toggle-relations="toggleItemRelations"
        @open-relation="openRelationFile"
        @remove-relation="removeItemRelation"
        @edit="openEditDialog"
        @delete="handleDelete"
      />

      <BrandAssetLibrary :brand-profile-id="currentProfile?.id" />

      <BrandEeatEntry
        :eeat-summary="eeatSummary"
        :loading="eeatLoading"
        @open="openEeat"
      />
    </template>

    <AssetComingSoon
      v-else
      :title="comingSoonContent.title"
      :description="comingSoonContent.description"
      :scope="comingSoonContent.scope"
      :icon-paths="workspaceIconPaths[comingSoonContent.icon]"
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
import { computed, defineAsyncComponent, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { workspaceIconPaths, type WorkspaceIconKey } from '@/config/workspace-navigation'
import { getEeatAssessments } from '@/api/eeat'
import AssetComingSoon from './components/AssetComingSoon.vue'
import BrandHero from './components/BrandHero.vue'
import BrandKnowledgeSection from './components/BrandKnowledgeSection.vue'
import BrandOverviewGrid from './components/BrandOverviewGrid.vue'
import BrandProfileCard from './components/BrandProfileCard.vue'
import BrandEeatEntry, { type BrandEeatSummary } from './components/BrandEeatEntry.vue'
import { useBrandPage } from './composables/useBrandPage'

const BrandAssetLibrary = defineAsyncComponent(() => import('@/components/brand/BrandAssetLibrary.vue'))
const BrandKnowledgeDialog = defineAsyncComponent(() => import('./components/BrandKnowledgeDialog.vue'))
const BrandProfileDialog = defineAsyncComponent(() => import('./components/BrandProfileDialog.vue'))
const WebCrawlDialog = defineAsyncComponent(() => import('./components/WebCrawlDialog.vue'))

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
const hasLoadedKnowledge = ref(false)

const eeatLoading = ref(false)
const eeatSummary = ref<BrandEeatSummary>({
  total: 0,
  avgScore: null,
  suggestions: 0,
  topDimension: null
})

async function loadEeatSummary() {
  eeatLoading.value = true
  try {
    const page = await getEeatAssessments(1, 50)
    const items = page?.records || []
    if (!items.length) return
    const total = items.length
    const scores = items.map(item => Number(item.overallScore) || 0)
    const avgScore = scores.reduce((sum, score) => sum + score, 0) / scores.length
    const suggestions = items.reduce((sum, item) => sum + (item.suggestionCount || 0), 0)
    const dimensions = ['experience', 'expertise', 'authority', 'trust'] as const
    const dimensionLabels: Record<typeof dimensions[number], string> = {
      experience: '经验',
      expertise: '专业',
      authority: '权威',
      trust: '可信'
    }
    const dimensionMax = dimensions
      .map(dim => ({
        dim,
        value: Math.max(...items.map(item => Number(item[`${dim}Score` as const]) || 0))
      }))
      .sort((a, b) => b.value - a.value)[0]
    eeatSummary.value = {
      total,
      avgScore,
      suggestions,
      topDimension: dimensionMax?.value ? dimensionLabels[dimensionMax.dim] : null
    }
  } catch (error) {
    console.warn('加载 E-E-A-T 概览失败：', error)
  } finally {
    eeatLoading.value = false
  }
}

function openEeat() {
  router.push('/workspace/eeat')
}

const assetSections = [
  'knowledge',
  'creative-assets',
  'positioning',
  'conversion',
  'image-assets',
  'video-script',
  'video-assets'
] as const
type AssetSection = typeof assetSections[number]

interface ComingSoonContent {
  title: string
  description: string
  scope: string[]
  icon: WorkspaceIconKey
}

const comingSoonContents: Record<Exclude<AssetSection, 'knowledge'>, ComingSoonContent> = {
  'creative-assets': {
    title: '素材能力规划',
    description: '图片、视频与脚本能力将统一围绕企业知识库建设，未来用于内容生产、模板管理和对外发布。',
    scope: ['图片素材中心', '视频脚本创作', '视频模板与素材', '授权与使用规范'],
    icon: 'imageAssets'
  },
  positioning: {
    title: '关键词营销定位',
    description: '围绕品牌、产品、场景和用户问题建立统一的关键词策略，为后续 AI 可见度诊断与内容生成提供清晰方向。',
    scope: ['核心关键词', '用户搜索意图', '竞品词边界', '营销主题规划'],
    icon: 'positioning'
  },
  conversion: {
    title: '转化目标',
    description: '统一管理咨询、留资、预约与成交等业务目标，让内容生产、发布和效果回测围绕真实经营结果展开。',
    scope: ['目标类型', '转化路径', '页面触点', '效果回测'],
    icon: 'conversion'
  },
  'image-assets': {
    title: '图片素材中心',
    description: '集中管理可用于内容生产和对外发布的品牌图片，并逐步支持素材规范、标签检索与使用记录。',
    scope: ['品牌图片', '产品素材', '场景图库', '授权与规范'],
    icon: 'imageAssets'
  },
  'video-script': {
    title: '视频脚本创作',
    description: '基于企业知识库与营销主题生成结构清晰、口径一致的视频脚本，服务短视频与品牌内容生产。',
    scope: ['选题策划', '脚本结构', '品牌口径', '多平台适配'],
    icon: 'videoScript'
  },
  'video-assets': {
    title: '视频模板与素材',
    description: '沉淀企业视频模板、片头片尾和可复用素材，让视频内容生产保持统一品牌表达。',
    scope: ['视频模板', '镜头素材', '品牌包装', '复用管理'],
    icon: 'videoAssets'
  }
}

const currentSection = computed<AssetSection>(() => {
  const section = String(route.query.section || 'knowledge') as AssetSection
  return assetSections.includes(section) ? section : 'knowledge'
})

const comingSoonContent = computed(() => {
  if (currentSection.value === 'knowledge') return comingSoonContents.positioning
  return comingSoonContents[currentSection.value]
})

async function ensureKnowledgeLoaded() {
  if (hasLoadedKnowledge.value) return
  hasLoadedKnowledge.value = true
  await loadAll()
}

onMounted(() => {
  const requestedSection = String(route.query.section || '')
  if (!assetSections.includes(requestedSection as AssetSection)) {
    void router.replace({
      path: route.path,
      query: { ...route.query, section: 'knowledge' }
    })
  }

  if (currentSection.value === 'knowledge') {
    void ensureKnowledgeLoaded()
    void loadEeatSummary()
  }

  if (currentSection.value === 'knowledge' && route.query.action === 'create_knowledge') {
    showDialog.value = true
    if (route.query.title) {
      knowledgeInitialForm.value.title = route.query.title as string
    }
    if (route.query.prompt) {
      knowledgeInitialForm.value.content = route.query.prompt as string
    }
    router.replace({ path: route.path, query: { section: 'knowledge' } })
  }
})

watch(currentSection, (section) => {
  if (section === 'knowledge') {
    void ensureKnowledgeLoaded()
  }
})

onUnmounted(cleanup)
</script>

<style scoped>
.brand-page {
  min-height: 100%;
  padding: 24px 30px 44px;
  background: #f7f8fc;
  color: #0f172a;
  box-sizing: border-box;
}

.brand-page > * + * {
  margin-top: 18px;
}

@media (max-width: 720px) {
  .brand-page {
    padding: 18px 16px 32px;
  }
}
</style>

<template>
  <div class="brand-page">
    <BrandHero @create="openCreateDialog" />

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

    <BrandAssetLibrary :brand-profile-id="currentProfile?.id" />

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
import { defineAsyncComponent, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BrandHero from './components/BrandHero.vue'
import BrandKnowledgeSection from './components/BrandKnowledgeSection.vue'
import BrandOverviewGrid from './components/BrandOverviewGrid.vue'
import BrandProfileCard from './components/BrandProfileCard.vue'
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

onMounted(() => {
  loadAll()
  if (route.query.action === 'create_knowledge') {
    showDialog.value = true
    if (route.query.title) {
      knowledgeInitialForm.value.title = route.query.title as string
    }
    if (route.query.prompt) {
      knowledgeInitialForm.value.content = route.query.prompt as string
    }
    router.replace({ path: route.path })
  }
})
onUnmounted(cleanup)
</script>

<style scoped>
.brand-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  color: #0f172a;
  box-sizing: border-box;
}
</style>

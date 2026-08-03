<template>
  <div>
    <div class="page-head">
      <div>
        <span>SITE CONFIG</span>
        <h1>品牌知识站</h1>
        <p>配置品牌知识站点的展示内容</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          新建站点
        </button>
      </div>
    </div>

    <div v-if="stats.total > 0" class="metric-cards">
      <div class="metric-card">
        <small>站点总数</small>
        <b>{{ stats.total }}</b>
      </div>
      <div class="metric-card success">
        <small>启用中</small>
        <b>{{ stats.active }}</b>
      </div>
      <div class="metric-card">
        <small>已停用</small>
        <b>{{ stats.inactive }}</b>
      </div>
      <div class="metric-card">
        <small>SEO配置站点</small>
        <b>{{ stats.seoConfigured }}</b>
      </div>
      <div class="metric-card">
        <small>SEO配置率</small>
        <b>{{ stats.seoRate }}%</b>
      </div>
    </div>

    <SiteConfigTable
      v-model:keyword="keyword"
      v-model:filter-status="filterStatus"
      :sites="filteredSites"
      :loading="loading"
      @toggle="handleToggle"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <SiteConfigDialog
      v-model="showDialog"
      :editing="!!editingSite"
      :saving="saving"
      :form="form"
      @submit="handleSave"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { SiteConfig, SiteConfigCreateRequest } from '@/api/site'
import { confirmAction, notifySuccess } from '@/utils/feedback'

import SiteConfigDialog from './components/SiteConfigDialog.vue'
import SiteConfigTable from './components/SiteConfigTable.vue'
import { useSitePage } from './composables/useSitePage'

const showDialog = ref(false)
const {
  sites,
  filteredSites,
  loading,
  editingSite,
  saving,
  form,
  keyword,
  filterStatus,
  stats,
  loadSites,
  resetFilters,
  toggleActive,
  prepareCreate,
  prepareEdit,
  saveSite,
  removeSite
} = useSitePage()

onMounted(loadSites)

function openCreateDialog() {
  prepareCreate()
  showDialog.value = true
}

function openEditDialog(site: SiteConfig) {
  prepareEdit(site)
  showDialog.value = true
}

async function handleToggle(site: SiteConfig) {
  const toggled = await toggleActive(site)
  if (toggled) {
    notifySuccess(site.isActive ? '站点已启用' : '站点已停用')
  }
}

async function handleSave(payload: SiteConfigCreateRequest) {
  const saved = await saveSite(payload)
  if (saved) {
    showDialog.value = false
    notifySuccess(editingSite.value ? '站点配置已更新' : '品牌知识站已创建')
  }
}

async function handleDelete(site: SiteConfig) {
  const confirmed = await confirmAction(`确定要删除站点「${site.siteName}」吗？`, {
    title: '删除品牌知识站',
    confirmButtonText: '删除',
    tone: 'error'
  })
  if (!confirmed) return

  if (await removeSite(site)) {
    notifySuccess('品牌知识站已删除')
  }
}
</script>

<style scoped>
.metric-cards {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
  margin-bottom: 20px;
}

.metric-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 16px 18px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
}

.metric-card small {
  display: block;
  color: #64748b;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 6px;
}

.metric-card b {
  font-size: 26px;
  font-weight: 800;
  color: #0f172a;
}

.metric-card.success b {
  color: #047857;
}

@media (max-width: 1100px) {
  .metric-cards {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 700px) {
  .metric-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

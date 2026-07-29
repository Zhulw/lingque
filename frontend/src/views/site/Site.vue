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

    <SiteConfigTable
      :sites="sites"
      :loading="loading"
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
  loading,
  editingSite,
  saving,
  form,
  loadSites,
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

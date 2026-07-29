<template>
  <div>
    <div class="page-head">
      <div>
        <span>CHANNEL MANAGEMENT</span>
        <h1>渠道管理</h1>
        <p>管理内容发布渠道与合作资源</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          添加渠道
        </button>
      </div>
    </div>

    <MediaTable
      v-model:category="filterCategory"
      v-model:keyword="searchKeyword"
      :media-list="mediaList"
      :loading="loading"
      @search="loadMedia"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <MediaDialog
      v-model="showDialog"
      v-model:tags="tagsInput"
      :editing="!!editingMedia"
      :saving="saving"
      :form="form"
      @submit="handleSave"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import type { MediaCreateRequest, MediaOutlet } from '@/api/media'
import { confirmAction, notifySuccess } from '@/utils/feedback'

import MediaDialog from './components/MediaDialog.vue'
import MediaTable from './components/MediaTable.vue'
import { useMediaPage } from './composables/useMediaPage'

const showDialog = ref(false)
const route = useRoute()
const {
  mediaList,
  loading,
  searchKeyword,
  filterCategory,
  editingMedia,
  saving,
  tagsInput,
  form,
  loadMedia,
  prepareCreate,
  prepareEdit,
  saveMedia,
  removeMedia
} = useMediaPage()

onMounted(() => {
  if (route.query.search) {
    searchKeyword.value = String(route.query.search)
  }
  void loadMedia()
})

function openCreateDialog() {
  prepareCreate()
  showDialog.value = true
}

function openEditDialog(media: MediaOutlet) {
  prepareEdit(media)
  showDialog.value = true
}

async function handleSave(payload: MediaCreateRequest) {
  const saved = await saveMedia(payload, tagsInput.value)
  if (saved) {
    showDialog.value = false
    notifySuccess(editingMedia.value ? '渠道信息已更新' : '渠道已添加')
  }
}

async function handleDelete(media: MediaOutlet) {
  const confirmed = await confirmAction(
    `确定要删除渠道「${media.name}」吗？删除后无法恢复。`,
    { title: '删除渠道', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  if (await removeMedia(media)) {
    notifySuccess('渠道已删除')
  }
}
</script>

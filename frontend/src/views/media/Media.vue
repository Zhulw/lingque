<template>
  <div>
    <div class="page-head">
      <div>
        <span>MEDIA RESOURCES</span>
        <h1>媒体资源库</h1>
        <p>管理媒体渠道和供应商资源</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          添加媒体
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
import type { MediaCreateRequest, MediaOutlet } from '@/api/media'

import MediaDialog from './components/MediaDialog.vue'
import MediaTable from './components/MediaTable.vue'
import { useMediaPage } from './composables/useMediaPage'

const showDialog = ref(false)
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

onMounted(loadMedia)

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
  }
}

async function handleDelete(media: MediaOutlet) {
  if (confirm(`确定要删除媒体「${media.name}」吗？`)) {
    await removeMedia(media)
  }
}
</script>

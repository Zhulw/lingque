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

    <div class="media-stats">
      <div class="stat-card stat-primary">
        <span>渠道总数</span>
        <b>{{ stats.total }}</b>
        <small>全部发布渠道资源</small>
      </div>
      <div class="stat-card stat-success">
        <span>可用渠道</span>
        <b>{{ stats.available }}</b>
        <small>可直接投放的渠道</small>
      </div>
      <div class="stat-card">
        <span>付费官媒</span>
        <b>{{ stats.paidOfficial }}</b>
        <small>PAID_OFFICIAL</small>
      </div>
      <div class="stat-card">
        <span>第三方媒体</span>
        <b>{{ stats.thirdParty }}</b>
        <small>THIRD_PARTY</small>
      </div>
      <div class="stat-card">
        <span>商业媒体</span>
        <b>{{ stats.commercial }}</b>
        <small>COMMERCIAL</small>
      </div>
      <div class="stat-card">
        <span>自媒体平台</span>
        <b>{{ stats.selfMedia }}</b>
        <small>SELF_MEDIA</small>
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
      @create="openCreateDialog"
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
  stats,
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

<style scoped>
.media-stats {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 14px;
  margin-bottom: 20px;
}
@media (max-width: 1200px) {
  .media-stats { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 640px) {
  .media-stats { grid-template-columns: repeat(2, 1fr); }
}
.stat-card {
  padding: 16px 18px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid #e7ebe7;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
}
.stat-card span {
  display: block;
  font-size: 12px;
  color: #64748b;
  font-weight: 700;
  margin-bottom: 6px;
}
.stat-card b {
  display: block;
  font-size: 30px;
  line-height: 1.1;
  color: #0f172a;
}
.stat-card small {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #94a3b8;
}
.stat-card.stat-primary { border-color: #c7d2fe; background: linear-gradient(135deg, #eef2ff, #fff); }
.stat-card.stat-success { border-color: #a7f3d0; background: linear-gradient(135deg, #ecfdf5, #fff); }
</style>

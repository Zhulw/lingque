<template>
  <div class="media-page">
    <div class="page-head workspace-jade-card">
      <div class="head-left">
        <div class="eyebrow">
          <span class="seal-mark">媒</span>
          <span>AUTHORITATIVE MEDIA & ASSET HUB · 权威信源与媒体矩阵</span>
        </div>
        <h1>媒体与素材库</h1>
        <p>统一管理 128+ 家央媒/国家级信源、高权重垂直智库、科技商业门户与自媒体矩阵，为 GEO 内容提供最强信源背书。</p>
      </div>

      <div class="head-actions">
        <button class="primary-btn" @click="openCreateDialog">
          + 添加权威媒体渠道
        </button>
      </div>
    </div>

    <!-- 6 大渠道统计卡 -->
    <div class="media-stats">
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">🏛️</div>
        <div class="sc-content">
          <small>渠道总数</small>
          <b>{{ stats.total }} <span class="unit">家</span></b>
          <span class="sc-trend">全部收录资源</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">⚡</div>
        <div class="sc-content">
          <small>可用投放渠道</small>
          <b class="text-emerald">{{ stats.available }}</b>
          <span class="sc-trend emerald">即时一键分发</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">🎖️</div>
        <div class="sc-content">
          <small>中央权威媒体</small>
          <b class="text-gold">{{ stats.paidOfficial }}</b>
          <span class="sc-trend gold">Tier 1 国家信源</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">🌐</div>
        <div class="sc-content">
          <small>行业第三方媒体</small>
          <b>{{ stats.thirdParty }}</b>
          <span class="sc-trend">垂直智库</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">📰</div>
        <div class="sc-content">
          <small>商业科技门户</small>
          <b>{{ stats.commercial }}</b>
          <span class="sc-trend">高频搜索索引</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">📱</div>
        <div class="sc-content">
          <small>自媒体平台</small>
          <b>{{ stats.selfMedia }}</b>
          <span class="sc-trend">微信 / 知乎 / 百家号</span>
        </div>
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
.media-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 24px;
  padding: 28px 32px;
}

@media (max-width: 900px) {
  .page-head { flex-direction: column; }
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--lq-color-jade, #00F2B6);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

h1 {
  font-family: var(--lq-font-serif, "Noto Serif SC", serif);
  font-size: 24px;
  font-weight: 850;
  color: #0F172A !important;
  margin: 0 0 8px;
}

p {
  color: var(--lq-color-text-muted, #94A3B8) !important;
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

/* 6 大统计卡 */
.media-stats {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 14px;
}

@media (max-width: 1200px) {
  .media-stats { grid-template-columns: repeat(3, 1fr); }
}

@media (max-width: 640px) {
  .media-stats { grid-template-columns: repeat(2, 1fr); }
}

.stat-card {
  padding: 20px 18px;
  display: flex;
  align-items: center;
  gap: 14px;
}

.sc-icon {
  font-size: 22px;
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: rgba(21, 128, 61, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(21, 128, 61, 0.2);
}

.sc-content small {
  display: block;
  font-size: 11.5px;
  color: var(--lq-color-text-muted, #94A3B8);
  font-weight: 600;
}

.sc-content b {
  font-size: 26px;
  font-weight: 900;
  color: #0F172A !important;
  font-family: var(--lq-font-serif, serif);
  line-height: 1.2;
}

.unit { font-size: 13px; color: var(--lq-color-text-muted, #94A3B8); font-weight: normal; }

.sc-trend {
  display: block;
  font-size: 10.5px;
  color: var(--lq-color-text-muted, #94A3B8);
  margin-top: 2px;
}

.sc-trend.emerald, .text-emerald { color: var(--lq-color-jade, #00F2B6) !important; }
.sc-trend.gold, .text-gold { color: var(--lq-color-gold, #F59E0B) !important; }
</style>

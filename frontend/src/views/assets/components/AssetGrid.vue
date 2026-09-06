<template>
  <div class="asset-grid-wrap">
    <div v-if="loading" class="empty-state">素材加载中...</div>
    <div v-else-if="items.length === 0" class="empty-state">
      <span class="empty-icon">＋</span>
      <strong>暂无素材</strong>
      <span>上传企业资料、产品图片或案例文件</span>
      <button type="button" @click="$emit('upload')">上传素材</button>
    </div>

    <div v-else-if="viewMode === 'grid'" class="asset-grid">
      <article
        v-for="asset in items"
        :key="asset.id"
        class="asset-card"
        :class="{ selected: selectedIds.includes(asset.id) }"
      >
        <label class="select-box" @click.stop>
          <input
            type="checkbox"
            :checked="selectedIds.includes(asset.id)"
            @change="$emit('toggle', asset.id)"
          />
        </label>

        <button class="preview" type="button" @click="$emit('open', asset)">
          <img
            v-if="isImage(asset) && previewUrls[asset.id]"
            :src="previewUrls[asset.id]"
            :alt="asset.title"
          />
          <span v-else class="file-type">{{ fileBadge(asset) }}</span>
        </button>

        <div class="card-body">
          <button class="asset-title" type="button" @click="$emit('detail', asset)">
            {{ asset.title || asset.originalName || asset.fileName }}
          </button>
          <div class="asset-meta">
            <span>{{ roleLabel(asset.assetRole) }}</span>
            <span>{{ formatSize(asset.fileSize) }}</span>
          </div>
          <div class="asset-foot">
            <span>{{ formatDate(asset.updatedAt) }}</span>
            <button type="button" @click="$emit('detail', asset)">详情</button>
          </div>
        </div>
      </article>
    </div>

    <div v-else class="asset-list">
      <div class="list-head">
        <span></span><span>素材名称</span><span>用途</span><span>类型</span><span>大小</span><span>关联知识</span><span>更新时间</span><span>操作</span>
      </div>
      <div v-for="asset in items" :key="asset.id" class="list-row">
        <label class="list-check">
          <input
            type="checkbox"
            :checked="selectedIds.includes(asset.id)"
            @change="$emit('toggle', asset.id)"
          />
        </label>
        <button class="list-title" type="button" @click="$emit('detail', asset)">
          <span class="mini-badge">{{ fileBadge(asset) }}</span>
          <strong>{{ asset.title || asset.originalName || asset.fileName }}</strong>
        </button>
        <span>{{ roleLabel(asset.assetRole) }}</span>
        <span>{{ typeLabel(asset) }}</span>
        <span>{{ formatSize(asset.fileSize) }}</span>
        <span>{{ asset.knowledgeCount || 0 }} 条</span>
        <span>{{ formatDate(asset.updatedAt) }}</span>
        <div class="row-actions">
          <button type="button" @click="$emit('open', asset)">打开</button>
          <button type="button" @click="$emit('detail', asset)">详情</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { assetRoleLabels, type Asset } from '@/api/assets'

defineProps<{
  items: Asset[]
  loading: boolean
  viewMode: 'grid' | 'list'
  selectedIds: string[]
  previewUrls: Record<string, string>
}>()

defineEmits<{
  (event: 'toggle', id: string): void
  (event: 'open', asset: Asset): void
  (event: 'detail', asset: Asset): void
  (event: 'upload'): void
}>()

function isImage(asset: Asset) {
  return asset.assetType === 'image' || ['jpg', 'jpeg', 'png', 'webp', 'gif'].includes(String(asset.fileType).toLowerCase())
}

function fileBadge(asset: Asset) {
  return String(asset.fileType || asset.assetType || 'FILE').toUpperCase().slice(0, 4)
}

function roleLabel(role: Asset['assetRole']) {
  return assetRoleLabels[role] || role || '未分类'
}

function typeLabel(asset: Asset) {
  if (isImage(asset)) return '图片'
  if (asset.assetType === 'video') return '视频'
  return '文档'
}

function formatSize(value?: number) {
  const size = Number(value || 0)
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${Math.ceil(size / 1024)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

function formatDate(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 10)
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit' }).format(date)
}
</script>

<style scoped>
.asset-grid-wrap { min-width: 0; }

.asset-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
  padding: 18px;
}

.asset-card {
  position: relative;
  overflow: hidden;
  border: 1px solid #e2e8ec;
  border-radius: 12px;
  background: #fff;
  transition: border-color .16s ease, box-shadow .16s ease, transform .16s ease;
}

.asset-card:hover {
  border-color: #bad7d2;
  box-shadow: 0 10px 24px rgba(15, 43, 52, .08);
  transform: translateY(-1px);
}

.asset-card.selected { border-color: #0f766e; box-shadow: 0 0 0 2px rgba(15, 118, 110, .1); }

.select-box {
  position: absolute;
  z-index: 2;
  top: 10px;
  left: 10px;
  display: grid;
  width: 25px;
  height: 25px;
  place-items: center;
  border-radius: 7px;
  background: rgba(255, 255, 255, .92);
  box-shadow: 0 2px 8px rgba(15, 23, 42, .12);
}

input[type='checkbox'] { accent-color: #0f766e; }

.preview {
  display: grid;
  width: 100%;
  height: 150px;
  padding: 0;
  place-items: center;
  overflow: hidden;
  border: 0;
  border-bottom: 1px solid #edf0f2;
  background: #f1f5f5;
  cursor: pointer;
}

.preview img { width: 100%; height: 100%; object-fit: cover; }
.file-type, .mini-badge { color: #0f766e; font-size: 16px; font-weight: 800; letter-spacing: .05em; }
.card-body { padding: 13px; }

.asset-title,
.list-title {
  padding: 0;
  border: 0;
  background: transparent;
  color: #172033;
  text-align: left;
  cursor: pointer;
}

.asset-title {
  display: block;
  width: 100%;
  overflow: hidden;
  font-size: 14px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.asset-title:hover, .list-title:hover { color: #0f766e; }
.asset-meta, .asset-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; color: #7b8796; font-size: 12px; }
.asset-meta { margin-top: 8px; }
.asset-foot { margin-top: 12px; padding-top: 10px; border-top: 1px solid #eef1f3; }
.asset-foot button, .row-actions button { padding: 0; border: 0; background: transparent; color: #0f766e; cursor: pointer; }

.asset-list { padding: 0 16px 18px; overflow-x: auto; }
.list-head, .list-row { display: grid; grid-template-columns: 30px minmax(240px, 2fr) 110px 76px 90px 90px 110px 100px; align-items: center; gap: 12px; min-width: 960px; }
.list-head { height: 42px; border-bottom: 1px solid #dde4e8; color: #7b8796; font-size: 12px; }
.list-row { min-height: 62px; border-bottom: 1px solid #edf0f2; color: #526071; font-size: 13px; }
.list-title { display: flex; align-items: center; min-width: 0; gap: 10px; }
.list-title strong { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mini-badge { display: grid; width: 38px; height: 30px; flex: 0 0 auto; place-items: center; border-radius: 7px; background: #edf7f5; font-size: 10px; }
.row-actions { display: flex; gap: 12px; }

.empty-state {
  display: grid;
  min-height: 420px;
  padding: 40px;
  place-items: center;
  align-content: center;
  gap: 10px;
  color: #7b8796;
  font-size: 13px;
}

.empty-state strong { color: #334155; font-size: 15px; }
.empty-icon { display: grid; width: 48px; height: 48px; place-items: center; border: 1px solid #b9d8d3; border-radius: 50%; color: #0f766e; font-size: 27px; }
.empty-state button { height: 36px; padding: 0 14px; border: 0; border-radius: 8px; background: #0f766e; color: #fff; cursor: pointer; }

@media (max-width: 680px) {
  .asset-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; padding: 12px; }
  .preview { height: 120px; }
}
</style>

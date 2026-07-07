<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>媒体列表</h3>
        <p>所有媒体渠道资源</p>
      </div>
      <div class="page-actions">
        <select
          :value="category"
          class="filter-select"
          @change="updateCategory"
        >
          <option value="">全部分类</option>
          <option value="PAID_OFFICIAL">付费官媒</option>
          <option value="THIRD_PARTY">第三方媒体</option>
          <option value="COMMERCIAL">商业媒体</option>
          <option value="SELF_MEDIA">自媒体平台</option>
        </select>
        <input
          :value="keyword"
          placeholder="搜索媒体..."
          class="search-input"
          @input="updateKeyword"
          @keyup.enter="$emit('search')"
        />
      </div>
    </div>
    <div class="responsive-table">
      <table>
        <thead>
          <tr>
            <th>媒体编码</th>
            <th>媒体名称</th>
            <th>分类</th>
            <th>地区</th>
            <th>价格</th>
            <th>可用</th>
            <th>标签</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="media in mediaList" :key="media.id">
            <td><b>{{ media.code }}</b></td>
            <td>{{ media.name }}</td>
            <td><span class="badge neutral">{{ mediaCategoryLabels[media.category] || media.category }}</span></td>
            <td>{{ media.region || '-' }}</td>
            <td>{{ media.price != null ? '¥' + media.price : '-' }}</td>
            <td><span :class="['badge', media.isAvailable ? 'success' : 'neutral']">{{ media.isAvailable ? '可用' : '停用' }}</span></td>
            <td>
              <span v-for="tag in (media.tags || []).slice(0, 3)" :key="tag" class="badge neutral">{{ tag }}</span>
            </td>
            <td class="row-actions">
              <button @click="$emit('edit', media)" title="编辑">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                </svg>
              </button>
              <button @click="$emit('delete', media)" title="删除">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M3 6h18"></path><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                </svg>
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-if="!loading && mediaList.length === 0" class="empty">暂无媒体资源</div>
  </section>
</template>

<script setup lang="ts">
import { mediaCategoryLabels, type MediaOutlet } from '@/api/media'

defineProps<{
  mediaList: MediaOutlet[]
  loading: boolean
  category: string
  keyword: string
}>()

const emit = defineEmits<{
  (event: 'update:category', value: string): void
  (event: 'update:keyword', value: string): void
  (event: 'search'): void
  (event: 'edit', media: MediaOutlet): void
  (event: 'delete', media: MediaOutlet): void
}>()

function updateCategory(event: Event) {
  const target = event.target as HTMLSelectElement
  emit('update:category', target.value)
  emit('search')
}

function updateKeyword(event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:keyword', target.value)
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 180px; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
</style>

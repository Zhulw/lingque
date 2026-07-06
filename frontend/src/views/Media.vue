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

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>媒体列表</h3>
          <p>所有媒体渠道资源</p>
        </div>
        <div class="page-actions">
          <select v-model="filterCategory" class="filter-select" @change="loadMedia">
            <option value="">全部分类</option>
            <option value="PAID_OFFICIAL">付费官媒</option>
            <option value="THIRD_PARTY">第三方媒体</option>
            <option value="COMMERCIAL">商业媒体</option>
            <option value="SELF_MEDIA">自媒体平台</option>
          </select>
          <input v-model="searchKeyword" placeholder="搜索媒体..." class="search-input" @keyup.enter="loadMedia" />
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
                <button @click="openEditDialog(media)" title="编辑">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="handleDelete(media)" title="删除">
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

    <div v-if="showDialog" class="dialog-overlay" @click.self="showDialog = false">
      <div class="dialog dialog-large">
        <h3>{{ editingMedia ? '编辑媒体' : '添加媒体' }}</h3>
        <div class="dialog-field">
          <label>媒体编码 *</label>
          <input v-model="form.code" placeholder="请输入媒体编码" :disabled="!!editingMedia" />
        </div>
        <div class="dialog-field">
          <label>媒体名称 *</label>
          <input v-model="form.name" placeholder="请输入媒体名称" />
        </div>
        <div class="dialog-field">
          <label>分类 *</label>
          <select v-model="form.category" class="filter-select" style="width:100%">
            <option value="PAID_OFFICIAL">付费官媒</option>
            <option value="THIRD_PARTY">第三方媒体</option>
            <option value="COMMERCIAL">商业媒体</option>
            <option value="SELF_MEDIA">自媒体平台</option>
          </select>
        </div>
        <div class="dialog-field">
          <label>地区</label>
          <input v-model="form.region" placeholder="如：北京/上海" />
        </div>
        <div class="dialog-field">
          <label>价格</label>
          <input type="number" v-model="form.price" placeholder="媒体价格" />
        </div>
        <div class="dialog-field">
          <label>交付时间</label>
          <input v-model="form.deliveryTime" placeholder="如：3-5个工作日" />
        </div>
        <div class="dialog-field">
          <label>标签（逗号分隔）</label>
          <input v-model="tagsInput" placeholder="科技,财经,新闻" />
        </div>
        <div class="dialog-field">
          <label>备注</label>
          <textarea v-model="form.notes" rows="2" placeholder="备注信息"></textarea>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getMediaPage, createMedia, updateMedia, deleteMedia, mediaCategoryLabels, type MediaOutlet, type MediaCategory, type MediaCreateRequest } from '@/api/media'

const mediaList = ref<MediaOutlet[]>([])
const loading = ref(true)
const searchKeyword = ref('')
const filterCategory = ref('')
const showDialog = ref(false)
const editingMedia = ref<MediaOutlet | null>(null)
const saving = ref(false)
const tagsInput = ref('')

const form = ref<MediaCreateRequest>({
  code: '', name: '', category: 'PAID_OFFICIAL', region: '', price: 0, deliveryTime: '', notes: '', isAvailable: true
})

onMounted(async () => {
  await loadMedia()
})

async function loadMedia() {
  loading.value = true
  try {
    const result = await getMediaPage({
      pageNo: 1, pageSize: 50,
      category: (filterCategory.value || undefined) as MediaCategory | undefined,
      keyword: searchKeyword.value || undefined
    })
    mediaList.value = result.records
  } catch {
    mediaList.value = []
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingMedia.value = null
  form.value = { code: '', name: '', category: 'PAID_OFFICIAL', region: '', price: 0, deliveryTime: '', notes: '', isAvailable: true }
  tagsInput.value = ''
  showDialog.value = true
}

function openEditDialog(media: MediaOutlet) {
  editingMedia.value = media
  form.value = {
    code: media.code, name: media.name, category: media.category,
    region: media.region, price: media.price, deliveryTime: media.deliveryTime,
    notes: media.notes, isAvailable: media.isAvailable
  }
  tagsInput.value = (media.tags || []).join(',')
  showDialog.value = true
}

async function handleSave() {
  if (!form.value.code || !form.value.name) return
  saving.value = true
  try {
    const tags = tagsInput.value.split(',').map(t => t.trim()).filter(t => t)
    const data = { ...form.value, tags }
    if (editingMedia.value) {
      await updateMedia(editingMedia.value.id, data)
    } else {
      await createMedia(data)
    }
    showDialog.value = false
    await loadMedia()
  } catch (error: unknown) {
    const err = error as Error
    console.error('保存失败:', err.message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(media: MediaOutlet) {
  if (confirm(`确定要删除媒体「${media.name}」吗？`)) {
    try {
      await deleteMedia(media.id)
      await loadMedia()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 180px; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 400px; max-width: 90vw; }
.dialog-large { width: 560px; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field textarea, .dialog-field select { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field textarea:focus { border-color: #29a78f; }
.dialog-field input:disabled { background: #f5f5f5; color: #999; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>

<template>
  <div>
    <div class="page-head">
      <div>
        <span>PUBLISH CONTENT</span>
        <h1>发布文章</h1>
        <p>选择媒体渠道发布内容</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="showCreateDialog = true">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          创建发布任务
        </button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>发布任务</h3>
          <p>所有待发布和已发布的任务</p>
        </div>
        <div class="page-actions">
          <select v-model="filterStatus" class="filter-select" @change="loadTasks">
            <option value="">全部状态</option>
            <option value="PENDING">待发布</option>
            <option value="PUBLISHED">已发布</option>
            <option value="FAILED">发布失败</option>
            <option value="COMPLETED">已完成</option>
          </select>
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务标题</th>
              <th>文章ID</th>
              <th>媒体ID</th>
              <th>价格</th>
              <th>状态</th>
              <th>发布链接</th>
              <th>创建时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="task in tasks" :key="task.id">
              <td><b>{{ task.title || '-' }}</b></td>
              <td>{{ task.articleId || '-' }}</td>
              <td>{{ task.mediaOutletId || '-' }}</td>
              <td>{{ task.price != null ? '¥' + task.price : '-' }}</td>
              <td><span :class="['badge', getStatusClass(task.status)]">{{ getStatusLabel(task.status) }}</span></td>
              <td>
                <a v-if="task.publishUrl" :href="task.publishUrl" target="_blank" style="color:#29a78f">查看链接</a>
                <span v-else>-</span>
              </td>
              <td>{{ formatDate(task.createdAt) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && tasks.length === 0" class="empty">暂无发布任务</div>
    </section>

    <div v-if="showCreateDialog" class="dialog-overlay" @click.self="showCreateDialog = false">
      <div class="dialog dialog-large">
        <h3>创建发布任务</h3>
        <div class="dialog-field">
          <label>任务标题</label>
          <input v-model="form.title" placeholder="请输入任务标题" />
        </div>
        <div class="dialog-field">
          <label>文章ID</label>
          <input type="number" v-model="form.articleId" placeholder="关联文章ID" />
        </div>
        <div class="dialog-field">
          <label>媒体ID</label>
          <input type="number" v-model="form.mediaOutletId" placeholder="关联媒体ID" />
        </div>
        <div class="dialog-field">
          <label>价格</label>
          <input type="number" v-model="form.price" placeholder="发布价格" />
        </div>
        <div class="dialog-field">
          <label>内容</label>
          <textarea v-model="form.content" rows="4" placeholder="发布内容（可选）"></textarea>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showCreateDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleCreate" :disabled="creating">{{ creating ? '创建中...' : '创建任务' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getPublishingTasks, createPublishingTask, type PublishingTask, type PublishingTaskCreateRequest } from '@/api/publishing'

const tasks = ref<PublishingTask[]>([])
const loading = ref(true)
const filterStatus = ref('')
const showCreateDialog = ref(false)
const creating = ref(false)

const form = ref<PublishingTaskCreateRequest>({ title: '', articleId: undefined, mediaOutletId: undefined, price: undefined, content: '' })

onMounted(async () => {
  await loadTasks()
})

async function loadTasks() {
  loading.value = true
  try {
    const result = await getPublishingTasks({ pageNo: 1, pageSize: 50, status: filterStatus.value || undefined })
    tasks.value = result.records
  } catch {
    tasks.value = []
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  creating.value = true
  try {
    await createPublishingTask(form.value)
    showCreateDialog.value = false
    form.value = { title: '', articleId: undefined, mediaOutletId: undefined, price: undefined, content: '' }
    await loadTasks()
  } catch (error: unknown) {
    const err = error as Error
    console.error('创建失败:', err.message)
  } finally {
    creating.value = false
  }
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

function getStatusClass(status: string) {
  const map: Record<string, string> = { PENDING: 'gold', PUBLISHED: 'success', FAILED: 'danger', COMPLETED: 'success' }
  return map[status] || 'neutral'
}

function getStatusLabel(status: string) {
  const map: Record<string, string> = { PENDING: '待发布', PUBLISHED: '已发布', FAILED: '发布失败', COMPLETED: '已完成' }
  return map[status] || status
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 400px; max-width: 90vw; }
.dialog-large { width: 560px; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field textarea { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field textarea:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>

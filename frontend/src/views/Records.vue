<template>
  <div>
    <div class="page-head">
      <div>
        <span>PUBLISH RECORDS</span>
        <h1>发布记录</h1>
        <p>查看历史发布任务和状态</p>
      </div>
    </div>

    <div class="metric-grid" v-if="records.length > 0">
      <article class="metric">
        <small>总记录数</small>
        <strong>{{ totalCount }}</strong>
      </article>
      <article class="metric">
        <small>已发布</small>
        <strong>{{ publishedCount }}</strong>
      </article>
      <article class="metric">
        <small>待发布</small>
        <strong>{{ pendingCount }}</strong>
      </article>
      <article class="metric">
        <small>失败</small>
        <strong>{{ failedCount }}</strong>
      </article>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>发布记录列表</h3>
          <p>所有历史发布任务记录</p>
        </div>
        <div class="page-actions">
          <select v-model="filterStatus" class="filter-select" @change="loadRecords">
            <option value="">全部状态</option>
            <option value="PENDING">待发布</option>
            <option value="PUBLISHED">已发布</option>
            <option value="FAILED">发布失败</option>
            <option value="COMPLETED">已完成</option>
          </select>
          <input v-model="searchKeyword" placeholder="搜索记录..." class="search-input" @keyup.enter="loadRecords" />
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务ID</th>
              <th>标题</th>
              <th>文章ID</th>
              <th>媒体ID</th>
              <th>状态</th>
              <th>价格</th>
              <th>发布链接</th>
              <th>错误信息</th>
              <th>创建时间</th>
              <th>更新时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in records" :key="record.id">
              <td><b>{{ record.id }}</b></td>
              <td>{{ record.title || '-' }}</td>
              <td>{{ record.articleId || '-' }}</td>
              <td>{{ record.mediaOutletId || '-' }}</td>
              <td><span :class="['badge', getStatusClass(record.status)]">{{ getStatusLabel(record.status) }}</span></td>
              <td>{{ record.price != null ? '¥' + record.price : '-' }}</td>
              <td>
                <a v-if="record.publishUrl" :href="record.publishUrl" target="_blank" style="color:#29a78f">查看</a>
                <span v-else>-</span>
              </td>
              <td><small v-if="record.errorMessage" style="color:#dc2626">{{ record.errorMessage }}</small><span v-else>-</span></td>
              <td>{{ formatDate(record.createdAt) }}</td>
              <td>{{ formatDate(record.updatedAt) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && records.length === 0" class="empty">暂无发布记录</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { getPublishingTasks, type PublishingTask } from '@/api/publishing'

const records = ref<PublishingTask[]>([])
const loading = ref(true)
const filterStatus = ref('')
const searchKeyword = ref('')

const totalCount = computed(() => records.value.length)
const publishedCount = computed(() => records.value.filter(r => r.status === 'PUBLISHED' || r.status === 'COMPLETED').length)
const pendingCount = computed(() => records.value.filter(r => r.status === 'PENDING').length)
const failedCount = computed(() => records.value.filter(r => r.status === 'FAILED').length)

onMounted(async () => {
  await loadRecords()
})

async function loadRecords() {
  loading.value = true
  try {
    const result = await getPublishingTasks({
      pageNo: 1, pageSize: 50,
      status: filterStatus.value || undefined,
      keyword: searchKeyword.value || undefined
    })
    records.value = result.records
  } catch {
    records.value = []
  } finally {
    loading.value = false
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
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 180px; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
</style>

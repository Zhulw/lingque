<template>
  <div class="records-page">
    <section class="hero-card">
      <div>
        <div class="eyebrow">PUBLISH RECORDS</div>
        <h1>发布记录</h1>
        <p>记录文章发布渠道、公开链接、发布时间和发布状态，为后续 AI 可见度回测提供依据。</p>
      </div>
      <button class="secondary-btn" type="button" @click="loadRecords">刷新记录</button>
    </section>

    <section class="records-card">
      <div class="card-head">
        <div>
          <h2>发布流水</h2>
          <p>当前已接入站内知识库发布，后续可扩展公众号、B2B 平台、媒体资源和自动发布。</p>
        </div>
      </div>

      <div class="filters">
        <input v-model="keyword" placeholder="搜索文章标题" @keyup.enter="loadRecords" />

        <select v-model="channel" @change="loadRecords">
          <option value="">全部渠道</option>
          <option value="SITE">站内知识库</option>
        </select>

        <select v-model="status" @change="loadRecords">
          <option value="">全部状态</option>
          <option value="success">发布成功</option>
          <option value="failed">发布失败</option>
        </select>

        <button class="secondary-btn" type="button" @click="loadRecords">查询</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="records.length === 0" class="empty">暂无发布记录。请先在“发布文章”中发布一篇文章。</div>

      <p v-if="errorText" class="error-text">{{ errorText }}</p>

      <div v-else class="record-list">
        <article v-for="record in records" :key="record.id" class="record-item">
          <div class="record-main">
            <div class="item-top">
              <span>{{ record.channelName || channelLabel(record.channel) }}</span>
              <span :class="['status-pill', record.publishStatus === 'success' ? 'success' : 'failed']">
                {{ statusLabel(record.publishStatus) }}
              </span>
              <span>{{ formatDate(record.publishedAt || record.createdAt) }}</span>
            </div>

            <h3>{{ record.articleTitle || '未命名文章' }}</h3>

            <p v-if="record.publicPath" class="path">{{ record.publicPath }}</p>
            <p v-if="record.errorMessage" class="error-line">{{ record.errorMessage }}</p>
          </div>

          <div class="actions">
            <a
              v-if="record.publicPath && record.publishStatus === 'success'"
              class="secondary-btn"
              :href="record.publicPath"
              target="_blank"
            >
              查看公开页
            </a>

            <button
              class="primary-btn"
              type="button"
              :disabled="recheckingId === record.id || record.publishStatus !== 'success'"
              @click="startRecheck(record)"
            >
              {{ recheckingId === record.id ? '发起中...' : '发起回测' }}
            </button>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPublishRecords, startArticleRecheck, type ArticlePublishRecord } from '@/api/content'

const router = useRouter()

const records = ref<ArticlePublishRecord[]>([])
const keyword = ref('')
const channel = ref('')
const status = ref('')
const loading = ref(false)
const recheckingId = ref('')
const errorText = ref('')

onMounted(() => {
  loadRecords()
})

async function loadRecords() {
  loading.value = true
  try {
    records.value = await getPublishRecords({
      keyword: keyword.value || undefined,
      channel: channel.value || undefined,
      status: status.value || undefined
    })
  } catch {
    records.value = []
  } finally {
    loading.value = false
  }
}

async function startRecheck(record: ArticlePublishRecord) {
  if (!record.articleId) return

  recheckingId.value = record.id
  errorText.value = ''

  try {
    const run = await startArticleRecheck(record.articleId, {
      publishRecordId: record.id,
      questionSource: 'keyword_question_library',
      priorityMax: 2,
      questionLimit: 5,
      providers: ['deepseek'],
      manualQuestions: []
    })

    router.push(`/workspace/recheck/${run.runId}`)
  } catch (error: any) {
    errorText.value = error?.message || '发起回测失败'
  } finally {
    recheckingId.value = ''
  }
}

function channelLabel(value: string) {
  const map: Record<string, string> = {
    SITE: '站内知识库'
  }
  return map[value] || value || '-'
}

function statusLabel(value: string) {
  const map: Record<string, string> = {
    success: '发布成功',
    failed: '发布失败'
  }
  return map[value] || value || '-'
}

function formatDate(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.records-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}

.hero-card,
.records-card,
.record-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 900;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
}

.hero-card p,
.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.records-card {
  margin-top: 18px;
  padding: 24px;
}

.card-head {
  margin-bottom: 18px;
}

.filters {
  display: grid;
  grid-template-columns: minmax(280px, 1fr) 180px 160px auto;
  gap: 12px;
  margin-bottom: 18px;
}

input,
select {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
}

.primary-btn,
.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  text-decoration: none;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.primary-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.empty {
  padding: 36px;
  text-align: center;
  color: #64748b;
}

.record-list {
  display: grid;
  gap: 14px;
}

.record-item {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  padding: 18px;
}

.record-main {
  min-width: 0;
}

.item-top {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.item-top span,
.status-pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 800;
}

.status-pill.success {
  background: #dcfce7;
  color: #166534;
}

.status-pill.failed {
  background: #fee2e2;
  color: #b91c1c;
}

.record-item h3 {
  margin-top: 12px;
  font-size: 18px;
  line-height: 1.5;
}

.path {
  margin-top: 10px;
  color: #2563eb;
  font-size: 13px;
  word-break: break-all;
}

.error-line {
  margin-top: 10px;
  color: #dc2626;
  font-size: 13px;
  word-break: break-all;
}

.error-text {
  margin-bottom: 16px;
  color: #dc2626;
  font-weight: 900;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

@media (max-width: 900px) {
  .hero-card,
  .record-item {
    flex-direction: column;
  }

  .filters {
    grid-template-columns: 1fr;
  }

  .actions {
    justify-content: flex-start;
  }
}
</style>

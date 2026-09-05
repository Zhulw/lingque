<template>
  <div class="records-page">
    <!-- 头部横幅 -->
    <section class="hero-card">
      <div class="hero-left">
        <div class="eyebrow">
          <span class="eyebrow-chip">✦ 效果回测</span>
          <span>ARTICLE RECHECK · 已发布内容真实回测</span>
        </div>
        <h1>文章发布与效果回测</h1>
        <p>查看真实发布记录，并针对已发布文章发起多模型问答回测。</p>
      </div>
      <div class="hero-actions">
        <button class="primary-btn" type="button" @click="loadRecords">↻ 刷新回测数据</button>
      </div>
    </section>


    <!-- 筛选过滤栏与回测记录列表 -->
    <section class="panel-section">
      <div class="panel-head">
        <div class="ph-title">
          <span class="ph-dot"></span>
          <div>
            <h3>发布资产回测清单</h3>
            <p>已发布的结构化文章与各渠道推送记录，可随时发起单篇全网大模型多轮巡检回测。</p>
          </div>
        </div>
        <div class="ph-actions">
          <input
            v-model="filterKeyword"
            placeholder="搜索文章标题或关键词..."
            class="filter-input"
            @keyup.enter="loadRecords"
          />
          <select v-model="filterStatus" class="filter-select" @change="loadRecords">
            <option value="">全部发布状态</option>
            <option value="success">发布成功 (可回测)</option>
            <option value="failed">发布失败</option>
          </select>
        </div>
      </div>

      <div v-if="loading" class="loading-state">
        <span class="loading-spinner"></span>
        <span>正在加载发布记录...</span>
      </div>
      <div v-else-if="records.length === 0" class="empty-state">
        <div class="empty-icon">📈</div>
        <p>暂无发布记录。请先在「全渠道发布中心」发布文章。</p>
      </div>
      <div v-else class="records-grid">
        <div
          v-for="record in records"
          :key="record.id"
          class="record-item-card"
        >
          <div class="rec-top">
            <div class="rec-channel-tags">
              <span class="channel-pill">{{ record.channelName || channelLabel(record.channel || '') }}</span>
              <span class="status-pill" :class="record.publishStatus === 'success' ? 'pill-success' : 'pill-failed'">
                {{ statusLabel(record.publishStatus) }}
              </span>
              <span class="time-tag">{{ formatDate(record.publishedAt || record.createdAt) }}</span>
            </div>
          </div>

          <h3 class="rec-title">{{ record.articleTitle || '未命名 GEO 文章资产' }}</h3>

          <div v-if="record.publicPath" class="rec-path">
            <span>公开信源链接: </span>
            <a :href="record.publicPath" target="_blank" rel="noopener">{{ record.publicPath }}</a>
          </div>

          <div class="rec-actions">
            <a
              v-if="record.publicPath && record.publishStatus === 'success'"
              class="secondary-btn btn-sm"
              :href="record.publicPath"
              target="_blank"
            >
              🔗 查看公开页
            </a>
            <button
              v-if="record.publishStatus === 'failed'"
              class="retry-btn btn-sm"
              :disabled="retryingIds.has(String(record.id))"
              @click="handleRetry(record)"
            >
              {{ retryingIds.has(String(record.id)) ? '重试中...' : '重试发布' }}
            </button>
            <button
              class="primary-btn btn-sm"
              :disabled="recheckingId === String(record.id) || record.publishStatus !== 'success'"
              @click="handleRecheck(record)"
            >
              {{ recheckingId === String(record.id) ? '正在多模型回测...' : '⚡ 发起全网多模型回测' }}
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { ArticlePublishRecord } from '@/api/content'
import { getPublishRecords, retryPublishRecord, startArticleRecheck } from '@/api/content'
import { notifyError, notifySuccess } from '@/utils/feedback'
const router = useRouter()

const records = ref<ArticlePublishRecord[]>([])
const loading = ref(false)
const recheckingId = ref('')
const retryingIds = ref(new Set<string>())

const filterKeyword = ref('')
const filterChannel = ref('')
const filterStatus = ref('')


async function loadRecords() {
  loading.value = true
  try {
    const list = await getPublishRecords({
      channel: filterChannel.value || undefined,
      status: filterStatus.value || undefined,
      keyword: filterKeyword.value || undefined
    })
    records.value = list
  } catch (err: any) {
    notifyError(err, '加载回测记录失败')
  } finally {
    loading.value = false
  }
}

function channelLabel(channel?: string) {
  if (!channel) return '未知渠道'
  const map: Record<string, string> = {
    WECHAT_OFFICIAL: '微信公众号',
    ZHIHU: '知乎专栏',
    BAIDU_BAI_JIA_HAO: '百家号',
    TOUTIAO: '今日头条',
    XIAOHONGSHU: '小红书',
    WEBSITE_RSS: '官方网站 (llms.txt)'
  }
  return map[channel] || channel
}

function statusLabel(status?: string) {
  if (!status) return '未知状态'
  const map: Record<string, string> = {
    success: '发布成功',
    failed: '发布失败',
    pending: '排期中'
  }
  return map[status] || status
}

function formatDate(dateStr?: string) {
  if (!dateStr) return '--'
  return dateStr.slice(0, 16).replace('T', ' ')
}

async function handleRetry(record: ArticlePublishRecord) {
  retryingIds.value.add(String(record.id))
  try {
    await retryPublishRecord(record.id)
    notifySuccess('已提交重试任务')
    await loadRecords()
  } catch (err: any) {
    notifyError(err, '重试失败')
  } finally {
    retryingIds.value.delete(String(record.id))
  }
}

async function handleRecheck(record: ArticlePublishRecord) {
  recheckingId.value = String(record.id)
  try {
    const run = await startArticleRecheck(record.articleId, {
      publishRecordId: String(record.id),
      questionLimit: 5,
      priorityMax: 2
    })
    await router.push(`/workspace/recheck/${run.runId}`)
  } catch (err: any) {
    notifyError(err, '发起回测失败')
  } finally {
    recheckingId.value = ''
  }
}

onMounted(loadRecords)
</script>

<style scoped>
.records-page { display: flex; flex-direction: column; gap: 20px; }

.hero-card {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 24px;
  padding: 28px 32px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  box-shadow: var(--lq-shadow-sm);
}

@media (max-width: 900px) { .hero-card { flex-direction: column; } }

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #4F46E5;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 8px;
}

.eyebrow-chip {
  padding: 2px 8px;
  border-radius: 6px;
  background: #EEF2FF;
  border: 1px solid #C7D2FE;
  font-weight: 800;
}

h1 {
  font-size: 24px;
  font-weight: 800;
  color: #0F172A !important;
  margin: 0 0 8px;
  letter-spacing: -0.015em;
}

p {
  color: #64748B !important;
  font-size: 13.5px;
  line-height: 1.6;
  margin: 0;
}

.hero-actions { display: flex; gap: 10px; }

.panel-section {
  padding: 24px 28px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  box-shadow: var(--lq-shadow-sm);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.ph-title { display: flex; align-items: flex-start; gap: 10px; }
.ph-dot { width: 8px; height: 8px; border-radius: 50%; background: #4F46E5; margin-top: 6px; }
.ph-title h3 { font-size: 17px; font-weight: 750; color: #0F172A !important; margin: 0; }
.ph-title p { font-size: 12px; color: #64748B !important; margin: 4px 0 0; }

.ph-actions { display: flex; gap: 10px; }
.filter-input, .filter-select {
  padding: 6px 12px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 12.5px;
  color: #0F172A;
  background: #FFFFFF;
}

.records-grid { display: flex; flex-direction: column; gap: 12px; }
.record-item-card {
  padding: 18px 22px;
  border-radius: 12px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  box-shadow: var(--lq-shadow-xs);
  transition: all var(--lq-transition-fast);
}

.record-item-card:hover {
  border-color: #CBD5E1;
  box-shadow: var(--lq-shadow-md);
  transform: translateY(-1px);
}

.rec-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; flex-wrap: wrap; gap: 8px; }
.rec-channel-tags { display: flex; align-items: center; gap: 8px; }
.channel-pill { font-size: 11.5px; padding: 2px 8px; border-radius: 4px; background: #EEF2FF; color: #4F46E5; border: 1px solid #C7D2FE; font-weight: 600; }
.status-pill { font-size: 11px; padding: 2px 6px; border-radius: 4px; font-weight: 700; }
.pill-success { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
.pill-failed { background: #FEF2F2; color: #EF4444; border: 1px solid #FECACA; }
.time-tag { font-size: 11.5px; color: #94A3B8; }


.rec-title { font-size: 15px; color: #0F172A !important; font-weight: 750; margin: 0 0 8px; }
.rec-path { font-size: 12px; color: #64748B; margin-bottom: 12px; }
.rec-path a { color: #4F46E5; font-weight: 600; }

.rec-actions { display: flex; justify-content: flex-end; gap: 8px; padding-top: 10px; border-top: 1px solid #F1F5F9; }
.retry-btn { padding: 5px 12px; border-radius: 6px; background: #FFFBEB; border: 1px solid #FDE68A; color: #D97706; font-size: 12px; font-weight: 700; cursor: pointer; }
.loading-state, .empty-state { padding: 48px; text-align: center; color: #64748B; }
.empty-icon { font-size: 32px; margin-bottom: 10px; }
</style>

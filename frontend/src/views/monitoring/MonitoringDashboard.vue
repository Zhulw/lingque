<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI VISIBILITY</span>
        <h1>AI 可见度监测</h1>
        <p>基于多模型批量检测，分析品牌在 AI 回答中的提及率、推荐率和竞品压制情况。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="loadRuns">刷新</button>
        <button class="btn btn-dark" type="button" @click="router.push('/workspace/monitoring/runs')">
          进入检测任务
        </button>
      </div>
    </div>

    <div class="metric-grid">
      <article class="metric">
        <div class="metric-top"><span>总分</span><em class="badge success">Score</em></div>
        <small>最新可见度评分</small>
        <strong>{{ latestScore }}</strong>
      </article>

      <article class="metric">
        <div class="metric-top"><span>提及</span><em class="badge neutral">Mention</em></div>
        <small>品牌提及率</small>
        <strong>{{ formatRate(latestRun?.brandMentionRate) }}%</strong>
      </article>

      <article class="metric">
        <div class="metric-top"><span>推荐</span><em class="badge gold">Recommend</em></div>
        <small>推荐倾向率</small>
        <strong>{{ formatRate(latestRun?.recommendRate) }}%</strong>
      </article>

      <article class="metric">
        <div class="metric-top"><span>任务</span><em class="badge neutral">Runs</em></div>
        <small>检测任务数</small>
        <strong>{{ total }}</strong>
      </article>
    </div>

    <section class="dashboard-grid">
      <div class="panel">
        <div class="panel-head">
          <div>
            <h3>最新检测任务</h3>
            <p>展示最近创建的 AI 可见度检测任务。</p>
          </div>
          <button class="text-btn" type="button" @click="router.push('/workspace/monitoring/runs')">查看全部</button>
        </div>

        <div class="responsive-table">
          <table>
            <thead>
              <tr>
                <th>任务</th>
                <th>品牌</th>
                <th>状态</th>
                <th>进度</th>
                <th>分数</th>
                <th>创建时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="run in runs" :key="run.id" @click="router.push(`/workspace/monitoring/runs/${run.id}`)" class="click-row">
                <td><b>{{ run.name }}</b><small>{{ run.industry || '-' }}</small></td>
                <td>{{ run.brandName }}</td>
                <td><span class="badge" :class="statusClass(run.status)">{{ statusText(run.status) }}</span></td>
                <td>{{ run.completedJobs || 0 }}/{{ run.totalJobs || 0 }}</td>
                <td>{{ scoreText(run.visibilityScore) }}</td>
                <td>{{ formatDate(run.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="!loading && runs.length === 0" class="empty">暂无检测任务</div>
        <div v-if="loading" class="empty">加载中...</div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <div>
            <h3>模型接入状态</h3>
            <p>当前优先使用已联通的三类国内模型。</p>
          </div>
        </div>

        <div class="platform-list">
          <div v-for="item in providers" :key="item.code">
            <span class="platform-icon">{{ item.name.slice(0, 1) }}</span>
            <b>{{ item.name }}</b>
            <strong>{{ item.enabled ? '可用' : '待配置' }}</strong>
            <small>{{ item.enabled ? '已联通' : '暂停验证' }}</small>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { formatBeijingTime } from '@/utils/datetime'
import { getVisibilityRuns, providerOptions, type VisibilityRun } from '@/api/visibility'

const router = useRouter()
const runs = ref<VisibilityRun[]>([])
const total = ref(0)
const loading = ref(false)
const providers = providerOptions

const latestRun = computed(() => runs.value[0] || null)
const latestScore = computed(() => scoreText(latestRun.value?.visibilityScore))

onMounted(loadRuns)

async function loadRuns() {
  loading.value = true
  try {
    const page = await getVisibilityRuns({ pageNo: 1, pageSize: 8 })
    runs.value = page.records || []
    total.value = page.total || 0
  } finally {
    loading.value = false
  }
}

function formatRate(value?: number) {
  if (value == null) return '0.00'
  return (Number(value) * 100).toFixed(2)
}

function scoreText(value?: number) {
  if (value == null) return '0'
  return Number(value).toFixed(0)
}

function formatDate(value?: string) {
  return formatBeijingTime(value)
}

function statusText(status: string) {
  const map: Record<string, string> = {
    pending: '待开始',
    running: '检测中',
    completed: '已完成',
    partial_failed: '部分失败',
    failed: '失败',
    cancelled: '已取消'
  }
  return map[status] || status
}

function statusClass(status: string) {
  if (status === 'completed') return 'success'
  if (status === 'failed' || status === 'partial_failed') return 'danger'
  if (status === 'running') return 'gold'
  return 'neutral'
}
</script>

<style scoped>
.click-row {
  cursor: pointer;
}
.click-row:hover {
  background: #f7f8f4;
}
.empty {
  padding: 24px;
  text-align: center;
  color: var(--muted);
}
</style>

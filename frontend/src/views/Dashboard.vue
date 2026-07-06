<template>
  <div class="geo-dashboard">
    <div class="hero-card">
      <div class="hero-main">
        <span class="eyebrow">LINGQUE GEO WORKSPACE</span>
        <h1>灵雀 GEO 增长工作台</h1>
        <p>
          围绕“企业知识资产 → AI 可见度诊断 → GEO 内容生成 → 站内发布 → 回测诊断”
          建立可追踪、可优化的 AI 搜索增长闭环。
        </p>

        <div class="hero-tags">
          <span>当前团队：{{ userName }}</span>
          <span>数据周期：近 30 天</span>
          <span>最近更新：{{ currentDate }}</span>
        </div>
      </div>

      <div class="hero-actions">
        <button class="btn btn-primary" type="button" @click="openRoute('/workspace/monitoring')">
          开始 AI 诊断
        </button>
        <button class="btn btn-ghost" type="button" @click="openRoute('/workspace/articles')">
          生成 GEO 内容
        </button>
      </div>
    </div>

    <div v-if="loading" class="dashboard-loading">
      正在加载灵雀 GEO 工作台数据...
    </div>

    <template v-else>
      <div class="metric-grid">
        <article v-for="metric in metricCards" :key="metric.label" class="metric-card" @click="openRoute(metric.route)">
          <div class="metric-head">
            <span class="metric-icon">{{ metric.icon }}</span>
            <span class="metric-status" :class="metric.statusClass">{{ metric.status }}</span>
          </div>
          <p>{{ metric.label }}</p>
          <strong>{{ metric.value }}</strong>
          <small>{{ metric.desc }}</small>
        </article>
      </div>

      <section class="workflow-card">
        <div class="section-head">
          <div>
            <span class="eyebrow">GEO CLOSED LOOP</span>
            <h2>核心增长闭环</h2>
          </div>
          <button class="text-btn" type="button" @click="openRoute('/workspace/records')">
            查看发布与回测 →
          </button>
        </div>

        <div class="workflow">
          <div v-for="(step, index) in workflowSteps" :key="step.title" class="workflow-step" @click="openRoute(step.route)">
            <div class="step-index">{{ index + 1 }}</div>
            <div>
              <h3>{{ step.title }}</h3>
              <p>{{ step.desc }}</p>
              <strong>{{ step.value }}</strong>
            </div>
          </div>
        </div>
      </section>

      <div class="dashboard-grid">
        <section class="panel panel-large">
          <div class="section-head">
            <div>
              <span class="eyebrow">VISIBILITY SIGNAL</span>
              <h2>AI 可见度趋势</h2>
              <p>用于观察品牌在 AI 回答中的提及、推荐和语义占位变化。</p>
            </div>
            <div class="legend">
              <span><i class="teal"></i>提及率</span>
              <span><i class="gold"></i>推荐率</span>
            </div>
          </div>

          <div class="line-chart">
            <svg viewBox="0 0 640 220" preserveAspectRatio="none">
              <line class="grid-line" x1="0" y1="40" x2="640" y2="40"></line>
              <line class="grid-line" x1="0" y1="90" x2="640" y2="90"></line>
              <line class="grid-line" x1="0" y1="140" x2="640" y2="140"></line>
              <line class="grid-line" x1="0" y1="190" x2="640" y2="190"></line>
              <polyline class="line teal-line" :points="mentionPoints"></polyline>
              <polyline class="line gold-line" :points="recommendPoints"></polyline>
            </svg>
          </div>

          <div class="axis">
            <span v-for="date in trendDates" :key="date">{{ date }}</span>
          </div>
        </section>

        <section class="panel">
          <div class="section-head compact">
            <div>
              <span class="eyebrow">NEXT ACTIONS</span>
              <h2>下一步建议</h2>
            </div>
          </div>

          <div class="action-list">
            <button v-for="item in nextActions" :key="item.title" type="button" @click="openRoute(item.route)">
              <span :class="['action-dot', item.level]"></span>
              <div>
                <strong>{{ item.title }}</strong>
                <small>{{ item.desc }}</small>
              </div>
              <i>→</i>
            </button>
          </div>
        </section>

        <section class="panel">
          <div class="section-head compact">
            <div>
              <span class="eyebrow">PLATFORM SIGNAL</span>
              <h2>平台表现</h2>
            </div>
          </div>

          <div class="platform-list">
            <div v-for="platform in platforms" :key="platform.name" class="platform-item">
              <span class="platform-icon">{{ platform.icon }}</span>
              <div>
                <strong>{{ platform.name }}</strong>
                <i><span :style="{ width: platform.score + '%' }"></span></i>
              </div>
              <b>{{ platform.score }}%</b>
            </div>
          </div>
        </section>

        <section class="panel panel-large">
          <div class="section-head">
            <div>
              <span class="eyebrow">RECENT ACTIVITY</span>
              <h2>最近发布动态</h2>
              <p>发布记录与回测任务是 GEO 闭环是否成立的关键证据。</p>
            </div>
            <button class="text-btn" type="button" @click="openRoute('/workspace/records')">
              查看全部 →
            </button>
          </div>

          <div class="activity-list">
            <div v-for="item in latestPublications" :key="item.id" class="activity-item">
              <div>
                <strong>{{ item.title }}</strong>
                <small>{{ item.platform }} · {{ item.time }}</small>
              </div>
              <span :class="['badge', item.statusClass || 'neutral']">{{ item.status }}</span>
            </div>
          </div>
        </section>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import {
  getDashboardOverview,
  getDefaultDashboardOverview,
  type DashboardOverview
} from '@/api/dashboard'

const router = useRouter()
const authStore = useAuthStore()

const userName = computed(() => authStore.displayName || '灵雀团队')
const loading = ref(false)
const overview = ref<DashboardOverview>(getDefaultDashboardOverview())

const data = computed(() => overview.value as any)

const currentDate = computed(() => {
  const now = new Date()
  return `${now.getMonth() + 1}月${now.getDate()}日`
})

onMounted(async () => {
  await loadDashboard()
})

async function loadDashboard() {
  loading.value = true
  try {
    overview.value = await getDashboardOverview()
  } catch (error) {
    console.warn('Dashboard overview fallback:', error)
    overview.value = getDefaultDashboardOverview()
  } finally {
    loading.value = false
  }
}

const metricCards = computed(() => {
  const metrics = data.value.metrics || {}

  return [
    {
      label: 'AI 可见度总分',
      value: `${toNumber(metrics.visibilityRate, 72)}%`,
      desc: '综合品牌提及、推荐倾向与语义占位',
      status: metrics.visibilityChange || '持续监测',
      statusClass: 'success',
      icon: '◈',
      route: '/workspace/monitoring'
    },
    {
      label: '品牌知识资产',
      value: `${toNumber(metrics.knowledgeItemCount, 7)} 条`,
      desc: '企业事实、产品服务、FAQ、资质证明',
      status: '待持续补充',
      statusClass: 'warning',
      icon: '▦',
      route: '/workspace/brand'
    },
    {
      label: '关键词与问题库',
      value: `${toNumber(metrics.questionItemCount, 9)} 个`,
      desc: '核心词、用户问题、主题簇与搜索意图',
      status: '影响选题',
      statusClass: 'success',
      icon: '⌁',
      route: '/workspace/keywords'
    },
    {
      label: '已发布内容',
      value: `${toNumber(metrics.monthlyPublishedCount, 0)} 篇`,
      desc: '站内内容资产与发布记录',
      status: metrics.monthlyPublishedChange || '本月数据',
      statusClass: 'neutral',
      icon: '✦',
      route: '/workspace/records'
    },
    {
      label: '品牌被提及',
      value: `${toNumber(metrics.brandMentionCount, 0)} 次`,
      desc: 'AI 回答中出现明确品牌实体的次数',
      status: metrics.brandMentionChange || '基线数据',
      statusClass: 'success',
      icon: '◎',
      route: '/workspace/monitoring'
    },
    {
      label: '回测任务',
      value: `${toNumber(metrics.recheckRunCount, 2)} 次`,
      desc: '发布后用问题库模拟用户提问并评估效果',
      status: '闭环关键',
      statusClass: 'warning',
      icon: '↻',
      route: '/workspace/records'
    }
  ]
})

const workflowSteps = computed(() => [
  {
    title: '企业知识库',
    desc: '沉淀品牌事实，限制 AI 创文边界',
    value: `${toNumber(data.value.metrics?.knowledgeItemCount, 7)} 条知识`,
    route: '/workspace/brand'
  },
  {
    title: 'AI 可见度诊断',
    desc: '检测品牌是否被提到、说准、推荐',
    value: `${toNumber(data.value.metrics?.visibilityRate, 72)}% 可见度`,
    route: '/workspace/monitoring'
  },
  {
    title: '内容生成',
    desc: '基于知识库和问题库生成 GEO 内容',
    value: '知识增强创文',
    route: '/workspace/articles'
  },
  {
    title: '站内发布',
    desc: '把文章变成可访问的内容资产',
    value: `${toNumber(data.value.metrics?.monthlyPublishedCount, 0)} 篇发布`,
    route: '/workspace/records'
  },
  {
    title: '回测诊断',
    desc: '验证发布后 AI 回答是否改善',
    value: `${toNumber(data.value.metrics?.recheckRunCount, 2)} 次回测`,
    route: '/workspace/records'
  }
])

const nextActions = computed(() => [
  {
    title: '补充品牌知识库',
    desc: '建议补充产品优势、客户案例、FAQ 和资质证明，减少 AI 幻觉。',
    level: 'warning',
    route: '/workspace/brand'
  },
  {
    title: '扩展问题库覆盖',
    desc: '围绕核心关键词沉淀真实用户问题，用于诊断、创文和回测。',
    level: 'success',
    route: '/workspace/keywords'
  },
  {
    title: '生成并发布 GEO 内容',
    desc: '优先围绕低覆盖问题生成定义型、FAQ 型和场景型文章。',
    level: 'primary',
    route: '/workspace/articles'
  },
  {
    title: '对已发布文章发起回测',
    desc: '用问题级明细判断品牌提及、准确性和推荐倾向是否改善。',
    level: 'danger',
    route: '/workspace/records'
  }
])

const platforms = computed(() => {
  const list = data.value.platforms
  if (Array.isArray(list) && list.length > 0) {
    return list
  }

  return [
    { name: 'DeepSeek', icon: 'D', score: 72 },
    { name: '通义千问', icon: 'Q', score: 64 },
    { name: '豆包', icon: '豆', score: 58 },
    { name: 'Kimi', icon: 'K', score: 52 }
  ]
})

const latestPublications = computed(() => {
  const list = data.value.latestPublications
  if (Array.isArray(list) && list.length > 0) {
    return list
  }

  return [
    {
      id: 'empty-1',
      title: '暂无最新发布记录',
      platform: '站内发布',
      time: '待发布',
      status: '待开始',
      statusClass: 'neutral'
    }
  ]
})

const trendDates = computed(() => {
  const dates = data.value.trends?.dates
  if (Array.isArray(dates) && dates.length > 0) return dates
  return ['D-6', 'D-5', 'D-4', 'D-3', 'D-2', 'D-1', 'Today']
})

const mentionPoints = computed(() => buildPolylinePoints(data.value.trends?.mentionRates || [28, 36, 42, 48, 56, 61, 72]))
const recommendPoints = computed(() => buildPolylinePoints(data.value.trends?.recommendRates || [18, 24, 28, 36, 42, 48, 56]))

function toNumber(value: unknown, fallback = 0) {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

function buildPolylinePoints(values: number[]) {
  const safeValues = values.length > 1 ? values : [0, 0]
  const width = 640
  const height = 220
  const padding = 24
  const max = Math.max(...safeValues, 100)
  const min = 0
  const step = width / (safeValues.length - 1)

  return safeValues
    .map((value, index) => {
      const x = index * step
      const ratio = (value - min) / (max - min || 1)
      const y = height - padding - ratio * (height - padding * 2)
      return `${x},${y}`
    })
    .join(' ')
}

function openRoute(path: string) {
  router.push(path)
}
</script>

<style scoped>
.geo-dashboard {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 28px;
  padding: 28px;
  border-radius: 28px;
  background:
    radial-gradient(circle at top right, rgba(20, 184, 166, 0.22), transparent 34%),
    linear-gradient(135deg, #063f3a 0%, #0f766e 48%, #111827 100%);
  color: #ffffff;
  box-shadow: 0 22px 50px rgba(15, 118, 110, 0.18);
}

.hero-main h1 {
  margin: 8px 0 12px;
  font-size: 34px;
  line-height: 1.15;
  letter-spacing: -0.04em;
}

.hero-main p {
  max-width: 780px;
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  line-height: 1.8;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #0f766e;
}

.hero-card .eyebrow {
  color: #99f6e4;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 20px;
}

.hero-tags span {
  padding: 8px 12px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.86);
  background: rgba(255, 255, 255, 0.08);
}

.hero-actions {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  flex-shrink: 0;
}

.btn {
  height: 40px;
  padding: 0 18px;
  border: 0;
  border-radius: 999px;
  font-weight: 800;
  cursor: pointer;
}

.btn-primary {
  color: #064e3b;
  background: #ccfbf1;
}

.btn-ghost {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.13);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.dashboard-loading {
  padding: 36px;
  border-radius: 22px;
  background: #ffffff;
  color: #64748b;
  text-align: center;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}

.metric-card {
  padding: 18px;
  border-radius: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.metric-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 20px 42px rgba(15, 23, 42, 0.08);
}

.metric-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.metric-icon {
  display: inline-flex;
  width: 34px;
  height: 34px;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: #ecfdf5;
  color: #0f766e;
  font-weight: 900;
}

.metric-status {
  padding: 4px 8px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
}

.metric-status.success,
.badge.success {
  color: #047857;
  background: #d1fae5;
}

.metric-status.warning,
.badge.warning {
  color: #b45309;
  background: #fef3c7;
}

.metric-status.neutral,
.badge.neutral {
  color: #475569;
  background: #f1f5f9;
}

.metric-card p {
  margin: 16px 0 6px;
  color: #64748b;
  font-size: 13px;
}

.metric-card strong {
  display: block;
  font-size: 26px;
  color: #0f172a;
}

.metric-card small {
  display: block;
  margin-top: 8px;
  color: #94a3b8;
  line-height: 1.5;
}

.workflow-card,
.panel {
  padding: 22px;
  border-radius: 26px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.section-head h2 {
  margin: 5px 0 0;
  color: #0f172a;
  font-size: 20px;
}

.section-head p {
  margin: 8px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.section-head.compact {
  margin-bottom: 14px;
}

.text-btn {
  border: 0;
  background: transparent;
  color: #0f766e;
  font-weight: 800;
  cursor: pointer;
}

.workflow {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
}

.workflow-step {
  position: relative;
  padding: 18px;
  min-height: 150px;
  border-radius: 22px;
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 100%);
  border: 1px solid #e2e8f0;
  cursor: pointer;
}

.step-index {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #0f766e;
  color: #ffffff;
  display: grid;
  place-items: center;
  font-weight: 900;
}

.workflow-step h3 {
  margin: 14px 0 8px;
  color: #0f172a;
}

.workflow-step p {
  min-height: 44px;
  margin: 0;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.workflow-step strong {
  display: block;
  margin-top: 14px;
  color: #0f766e;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 18px;
}

.panel-large {
  min-height: 320px;
}

.legend {
  display: flex;
  gap: 14px;
  color: #64748b;
  font-size: 13px;
}

.legend i {
  display: inline-block;
  width: 18px;
  height: 4px;
  margin-right: 6px;
  border-radius: 999px;
  vertical-align: middle;
}

.legend .teal {
  background: #0f766e;
}

.legend .gold {
  background: #f59e0b;
}

.line-chart {
  height: 220px;
  margin-top: 8px;
}

.line-chart svg {
  width: 100%;
  height: 100%;
}

.grid-line {
  stroke: #e2e8f0;
  stroke-width: 1;
}

.line {
  fill: none;
  stroke-width: 4;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.teal-line {
  stroke: #0f766e;
}

.gold-line {
  stroke: #f59e0b;
}

.axis {
  display: flex;
  justify-content: space-between;
  color: #94a3b8;
  font-size: 12px;
}

.action-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-list button {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  background: #ffffff;
  cursor: pointer;
  text-align: left;
}

.action-list strong {
  display: block;
  color: #0f172a;
}

.action-list small {
  display: block;
  margin-top: 4px;
  color: #64748b;
  line-height: 1.5;
}

.action-list i {
  margin-left: auto;
  color: #0f766e;
  font-style: normal;
  font-weight: 900;
}

.action-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.action-dot.primary {
  background: #0f766e;
}

.action-dot.success {
  background: #22c55e;
}

.action-dot.warning {
  background: #f59e0b;
}

.action-dot.danger {
  background: #ef4444;
}

.platform-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.platform-item {
  display: grid;
  grid-template-columns: 34px 1fr 48px;
  gap: 12px;
  align-items: center;
}

.platform-icon {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: #f0fdfa;
  color: #0f766e;
  font-weight: 900;
}

.platform-item strong {
  color: #0f172a;
}

.platform-item i {
  display: block;
  height: 7px;
  margin-top: 8px;
  border-radius: 999px;
  background: #e2e8f0;
  overflow: hidden;
}

.platform-item i span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #0f766e, #14b8a6);
}

.platform-item b {
  color: #0f766e;
}

.activity-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.activity-item {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;
}

.activity-item:last-child {
  border-bottom: 0;
}

.activity-item strong {
  display: block;
  color: #0f172a;
}

.activity-item small {
  display: block;
  margin-top: 5px;
  color: #94a3b8;
}

.badge {
  align-self: flex-start;
  padding: 5px 9px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

@media (max-width: 1280px) {
  .metric-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .workflow {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .hero-card {
    flex-direction: column;
  }

  .hero-actions {
    flex-wrap: wrap;
  }

  .metric-grid,
  .workflow {
    grid-template-columns: 1fr;
  }
}
</style>

<template>
  <div>
    <div class="page-head">
      <div>
        <span>GROWTH OVERVIEW</span>
        <h1>早上好，{{ userName }}</h1>
        <p>近30天品牌在生成式搜索中的可见度持续增长。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button">
          近30天
        </button>
        <button class="btn btn-dark" type="button" @click="showCreatePlanDialog = true">
          创建内容计划
        </button>
      </div>
    </div>

    <div v-if="loading" class="dashboard-loading">正在加载驾驶舱数据...</div>

    <template v-else>
      <div class="metric-grid">
        <article v-for="metric in metricCards" :key="metric.label" class="metric">
          <div class="metric-top">
            <span class="metric-icon">{{ metric.icon }}</span>
            <span class="badge success">{{ metric.change }}</span>
          </div>
          <small>{{ metric.label }}</small>
          <strong>{{ metric.value }}</strong>
          <div class="spark">
            <i v-for="(height, index) in metric.spark" :key="index" :style="{ height: height + '%' }"></i>
          </div>
        </article>
      </div>

      <div class="dashboard-grid">
        <section class="panel dashboard-trend-panel">
          <div class="panel-head">
            <div>
              <h3>AI 可见度趋势</h3>
              <p>六个平台品牌提及率与推荐率</p>
            </div>
            <div class="legend">
              <span><i class="teal"></i>提及率</span>
              <span><i class="gold"></i>推荐率</span>
            </div>
          </div>

          <div class="line-chart">
            <svg viewBox="0 0 640 220" preserveAspectRatio="none">
              <line class="grid-lines" x1="0" y1="36" x2="640" y2="36"></line>
              <line class="grid-lines" x1="0" y1="82" x2="640" y2="82"></line>
              <line class="grid-lines" x1="0" y1="128" x2="640" y2="128"></line>
              <line class="grid-lines" x1="0" y1="174" x2="640" y2="174"></line>
              <polyline class="line teal" :points="mentionPoints"></polyline>
              <polyline class="line gold" :points="recommendPoints"></polyline>
            </svg>
          </div>

          <div class="axis">
            <span v-for="date in overview.trends.dates" :key="date">{{ date }}</span>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>平台表现</h3>
              <p>近30天监测样本</p>
            </div>
            <button class="icon-btn" type="button" title="更多">•••</button>
          </div>

          <div class="platform-list">
            <div v-for="platform in overview.platforms" :key="platform.name">
              <span class="platform-icon">{{ platform.icon }}</span>
              <b>{{ platform.name }}</b>
              <i><span :style="{ width: platform.score + '%' }"></span></i>
              <strong>{{ platform.score }}%</strong>
              <small>{{ platform.change }}</small>
            </div>
          </div>
        </section>

        <section class="panel dashboard-table-panel">
          <div class="panel-head">
            <div>
              <h3>最新发布动态</h3>
              <p>跨媒体任务实时状态</p>
            </div>
            <button class="text-btn" type="button" @click="openRoute('/workspace/records')">
              查看全部 →
            </button>
          </div>

          <div class="responsive-table">
            <table>
              <thead>
                <tr>
                  <th>文章 / 订单</th>
                  <th>媒体分类</th>
                  <th>发布平台</th>
                  <th>提交时间</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in overview.latestPublications" :key="item.id">
                  <td>
                    <b>{{ item.title }}</b>
                    <small>{{ item.orderNo }}</small>
                  </td>
                  <td>
                    <span class="badge neutral">{{ item.category }}</span>
                  </td>
                  <td>{{ item.platform }}</td>
                  <td>{{ item.time }}</td>
                  <td>
                    <span class="badge" :class="item.statusClass">{{ item.status }}</span>
                  </td>
                  <td>
                    <div class="row-actions">
                      <button type="button" title="查看">◎</button>
                      <button v-if="item.canOpen" type="button" title="打开">↗</button>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>待办与风险</h3>
              <p>需要团队处理的事项</p>
            </div>
          </div>

          <div class="todo-list">
            <div v-for="risk in overview.riskItems" :key="risk.id" @click="openRoute(risk.route)">
              <span :class="riskIconClass(risk.level)">{{ riskIcon(risk.level) }}</span>
              <p>
                <b>{{ risk.title }}</b>
                <small>{{ risk.desc }}</small>
              </p>
              <strong class="risk-arrow">→</strong>
            </div>
          </div>
        </section>
      </div>
    </template>

    <div v-if="showCreatePlanDialog" class="dialog-overlay" @click.self="showCreatePlanDialog = false">
      <div class="dialog">
        <h3>创建内容计划</h3>
        <div class="dialog-field">
          <label>计划名称</label>
          <input v-model="planForm.name" placeholder="例如：6月品牌可见度提升计划" />
        </div>
        <div class="dialog-field">
          <label>目标关键词</label>
          <input v-model="planForm.keyword" placeholder="例如：GEO 优化、AI 可见度、品牌收录" />
        </div>
        <div class="dialog-field">
          <label>计划说明</label>
          <input v-model="planForm.description" placeholder="计划描述（可选）" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" type="button" @click="showCreatePlanDialog = false">取消</button>
          <button class="btn btn-primary" type="button" @click="submitPlan">确定</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import {
  createDashboardContentPlan,
  getDashboardOverview,
  getDefaultDashboardOverview,
  type DashboardOverview
} from '@/api/dashboard'

interface MetricCard {
  label: string
  value: string
  change: string
  icon: string
  spark: number[]
}

const router = useRouter()
const authStore = useAuthStore()

const userName = computed(() => authStore.displayName || '灵雀团队')

const loading = ref(false)
const overview = ref<DashboardOverview>(getDefaultDashboardOverview())

const showCreatePlanDialog = ref(false)
const planForm = ref({
  name: '',
  keyword: '',
  description: ''
})

onMounted(async () => {
  await loadDashboard()
})

async function loadDashboard() {
  loading.value = true
  try {
    overview.value = await getDashboardOverview()
  } finally {
    loading.value = false
  }
}

const metricCards = computed<MetricCard[]>(() => [
  {
    label: 'AI 可见度',
    value: `${overview.value.metrics.visibilityRate}%`,
    change: overview.value.metrics.visibilityChange,
    icon: '▣',
    spark: [28, 36, 44, 39, 52, 58, 66, 72]
  },
  {
    label: '品牌被提及',
    value: overview.value.metrics.brandMentionCount.toLocaleString('zh-CN'),
    change: overview.value.metrics.brandMentionChange,
    icon: '⌁',
    spark: [24, 30, 38, 44, 49, 55, 64, 76]
  },
  {
    label: '本月已发布',
    value: overview.value.metrics.monthlyPublishedCount.toLocaleString('zh-CN'),
    change: overview.value.metrics.monthlyPublishedChange,
    icon: '✈',
    spark: [18, 24, 33, 42, 48, 55, 62, 70]
  },
  {
    label: '媒体投放消耗',
    value: `¥ ${overview.value.metrics.mediaSpend.toLocaleString('zh-CN')}`,
    change: overview.value.metrics.mediaSpendBudgetRate,
    icon: '◎',
    spark: [22, 28, 33, 37, 43, 49, 55, 61]
  }
])

const mentionPoints = computed(() => buildPolylinePoints(overview.value.trends.mentionRates))
const recommendPoints = computed(() => buildPolylinePoints(overview.value.trends.recommendRates))

function buildPolylinePoints(values: number[]) {
  if (!values.length) return ''

  const width = 640
  const height = 180
  const top = 20
  const min = 0
  const max = 100
  const step = values.length === 1 ? 0 : width / (values.length - 1)

  return values
    .map((value, index) => {
      const safeValue = Math.max(min, Math.min(max, value))
      const x = index * step
      const y = top + height - ((safeValue - min) / (max - min)) * height
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
}

function riskIcon(level: string) {
  if (level === 'danger') return '△'
  if (level === 'warning') return '▤'
  return '⚿'
}

function riskIconClass(level: string) {
  if (level === 'danger') return 'warn'
  if (level === 'warning') return 'gold-icon'
  return 'soft-icon'
}

function openRoute(path: string) {
  router.push(path)
}

async function submitPlan() {
  if (!planForm.value.name.trim()) {
    window.alert('请输入计划名称')
    return
  }

  await createDashboardContentPlan({
    name: planForm.value.name,
    keyword: planForm.value.keyword,
    description: planForm.value.description
  })

  showCreatePlanDialog.value = false
  planForm.value = {
    name: '',
    keyword: '',
    description: ''
  }

  router.push('/workspace/articles')
}
</script>

<style scoped>
.dashboard-loading {
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 14px;
  padding: 24px;
  color: #6d7f7b;
  font-size: 14px;
}

.metric-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: #e6f8f1;
  color: #29a78f;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.dashboard-trend-panel {
  min-height: 330px;
}

.dashboard-table-panel {
  min-height: 300px;
}

.risk-arrow {
  color: #9ba8a5;
  font-weight: 500;
}

.dialog-overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.dialog {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  width: 420px;
  max-width: 90vw;
  box-shadow: 0 18px 60px rgba(7, 59, 54, 0.14);
}

.dialog h3 {
  margin: 0 0 16px;
  font-size: 18px;
}

.dialog-field {
  margin-bottom: 14px;
}

.dialog-field label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
  color: #073b36;
}

.dialog-field input {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 14px;
  outline: none;
}

.dialog-field input:focus {
  border-color: #29a78f;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 768px) {
  .dashboard-trend-panel,
  .dashboard-table-panel {
    min-height: auto;
  }
}
</style>

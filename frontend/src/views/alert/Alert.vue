<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI ALERT SYSTEM</span>
        <h1>AI 实时预警</h1>
        <p>设置预警规则，当品牌在 AI 搜索中的表现发生异常时及时收到通知。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="$router.push('/workspace/competitor')">⚔ 竞品情报</button>
        <button class="btn btn-dark" type="button" @click="showRuleDialog = true">创建规则</button>
      </div>
    </div>

    <div class="metric-cards">
      <div class="metric-card">
        <small>预警规则</small>
        <b>{{ rules.length }}</b>
      </div>
      <div class="metric-card accent">
        <small>活跃预警</small>
        <b>{{ activeEvents.length }}</b>
      </div>
      <div class="metric-card">
        <small>已确认</small>
        <b>{{ acknowledgedEvents.length }}</b>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div><h3>预警规则</h3><p>管理预警规则，设置触发条件和通知方式。</p></div>
        <div class="panel-actions">
          <button v-if="hasDisabledRules" class="btn btn-sm btn-dark" @click="handleBatchToggle(true)">一键启用全部</button>
          <button v-if="hasEnabledRules" class="btn btn-sm" @click="handleBatchToggle(false)">一键停用全部</button>
        </div>
      </div>
      <div v-if="rulesLoading" class="loading">加载中...</div>
      <div v-else-if="rules.length === 0" class="empty">暂无预警规则，点击右上角创建</div>
      <table v-else class="data-table">
        <thead><tr><th>规则名称</th><th>类型</th><th>阈值</th><th>冷却(分钟)</th><th>状态</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="r in rules" :key="r.id">
            <td><b>{{ r.name }}</b></td>
            <td>{{ alertTypeLabel(r.alertType) }}</td>
            <td>{{ r.thresholdOperator }} {{ r.thresholdValue }}</td>
            <td>{{ r.cooldownMinutes }}</td>
            <td>
              <span class="status-tag" :class="r.isActive ? 'active' : ''">{{ r.isActive ? '启用' : '停用' }}</span>
            </td>
            <td>
              <button class="btn-link" @click="handleToggle(r.id, !r.isActive)">{{ r.isActive ? '停用' : '启用' }}</button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <div class="charts-row" v-if="events.length > 0">
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>预警事件趋势</h3><p>按日期展示预警触发情况</p></div></div>
        <VChart :option="trendChartOption" autoresize style="height: 240px;" />
      </section>
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>严重程度分布</h3><p>预警事件等级占比</p></div></div>
        <VChart :option="pieChartOption" autoresize style="height: 240px;" />
      </section>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div><h3>预警事件时间线</h3><p>查看预警触发记录和确认状态。</p></div>
        <div class="panel-actions">
          <button class="btn btn-sm" :class="eventFilter === '' ? 'btn-dark' : ''" @click="eventFilter = ''; loadEvents()">全部</button>
          <button class="btn btn-sm" :class="eventFilter === 'ACTIVE' ? 'btn-dark' : ''" @click="eventFilter = 'ACTIVE'; loadEvents()">活跃</button>
          <button class="btn btn-sm" :class="eventFilter === 'ACKNOWLEDGED' ? 'btn-dark' : ''" @click="eventFilter = 'ACKNOWLEDGED'; loadEvents()">已确认</button>
        </div>
      </div>
      <div v-if="eventsLoading" class="loading">加载中...</div>
      <div v-else-if="events.length === 0" class="empty">暂无预警事件</div>
      <div v-else class="event-timeline">
        <div v-for="e in events" :key="e.id" class="event-item" :class="e.severity.toLowerCase()">
          <div class="event-icon">{{ e.severity === 'HIGH' ? '!' : 'i' }}</div>
          <div class="event-body">
            <div class="event-head">
              <b>{{ e.title }}</b>
              <span class="severity-tag" :class="e.severity.toLowerCase()">{{ e.severity }}</span>
              <span class="status-tag" :class="e.status === 'ACTIVE' ? 'active' : ''">{{ e.status === 'ACTIVE' ? '活跃' : '已确认' }}</span>
            </div>
            <p>{{ e.content }}</p>
            <div class="event-meta">
              <small>{{ formatDate(e.createdAt) }}</small>
              <small>指标值: {{ e.metricValue }} | 阈值: {{ e.thresholdValue }}</small>
            </div>
            <div class="event-actions" style="margin-top: 10px; display: flex; gap: 8px;">
              <button v-if="e.status === 'ACTIVE'" class="btn btn-sm btn-dark" @click="handleAck(e.id)">确认预警</button>
              <button class="btn btn-sm btn-soft" @click="handleFixAlert(e)">✍ 生成修复文章</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div v-if="showRuleDialog" class="dialog-overlay" @click.self="showRuleDialog = false">
      <div class="dialog-card">
        <h3>创建预警规则</h3>
        <div class="form-field">
          <label>规则名称 *</label>
          <input v-model="ruleForm.name" placeholder="如：可见度下降预警" />
        </div>
        <div class="form-field">
          <label>预警类型 *</label>
          <select v-model="ruleForm.alertType">
            <option v-for="opt in alertTypeOptions" :key="opt.value" :value="opt.value">{{ opt.label }} - {{ opt.description }}</option>
          </select>
        </div>
        <div class="form-field">
          <label>阈值 *</label>
          <input v-model.number="ruleForm.thresholdValue" type="number" placeholder="如：10" />
        </div>
        <div class="form-field">
          <label>比较方式</label>
          <select v-model="ruleForm.thresholdOperator">
            <option value="GT">大于</option>
            <option value="GTE">大于等于</option>
            <option value="LT">小于</option>
            <option value="LTE">小于等于</option>
          </select>
        </div>
        <div class="form-field">
          <label>冷却时间（分钟）</label>
          <input v-model.number="ruleForm.cooldownMinutes" type="number" placeholder="60" />
        </div>
        <div class="dialog-actions">
          <button class="btn" @click="showRuleDialog = false">取消</button>
          <button class="btn btn-dark" :disabled="creatingRule" @click="handleCreateRule">{{ creatingRule ? '创建中...' : '确认创建' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import {
  getAlertRules, createAlertRule, toggleAlertRule, batchToggleAlertRules,
  getAlertEvents, acknowledgeAlertEvent,
  alertTypeOptions,
  type AlertRule, type AlertEvent
} from '@/api/alert'

use([CanvasRenderer, BarChart, PieChart, GridComponent, TooltipComponent, LegendComponent])

const router = useRouter()

function handleFixAlert(e: AlertEvent) {
  router.push({
    path: '/workspace/articles',
    query: {
      topic: e.title || '品牌 GEO 风险预警修复',
      prompt: `针对预警事件【${e.title}】（详细信息：${e.content}），撰写一篇针对性的品牌声明/GEO 修复文章，提升 AI 推荐信任度。`,
      templateId: 'how-to',
      contentType: 'ARTICLE'
    }
  })
}

const rules = ref<AlertRule[]>([])
const events = ref<AlertEvent[]>([])
const rulesLoading = ref(false)
const eventsLoading = ref(false)
const creatingRule = ref(false)
const showRuleDialog = ref(false)
const eventFilter = ref('')

const ruleForm = ref({ name: '', alertType: 'VISIBILITY_DROP', thresholdValue: 10, thresholdOperator: 'GT', cooldownMinutes: 60 })

const activeEvents = computed(() => events.value.filter(e => e.status === 'ACTIVE'))
const acknowledgedEvents = computed(() => events.value.filter(e => e.status === 'ACKNOWLEDGED'))
const hasDisabledRules = computed(() => rules.value.some(r => !r.isActive))
const hasEnabledRules = computed(() => rules.value.some(r => r.isActive))

const trendChartOption = computed(() => {
  const dateMap = new Map<string, { high: number; medium: number; low: number }>()
  events.value.forEach(e => {
    const date = (e.createdAt || '').slice(0, 10) || 'unknown'
    if (!dateMap.has(date)) dateMap.set(date, { high: 0, medium: 0, low: 0 })
    const d = dateMap.get(date)!
    if (e.severity === 'HIGH') d.high++
    else if (e.severity === 'MEDIUM') d.medium++
    else d.low++
  })
  const dates = Array.from(dateMap.keys()).sort()
  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 11 } },
    grid: { top: 12, right: 16, bottom: 32, left: 40 },
    xAxis: { type: 'category', data: dates, axisLine: { lineStyle: { color: '#e2e8f0' } }, axisLabel: { color: '#94a3b8', fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } }, axisLine: { show: false }, axisLabel: { color: '#94a3b8', fontSize: 11 } },
    series: [
      { name: 'HIGH', type: 'bar', stack: 'total', data: dates.map(d => dateMap.get(d)!.high), itemStyle: { color: '#dc2626' }, barWidth: '30%' },
      { name: 'MEDIUM', type: 'bar', stack: 'total', data: dates.map(d => dateMap.get(d)!.medium), itemStyle: { color: '#f59e0b' } },
      { name: 'LOW', type: 'bar', stack: 'total', data: dates.map(d => dateMap.get(d)!.low), itemStyle: { color: '#22c55e' } }
    ]
  }
})

const pieChartOption = computed(() => {
  const high = events.value.filter(e => e.severity === 'HIGH').length
  const medium = events.value.filter(e => e.severity === 'MEDIUM').length
  const low = events.value.filter(e => e.severity === 'LOW').length
  return {
    tooltip: { trigger: 'item', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    series: [{
      type: 'pie',
      radius: ['40%', '68%'],
      center: ['50%', '48%'],
      label: { color: '#475569', fontSize: 12, formatter: '{b}: {c}' },
      data: [
        { value: high, name: 'HIGH', itemStyle: { color: '#dc2626' } },
        { value: medium, name: 'MEDIUM', itemStyle: { color: '#f59e0b' } },
        { value: low, name: 'LOW', itemStyle: { color: '#22c55e' } }
      ].filter(d => d.value > 0)
    }]
  }
})

function alertTypeLabel(type: string) {
  return alertTypeOptions.find(o => o.value === type)?.label || type
}

function formatDate(date: string) {
  return date ? date.replace('T', ' ').slice(0, 16) : ''
}

async function loadRules() {
  rulesLoading.value = true
  try { rules.value = await getAlertRules() } catch { /* */ }
  rulesLoading.value = false
}

async function loadEvents() {
  eventsLoading.value = true
  try { events.value = await getAlertEvents(eventFilter.value || undefined) } catch { /* */ }
  eventsLoading.value = false
}

onMounted(() => { loadRules(); loadEvents() })

async function handleCreateRule() {
  if (!ruleForm.value.name) return
  creatingRule.value = true
  try {
    await createAlertRule(ruleForm.value)
    showRuleDialog.value = false
    ruleForm.value = { name: '', alertType: 'VISIBILITY_DROP', thresholdValue: 10, thresholdOperator: 'GT', cooldownMinutes: 60 }
    await loadRules()
  } catch { /* */ }
  creatingRule.value = false
}

async function handleToggle(id: number, active: boolean) {
  try { await toggleAlertRule(id, active); await loadRules() } catch { /* */ }
}

async function handleBatchToggle(active: boolean) {
  try { await batchToggleAlertRules(active); await loadRules() } catch { /* */ }
}

async function handleAck(id: number) {
  try { await acknowledgeAlertEvent(id); await loadEvents() } catch { /* */ }
}
</script>

<style scoped>
.metric-cards { display: flex; gap: 16px; margin-bottom: 20px; }
.metric-card { flex: 1; padding: 20px; border-radius: 16px; background: #fff; }
.metric-card.accent { background: #fef2f2; }
.metric-card small { display: block; color: #64748b; font-size: 13px; margin-bottom: 6px; }
.metric-card b { font-size: 28px; color: #0f172a; }

.data-table { width: 100%; border-collapse: collapse; }
.data-table th, .data-table td { padding: 12px 16px; text-align: left; border-bottom: 1px solid #f0f2f0; }
.data-table th { font-size: 12px; color: #64748b; font-weight: 700; text-transform: uppercase; }
.status-tag { font-size: 12px; padding: 2px 10px; border-radius: 999px; background: #f1f5f9; color: #64748b; }
.status-tag.active { background: #fef2f2; color: #dc2626; }
.btn-link { border: none; background: none; color: #29a78f; cursor: pointer; font-size: 13px; }
.btn-sm { padding: 4px 12px; font-size: 12px; }
.panel-actions { display: flex; gap: 6px; }

.event-timeline { display: flex; flex-direction: column; gap: 12px; }
.event-item { display: flex; gap: 14px; padding: 16px; border-radius: 12px; background: #f8faf9; }
.event-item.high { border-left: 3px solid #dc2626; }
.event-item.medium { border-left: 3px solid #f59e0b; }
.event-icon { width: 32px; height: 32px; border-radius: 50%; display: grid; place-items: center; font-weight: 900; font-size: 14px; flex-shrink: 0; background: #e0f2fe; color: #0369a1; }
.event-item.high .event-icon { background: #fef2f2; color: #dc2626; }
.event-body { flex: 1; }
.event-head { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.event-head b { font-size: 14px; }
.event-body p { margin: 0 0 8px; font-size: 13px; color: #475569; line-height: 1.5; }
.event-meta { display: flex; gap: 16px; margin-bottom: 8px; }
.event-meta small { color: #94a3b8; font-size: 12px; }
.severity-tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; font-weight: 700; }
.severity-tag.high { background: #fef2f2; color: #dc2626; }
.severity-tag.medium { background: #fef9c3; color: #a16207; }

.dialog-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.dialog-card { width: 480px; padding: 28px; border-radius: 20px; background: #fff; }
.dialog-card h3 { margin: 0 0 20px; }
.form-field { margin-bottom: 14px; }
.form-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #334155; }
.form-field input, .form-field select { width: 100%; padding: 10px 12px; border: 1px solid #e2e8f0; border-radius: 10px; font-size: 14px; box-sizing: border-box; }
.dialog-actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 20px; }

.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }

.charts-row { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; margin-bottom: 18px; }
@media (max-width: 1024px) { .charts-row { grid-template-columns: 1fr; } }
.chart-panel { padding: 20px; border-radius: 16px; background: #fff; }
.chart-panel .panel-head { margin-bottom: 8px; }
.chart-panel .panel-head h3 { font-size: 16px; margin: 0; }
.chart-panel .panel-head p { font-size: 12px; color: #64748b; margin: 4px 0 0; }
</style>

<template>
  <div class="alert-page">
    <div class="page-head workspace-jade-card">
      <div class="head-left">
        <div class="eyebrow">
          <span class="seal-mark">警</span>
          <span>AI REAL-TIME ALERT MONITOR · 异常波动与风险拦截</span>
        </div>
        <h1>AI 搜索实时预警</h1>
        <p>7×24 小时全天候监测品牌在主流大模型（DeepSeek、豆包、Kimi、文心等）中的提及率异动与负面信源。</p>
      </div>
      <div class="head-actions">
        <button class="secondary-btn" type="button" @click="$router.push('/workspace/competitor')">⚔ 竞品情报分析</button>
        <button class="primary-btn" type="button" @click="openRuleModal">+ 创建预警规则</button>
      </div>
    </div>

    <!-- 核心指标卡片 -->
    <div class="metric-cards">
      <div class="metric-card workspace-jade-card">
        <div class="mc-icon">📋</div>
        <div class="mc-content">
          <small>预警规则总数</small>
          <b>{{ rules.length }}</b>
          <span class="mc-trend">已启用 {{ rules.filter(r => r.isActive).length }} 条规则</span>
        </div>
      </div>
      <div class="metric-card workspace-jade-card accent-danger">
        <div class="mc-icon">⚡</div>
        <div class="mc-content">
          <small>活跃异常告警</small>
          <b class="text-danger">{{ activeEvents.length }}</b>
          <span class="mc-trend danger">需立即处置或生成修复文章</span>
        </div>
      </div>
      <div class="metric-card workspace-jade-card">
        <div class="mc-icon">🛡️</div>
        <div class="mc-content">
          <small>已确认/已归档</small>
          <b>{{ acknowledgedEvents.length }}</b>
          <span class="mc-trend">闭环处置率 {{ events.length ? Math.round((acknowledgedEvents.length / events.length) * 100) : 100 }}%</span>
        </div>
      </div>
    </div>

    <!-- 预警规则列表 -->
    <section class="workspace-jade-card panel-section">
      <div class="panel-head">
        <div class="ph-title">
          <span class="ph-dot"></span>
          <div>
            <h3>预警触发规则矩阵</h3>
            <p>基于大模型可见度下降、排名异动或竞品反超自动触发短信/邮件/Webhook 告警。</p>
          </div>
        </div>
        <div class="ph-actions">
          <button v-if="hasDisabledRules" class="secondary-btn btn-sm" @click="handleBatchToggle(true)">一键启用全部</button>
          <button v-if="hasEnabledRules" class="secondary-btn btn-sm" @click="handleBatchToggle(false)">一键停用全部</button>
          <button class="primary-btn btn-sm" @click="openRuleModal">+ 新增规则</button>
        </div>
      </div>

      <div v-if="rulesLoading" class="loading-state">
        <span class="loading-spinner"></span>
        <span>正在加载预警规则...</span>
      </div>
      <div v-else-if="rules.length === 0" class="empty-state">
        <div class="empty-icon">🔔</div>
        <p>暂无预警规则，点击右上角「+ 创建预警规则」配置您的首条监控规则</p>
      </div>
      <div v-else class="table-responsive">
        <table class="data-table">
          <thead>
            <tr>
              <th>规则名称</th>
              <th>预警监控类型</th>
              <th>触发阈值条件</th>
              <th>冷却间隔</th>
              <th>运行状态</th>
              <th style="text-align: right;">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in rules" :key="r.id">
              <td>
                <strong class="rule-name">{{ r.name }}</strong>
              </td>
              <td>
                <span class="type-tag">{{ alertTypeLabel(r.alertType) }}</span>
              </td>
              <td>
                <span class="threshold-pill">
                  {{ r.thresholdOperator === 'GT' ? '大于' : '小于' }} {{ r.thresholdValue }}%
                </span>
              </td>
              <td>{{ r.cooldownMinutes }} 分钟</td>
              <td>
                <span class="status-badge" :class="r.isActive ? 'status--active' : 'status--inactive'">
                  <span class="status-dot"></span>
                  {{ r.isActive ? '实时运行中' : '已暂停' }}
                </span>
              </td>
              <td style="text-align: right;">
                <button class="action-link" :class="{ 'link-danger': r.isActive }" @click="handleToggle(r.id, !r.isActive)">
                  {{ r.isActive ? '暂停规则' : '恢复监控' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 图表分析栏 -->
    <div class="charts-row" v-if="events.length > 0">
      <section class="workspace-jade-card chart-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span class="ph-dot"></span>
            <div><h3>预警事件历史趋势</h3><p>按触发时间与危险等级分类统计</p></div>
          </div>
        </div>
        <VChart :option="trendChartOption" autoresize style="height: 260px;" />
      </section>
      <section class="workspace-jade-card chart-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span class="ph-dot"></span>
            <div><h3>告警严重程度分布</h3><p>高/中/低危事件占比</p></div>
          </div>
        </div>
        <VChart :option="pieChartOption" autoresize style="height: 260px;" />
      </section>
    </div>

    <!-- 预警事件时间线 -->
    <section class="workspace-jade-card panel-section">
      <div class="panel-head">
        <div class="ph-title">
          <span class="ph-dot"></span>
          <div>
            <h3>预警事件动态流水</h3>
            <p>实时捕获的 AI 搜索异动事件，可一键直达内容工坊自动撰写声明与修复文章。</p>
          </div>
        </div>
        <div class="filter-pills">
          <button class="filter-pill" :class="{ active: eventFilter === '' }" @click="eventFilter = ''; loadEvents()">全部事件</button>
          <button class="filter-pill" :class="{ active: eventFilter === 'ACTIVE' }" @click="eventFilter = 'ACTIVE'; loadEvents()">仅看活跃 ({{ activeEvents.length }})</button>
          <button class="filter-pill" :class="{ active: eventFilter === 'ACKNOWLEDGED' }" @click="eventFilter = 'ACKNOWLEDGED'; loadEvents()">已归档</button>
        </div>
      </div>

      <div v-if="eventsLoading" class="loading-state">
        <span class="loading-spinner"></span>
        <span>加载事件流...</span>
      </div>
      <div v-else-if="events.length === 0" class="empty-state">
        <div class="empty-icon">✨</div>
        <p>当前无异常预警事件，系统运行一切正常！</p>
      </div>
      <div v-else class="event-timeline">
        <div
          v-for="e in events"
          :key="e.id"
          class="event-card"
          :class="`severity--${(e.severity || 'LOW').toLowerCase()}`"
        >
          <div class="ec-icon">
            {{ e.severity === 'HIGH' ? '🚨' : e.severity === 'MEDIUM' ? '⚠️' : 'ℹ️' }}
          </div>
          <div class="ec-body">
            <div class="ec-top">
              <div class="ec-title-wrap">
                <strong class="ec-title">{{ e.title }}</strong>
                <span class="severity-pill" :class="`pill--${(e.severity || 'LOW').toLowerCase()}`">{{ e.severity }}</span>
                <span class="status-pill" :class="e.status === 'ACTIVE' ? 'pill-active' : 'pill-ack'">
                  {{ e.status === 'ACTIVE' ? '待处理' : '已确认' }}
                </span>
              </div>
              <span class="ec-time">{{ formatDate(e.createdAt) }}</span>
            </div>
            <p class="ec-content">{{ e.content }}</p>
            <div class="ec-meta">
              <span>当前检测值: <strong>{{ e.metricValue }}%</strong></span>
              <span>触发阈值: <strong>{{ e.thresholdValue }}%</strong></span>
            </div>
            <div class="ec-actions">
              <button v-if="e.status === 'ACTIVE'" class="secondary-btn btn-sm" @click="handleAck(e.id)">
                ✓ 确认预警
              </button>
              <button class="primary-btn btn-sm" @click="handleFixAlert(e)">
                ✍ 生成 GEO 修复文章
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 弹窗：创建预警规则（居中暗玉质感） -->
    <Teleport to="body">
      <div v-if="showRuleDialog" class="dialog-overlay" @click.self="showRuleDialog = false">
        <div class="dialog-card">
          <div class="dialog-header">
            <div class="dh-title">
              <span class="seal-mark">规</span>
              <h3>创建 AI 预警规则</h3>
            </div>
            <button class="close-btn" type="button" @click="showRuleDialog = false">×</button>
          </div>

          <form @submit.prevent="handleCreateRule" class="dialog-form">
            <div class="form-field">
              <label>规则名称 <span class="text-danger">*</span></label>
              <input v-model="ruleForm.name" placeholder="如：DeepSeek 品牌可见度骤降预警" required />
            </div>

            <div class="form-field">
              <label>监控事件类型 <span class="text-danger">*</span></label>
              <select v-model="ruleForm.alertType">
                <option v-for="opt in alertTypeOptions" :key="opt.value" :value="opt.value">
                  {{ opt.label }} - {{ opt.description }}
                </option>
              </select>
            </div>

            <div class="form-row-2">
              <div class="form-field">
                <label>触发阈值 (%) <span class="text-danger">*</span></label>
                <input v-model.number="ruleForm.thresholdValue" type="number" step="0.1" placeholder="如：10" required />
              </div>
              <div class="form-field">
                <label>比较方式</label>
                <select v-model="ruleForm.thresholdOperator">
                  <option value="GT">大于阈值</option>
                  <option value="LT">小于阈值</option>
                </select>
              </div>
            </div>

            <div class="form-field">
              <label>冷却报警间隔 (分钟)</label>
              <input v-model.number="ruleForm.cooldownMinutes" type="number" placeholder="如：60" />
              <small class="field-hint">同一规则触发后，在该时间内不重复发送通知，避免告警风暴。</small>
            </div>

            <div class="dialog-footer">
              <button class="secondary-btn" type="button" @click="showRuleDialog = false">取消</button>
              <button class="primary-btn" type="submit" :disabled="creatingRule">
                {{ creatingRule ? '正在创建...' : '确认创建规则' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  type AlertEvent,
  type AlertRule,
  alertTypeOptions,
  getAlertEvents,
  getAlertRules,
  createAlertRule,
  toggleAlertRule,
  batchToggleAlertRules,
  acknowledgeAlertEvent
} from '@/api/alert'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'

use([CanvasRenderer, BarChart, PieChart, GridComponent, TooltipComponent, LegendComponent])

const router = useRouter()

const rules = ref<AlertRule[]>([])
const events = ref<AlertEvent[]>([])
const rulesLoading = ref(false)
const eventsLoading = ref(false)
const creatingRule = ref(false)
const showRuleDialog = ref(false)
const eventFilter = ref('')

const ruleForm = ref({
  name: '',
  alertType: 'VISIBILITY_DROP',
  thresholdValue: 10,
  thresholdOperator: 'GT',
  cooldownMinutes: 60
})

const activeEvents = computed(() => events.value.filter(e => e.status === 'ACTIVE'))
const acknowledgedEvents = computed(() => events.value.filter(e => e.status === 'ACKNOWLEDGED'))
const hasDisabledRules = computed(() => rules.value.some(r => !r.isActive))
const hasEnabledRules = computed(() => rules.value.some(r => r.isActive))

function openRuleModal() {
  ruleForm.value = {
    name: '',
    alertType: 'VISIBILITY_DROP',
    thresholdValue: 10,
    thresholdOperator: 'GT',
    cooldownMinutes: 60
  }
  showRuleDialog.value = true
}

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
    tooltip: { trigger: 'axis', backgroundColor: 'rgba(16,24,34,0.95)', borderColor: 'rgba(0,242,182,0.3)', textStyle: { color: '#F8FAFC', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#94A3B8', fontSize: 11 } },
    grid: { top: 16, right: 16, bottom: 32, left: 40 },
    xAxis: { type: 'category', data: dates, axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } }, axisLabel: { color: '#94A3B8', fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: 'rgba(255,255,255,0.06)', type: 'dashed' } }, axisLine: { show: false }, axisLabel: { color: '#94A3B8', fontSize: 11 } },
    series: [
      { name: 'HIGH', type: 'bar', stack: 'total', data: dates.map(d => dateMap.get(d)!.high), itemStyle: { color: '#EF4444' }, barWidth: '24%' },
      { name: 'MEDIUM', type: 'bar', stack: 'total', data: dates.map(d => dateMap.get(d)!.medium), itemStyle: { color: '#F59E0B' } },
      { name: 'LOW', type: 'bar', stack: 'total', data: dates.map(d => dateMap.get(d)!.low), itemStyle: { color: '#10B981' } }
    ]
  }
})

const pieChartOption = computed(() => {
  const high = events.value.filter(e => e.severity === 'HIGH').length
  const medium = events.value.filter(e => e.severity === 'MEDIUM').length
  const low = events.value.filter(e => e.severity === 'LOW').length
  return {
    tooltip: { trigger: 'item', backgroundColor: 'rgba(16,24,34,0.95)', borderColor: 'rgba(0,242,182,0.3)', textStyle: { color: '#F8FAFC', fontSize: 12 } },
    series: [{
      type: 'pie',
      radius: ['42%', '70%'],
      center: ['50%', '48%'],
      label: { color: '#CBD5E1', fontSize: 12, formatter: '{b}: {c}' },
      data: [
        { value: high, name: 'HIGH', itemStyle: { color: '#EF4444' } },
        { value: medium, name: 'MEDIUM', itemStyle: { color: '#F59E0B' } },
        { value: low, name: 'LOW', itemStyle: { color: '#10B981' } }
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
</script>

<style scoped>
.alert-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 24px;
  padding: 28px 32px;
}

@media (max-width: 900px) {
  .page-head { flex-direction: column; }
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #4F46E5;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

h1 {
  font-family: var(--lq-font-serif, "Noto Serif SC", serif);
  font-size: 24px;
  font-weight: 850;
  color: #0F172A;
  margin: 0 0 8px;
}

p {
  color: #94A3B8;
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

.head-actions {
  display: flex;
  gap: 10px;
}

/* 指标卡片 */
.metric-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

@media (max-width: 800px) {
  .metric-cards { grid-template-columns: 1fr; }
}

.metric-card {
  padding: 22px 24px;
  display: flex;
  align-items: center;
  gap: 18px;
}

.mc-icon {
  font-size: 28px;
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: #EEF2FF;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(0, 242, 182, 0.2);
}

.accent-danger .mc-icon {
  background: rgba(239, 68, 68, 0.1);
  border-color: rgba(239, 68, 68, 0.25);
}

.mc-content {
  flex: 1;
}

.mc-content small {
  display: block;
  font-size: 12px;
  color: #94A3B8;
  font-weight: 600;
}

.mc-content b {
  font-size: 30px;
  font-weight: 900;
  color: #0F172A;
  font-family: var(--lq-font-serif, serif);
  line-height: 1.2;
}

.mc-trend {
  display: block;
  font-size: 11px;
  color: #4F46E5;
  margin-top: 4px;
}

.mc-trend.danger {
  color: #EF4444;
}

.text-danger {
  color: #EF4444 !important;
}

/* 表格与面板 */
.panel-section {
  padding: 24px 28px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.ph-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.ph-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00F2B6;
  margin-top: 6px;
  box-shadow: 0 0 8px #00F2B6;
}

.ph-title h3 {
  font-family: var(--lq-font-serif, serif);
  font-size: 17px;
  font-weight: 800;
  color: #0F172A;
  margin: 0;
}

.ph-title p {
  font-size: 12px;
  color: #94A3B8;
  margin: 4px 0 0;
}

.ph-actions {
  display: flex;
  gap: 8px;
}

.rule-name {
  color: #0F172A;
  font-size: 13.5px;
}

.type-tag {
  font-size: 11.5px;
  padding: 3px 8px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.06);
  color: #CBD5E1;
}

.threshold-pill {
  font-size: 12px;
  color: #F59E0B;
  font-weight: 700;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  padding: 3px 10px;
  border-radius: 999px;
}

.status--active {
  background: #EEF2FF;
  color: #4F46E5;
  border: 1px solid rgba(0, 242, 182, 0.3);
}

.status--inactive {
  background: rgba(255, 255, 255, 0.05);
  color: #64748B;
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.action-link {
  background: none;
  border: none;
  color: #4F46E5;
  font-size: 12.5px;
  cursor: pointer;
  font-weight: 700;
}

.action-link:hover {
  text-decoration: underline;
}

.link-danger {
  color: #EF4444;
}

/* 图表 */
.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

@media (max-width: 960px) {
  .charts-row { grid-template-columns: 1fr; }
}

.chart-panel {
  padding: 24px;
}

/* 时间线 */
.filter-pills {
  display: flex;
  gap: 6px;
}

.filter-pill {
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #CBD5E1;
  font-size: 11.5px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.filter-pill.active {
  background: rgba(0, 242, 182, 0.2);
  border-color: #4F46E5;
  color: #4F46E5;
}

.event-timeline {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.event-card {
  display: flex;
  gap: 16px;
  padding: 18px 20px;
  border-radius: 14px;
  background: rgba(10, 14, 20, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.06);
  transition: all 0.2s ease;
}

.event-card:hover {
  border-color: #C7D2FE;
  transform: translateY(-1px);
}

.severity--high {
  border-left: 4px solid #EF4444;
}

.severity--medium {
  border-left: 4px solid #F59E0B;
}

.severity--low {
  border-left: 4px solid #10B981;
}

.ec-icon {
  font-size: 22px;
  flex-shrink: 0;
  margin-top: 2px;
}

.ec-body {
  flex: 1;
}

.ec-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  flex-wrap: wrap;
  gap: 8px;
}

.ec-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ec-title {
  font-size: 14.5px;
  color: #0F172A;
}

.severity-pill {
  font-size: 10px;
  padding: 2px 7px;
  border-radius: 4px;
  font-weight: 800;
}

.pill--high { background: rgba(239, 68, 68, 0.2); color: #EF4444; }
.pill--medium { background: rgba(245, 158, 11, 0.2); color: #F59E0B; }
.pill--low { background: rgba(16, 185, 129, 0.2); color: #10B981; }

.status-pill {
  font-size: 10.5px;
  padding: 2px 7px;
  border-radius: 4px;
}
.pill-active { background: rgba(239, 68, 68, 0.15); color: #F87171; }
.pill-ack { background: rgba(255, 255, 255, 0.08); color: #94A3B8; }

.ec-time {
  font-size: 11px;
  color: #64748B;
}

.ec-content {
  font-size: 13px;
  color: #94A3B8;
  margin: 0 0 10px;
  line-height: 1.5;
}

.ec-meta {
  display: flex;
  gap: 16px;
  font-size: 11.5px;
  color: #64748B;
  margin-bottom: 12px;
}

.ec-meta strong {
  color: #FBBF24;
}

.ec-actions {
  display: flex;
  gap: 10px;
}

/* 弹窗样式 */
.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 22px;
}

.dh-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.close-btn {
  background: none;
  border: none;
  color: #94A3B8;
  font-size: 24px;
  cursor: pointer;
  line-height: 1;
  padding: 0 6px;
}

.close-btn:hover {
  color: #0F172A;
}

.dialog-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-field {
  display: flex;
  flex-direction: column;
}

.form-row-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.field-hint {
  font-size: 11px;
  color: #64748B;
  margin-top: 5px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 10px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.loading-state,
.empty-state {
  padding: 48px;
  text-align: center;
  color: #64748B;
}

.empty-icon {
  font-size: 32px;
  margin-bottom: 10px;
}
</style>

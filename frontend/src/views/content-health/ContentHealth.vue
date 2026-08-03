<template>
  <div>
    <div class="page-head">
      <div>
        <span>CONTENT HEALTH</span>
        <h1>内容健康评分</h1>
        <p>批量审计内容的 AI 搜索友好度，从 5 个维度评分并生成改进建议。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="$router.push('/workspace/articles')">✍ 内容工坊</button>
        <button class="btn btn-dark" type="button" @click="showAuditDialog = true">审计文章</button>
      </div>
    </div>

    <div v-if="errorMessage" class="health-error" role="alert">
      <span>{{ errorMessage }}</span>
      <button type="button" @click="loadReports">重试</button>
    </div>

    <div class="metric-cards">
      <div class="metric-card">
        <small>已审计内容</small>
        <b>{{ reports.length }}</b>
      </div>
      <div class="metric-card">
        <small>平均健康分</small>
        <b>{{ avgScore }}</b><small> / 100</small>
      </div>
      <div class="metric-card">
        <small>需要优化</small>
        <b class="warn">{{ lowScoreCount }}</b>
      </div>
      <div class="metric-card radar-card" v-if="reports.length > 0">
        <small>五维度平均</small>
        <VChart :option="avgRadarOption" autoresize style="height: 140px;" />
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div><h3>审计报告列表</h3><p>点击查看详情查看五维度雷达评分和改进建议。</p></div>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="reports.length === 0" class="empty">暂无审计报告，点击右上角开始审计</div>
      <div v-else class="report-list">
        <div v-for="r in reports" :key="r.id" class="report-card" @click="selectReport(r)">
          <div class="report-head">
            <b>{{ r.title }}</b>
            <span class="score-badge" :class="scoreClass(r.totalScore)">{{ r.totalScore }}</span>
          </div>
          <div class="mini-radar">
            <VChart :option="getMiniRadarOption(r)" autoresize style="height: 130px;" />
          </div>
        </div>
      </div>
    </section>

    <div v-if="selected" class="dialog-overlay" @click.self="selected = null">
      <div class="dialog-card wide">
        <h3>{{ selected.title }} - 健康评分详情</h3>
        <div class="detail-score">总分: <b :class="scoreClass(selected.totalScore)">{{ selected.totalScore }}</b> / 100</div>
        <div class="detail-radar">
          <VChart :option="getDetailRadarOption(selected)" autoresize style="height: 280px;" />
        </div>
        <div class="suggestion-list">
          <div v-if="selected.structureSuggestion" class="suggestion-item"><label>结构化改进</label><p>{{ selected.structureSuggestion }}</p></div>
          <div v-if="selected.authoritySuggestion" class="suggestion-item"><label>权威性改进</label><p>{{ selected.authoritySuggestion }}</p></div>
          <div v-if="selected.entityClaritySuggestion" class="suggestion-item"><label>实体清晰度改进</label><p>{{ selected.entityClaritySuggestion }}</p></div>
          <div v-if="selected.qaMatchSuggestion" class="suggestion-item"><label>问答匹配改进</label><p>{{ selected.qaMatchSuggestion }}</p></div>
          <div v-if="selected.freshnessSuggestion" class="suggestion-item"><label>时效性改进</label><p>{{ selected.freshnessSuggestion }}</p></div>
          <div v-if="selected.overallSuggestion" class="suggestion-item overall"><label>总体建议</label><p>{{ selected.overallSuggestion }}</p></div>
        </div>
        <div class="dialog-actions"><button class="btn btn-dark" @click="selected = null">关闭</button></div>
      </div>
    </div>

    <div v-if="showAuditDialog" class="dialog-overlay" @click.self="showAuditDialog = false">
      <div class="dialog-card">
        <h3>审计文章内容</h3>
        <div class="form-field"><label>文章标题 *</label><input v-model="auditForm.title" placeholder="输入文章标题" /></div>
        <div class="form-field"><label>来源URL</label><input v-model="auditForm.sourceUrl" placeholder="https://..." /></div>
        <div class="form-field"><label>文章内容 *</label><textarea v-model="auditForm.content" rows="8" placeholder="粘贴文章内容..."></textarea></div>
        <div class="dialog-actions">
          <button class="btn" @click="showAuditDialog = false">取消</button>
          <button class="btn btn-dark" :disabled="auditing" @click="handleAudit">{{ auditing ? '审计中...' : '开始审计' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { RadarChart } from 'echarts/charts'
import { RadarComponent, TooltipComponent } from 'echarts/components'
import {
  getContentHealthReports, auditContent,
  type ContentHealthReport
} from '@/api/contentHealth'
import { notifyError, notifySuccess } from '@/utils/feedback'

use([CanvasRenderer, RadarChart, RadarComponent, TooltipComponent])

const reports = ref<ContentHealthReport[]>([])
const loading = ref(false)
const auditing = ref(false)
const showAuditDialog = ref(false)
const selected = ref<ContentHealthReport | null>(null)
const errorMessage = ref('')
const auditForm = ref({ title: '', sourceUrl: '', content: '' })

const avgScore = computed(() => {
  if (reports.value.length === 0) return 0
  return Math.round(reports.value.reduce((s, r) => s + r.totalScore, 0) / reports.value.length)
})

const lowScoreCount = computed(() => reports.value.filter(r => r.totalScore < 60).length)

const dimensions = ['结构化', '权威性', '实体清晰度', '问答匹配', '时效性']

function getScores(r: ContentHealthReport) {
  return [r.structureScore, r.authorityScore, r.entityClarityScore, r.qaMatchScore, r.freshnessScore]
}

function scoreColor(score: number) {
  if (score >= 80) return '#166534'
  if (score >= 60) return '#a16207'
  return '#dc2626'
}

function scoreClass(score: number) {
  if (score >= 80) return 'good'
  if (score >= 60) return 'ok'
  return 'bad'
}

const avgRadarOption = computed(() => {
  const completed = reports.value.filter(r => r.status === 'COMPLETED')
  if (completed.length === 0) return {}
  const avgScores = [0, 1, 2, 3, 4].map(i =>
    Math.round(completed.reduce((s, r) => s + getScores(r)[i], 0) / completed.length)
  )
  return {
    radar: {
      indicator: dimensions.map(d => ({ name: d, max: 20 })),
      radius: '65%',
      splitNumber: 4,
      axisName: { color: '#64748b', fontSize: 10 },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      splitArea: { areaStyle: { color: ['rgba(15,118,110,0.02)', 'rgba(15,118,110,0.05)'] } },
      axisLine: { lineStyle: { color: '#e2e8f0' } }
    },
    series: [{
      type: 'radar',
      data: [{
        value: avgScores,
        lineStyle: { width: 2, color: '#0f766e' },
        itemStyle: { color: '#0f766e' },
        areaStyle: { color: 'rgba(15,118,110,0.18)' }
      }]
    }]
  }
})

function getMiniRadarOption(r: ContentHealthReport) {
  return {
    radar: {
      indicator: dimensions.map(() => ({ name: '', max: 20 })),
      radius: '62%',
      splitNumber: 3,
      axisName: { show: false },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      splitArea: { show: false },
      axisLine: { lineStyle: { color: '#f1f5f9' } }
    },
    series: [{
      type: 'radar',
      data: [{
        value: getScores(r),
        symbol: 'circle',
        symbolSize: 4,
        lineStyle: { width: 2, color: scoreColor(r.totalScore) },
        itemStyle: { color: scoreColor(r.totalScore) },
        areaStyle: { color: scoreColor(r.totalScore), opacity: 0.12 }
      }]
    }]
  }
}

function getDetailRadarOption(r: ContentHealthReport) {
  const color = scoreColor(r.totalScore)
  return {
    tooltip: {
      trigger: 'item',
      backgroundColor: '#fff',
      borderColor: '#e2e8f0',
      textStyle: { color: '#334155', fontSize: 12 }
    },
    radar: {
      indicator: dimensions.map(d => ({ name: d, max: 20 })),
      radius: '68%',
      center: ['50%', '52%'],
      splitNumber: 4,
      axisName: { color: '#475569', fontSize: 13, fontWeight: 'bold' },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      splitArea: { areaStyle: { color: ['rgba(15,118,110,0.02)', 'rgba(15,118,110,0.05)'] } },
      axisLine: { lineStyle: { color: '#e2e8f0' } }
    },
    series: [{
      type: 'radar',
      data: [{
        value: getScores(r),
        name: r.title,
        symbol: 'circle',
        symbolSize: 8,
        lineStyle: { width: 3, color },
        itemStyle: { color },
        areaStyle: { color, opacity: 0.15 },
        label: {
          show: true,
          formatter: (p: any) => `${p.value}`,
          color,
          fontSize: 12,
          fontWeight: 'bold'
        }
      }]
    }]
  }
}

function selectReport(r: ContentHealthReport) { selected.value = r }

async function loadReports() {
  loading.value = true
  errorMessage.value = ''
  try {
    reports.value = await getContentHealthReports()
  } catch (error) {
    errorMessage.value = '内容健康报告加载失败，请稍后重试'
    notifyError(error, errorMessage.value)
  } finally {
    loading.value = false
  }
}

onMounted(loadReports)

async function handleAudit() {
  if (!auditForm.value.title.trim() || !auditForm.value.content.trim()) {
    notifyError('', '请填写文章标题和正文内容')
    return
  }
  auditing.value = true
  try {
    await auditContent(auditForm.value)
    showAuditDialog.value = false
    auditForm.value = { title: '', sourceUrl: '', content: '' }
    await loadReports()
    notifySuccess('内容健康审计已完成')
  } catch (error) {
    notifyError(error, '内容健康审计失败，请稍后重试')
  } finally {
    auditing.value = false
  }
}
</script>

<style scoped>
.health-error { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 16px; padding: 12px 16px; border: 1px solid #fecaca; border-radius: 12px; background: #fef2f2; color: #b91c1c; }
.health-error button { border: 0; background: transparent; color: inherit; font-weight: 700; cursor: pointer; }
.metric-cards { display: flex; gap: 16px; margin-bottom: 20px; flex-wrap: wrap; }
.metric-card { flex: 1; min-width: 160px; padding: 20px; border-radius: 16px; background: #fff; }
.metric-card.radar-card { flex: 1.5; min-width: 200px; }
.metric-card small { display: block; color: #64748b; font-size: 13px; margin-bottom: 6px; }
.metric-card b { font-size: 28px; color: #0f172a; }
.metric-card .warn { color: #dc2626; }

.report-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 16px; }
.report-card { padding: 20px; border-radius: 16px; background: #f8faf9; cursor: pointer; transition: box-shadow 0.2s; }
.report-card:hover { box-shadow: 0 4px 20px rgba(0,0,0,0.08); }
.report-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.report-head b { font-size: 15px; }
.score-badge { padding: 4px 12px; border-radius: 999px; font-weight: 800; font-size: 16px; }
.score-badge.good { background: #dcfce7; color: #166534; }
.score-badge.ok { background: #fef9c3; color: #a16207; }
.score-badge.bad { background: #fef2f2; color: #dc2626; }

.mini-radar { margin-top: -8px; }

.detail-score { font-size: 20px; margin-bottom: 12px; }
.detail-score b { font-size: 32px; }
.detail-score b.good { color: #166534; }
.detail-score b.ok { color: #a16207; }
.detail-score b.bad { color: #dc2626; }
.detail-radar { margin-bottom: 16px; }

.suggestion-list { display: flex; flex-direction: column; gap: 10px; margin-bottom: 20px; }
.suggestion-item { padding: 12px; border-radius: 10px; background: #f8faf9; }
.suggestion-item.overall { background: #eff6ff; }
.suggestion-item label { display: block; font-size: 12px; font-weight: 700; color: #29a78f; margin-bottom: 4px; }
.suggestion-item p { margin: 0; font-size: 13px; color: #334155; line-height: 1.6; }

.dialog-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.dialog-card { width: 480px; padding: 28px; border-radius: 20px; background: #fff; max-height: 85vh; overflow-y: auto; }
.dialog-card.wide { width: 620px; }
.dialog-card h3 { margin: 0 0 20px; }
.form-field { margin-bottom: 14px; }
.form-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #334155; }
.form-field input, .form-field textarea { width: 100%; padding: 10px 12px; border: 1px solid #e2e8f0; border-radius: 10px; font-size: 14px; box-sizing: border-box; font-family: inherit; }
.dialog-actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 20px; }

.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
</style>

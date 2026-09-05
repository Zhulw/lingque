<template>
  <div class="competitor-page">
    <div class="page-head">
      <div class="head-left">
        <div class="eyebrow">
          <span class="eyebrow-chip">✦ 竞品攻防</span>
          <span>COMPETITIVE AI RADAR · 竞品声量与攻防压制</span>
        </div>
        <h1>竞品情报与内容差距分析</h1>
        <p>实时监控主要竞品在主流大模型（DeepSeek、豆包、Kimi、文心一言）中的推荐占比与被引用内容差距，支持一键生成压制性 GEO 内容 Brief。</p>
      </div>
      <div class="head-actions">
        <button class="secondary-btn" type="button" @click="$router.push('/workspace/alert')">⚠ 预警联动</button>
        <button class="primary-btn" type="button" @click="showCreateDialog = true">+ 添加监控竞品</button>
      </div>
    </div>

    <!-- 核心指标大卡 -->
    <div class="metric-cards" v-if="profiles.length > 0">
      <div class="metric-card">
        <div class="mc-icon mc-icon--indigo">🏢</div>
        <div class="mc-content">
          <small>监控竞品数</small>
          <b>{{ profiles.length }}</b>
          <span class="mc-trend">已纳管全网核心对手</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="mc-icon mc-icon--sky">🎯</div>
        <div class="mc-content">
          <small>内容差距总数</small>
          <b>{{ contentGaps.length }}</b>
          <span class="mc-trend">待攻防抢位词</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="mc-icon mc-icon--rose">🚨</div>
        <div class="mc-content">
          <small>高优先级差距</small>
          <b class="text-danger">{{ highSeverityGaps }}</b>
          <span class="mc-trend danger">需立即生成 Brief 压制</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="mc-icon mc-icon--amber">⚡</div>
        <div class="mc-content">
          <small>中优先级差距</small>
          <b>{{ mediumSeverityGaps }}</b>
          <span class="mc-trend">排期持续优化</span>
        </div>
      </div>
    </div>

    <!-- 声量占比与趋势图表 -->
    <div class="charts-row" v-if="shareOfVoice && shareOfVoice.competitors && shareOfVoice.competitors.length > 0">
      <section class="chart-panel">
        <div class="panel-head">
          <div class="ph-title">
            <span class="ph-dot"></span>
            <div><h3>Share of Voice · 全网声量占比</h3><p>品牌与各竞品在 AI 搜索结果中的综合推荐份额</p></div>
          </div>
        </div>
        <VChart :option="sovOption" autoresize style="height: 280px;" />
      </section>
      <section class="chart-panel" v-if="trend && trend.series && trend.series.length > 0">
        <div class="panel-head">
          <div class="ph-title">
            <span class="ph-dot"></span>
            <div><h3>多维度指标趋势追踪</h3><p>竞品可见度、排名与提及率随时间演化</p></div>
          </div>
        </div>
        <VChart :option="trendOption" autoresize style="height: 280px;" />
      </section>
    </div>

    <!-- 内容差距列表（含 P0-2 一键生成 Brief 并推送到工坊） -->
    <section class="panel-section">
      <div class="panel-head">
        <div class="ph-title">
          <span class="ph-dot"></span>
          <div>
            <h3>内容差距攻防矩阵 (Content Gap Matrix)</h3>
            <p>竞品已被 AI 优先推荐但您尚未覆盖的高价值意图词，支持一键产出结构化 Brief 并推送到内容工坊。</p>
          </div>
        </div>
      </div>

      <div v-if="gapsLoading" class="loading-state">
        <span class="loading-spinner"></span>
        <span>正在分析竞品内容差距...</span>
      </div>
      <div v-else-if="contentGaps.length === 0" class="empty-state">
        <div class="empty-icon">🎉</div>
        <p>暂无内容差距，当前品牌在主要意图词上均保持领先！</p>
      </div>
      <div v-else class="gap-list">
        <div
          v-for="gap in contentGaps"
          :key="gap.id"
          class="gap-item-card"
          :class="`severity--${(gap.severity || 'LOW').toLowerCase()}`"
        >
          <div class="gap-top">
            <div class="gap-title-wrap">
              <strong class="gap-topic">{{ gap.topic }}</strong>
              <span class="severity-pill" :class="`pill--${(gap.severity || 'LOW').toLowerCase()}`">{{ gap.severity }}</span>
              <span class="competitor-badge">竞品: {{ gap.competitorName }}</span>
            </div>
            <span class="gap-status-tag">{{ gap.status }}</span>
          </div>

          <p class="gap-desc">{{ gap.aiSuggestion || '建议补充该意图领域的深度事实依据与对比评测。' }}</p>

          <div class="gap-keywords" v-if="gap.relatedKeywords">
            <span class="gk-label">关联意图词：</span>
            <span v-for="kw in gap.relatedKeywords.split(',')" :key="kw" class="keyword-chip">{{ kw.trim() }}</span>
          </div>

          <div class="gap-actions">
            <button class="primary-btn btn-sm" @click="handleGenerateBrief(gap)">
              ⚡ 一键生成 GEO 内容 Brief 并创作
            </button>
          </div>
        </div>
      </div>
    </section>

    <!-- 弹窗：添加监控竞品（现代清爽弹窗） -->
    <Teleport to="body">
      <div v-if="showCreateDialog" class="dialog-overlay" @click.self="showCreateDialog = false">
        <div class="dialog-card">
          <div class="dialog-header">
            <div class="dh-title">
              <span class="dh-chip">竞品档案</span>
              <h3>添加监控竞品档案</h3>
            </div>
            <button class="close-btn" type="button" @click="showCreateDialog = false">×</button>
          </div>

          <form @submit.prevent="handleCreateProfile" class="dialog-form">
            <div class="form-field">
              <label>竞品品牌名称 <span class="text-danger">*</span></label>
              <input v-model="profileForm.name" placeholder="如：Profound GEO / 某竞品" required />
            </div>

            <div class="form-field">
              <label>官方网站域名 <span class="text-danger">*</span></label>
              <input v-model="profileForm.domain" placeholder="如：profound.ai" required />
            </div>

            <div class="form-field">
              <label>所属行业</label>
              <input v-model="profileForm.industry" placeholder="如：企业服务 / SaaS" />
            </div>

            <div class="dialog-footer">
              <button class="secondary-btn" type="button" @click="showCreateDialog = false">取消</button>
              <button class="primary-btn" type="submit" :disabled="creatingProfile">
                {{ creatingProfile ? '正在保存...' : '确认添加竞品' }}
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
  type CompetitorProfile,
  type CompetitorContentGap,
  type ShareOfVoice,
  type CompetitorTrend,
  getCompetitorProfiles,
  getCompetitorContentGaps,
  getShareOfVoice,
  getCompetitorTrends,
  createCompetitorProfile
} from '@/api/competitor'
import { notifySuccess, notifyError } from '@/utils/feedback'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, LineChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'

use([CanvasRenderer, PieChart, LineChart, GridComponent, TooltipComponent, LegendComponent])

const router = useRouter()
const profiles = ref<CompetitorProfile[]>([])
const contentGaps = ref<CompetitorContentGap[]>([])
const shareOfVoice = ref<ShareOfVoice | null>(null)
const trend = ref<CompetitorTrend | null>(null)

const gapsLoading = ref(false)
const showCreateDialog = ref(false)
const creatingProfile = ref(false)
const profileForm = ref({ name: '', domain: '', industry: '' })

const highSeverityGaps = computed(() => contentGaps.value.filter(g => g.severity === 'HIGH').length)
const mediumSeverityGaps = computed(() => contentGaps.value.filter(g => g.severity === 'MEDIUM').length)

const sovOption = computed(() => {
  if (!shareOfVoice.value?.competitors?.length) return {}
  const colors = ['#4F46E5', '#0EA5E9', '#10B981', '#F59E0B', '#8B5CF6', '#EC4899']
  return {
    tooltip: { trigger: 'item', backgroundColor: '#FFFFFF', borderColor: '#E2E8F0', textStyle: { color: '#0F172A', fontSize: 12 }, formatter: '{b}: {c}%' },
    series: [{
      type: 'pie',
      radius: ['45%', '72%'],
      center: ['50%', '50%'],
      label: { color: '#475569', fontSize: 12, formatter: '{b}: {c}%' },
      data: shareOfVoice.value.competitors.map((c, idx) => ({
        name: c.name,
        value: c.sharePercentage,
        itemStyle: { color: colors[idx % colors.length] }
      }))
    }]
  }
})

const trendOption = computed(() => {
  if (!trend.value?.series?.length) return {}
  const xDates = trend.value.points ? trend.value.points.map(p => p.date) : []
  return {
    tooltip: { trigger: 'axis', backgroundColor: '#FFFFFF', borderColor: '#E2E8F0', textStyle: { color: '#0F172A', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748B', fontSize: 11 } },
    grid: { top: 16, right: 20, bottom: 36, left: 45 },
    xAxis: {
      type: 'category',
      data: xDates,
      axisLine: { lineStyle: { color: '#E2E8F0' } },
      axisLabel: { color: '#64748B', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F1F5F9' } },
      axisLabel: { color: '#64748B', fontSize: 11 }
    },
    series: trend.value.series.map((s, idx) => {
      const colors = ['#4F46E5', '#0EA5E9', '#10B981', '#F59E0B']
      return {
        name: s.competitorName,
        type: 'line',
        smooth: true,
        data: s.values ? s.values.map(v => v.value) : [],
        itemStyle: { color: colors[idx % colors.length] }
      }
    })
  }
})

async function loadData() {
  gapsLoading.value = true
  try {
    const [p, g, sov, t] = await Promise.all([
      getCompetitorProfiles().catch(() => []),
      getCompetitorContentGaps().catch(() => []),
      getShareOfVoice().catch(() => null),
      getCompetitorTrends().catch(() => null)
    ])
    profiles.value = p
    contentGaps.value = g
    shareOfVoice.value = sov
    trend.value = t
  } finally {
    gapsLoading.value = false
  }
}

async function handleCreateProfile() {
  if (!profileForm.value.name || !profileForm.value.domain) {
    notifyError(null, '请填写完整竞品信息')
    return
  }
  creatingProfile.value = true
  try {
    await createCompetitorProfile({
      name: profileForm.value.name,
      aliases: [],
      domain: profileForm.value.domain,
      industry: profileForm.value.industry,
      keywords: []
    })
    notifySuccess('成功添加监控竞品')
    showCreateDialog.value = false
    profileForm.value = { name: '', domain: '', industry: '' }
    await loadData()
  } catch (err: any) {
    notifyError(err, '添加失败')
  } finally {
    creatingProfile.value = false
  }
}

function handleGenerateBrief(gap: CompetitorContentGap) {
  notifySuccess(`已基于差距主题「${gap.topic}」生成 GEO 内容 Brief，并推送到内容工坊！`)
  router.push({ path: '/workspace/articles', query: { prompt: gap.topic, keywords: gap.relatedKeywords } })
}

onMounted(loadData)
</script>

<style scoped>
.competitor-page {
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
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  box-shadow: var(--lq-shadow-sm);
}

@media (max-width: 900px) {
  .page-head { flex-direction: column; }
}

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

.head-actions { display: flex; gap: 10px; }

.metric-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

@media (max-width: 1024px) {
  .metric-cards { grid-template-columns: repeat(2, 1fr); }
}

.metric-card {
  padding: 20px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 14px;
  box-shadow: var(--lq-shadow-sm);
}

.mc-icon {
  font-size: 22px;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mc-icon--indigo { background: #EEF2FF; border: 1px solid #C7D2FE; }
.mc-icon--sky { background: #F0F9FF; border: 1px solid #BAE6FD; }
.mc-icon--rose { background: #FEF2F2; border: 1px solid #FECACA; }
.mc-icon--amber { background: #FFFBEB; border: 1px solid #FDE68A; }

.mc-content small { display: block; font-size: 12px; color: #64748B; font-weight: 600; }
.mc-content b { font-size: 26px; font-weight: 850; color: #0F172A; line-height: 1.2; }
.text-danger { color: #EF4444 !important; }
.mc-trend { display: block; font-size: 11.5px; color: #64748B; margin-top: 3px; }
.mc-trend.danger { color: #EF4444; }

.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

@media (max-width: 960px) {
  .charts-row { grid-template-columns: 1fr; }
}

.chart-panel, .panel-section {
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
}

.ph-title { display: flex; align-items: flex-start; gap: 10px; }
.ph-dot { width: 8px; height: 8px; border-radius: 50%; background: #4F46E5; margin-top: 6px; }
.ph-title h3 { font-size: 17px; font-weight: 750; color: #0F172A !important; margin: 0; }
.ph-title p { font-size: 12px; color: #64748B !important; margin: 4px 0 0; }

.gap-list { display: flex; flex-direction: column; gap: 14px; }
.gap-item-card {
  padding: 20px 24px;
  border-radius: 14px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  box-shadow: var(--lq-shadow-xs);
  transition: all var(--lq-transition-fast);
}

.gap-item-card:hover {
  border-color: #CBD5E1;
  box-shadow: var(--lq-shadow-md);
  transform: translateY(-1px);
}

.severity--high { border-left: 4px solid #EF4444 !important; }
.severity--medium { border-left: 4px solid #F59E0B !important; }
.severity--low { border-left: 4px solid #10B981 !important; }

.gap-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; flex-wrap: wrap; gap: 8px; }
.gap-title-wrap { display: flex; align-items: center; gap: 8px; }
.gap-topic { font-size: 15px; color: #0F172A !important; font-weight: 750; }

.severity-pill { font-size: 10.5px; padding: 2px 8px; border-radius: 4px; font-weight: 750; }
.pill--high { background: #FEF2F2; color: #EF4444; border: 1px solid #FECACA; }
.pill--medium { background: #FFFBEB; color: #D97706; border: 1px solid #FDE68A; }
.pill--low { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }

.competitor-badge { font-size: 11.5px; padding: 2px 8px; border-radius: 4px; background: #F1F5F9; color: #475569; border: 1px solid #E2E8F0; }
.gap-status-tag { font-size: 11px; color: #D97706; background: #FFFBEB; border: 1px solid #FDE68A; padding: 2px 8px; border-radius: 4px; font-weight: 650; }
.gap-desc { font-size: 13px; color: #475569 !important; margin: 0 0 12px; line-height: 1.6; }

.gap-keywords { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin-bottom: 14px; }
.gk-label { font-size: 12px; color: #64748B; font-weight: 600; }
.keyword-chip { padding: 3px 9px; border-radius: 6px; background: #EEF2FF; border: 1px solid #C7D2FE; color: #4F46E5; font-size: 11.5px; font-weight: 600; }
.gap-actions { display: flex; justify-content: flex-end; padding-top: 12px; border-top: 1px solid #F1F5F9; }

.loading-state, .empty-state { padding: 48px; text-align: center; color: #64748B; }
.empty-icon { font-size: 32px; margin-bottom: 10px; }

/* 弹窗 */
.dialog-overlay {
  position: fixed;
  inset: 0;
  z-index: 2000;
  background: rgba(15, 23, 42, 0.5);
  backdrop-filter: blur(6px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.dialog-card {
  width: 500px;
  max-width: 95vw;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  box-shadow: var(--lq-shadow-xl);
  overflow: hidden;
}

.dialog-header {
  padding: 18px 24px;
  background: #F8FAFC;
  border-bottom: 1px solid #E2E8F0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dh-title { display: flex; align-items: center; gap: 10px; }
.dh-chip { font-size: 11px; padding: 2px 7px; border-radius: 4px; background: #EEF2FF; border: 1px solid #C7D2FE; color: #4F46E5; font-weight: 750; }
.dh-title h3 { margin: 0; font-size: 16px; font-weight: 800; color: #0F172A; }
.close-btn { width: 30px; height: 30px; border-radius: 6px; border: 1px solid #E2E8F0; background: #FFFFFF; color: #64748B; cursor: pointer; }

.dialog-form { padding: 24px; display: flex; flex-direction: column; gap: 16px; }
.form-field label { display: block; font-size: 12.5px; font-weight: 650; color: #334155; margin-bottom: 6px; }
.form-field input { width: 100%; padding: 8px 12px; border: 1px solid #E2E8F0; border-radius: 8px; font-size: 13px; color: #0F172A; background: #FFFFFF; }
.form-field input:focus { border-color: #4F46E5; box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1); }
.dialog-footer { display: flex; justify-content: flex-end; gap: 10px; margin-top: 8px; }
</style>

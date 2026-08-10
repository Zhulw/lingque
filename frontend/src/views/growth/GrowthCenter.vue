<template>
  <div class="growth-page" v-loading="loading">
    <header class="growth-hero">
      <div>
        <span class="eyebrow">LINGQUE ACTION OS</span>
        <h1>增长任务指挥中心</h1>
        <p>灵雀 AI 顾问把推荐力缺口转成可执行、可验收的任务，并在发布后自动安排回测与结果验证。</p>
      </div>
      <div class="hero-actions">
        <el-select v-model="days" style="width: 118px" @change="loadData">
          <el-option label="近 7 天" :value="7" />
          <el-option label="近 30 天" :value="30" />
          <el-option label="近 90 天" :value="90" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="loadData">刷新洞察</el-button>
      </div>
    </header>

    <el-alert
      v-if="errorMessage"
      class="page-alert"
      type="error"
      :title="errorMessage"
      show-icon
      :closable="false"
    />

    <template v-if="data">
      <section class="summary-grid">
        <article class="summary-card onboarding-card">
          <div class="card-heading">
            <div>
              <span class="section-kicker">启动进度</span>
              <h2>{{ data.onboarding.completedSteps }}/{{ data.onboarding.totalSteps }} 项已完成</h2>
            </div>
            <strong class="score-ring">{{ data.onboarding.percent }}%</strong>
          </div>
          <el-progress :percentage="data.onboarding.percent" :show-text="false" :stroke-width="8" />
          <button class="next-action" type="button" @click="go(data.onboarding.nextActionUrl)">
            <span>下一步</span>
            <b>{{ data.onboarding.nextAction }}</b>
            <i>→</i>
          </button>
        </article>

        <article class="summary-card trust-card">
          <div class="card-heading">
            <div>
              <span class="section-kicker">数据可信度</span>
              <h2>{{ trustLabel }}</h2>
            </div>
            <strong class="metric-value">{{ number(data.trust.confidenceScore) }}</strong>
          </div>
          <div class="mini-metrics">
            <div><span>任务成功率</span><b>{{ percent(data.trust.successRate) }}</b></div>
            <div><span>证据完整度</span><b>{{ percent(data.trust.evidenceCompleteness) }}</b></div>
            <div><span>跨模型一致度</span><b>{{ percent(data.trust.crossModelAgreement) }}</b></div>
          </div>
          <p class="method-note">方法版本 {{ data.trust.methodologyVersion }} · {{ data.trust.answerCount }} 条回答样本</p>
        </article>

        <article class="summary-card value-card">
          <span class="section-kicker">AI 业务价值</span>
          <div class="value-main">
            <div><strong>{{ data.attribution.aiSessions }}</strong><span>AI 会话</span></div>
            <div><strong>{{ data.attribution.conversions }}</strong><span>转化</span></div>
            <div><strong>{{ percent(data.attribution.conversionRate) }}</strong><span>转化率</span></div>
          </div>
          <div class="tracking-state">
            <span :class="{ ready: data.attribution.referralTrackingReady }">Referral {{ data.attribution.referralTrackingReady ? '已接入' : '待接入' }}</span>
            <span :class="{ ready: data.attribution.botTrackingReady }">Bot {{ data.attribution.botTrackingReady ? '已接入' : '待接入' }}</span>
          </div>
        </article>
      </section>

      <section id="stack" class="panel stack-panel">
        <div class="stack-overview">
          <div>
            <span class="section-kicker">GROWTH STACK</span>
            <h2>全链路就绪度</h2>
            <p>从事实资产到监测、内容、归因与自动化，集中检查增长闭环是否真正接通。</p>
          </div>
          <div class="stack-score"><strong>{{ data.growthStack.percent }}</strong><span>%</span><p>{{ data.growthStack.readyCapabilities }}/{{ data.growthStack.totalCapabilities }} 条链路已就绪</p></div>
        </div>
        <div class="capability-grid">
          <article v-for="item in data.growthStack.capabilities" :key="item.key" :class="['capability-card', { ready: item.ready }]">
            <div><span>{{ item.ready ? '✓' : capabilityIndex(item.key) }}</span><i>{{ item.ready ? '已接通' : '待配置' }}</i></div>
            <h3>{{ item.label }}</h3><p>{{ item.description }}</p>
            <button type="button" @click="go(item.actionUrl)">{{ item.ready ? `已有 ${item.records} 条数据` : item.actionLabel }} →</button>
          </article>
        </div>
      </section>

      <section id="impact" class="panel impact-panel">
        <div class="section-heading">
          <div><span class="section-kicker">IMPACT PROOF</span><h2>增长成效证明</h2></div>
          <div class="proof-confidence">
            <span>{{ proofConfidenceLabel(data.impactProof.confidenceLevel) }}</span>
            <b>{{ number(data.impactProof.confidenceScore) }}</b>
          </div>
        </div>
        <div class="period-caption">
          最近 {{ data.impactProof.days }} 天 <b>对比</b> 此前 {{ data.impactProof.days }} 天
          <span>当前 {{ data.impactProof.current.responseSamples }} 条 / 基准 {{ data.impactProof.baseline.responseSamples }} 条回答样本</span>
        </div>
        <div class="proof-grid">
          <article v-for="metric in data.impactProof.deltas" :key="metric.key" class="proof-metric">
            <div class="proof-top"><span>{{ metric.label }}</span><i :class="metric.direction">{{ deltaLabel(metric) }}</i></div>
            <strong>{{ metricValue(metric.current, metric.unit) }}</strong>
            <p>上周期 {{ metricValue(metric.baseline, metric.unit) }}</p>
            <div class="delta-track"><span :class="metric.direction" :style="{ width: deltaWidth(metric.deltaPercent) }"></span></div>
          </article>
        </div>
        <div class="proof-notes"><span>口径说明</span><p v-for="note in data.impactProof.notes" :key="note">{{ note }}</p></div>
      </section>

      <section class="panel actions-panel">
        <div class="section-heading">
          <div><span class="section-kicker">PRIORITY QUEUE</span><h2>现在最值得做的事</h2></div>
          <span>{{ data.actions.length }} 项行动</span>
        </div>
        <div v-if="data.actions.length" class="action-grid">
          <article v-for="item in data.actions" :key="item.id" class="action-card">
            <div class="action-top">
              <span :class="['priority', item.priority]">{{ priorityLabel(item.priority) }}</span>
              <b>{{ number(item.score) }}</b>
            </div>
            <h3>{{ item.title }}</h3>
            <p>{{ item.reason }}</p>
            <div class="impact"><span>预期价值</span>{{ item.impact }}</div>
            <el-button link type="primary" @click="go(item.actionUrl)">{{ item.actionLabel }} →</el-button>
          </article>
        </div>
        <el-empty v-else description="当前没有紧急行动，继续保持周期监测" :image-size="70" />
      </section>

      <section id="evidence" class="panel evidence-panel">
        <div class="section-heading">
          <div><span class="section-kicker">EVIDENCE TRAIL</span><h2>可追溯监测证据</h2></div>
          <span>{{ data.evidenceTrail.traceableResponses }}/{{ data.evidenceTrail.totalResponses }} 条可追溯 · {{ percent(data.evidenceTrail.traceableRate) }}</span>
        </div>
        <div v-if="data.evidenceTrail.samples.length" class="evidence-list">
          <article v-for="sample in data.evidenceTrail.samples" :key="sample.responseId" class="evidence-item">
            <div class="evidence-meta">
              <span class="provider-pill">{{ sample.provider }}</span>
              <span>{{ sample.model }}</span>
              <span>{{ formatTime(sample.collectedAt) }}</span>
              <i :class="sample.brandMentioned ? 'mentioned' : 'missing'">{{ sample.brandMentioned ? '已提及品牌' : '未提及品牌' }}</i>
            </div>
            <div class="evidence-body">
              <div><h3>{{ sample.question }}</h3><p>{{ sample.answerExcerpt || '该回答未保留可展示的正文摘要' }}</p></div>
              <div class="evidence-score"><b>{{ number(sample.visibilityScore) }}</b><span>可见度</span></div>
            </div>
            <div class="evidence-footer">
              <span>{{ sample.sourceCount }} 个引用来源<span v-if="sample.primarySource"> · {{ sourceHost(sample.primarySource) }}</span></span>
              <el-button link type="primary" @click="go(sample.reportUrl)">查看原始报告 →</el-button>
            </div>
          </article>
        </div>
        <el-empty v-else description="完成一次多平台可见度检测后，这里将保留可核验的回答证据" :image-size="70" />
      </section>

      <AutopilotPanel />

      <GrowthExperimentsPanel />

      <GrowthDiscoveryPanel />

      <BenchmarkWorkbench />

      <section id="prompts" class="panel">
        <div class="section-heading">
          <div><span class="section-kicker">PROMPT OPPORTUNITY</span><h2>用户问题机会</h2></div>
          <span>按缺席、竞品出现与可见度综合排序</span>
        </div>
        <div v-if="data.promptOpportunities.length" class="table-wrap">
          <table>
            <thead><tr><th>真实问题</th><th>意图</th><th>品牌缺席率</th><th>竞品出现</th><th>机会分</th><th>建议</th></tr></thead>
            <tbody>
              <tr v-for="item in data.promptOpportunities" :key="item.question">
                <td class="question-cell">{{ item.question }}</td>
                <td><span class="intent-tag">{{ intentLabel(item.intent) }}</span></td>
                <td>{{ percent(item.missingRate) }}</td>
                <td>{{ item.competitorCount }}/{{ item.answerCount }}</td>
                <td><b class="opportunity-score">{{ number(item.opportunityScore) }}</b></td>
                <td class="advice-cell">{{ item.recommendedAction }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <el-empty v-else description="完成一次可见度检测后，这里会生成真实问题机会" :image-size="70" />
      </section>

      <section id="citations" class="split-grid">
        <article class="panel compact-panel">
          <div class="section-heading">
            <div><span class="section-kicker">CITATION INFLUENCE</span><h2>引用影响力</h2></div>
            <strong>{{ data.citations.totalCitations }}</strong>
          </div>
          <div class="citation-summary">
            <div><b>{{ percent(data.citations.ownedShare) }}</b><span>自有来源占比</span></div>
            <div><b>{{ data.citations.externalDomains }}</b><span>外部影响域</span></div>
          </div>
          <div v-if="data.citations.influentialDomains.length" class="domain-list">
            <div v-for="domain in data.citations.influentialDomains.slice(0, 6)" :key="domain.domain">
              <span class="domain-name">{{ domain.domain }} <em v-if="domain.owned">自有</em></span>
              <span>{{ domain.citationCount }} 次 · {{ percent(domain.influenceScore) }}</span>
            </div>
          </div>
          <p v-else class="empty-copy">暂无引用来源，建议先完成一轮多平台监测。</p>
        </article>

        <article class="panel compact-panel risk-panel">
          <div class="section-heading">
            <div><span class="section-kicker">CLAIM WATCH</span><h2>品牌陈述核验</h2></div>
            <span>{{ data.citations.claimRisks.length }} 条待核验</span>
          </div>
          <div v-if="data.citations.claimRisks.length" class="risk-list">
            <button v-for="risk in data.citations.claimRisks.slice(0, 5)" :key="risk.responseId" type="button" @click="go(risk.reportUrl)">
              <span>{{ risk.provider }}</span>
              <b>{{ risk.question }}</b>
              <p>{{ risk.reason }}</p>
            </button>
          </div>
          <div v-else class="success-state"><span>✓</span><p>暂未发现缺少自有权威来源的品牌陈述</p></div>
        </article>
      </section>

      <section id="audit" class="panel audit-panel">
        <div class="section-heading">
          <div><span class="section-kicker">TECHNICAL GEO</span><h2>技术可发现性审计</h2></div>
          <span>实时抓取，不使用模拟数据</span>
        </div>
        <div class="audit-form">
          <el-input v-model="auditUrl" size="large" placeholder="https://www.example.com" @keyup.enter="runAudit" />
          <el-button type="primary" size="large" :loading="auditing" @click="runAudit">开始审计</el-button>
        </div>
        <div v-if="auditResult" class="audit-result">
          <div class="audit-score">
            <strong>{{ auditResult.score }}</strong><span>/ 100</span>
            <p>{{ levelLabel(auditResult.level) }} · {{ auditResult.responseTimeMs }}ms</p>
          </div>
          <div class="check-grid">
            <article v-for="check in auditResult.checks" :key="check.key" :class="['check-item', check.status]">
              <div><span>{{ check.status === 'passed' ? '✓' : check.status === 'warning' ? '!' : '×' }}</span><b>{{ check.label }}</b></div>
              <p>{{ check.evidence }}</p>
              <small v-if="check.status !== 'passed'">{{ check.recommendation }}</small>
            </article>
          </div>
        </div>
        <div v-else-if="data.latestTechnicalAudit" class="last-audit">
          最近审计：{{ data.latestTechnicalAudit.url }} · {{ data.latestTechnicalAudit.score }} 分 ·
          {{ formatTime(data.latestTechnicalAudit.auditedAt) }}
        </div>
      </section>

      <section id="attribution" class="panel attribution-panel">
        <div class="section-heading">
          <div><span class="section-kicker">ATTRIBUTION</span><h2>AI 流量归因</h2></div>
          <span>统计窗口 {{ data.attribution.days }} 天</span>
        </div>
        <div class="attribution-layout">
          <div class="attribution-numbers">
            <div><span>页面浏览</span><b>{{ data.attribution.pageviews }}</b></div>
            <div><span>AI 会话</span><b>{{ data.attribution.aiSessions }}</b></div>
            <div><span>转化</span><b>{{ data.attribution.conversions }}</b></div>
            <div><span>收入</span><b>¥{{ money(data.attribution.revenue) }}</b></div>
          </div>
          <div v-if="data.attribution.setupRecommendations.length" class="setup-list">
            <h3>接入建议</h3>
            <p v-for="item in data.attribution.setupRecommendations" :key="item">{{ item }}</p>
          </div>
          <div v-else class="success-state small"><span>✓</span><p>归因链路已接入，可持续观察渠道价值</p></div>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getGrowthCommandCenter,
  runTechnicalGeoAudit,
  type GrowthCommandCenter,
  type TechnicalAuditResult
} from '@/api/growth'
import AutopilotPanel from './components/AutopilotPanel.vue'
import GrowthExperimentsPanel from './components/GrowthExperimentsPanel.vue'
import GrowthDiscoveryPanel from './components/GrowthDiscoveryPanel.vue'
import BenchmarkWorkbench from './components/BenchmarkWorkbench.vue'

const router = useRouter()
const days = ref(30)
const loading = ref(false)
const auditing = ref(false)
const errorMessage = ref('')
const auditUrl = ref('')
const data = ref<GrowthCommandCenter | null>(null)
const auditResult = ref<TechnicalAuditResult | null>(null)

const trustLabel = computed(() => {
  if (!data.value?.trust.runId) return '尚无基准数据'
  return ({ high: '高可信', medium: '中等可信', low: '需提升' } as Record<string, string>)[data.value.trust.confidenceLevel] || '待评估'
})

async function loadData() {
  loading.value = true
  errorMessage.value = ''
  try {
    data.value = await getGrowthCommandCenter(days.value)
    if (!auditUrl.value && data.value.latestTechnicalAudit?.url) auditUrl.value = data.value.latestTechnicalAudit.url
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '增长数据加载失败'
  } finally {
    loading.value = false
  }
}

async function runAudit() {
  const url = auditUrl.value.trim()
  if (!/^https?:\/\//i.test(url)) {
    ElMessage.warning('请输入以 http:// 或 https:// 开头的完整网址')
    return
  }
  auditing.value = true
  try {
    auditResult.value = await runTechnicalGeoAudit(url)
    ElMessage.success('技术 GEO 审计已完成')
    await loadData()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '审计失败')
  } finally {
    auditing.value = false
  }
}

function go(path: string) {
  if (path) router.push(path)
}

function number(value: number | null | undefined) {
  return Number(value || 0).toFixed(Number(value || 0) % 1 ? 1 : 0)
}

function percent(value: number | null | undefined) {
  return `${number(value)}%`
}

function money(value: number | null | undefined) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function priorityLabel(value: string) {
  return value === 'high' ? '高优先级' : value === 'medium' ? '中优先级' : '建议'
}

function intentLabel(value: string) {
  const labels: Record<string, string> = {
    recommendation: '推荐', comparison: '对比', purchase: '购买', risk: '风险', solution: '解决方案', awareness: '认知'
  }
  return labels[value] || value
}

function levelLabel(value: string) {
  return ({ excellent: '优秀', good: '良好', needs_work: '待提升', critical: '高风险' } as Record<string, string>)[value] || value
}

function proofConfidenceLabel(value: string) {
  return ({ high: '高可信对比', medium: '中等可信', low: '样本积累中' } as Record<string, string>)[value] || '待评估'
}

function metricValue(value: number, unit: string) {
  const formatted = unit === '元' ? money(value) : number(value)
  return unit === '元' ? `¥${formatted}` : `${formatted}${unit}`
}

function deltaLabel(metric: { delta: number; deltaPercent: number; direction: string }) {
  if (metric.direction === 'flat') return '— 持平'
  return `${metric.direction === 'up' ? '↑' : '↓'} ${Math.abs(Number(metric.deltaPercent || 0)).toFixed(1)}%`
}

function deltaWidth(value: number) {
  return `${Math.max(6, Math.min(100, Math.abs(Number(value || 0))))}%`
}

function sourceHost(value: string) {
  try { return new URL(value).hostname } catch { return value }
}

function capabilityIndex(value: string) {
  return ({ brand: '01', monitoring: '02', content: '03', attribution: '04', automation: '05', alerts: '06', collaboration: '07', integrations: '08' } as Record<string, string>)[value] || '•'
}

function formatTime(value: string) {
  return value ? new Date(value).toLocaleString('zh-CN') : '—'
}

onMounted(loadData)
</script>

<style scoped>
.growth-page { max-width: 1480px; margin: 0 auto; padding: 8px 4px 56px; color: var(--lq-text-primary, #17233c); }
.growth-hero { display: flex; justify-content: space-between; gap: 28px; align-items: flex-end; padding: 26px 30px; border-radius: 24px; color: #fff; background: radial-gradient(circle at 75% 15%, rgba(87, 200, 255, .24), transparent 34%), linear-gradient(125deg, #102a43, #143f66 55%, #176b87); box-shadow: 0 18px 45px rgba(17, 53, 82, .18); }
.growth-hero h1 { margin: 8px 0 8px; font-size: clamp(28px, 3vw, 42px); letter-spacing: -.04em; }
.growth-hero p { margin: 0; max-width: 690px; color: rgba(255, 255, 255, .75); font-size: 15px; line-height: 1.7; }
.eyebrow, .section-kicker { font-size: 11px; font-weight: 800; letter-spacing: .16em; color: #34d2be; }
.hero-actions { display: flex; gap: 10px; flex: 0 0 auto; }
.page-alert { margin-top: 16px; }
.summary-grid { display: grid; grid-template-columns: 1.05fr 1.25fr 1fr; gap: 16px; margin-top: 18px; }
.summary-card, .panel { border: 1px solid rgba(27, 64, 92, .09); background: rgba(255, 255, 255, .96); border-radius: 20px; box-shadow: 0 10px 34px rgba(28, 55, 77, .07); }
.summary-card { min-height: 218px; padding: 22px; }
.card-heading, .section-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.card-heading h2, .section-heading h2 { margin: 6px 0 0; font-size: 20px; letter-spacing: -.02em; }
.score-ring { display: grid; place-items: center; width: 62px; height: 62px; border: 7px solid #d8f3ed; border-top-color: #14a68d; border-radius: 50%; color: #117b6b; font-size: 16px; }
.next-action { display: grid; grid-template-columns: auto 1fr auto; gap: 10px; width: 100%; margin-top: 20px; padding: 13px 14px; text-align: left; border: 0; border-radius: 12px; background: #f1f8f7; color: #173e3a; cursor: pointer; }
.next-action span { color: #65847f; }.next-action i { font-style: normal; color: #149c87; }
.metric-value { font-size: 46px; line-height: 1; color: #166b83; }
.mini-metrics { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-top: 24px; }
.mini-metrics div { padding: 10px; border-radius: 11px; background: #f6f8fa; }.mini-metrics span, .mini-metrics b { display: block; }.mini-metrics span { color: #718096; font-size: 11px; }.mini-metrics b { margin-top: 5px; font-size: 16px; }
.method-note { margin: 14px 0 0; color: #8492a6; font-size: 12px; }
.value-main { display: grid; grid-template-columns: repeat(3, 1fr); margin: 26px 0; }.value-main div { border-right: 1px solid #edf0f3; }.value-main div:last-child { border: 0; }.value-main strong, .value-main span { display: block; }.value-main strong { font-size: 26px; }.value-main span { margin-top: 5px; color: #7b8795; font-size: 12px; }
.tracking-state { display: flex; flex-wrap: wrap; gap: 8px; }.tracking-state span { padding: 6px 9px; border-radius: 99px; background: #fff1e5; color: #a85917; font-size: 11px; font-weight: 700; }.tracking-state .ready { background: #e7f7f3; color: #0b806c; }
.stack-panel { background:linear-gradient(135deg,#102f47,#124f62 65%,#167b79); color:#fff; }.stack-overview { display:flex; align-items:center; justify-content:space-between; gap:24px; }.stack-overview h2 { margin:7px 0 5px; font-size:24px; }.stack-overview > div > p { margin:0; color:rgba(255,255,255,.66); font-size:12px; }.stack-score { min-width:120px; text-align:right; }.stack-score strong { font-size:48px; line-height:1; }.stack-score > span { color:#4bd6c3; font-weight:800; }.stack-score p { margin:5px 0 0; color:rgba(255,255,255,.6); font-size:10px; }.capability-grid { display:grid; grid-template-columns:repeat(4,1fr); gap:10px; margin-top:22px; }.capability-card { padding:15px; border:1px solid rgba(255,255,255,.12); border-radius:14px; background:rgba(255,255,255,.065); }.capability-card.ready { background:rgba(70,211,186,.11); }.capability-card > div { display:flex; align-items:center; justify-content:space-between; }.capability-card > div span { display:grid; place-items:center; width:27px; height:27px; border-radius:8px; background:rgba(255,255,255,.1); color:#75dfd0; font-size:10px; font-weight:900; }.capability-card > div i { color:rgba(255,255,255,.5); font-size:9px; font-style:normal; }.capability-card.ready > div i { color:#71ddcd; }.capability-card h3 { margin:12px 0 5px; font-size:14px; }.capability-card p { min-height:34px; margin:0; color:rgba(255,255,255,.55); font-size:10px; line-height:1.55; }.capability-card button { margin-top:10px; padding:0; border:0; color:#66d9cb; background:none; font-size:10px; cursor:pointer; }
.impact-panel { overflow: hidden; background: linear-gradient(145deg, rgba(255,255,255,.98), rgba(240,249,248,.96)); }.proof-confidence { display: flex; align-items: center; gap: 10px; padding: 7px 10px; border-radius: 10px; background: #e5f5f1; color: #156f63; }.proof-confidence span { font-size: 11px; }.proof-confidence b { font-size: 20px; }.period-caption { display: flex; justify-content: space-between; gap: 14px; margin: -5px 0 18px; color: #718096; font-size: 12px; }.period-caption b { color: #168777; }.proof-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 10px; }.proof-metric { padding: 16px; border: 1px solid rgba(21,117,105,.1); border-radius: 14px; background: rgba(255,255,255,.88); }.proof-top { display: flex; justify-content: space-between; gap: 7px; color: #68798c; font-size: 11px; }.proof-top i { font-style: normal; font-weight: 800; }.proof-top i.up { color: #118874; }.proof-top i.down { color: #ce6049; }.proof-top i.flat { color: #8d99a7; }.proof-metric strong { display: block; margin-top: 14px; color: #173e50; font-size: 24px; }.proof-metric p { margin: 5px 0 12px; color: #98a3af; font-size: 10px; }.delta-track { height: 4px; overflow: hidden; border-radius: 99px; background: #edf1f2; }.delta-track span { display: block; height: 100%; border-radius: inherit; }.delta-track .up { background: #18a48e; }.delta-track .down { background: #dc735d; }.delta-track .flat { background: #a8b2bc; }.proof-notes { display: flex; flex-wrap: wrap; gap: 8px 16px; margin-top: 16px; padding-top: 14px; border-top: 1px solid #e4eeec; }.proof-notes span { color: #166f64; font-size: 11px; font-weight: 800; }.proof-notes p { margin: 0; color: #7d8b99; font-size: 11px; }
.evidence-list { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }.evidence-item { padding: 16px; border: 1px solid #e8edef; border-radius: 15px; background: linear-gradient(155deg, #fff, #f9fbfc); }.evidence-meta { display: flex; align-items: center; flex-wrap: wrap; gap: 7px; color: #8b97a5; font-size: 10px; }.provider-pill { padding: 4px 7px; border-radius: 6px; background: #e9f4f8; color: #276881; font-weight: 800; }.evidence-meta i { margin-left: auto; padding: 4px 7px; border-radius: 99px; font-style: normal; }.evidence-meta i.mentioned { color: #147763; background: #e5f6f1; }.evidence-meta i.missing { color: #a9612a; background: #fff1e5; }.evidence-body { display: grid; grid-template-columns: 1fr auto; gap: 14px; margin-top: 13px; }.evidence-body h3 { margin: 0; color: #2b3d50; font-size: 14px; }.evidence-body p { display: -webkit-box; overflow: hidden; margin: 7px 0 0; color: #758394; font-size: 11px; line-height: 1.6; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }.evidence-score { min-width: 54px; text-align: right; }.evidence-score b, .evidence-score span { display: block; }.evidence-score b { color: #176d82; font-size: 20px; }.evidence-score span { color: #9aa5b1; font-size: 9px; }.evidence-footer { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-top: 13px; padding-top: 11px; border-top: 1px solid #eef1f3; color: #8995a2; font-size: 10px; }
.panel { margin-top: 18px; padding: 24px; scroll-margin-top: 90px; }.section-heading { align-items: center; margin-bottom: 20px; }.section-heading > span { color: #7a899b; font-size: 12px; }.section-heading > strong { font-size: 27px; color: #176b87; }
.action-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }.action-card { min-height: 210px; padding: 18px; border: 1px solid #edf0f2; border-radius: 15px; background: linear-gradient(160deg, #fff, #f8fbfc); }.action-top { display: flex; justify-content: space-between; }.action-top > b { color: #a9b2be; }.priority { padding: 5px 8px; border-radius: 7px; font-size: 10px; font-weight: 800; }.priority.high { color: #a3402b; background: #ffebe6; }.priority.medium { color: #97640d; background: #fff3d6; }.priority.low { color: #39766a; background: #e9f6f2; }.action-card h3 { margin: 18px 0 8px; font-size: 17px; }.action-card > p { min-height: 42px; margin: 0; color: #748091; font-size: 13px; line-height: 1.6; }.impact { margin: 14px 0 8px; color: #44546a; font-size: 12px; line-height: 1.5; }.impact span { display: block; color: #9aa5b2; font-size: 10px; }
.table-wrap { overflow-x: auto; }table { width: 100%; border-collapse: collapse; font-size: 13px; }th { padding: 11px 12px; text-align: left; color: #8996a7; font-size: 11px; background: #f7f9fb; }td { padding: 14px 12px; border-bottom: 1px solid #eef1f4; color: #4b5d71; }tr:last-child td { border-bottom: 0; }.question-cell { min-width: 210px; color: #1f3045; font-weight: 650; }.advice-cell { min-width: 240px; }.intent-tag { padding: 5px 8px; border-radius: 7px; color: #3d6f8a; background: #edf6fa; }.opportunity-score { color: #d45d3c; font-size: 16px; }
.split-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }.compact-panel { margin-top: 18px; }.citation-summary { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 14px; }.citation-summary div { padding: 14px; border-radius: 12px; background: #f5f8fa; }.citation-summary b, .citation-summary span { display: block; }.citation-summary b { font-size: 22px; }.citation-summary span { color: #8491a2; font-size: 11px; }.domain-list > div { display: flex; justify-content: space-between; gap: 10px; padding: 10px 2px; border-bottom: 1px solid #eff2f4; color: #7d8998; font-size: 12px; }.domain-name { color: #33475c; font-weight: 650; }.domain-name em { margin-left: 4px; color: #138673; font-size: 10px; font-style: normal; }.empty-copy { color: #8491a2; }
.risk-list { display: grid; gap: 8px; }.risk-list button { padding: 12px 14px; text-align: left; border: 1px solid #f1e6e2; border-radius: 12px; background: #fffaf8; cursor: pointer; }.risk-list span { color: #c05f41; font-size: 10px; text-transform: uppercase; }.risk-list b { display: block; margin: 5px 0; color: #37465a; }.risk-list p { margin: 0; color: #8a7280; font-size: 11px; }.success-state { display: flex; align-items: center; justify-content: center; gap: 12px; min-height: 170px; color: #4d6e69; }.success-state span { display: grid; place-items: center; width: 38px; height: 38px; border-radius: 50%; background: #e4f7f2; color: #118573; font-weight: 900; }.success-state.small { min-height: auto; justify-content: flex-start; }
.audit-form { display: grid; grid-template-columns: 1fr auto; gap: 10px; max-width: 820px; }.audit-result { display: grid; grid-template-columns: 150px 1fr; gap: 22px; margin-top: 24px; }.audit-score { padding: 22px; border-radius: 15px; color: #fff; background: linear-gradient(145deg, #153d5d, #157d83); }.audit-score strong { font-size: 46px; }.audit-score p { margin: 14px 0 0; color: rgba(255,255,255,.75); font-size: 11px; }.check-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 9px; }.check-item { padding: 13px; border: 1px solid #e7edf0; border-radius: 12px; }.check-item > div { display: flex; gap: 8px; }.check-item > div span { font-weight: 900; }.check-item.passed > div span { color: #12947e; }.check-item.warning > div span { color: #d58a18; }.check-item.failed > div span { color: #ce5843; }.check-item p { margin: 8px 0 0; color: #6e7c8e; font-size: 11px; }.check-item small { display: block; margin-top: 8px; color: #a05a43; line-height: 1.45; }.last-audit { margin-top: 18px; padding: 12px 14px; border-radius: 10px; background: #f5f8fa; color: #66788b; font-size: 12px; }
.attribution-layout { display: grid; grid-template-columns: 1.2fr 1fr; gap: 24px; }.attribution-numbers { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }.attribution-numbers div { padding: 16px; border-radius: 12px; background: #f4f8fa; }.attribution-numbers span, .attribution-numbers b { display: block; }.attribution-numbers span { color: #8491a2; font-size: 11px; }.attribution-numbers b { margin-top: 7px; font-size: 21px; }.setup-list h3 { margin: 0 0 8px; font-size: 14px; }.setup-list p { position: relative; margin: 7px 0; padding-left: 13px; color: #6f7e90; font-size: 12px; }.setup-list p::before { position: absolute; left: 0; content: '•'; color: #18a18a; }
@media (max-width: 1150px) { .summary-grid { grid-template-columns: 1fr 1fr; }.value-card { grid-column: span 2; }.capability-grid { grid-template-columns:repeat(2,1fr); }.proof-grid { grid-template-columns: repeat(3, 1fr); }.action-grid { grid-template-columns: repeat(2, 1fr); }.check-grid { grid-template-columns: repeat(2, 1fr); }.attribution-layout { grid-template-columns: 1fr; } }
@media (max-width: 720px) { .growth-hero { align-items: stretch; flex-direction: column; padding: 22px; }.hero-actions { flex-wrap: wrap; }.summary-grid, .split-grid, .evidence-list { grid-template-columns: 1fr; }.value-card { grid-column: auto; }.stack-overview { align-items:flex-start; }.capability-grid { grid-template-columns:1fr; }.proof-grid { grid-template-columns: repeat(2, 1fr); }.period-caption { flex-direction: column; }.action-grid { grid-template-columns: 1fr; }.mini-metrics, .attribution-numbers { grid-template-columns: repeat(2, 1fr); }.audit-result { grid-template-columns: 1fr; }.check-grid { grid-template-columns: 1fr; }.audit-form { grid-template-columns: 1fr; } }
</style>

<template>
  <div class="brand-growth-page" v-loading="loading">
    <header class="brand-growth-hero opportunity-hero">
      <div>
        <span class="brand-kicker">ANSWER OPPORTUNITY RADAR</span>
        <h1>找到客户正在问、竞品正在赢的答案</h1>
        <p>把Prompt趋势、品牌缺席、竞品出现和URL引用变化合并为一张机会雷达，只优先展示真正值得投入的AI答案。</p>
        <div class="hero-cta-row">
          <button class="primary" type="button" @click="go('/workspace/action-center')">生成增长任务</button>
          <button class="secondary" type="button" @click="go('/workspace/keywords')">管理问题库</button>
        </div>
      </div>
      <div class="radar-summary">
        <div><strong>{{ trends.length }}</strong><span>趋势问题</span></div>
        <div><strong>{{ priorityCount }}</strong><span>高价值机会</span></div>
        <div><strong>{{ citations.length }}</strong><span>引用URL</span></div>
      </div>
    </header>

    <section class="filter-bar">
      <div><button v-for="item in [7,30,90]" :key="item" :class="{ active: days === item }" type="button" @click="changeDays(item)">近 {{ item }} 天</button></div>
      <span class="data-note"><i></i>仅展示真实监测与引用数据</span>
    </section>

    <div v-if="errorMessage" class="error-banner">{{ errorMessage }} <button type="button" @click="load">重新加载</button></div>

    <template v-if="!loading">
      <section class="opportunity-cards">
        <article v-for="(item,index) in topOpportunities" :key="item.question">
          <span>0{{ index + 1 }} · {{ trendLabel(item.trend) }}</span>
          <strong>{{ item.question }}</strong>
          <p>{{ item.recommendedAction }}</p>
          <div><b>{{ number(item.opportunityScore) }}</b><small>机会分</small><em>品牌提及 {{ percent(item.currentMentionRate) }}</em></div>
          <button type="button" @click="go(`/workspace/articles?prompt=${encodeURIComponent(item.question)}`)">围绕此问题创作 →</button>
        </article>
        <div v-if="!topOpportunities.length" class="state-card opportunity-empty">
          <strong>等待第一批答案机会</strong>
          <p>完成一次多模型检测后，灵雀会比较当前周期与上一周期，识别上升问题和品牌缺口。</p>
          <button type="button" @click="go('/workspace/monitoring/runs')">开始检测</button>
        </div>
      </section>

      <section class="brand-panel">
        <div class="brand-section-head">
          <div><span class="brand-kicker">PROMPT SIGNALS</span><h2>客户问题趋势</h2><p>按照机会分排序，综合样本增长、品牌缺席、跨平台覆盖与可见度。</p></div>
          <span>{{ trends.length }} 个真实问题</span>
        </div>
        <div v-if="trends.length" class="opportunity-table-wrap">
          <table>
            <thead><tr><th>真实问题</th><th>趋势</th><th>样本变化</th><th>品牌提及</th><th>平台数</th><th>机会分</th><th></th></tr></thead>
            <tbody><tr v-for="item in trends" :key="item.question">
              <td><b>{{ item.question }}</b><small>{{ item.recommendedAction }}</small></td>
              <td><span :class="['trend-pill', item.trend]">{{ trendLabel(item.trend) }}</span></td>
              <td :class="tone(item.sampleGrowth)">{{ signedPercent(item.sampleGrowth) }}</td>
              <td>{{ percent(item.currentMentionRate) }}</td>
              <td>{{ item.providerCount }}</td>
              <td><strong class="score-cell">{{ number(item.opportunityScore) }}</strong></td>
              <td><button type="button" @click="go(`/workspace/articles?prompt=${encodeURIComponent(item.question)}`)">创建内容</button></td>
            </tr></tbody>
          </table>
        </div>
        <div v-else class="empty-copy">暂无可计算的Prompt趋势。</div>
      </section>

      <section class="brand-panel">
        <div class="brand-section-head">
          <div><span class="brand-kicker">URL CITATION MAP</span><h2>URL级引用地图</h2><p>看清具体哪一个页面正在获得、增长或失去AI引用，以及它带来了多少访问和转化。</p></div>
          <button class="text-action" type="button" @click="go('/workspace/referral-analytics')">查看完整归因 →</button>
        </div>
        <div v-if="citations.length" class="citation-map">
          <article v-for="item in citations" :key="item.url">
            <div class="citation-url"><span :class="['source-kind', { owned: item.owned }]">{{ item.owned ? '自有' : '外部' }}</span><div><b>{{ item.domain || '未知来源' }}</b><small>{{ item.url }}</small></div></div>
            <div class="citation-volume"><strong>{{ item.currentCitations }}</strong><span>当前引用</span><em :class="tone(item.citationDelta)">{{ signed(item.citationDelta) }}</em></div>
            <div class="citation-impact"><span>{{ item.providerCount }} 个AI平台</span><span>{{ item.aiSessions }} 次会话</span><span>{{ item.conversions }} 次转化</span></div>
            <div class="citation-questions"><span v-for="question in item.questions.slice(0,2)" :key="question">{{ question }}</span></div>
            <i :class="['citation-status', item.status]">{{ citationStatus(item.status) }}</i>
          </article>
        </div>
        <div v-else class="empty-copy">监测回答产生引用来源后，这里会形成URL级引用地图。</div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPromptTrends, getUrlCitations, type PromptTrendItem, type UrlCitationItem } from '@/api/growth'
import './brand-growth.css'

const router = useRouter()
const days = ref(30)
const loading = ref(false)
const errorMessage = ref('')
const trends = ref<PromptTrendItem[]>([])
const citations = ref<UrlCitationItem[]>([])
const topOpportunities = computed(() => trends.value.slice(0, 3))
const priorityCount = computed(() => trends.value.filter(item => item.opportunityScore >= 65).length)

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [promptRows, citationRows] = await Promise.all([getPromptTrends(days.value, 30), getUrlCitations(days.value, 30)])
    trends.value = promptRows || []
    citations.value = citationRows || []
  } catch (error) { errorMessage.value = error instanceof Error ? error.message : '答案机会加载失败' }
  finally { loading.value = false }
}
function changeDays(value: number) { days.value = value; load() }
function go(path: string) { router.push(path) }
function number(value: number) { return Number(value || 0).toFixed(Number(value || 0) % 1 ? 1 : 0) }
function percent(value: number) { return `${number(value)}%` }
function signed(value: number) { return `${value > 0 ? '+' : ''}${number(value)}` }
function signedPercent(value: number) { return `${signed(value)}%` }
function tone(value: number) { return value > 0 ? 'positive' : value < 0 ? 'negative' : 'neutral' }
function trendLabel(value: string) { return ({ rising: '快速上升', stable: '保持稳定', declining: '热度下降' } as Record<string,string>)[value] || value }
function citationStatus(value: string) { return ({ growing: '引用增长', declining: '引用下降', lost: '引用流失', stable: '保持稳定' } as Record<string,string>)[value] || value }

onMounted(load)
</script>

<style scoped>
.radar-summary{min-width:300px;display:grid;grid-template-columns:repeat(3,1fr);gap:1px;padding:1px;border:1px solid rgba(255,255,255,.12);border-radius:18px;background:rgba(255,255,255,.08);overflow:hidden}.radar-summary>div{display:flex;align-items:center;justify-content:center;flex-direction:column;min-height:92px;background:rgba(3,33,39,.38)}.radar-summary strong{font-size:30px}.radar-summary span{margin-top:4px;color:rgba(255,255,255,.58);font-size:9px}.filter-bar{display:flex;align-items:center;justify-content:space-between}.filter-bar>div{display:flex;gap:6px}.filter-bar button{padding:8px 12px;border:1px solid #dce7e7;border-radius:9px;color:#63777e;background:#fff;cursor:pointer}.filter-bar button.active{border-color:#178b7c;color:#fff;background:#178b7c}.opportunity-cards{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}.opportunity-cards>article{display:flex;flex-direction:column;min-height:230px;padding:21px;border:1px solid #e0e9e9;border-radius:19px;background:linear-gradient(145deg,#fff,#f5fbfa);box-shadow:0 10px 28px rgba(29,72,78,.05)}.opportunity-cards>article>span{color:#188879;font-size:9px;font-weight:900;letter-spacing:.1em}.opportunity-cards>article>strong{margin:12px 0 7px;font-size:17px;line-height:1.45}.opportunity-cards>article>p{flex:1;margin:0;color:#71848a;font-size:11px;line-height:1.65}.opportunity-cards>article>div{display:flex;align-items:baseline;gap:6px;margin:14px 0}.opportunity-cards>article>div b{font-size:30px;color:#117a6e}.opportunity-cards>article>div small{color:#86959a}.opportunity-cards>article>div em{margin-left:auto;color:#677c82;font-size:10px;font-style:normal}.opportunity-cards>article>button{align-self:flex-start;border:0;color:#157f72;background:none;font-weight:800;cursor:pointer}.opportunity-empty{grid-column:1/-1}.opportunity-table-wrap{overflow:auto}.opportunity-table-wrap table{width:100%;border-collapse:collapse;font-size:11px}.opportunity-table-wrap th{padding:10px;text-align:left;color:#839197;background:#f6f9f9;white-space:nowrap}.opportunity-table-wrap td{padding:13px 10px;border-bottom:1px solid #edf1f1;color:#586e75}.opportunity-table-wrap td:first-child{min-width:280px}.opportunity-table-wrap td:first-child b,.opportunity-table-wrap td:first-child small{display:block}.opportunity-table-wrap td:first-child b{color:#18353b;font-size:12px}.opportunity-table-wrap td:first-child small{margin-top:5px;color:#8a979c}.opportunity-table-wrap td button,.text-action{border:0;color:#157f72;background:none;font-weight:800;cursor:pointer;white-space:nowrap}.trend-pill{padding:5px 8px;border-radius:999px;background:#eef3f3}.trend-pill.rising{color:#087b68;background:#e8f8f4}.trend-pill.declining{color:#a85a48;background:#fff0ec}.positive{color:#07836e!important}.negative{color:#bf5b4c!important}.score-cell{color:#117c70;font-size:16px}.citation-map{display:flex;flex-direction:column}.citation-map>article{display:grid;grid-template-columns:minmax(260px,1.2fr) 100px 230px minmax(190px,.8fr) 80px;gap:14px;align-items:center;padding:15px 4px;border-bottom:1px solid #edf1f1}.citation-url{min-width:0;display:flex;align-items:center;gap:10px}.citation-url>div{min-width:0}.citation-url b,.citation-url small{display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.citation-url b{font-size:12px}.citation-url small{margin-top:4px;color:#8a989d;font-size:9px}.source-kind{padding:4px 6px;border-radius:7px;color:#7b878c;background:#eef2f2;font-size:8px}.source-kind.owned{color:#087765;background:#e8f7f3}.citation-volume{display:grid;grid-template-columns:auto 1fr;align-items:baseline;gap:0 5px}.citation-volume strong{font-size:22px}.citation-volume span{color:#86949a;font-size:8px}.citation-volume em{grid-column:1/-1;font-size:9px;font-style:normal}.citation-impact{display:flex;gap:6px}.citation-impact span,.citation-questions span{padding:5px 7px;border-radius:7px;color:#657a80;background:#f2f6f6;font-size:8px}.citation-questions{display:flex;min-width:0;gap:5px;overflow:hidden}.citation-questions span{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.citation-status{justify-self:end;padding:5px 7px;border-radius:999px;color:#65777d;background:#edf2f2;font-size:8px;font-style:normal}.citation-status.growing{color:#087865;background:#e9f8f4}.citation-status.declining,.citation-status.lost{color:#aa5849;background:#fff0ec}.error-banner{padding:13px 15px;border:1px solid #f0d0c8;border-radius:12px;color:#a85347;background:#fff5f2}.error-banner button{float:right;border:0;color:inherit;background:none;font-weight:800}@media(max-width:1050px){.opportunity-cards{grid-template-columns:1fr}.citation-map>article{grid-template-columns:minmax(0,1fr) 80px 80px}.citation-impact,.citation-questions{display:none}}@media(max-width:700px){.radar-summary{min-width:0}.filter-bar{align-items:flex-start;flex-direction:column;gap:10px}.citation-map>article{grid-template-columns:minmax(0,1fr) 65px}.citation-status{display:none}}
</style>

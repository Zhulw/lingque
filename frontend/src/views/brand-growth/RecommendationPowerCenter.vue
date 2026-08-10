<template>
  <div class="brand-growth-page" v-loading="loading">
    <header class="brand-growth-hero recommendation-hero">
      <div>
        <span class="brand-kicker">LINGQUE RECOMMENDATION INDEX</span>
        <h1>让 AI 看见你、引用你、推荐你</h1>
        <p>灵雀推荐力不是演示分数。它根据真实AI回答中的推荐、提及、可见位置、自有引用和证据完整度计算，并保留可核验的原始证据。</p>
        <div class="hero-cta-row">
          <button class="primary" type="button" @click="go('/workspace/monitoring/runs')">开始一次真实检测</button>
          <button class="secondary" type="button" @click="go('/workspace/brand-truth')">治理品牌真相</button>
          <button class="secondary" type="button" @click="go('/workspace/opportunities')">查看答案机会</button>
          <button class="secondary" type="button" @click="printReport">导出推荐力报告</button>
        </div>
      </div>
      <div :class="['power-orbit', { unavailable: !power?.available }]">
        <span>灵雀推荐力</span>
        <strong>{{ power?.available ? number(power.score) : '--' }}</strong>
        <small>{{ power?.available ? levelLabel(power.level) : '等待真实样本' }}</small>
        <i>{{ power?.sampleSize || 0 }} 条AI回答</i>
      </div>
    </header>

    <div v-if="errorMessage" class="error-banner">
      {{ errorMessage }}
      <button type="button" @click="load">重新加载</button>
    </div>

    <template v-if="data">
      <section v-if="!power.available" class="state-card">
        <strong>推荐力将在第一次真实检测后生成</strong>
        <p>{{ power.summary }} 系统不会用默认值、竞品样例或模拟数据代替你的实际结果。</p>
        <button type="button" @click="go('/workspace/monitoring/runs')">建立AI推荐基线</button>
      </section>

      <template v-else>
        <section class="component-grid">
          <article v-for="item in power.components" :key="item.key" :class="['component-card', item.status]">
            <div><span>{{ item.label }}</span><b>{{ number(item.value) }}</b></div>
            <div class="component-track"><i :style="{ width: `${Math.min(100, item.value)}%` }"></i></div>
            <p>{{ item.explanation }}</p>
            <small>权重 {{ Math.round(item.weight * 100) }}% · 贡献 {{ number(item.contribution) }} 分</small>
          </article>
        </section>

        <section class="brand-panel diagnosis-panel">
          <div class="brand-section-head">
            <div>
              <span class="brand-kicker">DIAGNOSIS</span>
              <h2>推荐力诊断</h2>
              <p>{{ power.summary }}</p>
            </div>
            <span>{{ power.formulaVersion }}</span>
          </div>
          <div class="diagnosis-grid">
            <article>
              <span>数据成功率</span><strong>{{ percent(data.trust.successRate) }}</strong>
              <p>检测任务成功返回并进入计算的回答比例</p>
            </article>
            <article>
              <span>证据完整度</span><strong>{{ percent(data.trust.evidenceCompleteness) }}</strong>
              <p>保留正文、原始响应或引用来源的回答比例</p>
            </article>
            <article>
              <span>跨模型一致性</span><strong>{{ percent(data.trust.crossModelAgreement) }}</strong>
              <p>不同AI平台对同一问题是否得出一致品牌结论</p>
            </article>
            <article>
              <span>自有引用占比</span><strong>{{ percent(data.citations.ownedShare) }}</strong>
              <p>AI引用中来自官网和品牌事实页的比例</p>
            </article>
          </div>
          <div class="methodology-strip">
            <div class="data-note"><i></i>真实数据 · {{ power.sampleSize }} 条样本 · {{ formatTime(power.calculatedAt) }} 更新</div>
            <button type="button" @click="methodOpen = !methodOpen">{{ methodOpen ? '收起口径' : '查看计算口径' }}</button>
          </div>
          <div v-if="methodOpen" class="methodology-notes">
            <p v-for="note in data.trust.methodologyNotes" :key="note">{{ note }}</p>
          </div>
        </section>
      </template>

      <section class="brand-panel">
        <div class="brand-section-head">
          <div><span class="brand-kicker">EVIDENCE CHAIN</span><h2>每一个分数，都能回到原始答案</h2><p>问题 → AI回答 → 品牌提及 → 引用URL → 检测模型与时间。</p></div>
          <span>{{ data.evidenceTrail.traceableResponses }}/{{ data.evidenceTrail.totalResponses }} 可追溯</span>
        </div>
        <div v-if="data.evidenceTrail.samples.length" class="evidence-chain-list">
          <button v-for="sample in data.evidenceTrail.samples.slice(0, 6)" :key="sample.responseId" type="button" @click="go(sample.reportUrl)">
            <span class="provider-badge">{{ sample.provider }}</span>
            <span class="evidence-question"><b>{{ sample.question }}</b><small>{{ sample.answerExcerpt || '已保留回答证据，点击查看完整报告' }}</small></span>
            <span class="evidence-source"><b>{{ sample.sourceCount }} 个来源</b><small>{{ sample.primarySource ? sourceHost(sample.primarySource) : '未发现引用URL' }}</small></span>
            <i :class="sample.brandMentioned ? 'mentioned' : 'missing'">{{ sample.brandMentioned ? '已提及' : '机会缺口' }}</i>
          </button>
        </div>
        <div v-else class="empty-copy">完成多模型检测后，这里会展示可核验的AI回答证据。</div>
      </section>

      <section class="brand-panel next-opportunity">
        <div>
          <span class="brand-kicker">NEXT BEST OPPORTUNITY</span>
          <h2>{{ topOpportunity?.question || '继续建立你的高价值问题库' }}</h2>
          <p>{{ topOpportunity?.recommendedAction || '补充客户在比较、采购和决策阶段真实会问的问题，灵雀才能发现可争夺的AI答案。' }}</p>
        </div>
        <div v-if="topOpportunity"><strong>{{ number(topOpportunity.opportunityScore) }}</strong><span>机会分</span></div>
        <button type="button" @click="go('/workspace/opportunities')">进入答案机会雷达 →</button>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getGrowthCommandCenter, type GrowthCommandCenter, type RecommendationPower } from '@/api/growth'
import './brand-growth.css'

const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const data = ref<GrowthCommandCenter | null>(null)
const methodOpen = ref(false)
const emptyPower: RecommendationPower = {
  available: false,
  score: 0,
  level: 'not_available',
  sampleSize: 0,
  formulaVersion: 'LRI-1.0',
  components: [],
  summary: '完成首次真实检测后即可生成推荐力。',
  calculatedAt: '',
}
const power = computed(() => data.value?.recommendationPower ?? emptyPower)
const topOpportunity = computed(() => data.value?.promptOpportunities?.[0])

async function load() {
  loading.value = true
  errorMessage.value = ''
  try { data.value = await getGrowthCommandCenter(30) }
  catch (error) { errorMessage.value = error instanceof Error ? error.message : '推荐力数据加载失败' }
  finally { loading.value = false }
}
function go(path: string) { router.push(path) }
function printReport() { window.print() }
function number(value: number | null | undefined) { return Number(value || 0).toFixed(Number(value || 0) % 1 ? 1 : 0) }
function percent(value: number | null | undefined) { return `${number(value)}%` }
function levelLabel(level: string) { return ({ leading: '行业领先', growing: '加速增长', emerging: '正在形成', starting: '基础建设' } as Record<string, string>)[level] || '待评估' }
function formatTime(value: string) { return value ? new Date(value).toLocaleString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }) : '时间未知' }
function sourceHost(value: string) { try { return new URL(value).hostname } catch { return value } }

onMounted(load)
</script>

<style scoped>
.power-orbit{width:176px;height:176px;display:flex;align-items:center;justify-content:center;flex-direction:column;border:1px solid rgba(132,244,219,.42);border-radius:50%;background:radial-gradient(circle,rgba(33,174,151,.28),rgba(7,43,48,.45));box-shadow:0 0 0 12px rgba(114,240,211,.06),0 0 0 24px rgba(114,240,211,.025)}
.power-orbit span{color:#a7f4e2;font-size:11px}.power-orbit strong{margin:3px 0;color:#fff;font-size:58px;line-height:1}.power-orbit small{font-weight:800}.power-orbit i{margin-top:9px;color:rgba(255,255,255,.55);font-size:9px;font-style:normal}.power-orbit.unavailable strong{font-size:44px}.component-grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:11px}.component-card{padding:18px;border:1px solid #e1e9ea;border-radius:17px;background:#fff}.component-card>div:first-child{display:flex;align-items:baseline;justify-content:space-between;gap:8px}.component-card span{color:#667b82;font-size:11px}.component-card b{font-size:25px}.component-track{height:5px;margin:12px 0;border-radius:9px;background:#edf2f2;overflow:hidden}.component-track i{display:block;height:100%;border-radius:inherit;background:#1ca58d}.component-card.priority .component-track i{background:#d3735e}.component-card.opportunity .component-track i{background:#d3a33f}.component-card p{min-height:46px;margin:0;color:#7a8a90;font-size:10px;line-height:1.55}.component-card small{color:#94a0a5;font-size:9px}.diagnosis-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}.diagnosis-grid article{padding:16px;border-radius:14px;background:#f5f9f8}.diagnosis-grid span{color:#71838a;font-size:10px}.diagnosis-grid strong{display:block;margin:6px 0;font-size:25px}.diagnosis-grid p{margin:0;color:#849398;font-size:9px;line-height:1.5}.methodology-strip{display:flex;align-items:center;justify-content:space-between;margin-top:16px;padding-top:14px;border-top:1px solid #eaf0f0}.methodology-strip button{border:0;color:#147e71;background:none;font-weight:800;cursor:pointer}.methodology-notes{margin-top:10px;padding:12px 14px;border-radius:12px;background:#f3f8f7}.methodology-notes p{margin:4px 0;color:#60757a;font-size:10px}.evidence-chain-list{display:flex;flex-direction:column}.evidence-chain-list>button{display:grid;grid-template-columns:90px minmax(0,1fr) 150px 70px;gap:14px;align-items:center;padding:14px 6px;border:0;border-bottom:1px solid #edf1f1;background:#fff;text-align:left;cursor:pointer}.provider-badge{justify-self:start;padding:5px 8px;border-radius:8px;color:#146e65;background:#eaf7f4;font-size:10px;font-weight:800}.evidence-question,.evidence-source{min-width:0;display:flex;flex-direction:column}.evidence-question b,.evidence-question small,.evidence-source b,.evidence-source small{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.evidence-question b{font-size:12px}.evidence-question small,.evidence-source small{margin-top:4px;color:#8a989d;font-size:9px}.evidence-source b{font-size:10px}.evidence-chain-list i{justify-self:end;padding:5px 8px;border-radius:999px;font-size:9px;font-style:normal}.evidence-chain-list i.mentioned{color:#087c67;background:#e9f8f4}.evidence-chain-list i.missing{color:#b4634f;background:#fff0ec}.next-opportunity{display:grid;grid-template-columns:minmax(0,1fr) auto auto;align-items:center;gap:25px;background:linear-gradient(130deg,#f3fbf9,#fff)}.next-opportunity h2{margin:6px 0;font-size:20px}.next-opportunity p{margin:0;color:#72858b;font-size:11px}.next-opportunity>div:nth-child(2){display:flex;flex-direction:column;align-items:center}.next-opportunity>div:nth-child(2) strong{font-size:34px;color:#117b70}.next-opportunity>div:nth-child(2) span{color:#86959a;font-size:9px}.next-opportunity>button{padding:11px 15px;border:0;border-radius:10px;color:#fff;background:#158779;font-weight:800;cursor:pointer}.error-banner{padding:13px 15px;border:1px solid #f0d0c8;border-radius:12px;color:#a85347;background:#fff5f2}.error-banner button{float:right;border:0;color:inherit;background:none;font-weight:800}@media(max-width:1100px){.component-grid{grid-template-columns:repeat(2,1fr)}.diagnosis-grid{grid-template-columns:repeat(2,1fr)}}@media(max-width:760px){.power-orbit{width:145px;height:145px}.evidence-chain-list>button{grid-template-columns:70px minmax(0,1fr) 60px}.evidence-source{display:none}.next-opportunity{grid-template-columns:1fr}.next-opportunity>div:nth-child(2){align-items:flex-start}}@media(max-width:560px){.component-grid,.diagnosis-grid{grid-template-columns:1fr}}
</style>

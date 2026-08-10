<template>
  <div class="truth-page" v-loading="loading">
    <header class="truth-hero">
      <div class="truth-copy">
        <span class="truth-kicker">LINGQUE BRAND TRUTH PROTOCOL · {{ summary.protocolVersion || 'BTP-1.0' }}</span>
        <h1>让品牌说的每一句话，都准确、有据、可追责</h1>
        <p>统一官网、销售、AI 员工和内容团队的品牌口径。审核后的事实会被 AI 工作流优先采用；修改后自动失效，避免过期价格、错误资质和区域口径混入交付。</p>
        <div class="truth-actions">
          <button class="primary" type="button" @click="router.push('/workspace/brand?section=knowledge')">录入品牌事实</button>
          <button type="button" @click="load">刷新治理状态</button>
        </div>
      </div>
      <div :class="['truth-score', summary.level]">
        <span>品牌真相健康度</span>
        <strong>{{ summary.available ? formatScore(summary.truthHealthScore) : '--' }}</strong>
        <small>{{ summary.available ? levelLabel(summary.level) : '等待真实资料' }}</small>
        <i>只计算真实品牌事实</i>
      </div>
    </header>

    <div v-if="errorMessage" class="truth-error">{{ errorMessage }}<button type="button" @click="load">重试</button></div>

    <section v-if="!summary.available && !loading" class="truth-empty">
      <b>先建立第一条可验证的品牌事实</b>
      <p>建议从公司主体、核心产品、服务边界、权威资质和客户案例开始。系统不会用演示数据生成虚假健康分。</p>
      <button type="button" @click="router.push('/workspace/brand?section=knowledge')">进入企业事实库</button>
    </section>

    <template v-else>
      <section class="metric-grid">
        <article><span>事实总数</span><strong>{{ summary.totalClaims }}</strong><small>纳入治理范围</small></article>
        <article class="good"><span>已验证</span><strong>{{ summary.verifiedClaims }}</strong><small>可优先用于 AI</small></article>
        <article class="warn"><span>待审批</span><strong>{{ summary.pendingClaims }}</strong><small>等待企业责任人</small></article>
        <article :class="{ danger: summary.overdueClaims > 0 }"><span>已过期</span><strong>{{ summary.overdueClaims }}</strong><small>需要重新复核</small></article>
        <article><span>有证据</span><strong>{{ summary.evidenceBackedClaims }}</strong><small>已关联文件或引用</small></article>
        <article :class="{ danger: summary.conflictingClaims > 0 }"><span>口径冲突</span><strong>{{ summary.conflictingClaims }}</strong><small>同名事实内容不一致</small></article>
      </section>

      <section class="truth-panel protocol-panel">
        <div class="section-head"><div><span>TRANSPARENT SCORE</span><h2>分数怎么算，一目了然</h2></div><p>{{ summary.summary }}</p></div>
        <div class="component-grid">
          <article v-for="item in summary.components" :key="item.key">
            <div><b>{{ item.label }}</b><strong>{{ formatScore(item.value) }}%</strong></div>
            <div class="bar"><i :style="{ width: `${Math.min(100, item.value)}%` }"></i></div>
            <p>{{ item.explanation }}</p><small>权重 {{ Math.round(item.weight * 100) }}% · 贡献 {{ formatScore(item.contribution) }} 分</small>
          </article>
        </div>
      </section>

      <section class="truth-panel">
        <div class="section-head claims-head">
          <div><span>GOVERNED CLAIMS</span><h2>品牌事实治理台</h2></div>
          <div class="filters">
            <input v-model.trim="filters.keyword" placeholder="搜索标题或内容" @keyup.enter="loadClaims">
            <select v-model="filters.governanceStatus" @change="loadClaims"><option value="">全部状态</option><option value="unreviewed">待整理</option><option value="pending_review">待审批</option><option value="verified">已验证</option><option value="rejected">已驳回</option></select>
            <select v-model="filters.riskLevel" @change="loadClaims"><option value="">全部风险</option><option value="critical">关键</option><option value="high">高</option><option value="medium">中</option><option value="low">低</option></select>
            <button type="button" @click="loadClaims">查询</button>
          </div>
        </div>

        <div v-if="claims.length" class="claim-list">
          <article v-for="claim in claims" :key="claim.id" :class="['claim-card', { conflict: claim.conflict }]">
            <div class="claim-main">
              <div class="claim-tags">
                <span :class="`status ${claim.governanceStatus}`">{{ statusLabel(claim.governanceStatus) }}</span>
                <span :class="`risk ${claim.riskLevel}`">{{ riskLabel(claim.riskLevel) }}风险</span>
                <span>{{ claim.marketScope || 'global' }} · {{ claim.locale || 'zh-CN' }}</span>
                <span v-if="claim.conflict" class="conflict-label">发现口径冲突</span>
              </div>
              <h3>{{ claim.title }}</h3>
              <p>{{ claim.content }}</p>
              <div class="claim-meta">
                <span>负责人：{{ claim.ownerName || '当前录入人' }}</span>
                <span>证据：{{ claim.evidenceCount }}</span>
                <span>被引用：{{ claim.citationCount }}</span>
                <span v-if="claim.reviewDueAt">复核：{{ formatDate(claim.reviewDueAt) }}</span>
                <a v-if="safeSourceUrl(claim.sourceUrl)" :href="safeSourceUrl(claim.sourceUrl)" target="_blank" rel="noopener noreferrer">查看来源</a>
              </div>
            </div>
            <div class="claim-actions">
              <button v-if="claim.governanceStatus !== 'pending_review' && claim.governanceStatus !== 'verified'" type="button" @click="submitClaim(claim)">提交审批</button>
              <template v-if="isTenantAdmin && claim.governanceStatus === 'pending_review'">
                <button class="approve" type="button" @click="verifyClaim(claim)">验证通过</button>
                <button class="reject" type="button" @click="rejectClaim(claim)">驳回</button>
              </template>
              <span v-if="claim.governanceStatus === 'verified'">{{ claim.verifierName || '企业管理员' }} 已验证</span>
            </div>
          </article>
        </div>
        <div v-else class="claim-empty">当前筛选条件下没有品牌事实。</div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { getUserInfo } from '@/api/request'
import {
  getBrandTruthClaims, getBrandTruthSummary, rejectBrandTruthClaim,
  submitBrandTruthClaim, verifyBrandTruthClaim,
  type BrandTruthClaim, type BrandTruthSummary,
} from '@/api/brand-truth'

const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const claims = ref<BrandTruthClaim[]>([])
const filters = reactive({ keyword: '', governanceStatus: '', riskLevel: '' })
const emptySummary: BrandTruthSummary = { available: false, truthHealthScore: 0, level: 'not_available', totalClaims: 0, verifiedClaims: 0, pendingClaims: 0, overdueClaims: 0, evidenceBackedClaims: 0, criticalRiskClaims: 0, conflictingClaims: 0, protocolVersion: 'BTP-1.0', components: [], summary: '' }
const summary = ref<BrandTruthSummary>(emptySummary)
const currentUser = getUserInfo() as { role?: string } | null
const isTenantAdmin = computed(() => currentUser?.role === 'TENANT_ADMIN')

async function load() {
  loading.value = true; errorMessage.value = ''
  try { [summary.value, claims.value] = await Promise.all([getBrandTruthSummary(), getBrandTruthClaims(filters)]) }
  catch (error) { errorMessage.value = error instanceof Error ? error.message : '品牌真相数据加载失败' }
  finally { loading.value = false }
}
async function loadClaims() {
  try { claims.value = await getBrandTruthClaims(filters) }
  catch (error) { ElMessage.error(error instanceof Error ? error.message : '查询失败') }
}
async function submitClaim(claim: BrandTruthClaim) {
  await submitBrandTruthClaim(claim.id, { riskLevel: claim.riskLevel, marketScope: claim.marketScope, locale: claim.locale })
  ElMessage.success('已提交企业管理员审批'); await load()
}
async function verifyClaim(claim: BrandTruthClaim) {
  const result = await ElMessageBox.prompt('填写验证说明（可选），通过后 180 天复核一次。', `验证「${claim.title}」`, { confirmButtonText: '验证通过', cancelButtonText: '取消', inputPlaceholder: '例如：已核对官网、营业执照或合同材料' }).catch(() => null)
  if (!result) return
  await verifyBrandTruthClaim(claim.id, { note: result.value, validDays: 180, riskLevel: claim.riskLevel, marketScope: claim.marketScope, locale: claim.locale })
  ElMessage.success('事实已验证，AI 工作流将优先采用'); await load()
}
async function rejectClaim(claim: BrandTruthClaim) {
  const result = await ElMessageBox.prompt('请说明驳回原因，便于录入人修正。', `驳回「${claim.title}」`, { confirmButtonText: '确认驳回', cancelButtonText: '取消', inputPattern: /\S+/, inputErrorMessage: '请填写驳回原因' }).catch(() => null)
  if (!result) return
  await rejectBrandTruthClaim(claim.id, { note: result.value }); ElMessage.success('已驳回并记录原因'); await load()
}
function formatScore(value: number) { return Number(value || 0).toFixed(Number(value || 0) % 1 ? 1 : 0) }
function formatDate(value: string) { return new Date(value).toLocaleDateString('zh-CN') }
function levelLabel(value: string) { return ({ trusted: '企业可信级', controlled: '口径受控', developing: '治理建设中', at_risk: '需要优先治理' } as Record<string, string>)[value] || value }
function statusLabel(value: string) { return ({ unreviewed: '待整理', pending_review: '待审批', verified: '已验证', rejected: '已驳回' } as Record<string, string>)[value] || value }
function riskLabel(value: string) { return ({ critical: '关键', high: '高', medium: '中', low: '低' } as Record<string, string>)[value] || value }
function safeSourceUrl(value?: string) { try { const url = new URL(value || ''); return ['http:', 'https:'].includes(url.protocol) ? url.toString() : '' } catch { return '' } }
onMounted(load)
</script>

<style scoped>
.truth-page{display:flex;flex-direction:column;gap:18px;color:#132e32}.truth-hero{display:grid;grid-template-columns:minmax(0,1fr) 210px;gap:32px;align-items:center;padding:34px;border-radius:26px;color:#fff;background:radial-gradient(circle at 80% 0,rgba(83,226,190,.24),transparent 35%),linear-gradient(135deg,#082d33,#0d4b4c 62%,#17665c);box-shadow:0 18px 50px rgba(10,55,58,.18)}.truth-kicker,.section-head span{color:#79e1c9;font-size:11px;font-weight:900;letter-spacing:1.6px}.truth-copy h1{margin:9px 0 12px;font-size:34px;line-height:1.2}.truth-copy p{max-width:760px;margin:0;color:rgba(255,255,255,.7);font-size:13px;line-height:1.8}.truth-actions{display:flex;gap:10px;margin-top:22px}.truth-actions button,.truth-panel button,.truth-empty button{padding:10px 15px;border:1px solid rgba(255,255,255,.25);border-radius:10px;color:#fff;background:rgba(255,255,255,.08);font-weight:800;cursor:pointer}.truth-actions .primary,.truth-empty button{border-color:#7be0c9;color:#083d3b;background:#7be0c9}.truth-score{width:174px;height:174px;display:flex;flex-direction:column;align-items:center;justify-content:center;border:1px solid rgba(126,235,210,.45);border-radius:50%;background:rgba(4,35,40,.36);box-shadow:0 0 0 12px rgba(126,235,210,.06)}.truth-score span{font-size:11px;color:#a7ebdc}.truth-score strong{margin:5px 0;font-size:52px;line-height:1}.truth-score small{font-weight:900}.truth-score i{margin-top:9px;color:rgba(255,255,255,.52);font-size:9px;font-style:normal}.metric-grid{display:grid;grid-template-columns:repeat(6,1fr);gap:11px}.metric-grid article{padding:17px;border:1px solid #e4eceb;border-radius:16px;background:#fff}.metric-grid span,.metric-grid small{display:block;color:#7d8f91;font-size:10px}.metric-grid strong{display:block;margin:5px 0;font-size:26px}.metric-grid .good strong{color:#148676}.metric-grid .warn strong{color:#b7882f}.metric-grid .danger strong{color:#c35c4a}.truth-panel,.truth-empty{padding:23px;border:1px solid #e2ebea;border-radius:20px;background:#fff;box-shadow:0 8px 24px rgba(19,66,68,.04)}.truth-empty{text-align:center}.truth-empty b{font-size:18px}.truth-empty p{color:#75888b}.truth-empty button{border:0}.section-head{display:flex;align-items:flex-start;justify-content:space-between;gap:22px;margin-bottom:18px}.section-head h2{margin:5px 0 0;font-size:20px}.section-head p{max-width:520px;margin:0;color:#73878a;font-size:11px;line-height:1.6}.component-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:12px}.component-grid article{padding:16px;border-radius:14px;background:#f5f9f8}.component-grid article>div:first-child{display:flex;justify-content:space-between}.component-grid strong{font-size:19px}.component-grid p{min-height:34px;color:#718386;font-size:10px}.component-grid small{color:#91a09f;font-size:9px}.bar{height:5px;margin:12px 0;border-radius:9px;background:#e1ece9;overflow:hidden}.bar i{display:block;height:100%;border-radius:inherit;background:linear-gradient(90deg,#1a8d7e,#61cdb5)}.claims-head{align-items:center}.filters{display:flex;gap:7px}.filters input,.filters select{height:36px;padding:0 10px;border:1px solid #dce7e5;border-radius:9px;background:#fafcfc}.filters button{height:36px;padding:0 13px;border:0;background:#167f73}.claim-list{display:flex;flex-direction:column;gap:10px}.claim-card{display:grid;grid-template-columns:minmax(0,1fr) auto;gap:20px;padding:17px;border:1px solid #e5eceb;border-radius:14px;background:#fff}.claim-card.conflict{border-color:#efb7a9;background:#fffaf8}.claim-tags,.claim-meta{display:flex;flex-wrap:wrap;gap:7px}.claim-tags span{padding:4px 8px;border-radius:999px;color:#687c7e;background:#edf3f2;font-size:9px;font-weight:800}.claim-tags .verified{color:#0b7767;background:#e4f6f1}.claim-tags .pending_review{color:#9a6d19;background:#fff4d9}.claim-tags .rejected,.claim-tags .conflict-label{color:#a6493b;background:#ffebe7}.claim-tags .critical,.claim-tags .high{color:#a6493b;background:#ffebe7}.claim-main h3{margin:10px 0 6px;font-size:15px}.claim-main>p{display:-webkit-box;overflow:hidden;margin:0 0 12px;color:#637679;font-size:11px;line-height:1.65;-webkit-line-clamp:2;-webkit-box-orient:vertical}.claim-meta span,.claim-meta a{color:#829295;font-size:9px}.claim-actions{display:flex;align-items:center;gap:7px}.claim-actions button{border-color:#dce8e6;color:#2b6762;background:#f4f9f8}.claim-actions .approve{color:#fff;background:#188676}.claim-actions .reject{color:#a74b3f;background:#fff0ed}.claim-actions>span{color:#168071;font-size:10px}.claim-empty{padding:36px;text-align:center;color:#819193}.truth-error{padding:13px;border:1px solid #efc4ba;border-radius:12px;color:#a2493d;background:#fff4f1}.truth-error button{float:right;border:0;color:inherit;background:none;font-weight:800}@media(max-width:1150px){.metric-grid{grid-template-columns:repeat(3,1fr)}.component-grid{grid-template-columns:repeat(2,1fr)}.claims-head{align-items:flex-start;flex-direction:column}}@media(max-width:760px){.truth-hero{grid-template-columns:1fr;padding:24px}.truth-score{width:145px;height:145px}.truth-copy h1{font-size:27px}.metric-grid{grid-template-columns:repeat(2,1fr)}.filters{width:100%;flex-wrap:wrap}.filters input{flex:1;min-width:180px}.claim-card{grid-template-columns:1fr}.claim-actions{justify-content:flex-start}}@media(max-width:520px){.metric-grid,.component-grid{grid-template-columns:1fr}.truth-actions{flex-wrap:wrap}}
</style>

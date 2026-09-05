<template>
  <main class="platform-customer-support">
    <header class="support-hero">
      <div>
        <span class="support-eyebrow">CLIENT SUCCESS DESK</span>
        <h1>客户服务</h1>
        <p>把平台运营信号转成可执行的客户服务事项，帮助团队及时响应、持续跟进并验证结果。</p>
      </div>
      <div class="support-hero__actions">
        <div class="support-sync" :class="{ 'is-loading': loading, 'is-error': errorMessage }">
          <i></i>
          <span>{{ loading ? '同步中' : errorMessage ? '同步异常' : '服务数据已同步' }}</span>
          <small v-if="lastSyncedAt">{{ formatTime(lastSyncedAt) }}</small>
        </div>
        <button type="button" class="support-button support-button--ghost" :disabled="loading" @click="loadSupportDesk">
          {{ loading ? '刷新中…' : '刷新数据' }}
        </button>
        <router-link class="support-button support-button--primary" to="/platform/users">查看租户</router-link>
      </div>
    </header>

    <div v-if="errorMessage" class="support-alert" role="alert">
      <span>{{ errorMessage }}</span>
      <button type="button" @click="loadSupportDesk">重试</button>
    </div>

    <section class="support-kpis" aria-label="服务概览">
      <article>
        <span class="support-kpi__label">待处理内容</span>
        <strong>{{ summary.pendingArticles }}</strong>
        <p>需要平台审核的内容资产</p>
        <router-link to="/platform/content">进入审核 →</router-link>
      </article>
      <article>
        <span class="support-kpi__label">待处理认证</span>
        <strong>{{ summary.pendingCertifications }}</strong>
        <p>等待企业资料确认的事项</p>
        <router-link to="/platform/certifications">进入认证 →</router-link>
      </article>
      <article :class="{ 'is-warning': summary.failedVisibilityRuns24h > 0 }">
        <span class="support-kpi__label">监测异常</span>
        <strong>{{ summary.failedVisibilityRuns24h }}</strong>
        <p>近 24 小时需要跟进的任务</p>
        <router-link to="/monitoring/records">查看监测 →</router-link>
      </article>
      <article>
        <span class="support-kpi__label">活跃租户</span>
        <strong>{{ summary.activeTenants }}</strong>
        <p>当前正常使用中的企业空间</p>
        <router-link to="/platform/users">管理租户 →</router-link>
      </article>
    </section>

    <section class="support-grid">
      <article class="support-panel support-queue">
        <header class="support-panel__header">
          <div>
            <span class="support-eyebrow">SERVICE QUEUE</span>
            <h2>服务待办</h2>
            <p>来自平台真实运营数据的优先事项，点击即可进入对应处理页面。</p>
          </div>
          <b>{{ queue.length }} 类</b>
        </header>
        <div v-if="loading" class="support-empty">正在同步平台事项…</div>
        <div v-else-if="!queue.length" class="support-empty support-empty--success">
          <strong>当前没有待办</strong>
          <span>平台各项服务指标保持平稳。</span>
        </div>
        <div v-else class="support-queue__list">
          <router-link v-for="item in queue" :key="item.type" :to="item.actionUrl" class="support-queue__item">
            <span :class="['support-queue__count', `is-${item.severity}`]">{{ item.count }}</span>
            <span class="support-queue__copy">
              <strong>{{ item.title }}</strong>
              <small>{{ item.description }}</small>
            </span>
            <em>{{ item.actionLabel }} →</em>
          </router-link>
        </div>
      </article>

      <article class="support-panel support-playbook">
        <header class="support-panel__header">
          <div>
            <span class="support-eyebrow">SERVICE LOOP</span>
            <h2>服务闭环</h2>
            <p>用同一套节奏处理客户问题，减少遗漏并让结果可复盘。</p>
          </div>
        </header>
        <ol>
          <li><i>01</i><span><strong>发现</strong><small>从审核队列、监测失败和租户健康度识别需要支持的客户。</small></span></li>
          <li><i>02</i><span><strong>响应</strong><small>进入对应运营页面完成处理，并保留管理员操作记录。</small></span></li>
          <li><i>03</i><span><strong>验证</strong><small>刷新平台数据，确认服务事项已消化，持续观察客户状态。</small></span></li>
        </ol>
        <div class="support-note">
          <strong>当前服务入口</strong>
          <p>平台已将内容审核、企业认证、AI 引擎与监测任务统一纳入服务工作台。独立工单与满意度字段可在后续接入客户支持接口后启用。</p>
        </div>
      </article>
    </section>

    <section class="support-panel support-tenant-panel">
      <header class="support-panel__header">
        <div>
          <span class="support-eyebrow">TENANT HEALTH</span>
          <h2>需要主动关怀的租户</h2>
          <p>按平台健康状态展示真实租户数据，优先联系使用下降或任务异常的企业。</p>
        </div>
        <router-link to="/platform/dashboard">查看完整运营看板 →</router-link>
      </header>
      <div class="support-table-wrap">
        <table>
          <thead><tr><th>企业空间</th><th>健康状态</th><th>套餐</th><th>用户活跃</th><th>内容资产</th><th>监测任务</th><th>最近活动</th></tr></thead>
          <tbody>
            <tr v-for="tenant in attentionTenants" :key="tenant.tenantId">
              <td><strong>{{ tenant.tenantName }}</strong><small>Tenant #{{ tenant.tenantId }}</small></td>
              <td><span :class="['support-health', `is-${tenant.health}`]"><i></i>{{ healthText(tenant.health) }}</span></td>
              <td>{{ tenant.planName || '未订阅' }}</td>
              <td>{{ tenant.activeUserCount }}/{{ tenant.userCount }}</td>
              <td>{{ tenant.articleCount }}</td>
              <td>{{ tenant.visibilityRunCount }}</td>
              <td>{{ formatActivity(tenant.lastActivityAt) }}</td>
            </tr>
            <tr v-if="!loading && !attentionTenants.length"><td colspan="7" class="support-empty-cell">暂无需要主动关怀的租户</td></tr>
          </tbody>
        </table>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getPlatformDashboard, type PlatformDashboard } from '@/api/platform'

const emptyDashboard: PlatformDashboard = {
  summary: {
    totalTenants: 0, activeTenants: 0, totalUsers: 0, activeUsers: 0,
    activeSubscriptions: 0, pendingCertifications: 0, pendingArticles: 0,
    failedVisibilityRuns24h: 0, todayNewUsers: 0, todayArticles: 0,
    totalArticles: 0, monthlyIncome: 0, todayAiRequests: 0, todayAiCost: 0,
    todayVisibilityRuns: 0, visibilityOkRuns24h: 0, visibilityFailRuns24h: 0
  },
  growthTrend: [], tenantHealth: [], actionQueue: [],
  subscriptionDistribution: [], aiUsageTrend: [], reviewTrend: [], visibilityTrend: []
}

const dashboard = ref<PlatformDashboard>(emptyDashboard)
const loading = ref(false)
const errorMessage = ref('')
const lastSyncedAt = ref<Date | null>(null)
const summary = computed(() => dashboard.value.summary)
const queue = computed(() => dashboard.value.actionQueue.filter(item => item.count > 0))
const attentionTenants = computed(() => dashboard.value.tenantHealth
  .filter(tenant => tenant.health !== 'healthy')
  .sort((a, b) => (a.health === 'suspended' ? -1 : 0) - (b.health === 'suspended' ? -1 : 0))
  .slice(0, 8))

async function loadSupportDesk() {
  loading.value = true
  errorMessage.value = ''
  try {
    dashboard.value = await getPlatformDashboard()
    lastSyncedAt.value = new Date()
  } catch (error) {
    const detail = error instanceof Error ? error.message : ''
    errorMessage.value = detail ? `客户服务数据加载失败：${detail}` : '客户服务数据加载失败，请检查服务状态后重试'
  } finally {
    loading.value = false
  }
}

function formatTime(value: Date) { return `更新于 ${value.toLocaleTimeString('zh-CN', { hour12: false })}` }
function formatActivity(value?: string) { return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '暂无活动' }
function healthText(value: string) { return ({ healthy: '健康', at_risk: '需关注', suspended: '已停用' } as Record<string, string>)[value] || value }

onMounted(loadSupportDesk)
</script>

<style scoped>
.platform-customer-support { padding: 30px 32px 46px; color: #17223b; }
.support-hero { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; padding: 28px 30px; border: 1px solid rgba(91,85,232,.18); border-radius: 22px; color: #fff; background: linear-gradient(135deg,#202b61 0%,#4d46cd 62%,#129c8c 100%); box-shadow: 0 20px 46px rgba(50,56,142,.18); }
.support-eyebrow { color: #5b55e8; font-size: 10px; font-weight: 800; letter-spacing: .14em; }
.support-hero .support-eyebrow { color: rgba(255,255,255,.72); }.support-hero h1 { margin: 7px 0 6px; font-size: 29px; }.support-hero p { max-width: 650px; margin: 0; color: #e4e8ff; line-height: 1.6; }
.support-hero__actions { display: flex; flex-wrap: wrap; align-items: center; justify-content: flex-end; gap: 9px; }
.support-sync { display: inline-flex; align-items: center; gap: 7px; min-height: 38px; padding: 0 11px; border: 1px solid rgba(255,255,255,.2); border-radius: 10px; color: #d8fff5; background: rgba(15,118,110,.24); font-size: 11px; }.support-sync i { width: 7px; height: 7px; border-radius: 50%; background: #61e4c1; }.support-sync small { color: rgba(255,255,255,.66); }.support-sync.is-loading i { animation: support-pulse 1.2s infinite; background: #f8d477; }.support-sync.is-error { color: #ffe0e6; background: rgba(190,18,60,.28); }.support-sync.is-error i { background: #ff9cad; }
.support-button { display: inline-flex; align-items: center; justify-content: center; min-height: 38px; padding: 0 14px; border-radius: 10px; font-size: 12px; font-weight: 700; text-decoration: none; cursor: pointer; }.support-button--ghost { border: 1px solid rgba(255,255,255,.3); color: #fff; background: rgba(255,255,255,.12); }.support-button--primary { color: #27306e; background: #fff; }.support-button:disabled { cursor: not-allowed; opacity: .65; }
.support-alert { display: flex; align-items: center; justify-content: space-between; gap: 14px; margin-top: 15px; padding: 12px 15px; border: 1px solid #fecdd3; border-radius: 12px; color: #be123c; background: #fff5f6; font-size: 13px; }.support-alert button { border: 0; color: inherit; background: none; font-weight: 700; cursor: pointer; }
.support-kpis { display: grid; grid-template-columns: repeat(4, minmax(0,1fr)); gap: 14px; margin: 18px 0; }.support-kpis article { position: relative; padding: 18px 19px; overflow: hidden; border: 1px solid #e4e9f2; border-radius: 16px; background: #fff; box-shadow: 0 5px 16px rgba(23,34,59,.045); }.support-kpis article::after { position: absolute; right: 0; top: 0; width: 4px; height: 100%; background: #5b55e8; content: ''; }.support-kpis article:nth-child(2)::after { background: #129c8c; }.support-kpis article:nth-child(3)::after { background: #d49a3a; }.support-kpis article:nth-child(4)::after { background: #4f9de8; }.support-kpis article.is-warning { border-color: #f4e4bf; background: #fffdf7; }.support-kpi__label { color: #7b879d; font-size: 12px; }.support-kpis strong { display: block; margin: 7px 0 2px; color: #1b2743; font-size: 28px; }.support-kpis p { margin: 0 0 8px; color: #8a94a6; font-size: 11px; }.support-kpis a { color: #4f46c8; font-size: 11px; font-weight: 750; text-decoration: none; }
.support-grid { display: grid; grid-template-columns: minmax(0,1.15fr) minmax(340px,.85fr); gap: 16px; }.support-panel { padding: 21px; border: 1px solid #e4e9f2; border-radius: 18px; background: #fff; box-shadow: 0 5px 16px rgba(23,34,59,.045); }.support-panel__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }.support-panel__header h2 { margin: 5px 0 0; font-size: 18px; }.support-panel__header p { margin: 5px 0 0; color: #7b879d; font-size: 12px; line-height: 1.5; }.support-panel__header > b { color: #5b55e8; font-size: 12px; font-weight: 700; white-space: nowrap; }.support-panel__header > a { color: #5b55e8; font-size: 12px; font-weight: 700; text-decoration: none; white-space: nowrap; }
.support-queue__list { display: grid; gap: 9px; margin-top: 17px; }.support-queue__item { display: grid; grid-template-columns: 36px 1fr auto; align-items: center; gap: 11px; padding: 12px; border: 1px solid #edf1f7; border-radius: 12px; color: inherit; text-decoration: none; transition: border-color .15s, background .15s, transform .15s; }.support-queue__item:hover { border-color: rgba(91,85,232,.28); background: #f8f9ff; transform: translateY(-1px); }.support-queue__count { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; color: #4f46c8; background: #f0efff; font-weight: 800; }.support-queue__count.is-high { color: #be123c; background: #fff0f2; }.support-queue__count.is-medium { color: #a66b0a; background: #fff6dc; }.support-queue__copy { min-width: 0; }.support-queue__copy strong,.support-queue__copy small { display: block; }.support-queue__copy small { margin-top: 3px; color: #8490a4; font-size: 11px; line-height: 1.35; }.support-queue__item em { color: #5b55e8; font-size: 11px; font-style: normal; white-space: nowrap; }.support-empty { display: grid; place-items: center; min-height: 150px; margin-top: 16px; border: 1px dashed #dfe5ef; border-radius: 13px; color: #8a94a6; font-size: 12px; }.support-empty--success strong,.support-empty--success span { display: block; }.support-empty--success strong { color: #0e8f82; }.support-empty--success span { margin-top: 4px; }
.support-playbook ol { display: grid; gap: 14px; margin: 19px 0 0; padding: 0; list-style: none; }.support-playbook li { display: flex; gap: 11px; align-items: flex-start; }.support-playbook li > i { display: grid; flex: 0 0 31px; place-items: center; width: 31px; height: 31px; border-radius: 9px; color: #4f46c8; background: #f0efff; font-size: 10px; font-style: normal; font-weight: 800; }.support-playbook li:nth-child(2) > i { color: #0e8f82; background: #e1f7f1; }.support-playbook li:nth-child(3) > i { color: #a66b0a; background: #fff5d8; }.support-playbook li strong,.support-playbook li small { display: block; }.support-playbook li strong { color: #243352; font-size: 13px; }.support-playbook li small { margin-top: 3px; color: #7b879d; font-size: 11px; line-height: 1.45; }.support-note { margin-top: 19px; padding: 13px 14px; border: 1px solid #e4e9f2; border-radius: 12px; background: #f8faff; }.support-note strong { color: #4f46c8; font-size: 12px; }.support-note p { margin: 5px 0 0; color: #72809a; font-size: 11px; line-height: 1.55; }
.support-tenant-panel { margin-top: 16px; }.support-table-wrap { margin-top: 16px; overflow-x: auto; border: 1px solid #edf1f7; border-radius: 13px; }.support-table-wrap table { width: 100%; border-collapse: collapse; font-size: 12px; }.support-table-wrap th,.support-table-wrap td { padding: 12px 13px; border-bottom: 1px solid #edf1f7; text-align: left; white-space: nowrap; }.support-table-wrap th { color: #7b879d; font-weight: 600; background: #f8f9fc; }.support-table-wrap tr:last-child td { border-bottom: 0; }.support-table-wrap td strong,.support-table-wrap td small { display: block; }.support-table-wrap td small { margin-top: 3px; color: #94a3b8; font-size: 10px; }.support-health { display: inline-flex; align-items: center; gap: 6px; padding: 4px 8px; border-radius: 999px; color: #0e8f82; background: #e8f8f3; font-size: 11px; }.support-health i { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }.support-health.is-at_risk { color: #a66b0a; background: #fff7df; }.support-health.is-suspended { color: #be123c; background: #fff0f2; }.support-empty-cell { padding: 27px !important; color: #94a3b8; text-align: center !important; }
@keyframes support-pulse { 50% { opacity: .4; transform: scale(.75); } }
@media (max-width: 1100px) { .support-kpis { grid-template-columns: repeat(2, minmax(0,1fr)); }.support-grid { grid-template-columns: 1fr; } }
@media (max-width: 720px) { .platform-customer-support { padding: 18px 16px 32px; }.support-hero { align-items: stretch; flex-direction: column; padding: 23px; }.support-hero__actions { justify-content: stretch; }.support-sync,.support-button { flex: 1 1 100%; }.support-kpis { grid-template-columns: 1fr; }.support-panel { padding: 17px; }.support-panel__header { flex-wrap: wrap; }.support-queue__item { grid-template-columns: 34px 1fr; }.support-queue__item em { grid-column: 2; }.support-tenant-panel .support-panel__header > a { width: 100%; } }
</style>

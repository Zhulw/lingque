<template>
  <main class="platform-plans">
    <!-- ===== 页头 ===== -->
    <header class="page-header">
      <div class="header-text">
        <h1>套餐与配额管理</h1>
        <p class="subtitle">管理平台订阅套餐与各租户的额度分配，套餐变更会同步重置对应租户配额</p>
      </div>
      <button v-if="activeTab === 'plans'" class="btn-primary" @click="openCreatePlan">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
          <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        新建套餐
      </button>
    </header>

    <!-- ===== Tabs ===== -->
    <div class="tabs">
      <button type="button" :class="{ active: activeTab === 'plans' }" @click="activeTab = 'plans'">套餐管理</button>
      <button type="button" :class="{ active: activeTab === 'tenants' }" @click="activeTab = 'tenants'; loadTenants()">租户配额</button>
    </div>

    <!-- ===== 套餐列表 ===== -->
    <div v-if="activeTab === 'plans'" class="table-card">
      <table class="data-table">
        <thead>
          <tr>
            <th>套餐</th>
            <th>价格</th>
            <th>状态</th>
            <th>最大用户</th>
            <th>配额摘要</th>
            <th>优先级</th>
            <th class="col-actions">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="plansLoading" class="state-row"><td colspan="7">加载中...</td></tr>
          <tr v-else-if="plans.length === 0" class="state-row"><td colspan="7">暂无套餐</td></tr>
          <tr v-for="plan in plans" :key="plan.id" class="data-row">
            <td>
              <div class="plan-cell">
                <strong>{{ plan.name }}</strong>
                <span class="plan-short">{{ plan.shortName }}</span>
                <small v-if="plan.description" class="plan-desc">{{ plan.description }}</small>
              </div>
            </td>
            <td><strong>¥{{ formatPrice(plan.price) }}</strong><span class="text-muted">/{{ plan.billingCycle }}</span></td>
            <td><span :class="['tag', plan.status === 'ACTIVE' ? 'tag-green' : 'tag-muted']">{{ plan.status === 'ACTIVE' ? '启用' : '停用' }}</span></td>
            <td>{{ plan.maxUsers }} 人</td>
            <td>
              <div class="quota-summary">
                <span v-for="(value, key) in plan.quotas" :key="key" class="quota-chip" :title="quotaLabel(key)">
                  {{ quotaLabel(key) }} {{ value }}
                </span>
              </div>
            </td>
            <td class="text-muted">{{ plan.priority }}</td>
            <td>
              <div class="actions">
                <button class="link-btn" @click="openEditPlan(plan)">编辑</button>
                <button class="link-btn link-danger" @click="confirmDeletePlan(plan)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ===== 租户订阅与配额 ===== -->
    <div v-else class="tenant-quotas">
      <div class="toolbar">
        <div class="search-box">
          <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#94a3b8" stroke-width="2.5" stroke-linecap="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          <input v-model="tenantKeyword" type="text" placeholder="搜索租户名称..." />
        </div>
        <div class="toolbar-right">
          <button class="btn-icon" @click="loadTenants" title="刷新">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/></svg>
          </button>
        </div>
      </div>

      <div class="table-card">
        <table class="data-table">
          <thead>
            <tr>
              <th>租户</th>
              <th>套餐</th>
              <th>订阅状态</th>
              <th>到期时间</th>
              <th>配额使用</th>
              <th class="col-actions">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="tenantsLoading" class="state-row"><td colspan="6">加载中...</td></tr>
            <tr v-else-if="filteredTenants.length === 0" class="state-row"><td colspan="6">暂无租户</td></tr>
            <tr v-for="tenant in filteredTenants" :key="tenant.tenantId" class="data-row">
              <td>
                <div class="plan-cell">
                  <strong>{{ tenant.tenantName }}</strong>
                  <span class="user-id">Tenant #{{ tenant.tenantId }}</span>
                </div>
              </td>
              <td>
                <span v-if="tenant.planName" class="tag tag-blue">{{ tenant.planName }}</span>
                <span v-else class="tag tag-muted">未订阅</span>
              </td>
              <td>
                <span :class="['tag', subscriptionTag(tenant.subscriptionStatus)]">
                  {{ subscriptionText(tenant.subscriptionStatus) }}
                </span>
              </td>
              <td class="text-muted">{{ formatDate(tenant.subscriptionEndDate) }}</td>
              <td>
                <div v-if="tenant.quotas.length" class="quota-mini">
                  <span v-for="quota in tenant.quotas.slice(0, 4)" :key="quota.resourceType" class="quota-chip" :class="{ 'is-hot': quota.percentage >= 90 }">
                    {{ quota.resourceName }} {{ quota.used }}/{{ quota.limit }}
                  </span>
                </div>
                <span v-else class="text-muted">无配额数据</span>
              </td>
              <td>
                <div class="actions">
                  <button class="link-btn" @click="openAssignPlan(tenant)">指派套餐</button>
                  <button class="link-btn link-green" @click="openAdjustQuota(tenant)">调配额</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ===== 套餐编辑 Modal ===== -->
    <div v-if="showPlanModal" class="modal-overlay" @click.self="showPlanModal = false">
      <div class="modal-card modal-wide">
        <div class="modal-head">
          <h3>{{ editingPlan?.id ? '编辑套餐' : '新建套餐' }}</h3>
          <button class="modal-close" @click="showPlanModal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
        <div class="modal-grid">
          <div class="field-group">
            <label>套餐名称 <span class="required">*</span></label>
            <input v-model="planForm.name" type="text" placeholder="如：专业版" />
          </div>
          <div class="field-group">
            <label>简称 <span class="required">*</span></label>
            <input v-model="planForm.shortName" type="text" placeholder="如：PRO" />
          </div>
          <div class="field-group">
            <label>价格（元/月）</label>
            <input v-model.number="planForm.price" type="number" min="0" step="0.01" />
          </div>
          <div class="field-group">
            <label>最大用户数</label>
            <input v-model.number="planForm.maxUsers" type="number" min="1" />
          </div>
          <div class="field-group">
            <label>状态</label>
            <select v-model="planForm.status" class="filter-select">
              <option value="ACTIVE">启用</option>
              <option value="INACTIVE">停用</option>
            </select>
          </div>
          <div class="field-group">
            <label>优先级（数字越小越靠前）</label>
            <input v-model.number="planForm.priority" type="number" min="0" />
          </div>
          <div class="field-group field-full">
            <label>套餐描述</label>
            <input v-model="planForm.description" type="text" placeholder="简要描述套餐定位" />
          </div>
          <div class="field-group field-full">
            <label>功能特性（逗号分隔）</label>
            <input v-model="planForm.features" type="text" placeholder="AI 可见度监测, 内容生成, ..." />
          </div>
        </div>
        <div class="quota-editor">
          <h4>资源配额（0 表示不限）</h4>
          <div class="quota-editor-grid">
            <label v-for="quota in quotaMeta" :key="quota.code" class="field-group">
              <span>{{ quota.label }}</span>
              <input v-model.number="planForm.quotas[quota.code]" type="number" min="0" />
            </label>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showPlanModal = false">取消</button>
          <button class="btn-confirm" :disabled="planSaving" @click="submitPlan">{{ planSaving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>

    <!-- ===== 指派套餐 Modal ===== -->
    <div v-if="showAssignModal" class="modal-overlay" @click.self="showAssignModal = false">
      <div class="modal-card">
        <div class="modal-head">
          <h3>指派套餐</h3>
          <button class="modal-close" @click="showAssignModal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
        <p class="modal-desc">为 <strong>{{ targetTenant?.tenantName }}</strong> 设置订阅套餐，将覆盖当前订阅并重置其配额。</p>
        <div class="field-group">
          <label>目标套餐 <span class="required">*</span></label>
          <select v-model="assignPlanId" class="filter-select">
            <option :value="undefined" disabled>请选择套餐</option>
            <option v-for="plan in plans" :key="plan.id" :value="plan.id">
              {{ plan.name }}（¥{{ formatPrice(plan.price) }} / {{ plan.billingCycle }}）
            </option>
          </select>
        </div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showAssignModal = false">取消</button>
          <button class="btn-confirm" :disabled="assignSaving" @click="submitAssignPlan">{{ assignSaving ? '保存中...' : '确认指派' }}</button>
        </div>
      </div>
    </div>

    <!-- ===== 调整配额 Modal ===== -->
    <div v-if="showQuotaModal" class="modal-overlay" @click.self="showQuotaModal = false">
      <div class="modal-card">
        <div class="modal-head">
          <h3>调整租户配额</h3>
          <button class="modal-close" @click="showQuotaModal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
        <p class="modal-desc">调整 <strong>{{ targetTenant?.tenantName }}</strong> 的资源配额上限，不会重置已用量。</p>
        <div class="field-group">
          <label>资源类型 <span class="required">*</span></label>
          <select v-model="quotaForm.resourceType" class="filter-select">
            <option v-for="quota in quotaMeta" :key="quota.code" :value="quota.code">{{ quota.label }}</option>
          </select>
        </div>
        <div class="field-group">
          <label>额度上限 <span class="required">*</span>（0 表示不限）</label>
          <input v-model.number="quotaForm.quotaLimit" type="number" min="0" />
        </div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showQuotaModal = false">取消</button>
          <button class="btn-confirm" :disabled="quotaSaving" @click="submitQuota">{{ quotaSaving ? '保存中...' : '确认调整' }}</button>
        </div>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import {
  getAllPlans,
  createPlan,
  updatePlan,
  deletePlan,
  type SubscriptionPlan,
  type SubscriptionPlanInput
} from '@/api/subscription'
import {
  getPlatformTenantSubscriptions,
  assignTenantPlan,
  adjustTenantQuota,
  type PlatformTenantSubscription
} from '@/api/platform'

// ---------- tabs ----------
const activeTab = ref<'plans' | 'tenants'>('plans')

// ---------- plans ----------
const plans = ref<SubscriptionPlan[]>([])
const plansLoading = ref(false)
const planSaving = ref(false)
const showPlanModal = ref(false)
const editingPlan = ref<SubscriptionPlan | null>(null)

const quotaMeta = [
  { code: 'AI_VISIBILITY_CHECK', label: 'AI可见度检测' },
  { code: 'ARTICLE_GENERATE', label: '文章生成' },
  { code: 'CRAWLER_TASK', label: '爬虫抓取' },
  { code: 'EEAT_ASSESSMENT', label: 'E-E-A-T评分' },
  { code: 'CONTENT_OPTIMIZER', label: '内容优化' },
  { code: 'BRAND_KNOWLEDGE_ASSET', label: '品牌知识资产' },
  { code: 'MEDIA_STORAGE', label: '媒体存储空间' },
  { code: 'API_REQUEST', label: 'API调用' }
]

const planForm = ref<SubscriptionPlanInput & { quotas: Record<string, number> }>(emptyPlanForm())

function emptyPlanForm() {
  const quotas: Record<string, number> = {}
  quotaMeta.forEach((quota) => { quotas[quota.code] = 0 })
  return {
    name: '',
    shortName: '',
    description: '',
    price: 0,
    billingCycle: 'MONTHLY',
    status: 'ACTIVE',
    maxUsers: 5,
    priority: 0,
    features: '',
    quotas
  }
}

function quotaLabel(code: string): string {
  return quotaMeta.find((item) => item.code === code)?.label || code
}

function formatPrice(price: number) {
  return Number(price || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function openCreatePlan() {
  editingPlan.value = null
  planForm.value = emptyPlanForm()
  showPlanModal.value = true
}

function openEditPlan(plan: SubscriptionPlan) {
  editingPlan.value = plan
  const quotas: Record<string, number> = {}
  quotaMeta.forEach((quota) => { quotas[quota.code] = plan.quotas?.[quota.code] ?? 0 })
  planForm.value = {
    name: plan.name,
    shortName: plan.shortName,
    description: plan.description || '',
    price: plan.price,
    billingCycle: plan.billingCycle || 'MONTHLY',
    status: plan.status,
    maxUsers: plan.maxUsers,
    priority: plan.priority,
    features: plan.features || '',
    quotas
  }
  showPlanModal.value = true
}

async function submitPlan() {
  const form = planForm.value
  if (!form.name?.trim() || !form.shortName?.trim()) {
    alert('请填写套餐名称与简称')
    return
  }
  planSaving.value = true
  try {
    const payload = { ...form, quotas: { ...form.quotas } }
    if (editingPlan.value) {
      await updatePlan(editingPlan.value.id, payload)
    } else {
      await createPlan(payload)
    }
    alert(editingPlan.value ? '套餐已更新' : '套餐已创建')
    showPlanModal.value = false
    loadPlans()
  } catch (error: any) {
    alert(error?.response?.data?.message || error?.message || '保存失败')
  } finally {
    planSaving.value = false
  }
}

async function confirmDeletePlan(plan: SubscriptionPlan) {
  if (!confirm(`确定删除套餐「${plan.name}」？删除后不可恢复。`)) return
  try {
    await deletePlan(plan.id)
    alert('套餐已删除')
    loadPlans()
  } catch (error: any) {
    alert(error?.response?.data?.message || error?.message || '删除失败')
  }
}

async function loadPlans() {
  plansLoading.value = true
  try {
    plans.value = await getAllPlans()
  } catch {
    plans.value = []
  } finally {
    plansLoading.value = false
  }
}

// ---------- tenants ----------
const tenants = ref<PlatformTenantSubscription[]>([])
const tenantsLoading = ref(false)
const tenantKeyword = ref('')
const showAssignModal = ref(false)
const showQuotaModal = ref(false)
const targetTenant = ref<PlatformTenantSubscription | null>(null)
const assignPlanId = ref<number | undefined>(undefined)
const assignSaving = ref(false)
const quotaSaving = ref(false)
const quotaForm = ref({ resourceType: 'AI_VISIBILITY_CHECK', quotaLimit: 0 })

const filteredTenants = computed(() => {
  const keyword = tenantKeyword.value.trim().toLowerCase()
  if (!keyword) return tenants.value
  return tenants.value.filter((tenant) => tenant.tenantName.toLowerCase().includes(keyword))
})

function subscriptionText(status: string | null) {
  if (!status) return '未订阅'
  return status === 'ACTIVE' ? '生效中' : status === 'EXPIRED' ? '已过期' : status
}

function subscriptionTag(status: string | null) {
  if (!status) return 'tag-muted'
  return status === 'ACTIVE' ? 'tag-green' : 'tag-warn'
}

function formatDate(dateStr: string | null): string {
  if (!dateStr) return '—'
  return new Date(dateStr).toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
}

async function loadTenants() {
  tenantsLoading.value = true
  try {
    tenants.value = await getPlatformTenantSubscriptions()
  } catch {
    tenants.value = []
  } finally {
    tenantsLoading.value = false
  }
}

function openAssignPlan(tenant: PlatformTenantSubscription) {
  targetTenant.value = tenant
  assignPlanId.value = tenant.planId ?? undefined
  showAssignModal.value = true
}

async function submitAssignPlan() {
  if (!targetTenant.value || !assignPlanId.value) {
    alert('请选择目标套餐')
    return
  }
  assignSaving.value = true
  try {
    await assignTenantPlan(targetTenant.value.tenantId, assignPlanId.value)
    alert('套餐指派成功，配额已重置')
    showAssignModal.value = false
    loadTenants()
  } catch (error: any) {
    alert(error?.response?.data?.message || error?.message || '指派失败')
  } finally {
    assignSaving.value = false
  }
}

function openAdjustQuota(tenant: PlatformTenantSubscription) {
  targetTenant.value = tenant
  const firstQuota = tenant.quotas[0]
  quotaForm.value = {
    resourceType: firstQuota?.resourceType || 'AI_VISIBILITY_CHECK',
    quotaLimit: firstQuota?.limit ?? 0
  }
  showQuotaModal.value = true
}

async function submitQuota() {
  if (!targetTenant.value) return
  if (quotaForm.value.quotaLimit < 0 || quotaForm.value.quotaLimit === null) {
    alert('额度上限不能为负')
    return
  }
  quotaSaving.value = true
  try {
    await adjustTenantQuota(targetTenant.value.tenantId, quotaForm.value.resourceType, quotaForm.value.quotaLimit)
    alert('配额已调整')
    showQuotaModal.value = false
    loadTenants()
  } catch (error: any) {
    alert(error?.response?.data?.message || error?.message || '调整失败')
  } finally {
    quotaSaving.value = false
  }
}

onMounted(() => { loadPlans() })
</script>

<style scoped>
/* ===== LAYOUT ===== */
.platform-plans { padding: 24px 28px; max-width: 1400px; margin: 0 auto; }

/* ===== HEADER ===== */
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 18px; }
.page-header h1 { font-size: 22px; font-weight: 700; color: #2a1a12; margin: 0 0 4px; }
.subtitle { color: #6b7280; font-size: 13px; margin: 0; }

.btn-primary {
  display: inline-flex; align-items: center; gap: 7px;
  background: #be123c; color: #fff; border: none;
  padding: 10px 20px; border-radius: 10px;
  font-size: 14px; font-weight: 700; cursor: pointer;
  transition: background .18s, box-shadow .18s;
  white-space: nowrap;
}
.btn-primary:hover { background: #1d4ed8; box-shadow: 0 4px 12px rgba(37,99,235,.3); }

/* ===== TABS ===== */
.tabs { display: flex; gap: 4px; margin-bottom: 16px; background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; padding: 4px; width: fit-content; }
.tabs button {
  border: none; background: transparent; padding: 8px 20px;
  font-size: 13px; font-weight: 600; color: #6b7280;
  border-radius: 8px; cursor: pointer; transition: all .15s;
}
.tabs button.active { background: #be123c; color: #fff; }

/* ===== TOOLBAR ===== */
.toolbar {
  display: flex; justify-content: space-between; align-items: center;
  background: #fff; border: 1px solid #e5e7eb; border-radius: 12px;
  padding: 10px 16px; margin-bottom: 16px; gap: 12px;
}
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; max-width: 360px; }
.search-icon { flex-shrink: 0; }
.search-box input { flex: 1; border: none; outline: none; font-size: 13px; color: #3b342b; background: transparent; min-width: 0; }
.search-box input::placeholder { color: #9ca3af; }
.toolbar-right { display: flex; align-items: center; gap: 8px; }
.btn-icon {
  width: 36px; height: 36px; display: flex; align-items: center; justify-content: center;
  border: 1px solid #e5e7eb; border-radius: 8px; background: #fff;
  cursor: pointer; color: #6b7280; transition: color .15s, border-color .15s;
}
.btn-icon:hover { color: #be123c; border-color: #93c5fd; }

/* ===== TABLE ===== */
.table-card { background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; overflow: hidden; }
.data-table { width: 100%; border-collapse: collapse; table-layout: auto; }
.data-table th {
  padding: 12px 20px; font-size: 11px; font-weight: 600;
  color: #6b7280; background: #fafbfc;
  border-bottom: 1px solid #e5e7eb; text-align: left;
}
.data-table th.col-actions { text-align: right; }
.data-table td {
  padding: 14px 20px; border-bottom: 1px solid #f3f4f6;
  vertical-align: middle; font-size: 13px; color: #3b342b;
}
.data-row:last-child td { border-bottom: none; }
.data-row:hover { background: #fafbfc; }
.state-row td { padding: 48px 20px; text-align: center; color: #9ca3af; font-size: 14px; }
.text-muted { color: #9ca3af; font-size: 12px; }

/* plan cell */
.plan-cell { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.plan-cell strong { color: #2a1a12; font-size: 13px; }
.plan-short { font-size: 11px; color: #be123c; font-weight: 700; font-family: ui-monospace, monospace; }
.plan-desc { color: #9ca3af; font-size: 11px; }
.user-id { font-size: 11px; color: #9ca3af; font-family: ui-monospace, monospace; margin-top: 2px; }

/* tags */
.tag { display: inline-block; padding: 2px 10px; border-radius: 6px; font-size: 11px; font-weight: 600; white-space: nowrap; }
.tag-muted { background: #f3f4f6; color: #6b7280; }
.tag-blue { background: #fde9ec; color: #be123c; }
.tag-warn { background: #fef3c7; color: #d97706; }
.tag-green { background: #f0fdf4; color: #15803d; }

/* quota chips */
.quota-summary { display: flex; flex-wrap: wrap; gap: 5px; max-width: 340px; }
.quota-mini { display: flex; flex-wrap: wrap; gap: 5px; max-width: 300px; }
.quota-chip {
  display: inline-block; padding: 2px 8px; border-radius: 6px;
  background: #f8fafc; border: 1px solid #f0e9dd; color: #475569;
  font-size: 11px; white-space: nowrap;
}
.quota-chip.is-hot { background: #fef2f2; border-color: #fecaca; color: #dc2626; }

/* actions */
.actions { display: flex; gap: 14px; justify-content: flex-end; }
.link-btn { background: none; border: none; padding: 0; font-size: 12px; font-weight: 500; color: #6b7280; cursor: pointer; transition: color .15s; white-space: nowrap; }
.link-btn:hover { color: #2a1a12; }
.link-btn.link-green { color: #15803d; }
.link-btn.link-green:hover { color: #047857; }
.link-btn.link-danger { color: #dc2626; }
.link-btn.link-danger:hover { color: #991b1b; text-decoration: underline; }

/* ===== MODALS ===== */
.modal-overlay {
  position: fixed; inset: 0; background: rgba(15,23,42,.5);
  display: flex; align-items: center; justify-content: center;
  z-index: 1000; backdrop-filter: blur(4px);
}
.modal-card {
  background: #fff; border-radius: 16px; padding: 24px;
  width: 460px; max-width: 94vw; box-shadow: 0 24px 64px rgba(0,0,0,.2);
  max-height: 90vh; overflow-y: auto;
}
.modal-wide { width: 640px; }
.modal-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.modal-head h3 { margin: 0; font-size: 18px; font-weight: 800; }
.modal-close {
  width: 32px; height: 32px; display: flex; align-items: center; justify-content: center;
  border: none; background: #f1f5f9; border-radius: 8px; cursor: pointer; color: #64748b;
}
.modal-close:hover { background: #e6dccb; }
.modal-desc { font-size: 13px; color: #64748b; margin: 0 0 18px; }

.modal-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-bottom: 4px; }
.modal-grid .field-group:last-child:nth-child(odd) { grid-column: 1/-1; }
.field-full { grid-column: 1/-1; }

.field-group { display: flex; flex-direction: column; gap: 5px; margin-bottom: 14px; }
.field-group label { font-size: 12px; font-weight: 700; color: #475569; }
.field-group input, .field-group select {
  padding: 10px 12px; border: 1px solid #e6dccb; border-radius: 9px;
  font-size: 13px; color: #0f172a; outline: none; background: #fff;
  transition: border-color .15s; width: 100%; box-sizing: border-box;
}
.field-group input:focus, .field-group select:focus { border-color: #be123c; }
.field-group input::placeholder { color: #94a3b8; }
.required { color: #dc2626; }

.quota-editor { margin-top: 6px; padding-top: 14px; border-top: 1px solid #f3f4f6; }
.quota-editor h4 { margin: 0 0 12px; font-size: 13px; font-weight: 700; color: #3b342b; }
.quota-editor-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.quota-editor-grid .field-group { margin-bottom: 0; }
.quota-editor-grid .field-group span { font-size: 11px; font-weight: 600; color: #64748b; }

.modal-foot { display: flex; justify-content: flex-end; gap: 10px; margin-top: 20px; }
.btn-cancel {
  padding: 10px 20px; border: 1px solid #e6dccb; border-radius: 10px;
  background: #fff; color: #475569; font-size: 13px; font-weight: 600; cursor: pointer;
}
.btn-cancel:hover { background: #f8fafc; }
.btn-confirm {
  padding: 10px 22px; border: none; border-radius: 10px;
  background: #be123c; color: #fff; font-size: 13px; font-weight: 700; cursor: pointer;
  transition: background .15s;
}
.btn-confirm:hover { background: #1d4ed8; }
.btn-confirm:disabled { opacity: .6; cursor: not-allowed; }

/* 套餐与计费管理视觉升级 */
.platform-plans {
  padding: 30px 32px 44px;
  color: #17223b;
}

.platform-plans .page-header {
  margin-bottom: 22px;
}

.platform-plans .page-header h1 {
  color: #1b2743;
  font-size: 25px;
  letter-spacing: -0.035em;
}

.platform-plans .subtitle {
  color: #7b879d;
}

.platform-plans .btn-primary {
  border-radius: 11px;
  background: linear-gradient(135deg, #5b55e8 0%, #129c8c 100%);
  box-shadow: 0 9px 20px rgba(91, 85, 232, 0.2);
}

.platform-plans .btn-primary:hover {
  background: linear-gradient(135deg, #4842c8 0%, #08796f 100%);
  box-shadow: 0 12px 25px rgba(91, 85, 232, 0.28);
}

.platform-plans .tabs,
.platform-plans .toolbar,
.platform-plans .table-card {
  border-color: #e4e9f2;
  border-radius: 17px;
  box-shadow: 0 5px 16px rgba(23, 34, 59, 0.045);
}

.platform-plans .tabs button.active {
  background: #5b55e8;
}

.platform-plans .tabs button:hover:not(.active) {
  color: #5b55e8;
  background: #f0efff;
}

.platform-plans .toolbar {
  padding: 11px 16px;
  background: rgba(255, 255, 255, 0.92);
}

.platform-plans .btn-icon {
  border-color: #e4e9f2;
  border-radius: 10px;
}

.platform-plans .btn-icon:hover {
  color: #5b55e8;
  border-color: rgba(91, 85, 232, 0.28);
  background: #f7f8ff;
}

.platform-plans .data-table th {
  color: #7b879d;
  background: #f7f8fc;
  border-bottom-color: #edf1f7;
}

.platform-plans .data-table td {
  color: #53617a;
  border-bottom-color: #edf1f7;
}

.platform-plans .data-row:hover {
  background: #f8f9ff;
}

.platform-plans .plan-cell strong {
  color: #27324b;
}

.platform-plans .plan-short {
  color: #5b55e8;
}

.platform-plans .tag-blue {
  color: #4c46cd;
  background: #f0efff;
}

.platform-plans .tag-green {
  color: #0e8f82;
  background: #effbf8;
}

.platform-plans .quota-chip {
  border-color: #edf1f7;
}

.platform-plans .actions .link-btn:hover {
  color: #5b55e8;
}

.platform-plans .modal-card {
  border: 1px solid #e4e9f2;
  border-radius: 20px;
  box-shadow: 0 22px 50px rgba(23, 34, 59, 0.14);
}

.platform-plans .modal-close:hover {
  background: #f0efff;
  color: #5b55e8;
}

.platform-plans .btn-confirm {
  background: linear-gradient(135deg, #5b55e8 0%, #129c8c 100%);
}

@media (max-width: 768px) {
  .platform-plans { padding: 18px 16px 32px; }
}
</style>

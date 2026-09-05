<template>
  <main class="platform-users">
    <!-- ===== 页头 ===== -->
    <header class="page-header">
      <div class="header-text">
        <h1>普通用户与租户管理</h1>
        <p class="subtitle">管理全平台租户与成员账号，新建普通成员完成企业实名认证后可提升为租户管理员</p>
      </div>
      <button class="btn-primary" @click="showCreateDialog = true">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
          <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        新建用户
      </button>
    </header>

    <!-- ===== 统计面板 ===== -->
    <section class="stats-row">
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#f0efff;color:#5b55e8">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">注册用户</span>
          <span class="stat-value">{{ totalUsers }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#effbf8;color:#129c8c">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">正常运行</span>
          <span class="stat-value green">{{ activeCount }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#fff1f3;color:#d45770">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><line x1="4.93" y1="4.93" x2="19.07" y2="19.07"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">已冻结</span>
          <span class="stat-value red">{{ disabledCount }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#f0efff;color:#5b55e8">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">隔离租户</span>
          <span class="stat-value indigo">{{ tenantCount }}</span>
        </div>
      </div>
    </section>

    <!-- ===== 搜索 + 筛选 ===== -->
    <section class="toolbar">
      <div class="search-box">
        <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#94a3b8" stroke-width="2.5" stroke-linecap="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索用户名、姓名或邮箱..."
          @keyup.enter="handleSearch"
        />
      </div>
      <div class="toolbar-right">
        <select v-model="statusFilter" @change="handleSearch" class="filter-select">
          <option value="">全部状态</option>
          <option value="ACTIVE">正常</option>
          <option value="DISABLED">已冻结</option>
        </select>
        <button class="btn-icon" @click="loadUsers" title="刷新">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/></svg>
        </button>
      </div>
    </section>

    <!-- ===== 表格 ===== -->
    <div class="table-card">
      <table class="data-table">
        <colgroup>
          <col style="width:240px">
          <col style="width:180px">
          <col style="width:200px">
          <col style="width:100px">
          <col style="width:130px">
          <col style="width:120px">
          <col style="width:auto">
        </colgroup>
        <thead>
          <tr>
            <th>用户</th>
            <th>租户</th>
            <th>联系方式</th>
            <th>角色</th>
            <th>状态</th>
            <th>注册时间</th>
            <th class="col-actions">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading" class="state-row"><td colspan="7"><div class="loading-spinner"></div>加载中...</td></tr>
          <tr v-else-if="users.length === 0" class="state-row"><td colspan="7">暂无符合条件的用户</td></tr>
          <tr v-for="user in users" :key="user.id" class="data-row">
            <!-- 用户信息（头像+姓名+ID一体化） -->
            <td>
              <div class="user-cell">
                <div class="avatar" :style="{ background: avatarColor(user.id) }">
                  {{ avatarLetter(user) }}
                </div>
                <div class="user-meta">
                  <div class="user-primary">
                    <span class="user-name">{{ user.username }}</span>
                    <span v-if="user.realName" class="user-real">· {{ user.realName }}</span>
                  </div>
                  <span class="user-id">#{{ user.id }}</span>
                </div>
              </div>
            </td>
            <!-- 租户 -->
            <td>
              <span v-if="!user.tenantId && user.role === 'PLATFORM_ADMIN'" class="tag tag-muted">系统预留</span>
              <span v-else-if="!user.tenantId" class="tag tag-warn">未绑定</span>
              <span v-else class="tag tag-blue">Tenant #{{ user.tenantId }}</span>
            </td>
            <!-- 联系方式 -->
            <td>
              <div class="contact">
                <span class="contact-email">{{ user.email || '—' }}</span>
                <span v-if="user.phone" class="contact-phone">{{ user.phone }}</span>
              </div>
            </td>
            <!-- 角色 -->
            <td>
              <span :class="['tag', roleTag(user.role)]">{{ roleText(user.role) }}</span>
            </td>
            <!-- 状态 -->
            <td>
              <div class="status-wrap">
                <label class="switch">
                  <input type="checkbox" :checked="user.status === 'ACTIVE'" @change="toggleUserStatus(user)" />
                  <span class="slider"></span>
                </label>
                <span :class="['status-label', user.status === 'ACTIVE' ? 'on' : 'off']">
                  {{ user.status === 'ACTIVE' ? '正常' : '冻结' }}
                </span>
              </div>
            </td>
            <!-- 注册时间 -->
            <td class="text-muted">{{ formatDate(user.createdAt) }}</td>
            <!-- 操作 -->
            <td>
              <div class="actions">
                <button v-if="!user.tenantId && user.role !== 'PLATFORM_ADMIN'" class="link-btn link-orange" @click="openBindTenantModal(user)">绑定租户</button>
                <button class="link-btn" @click="viewUserContent(user)">内容</button>
                <button v-if="user.role === 'TENANT_MEMBER'" class="link-btn link-green" @click="handlePromoteUser(user)">提升</button>
                <button v-else-if="user.role === 'TENANT_ADMIN'" class="link-btn link-orange" @click="handleDemoteUser(user)">降级</button>
                <button class="link-btn" @click="openResetPasswordModal(user)">密码</button>
                <button class="link-btn link-danger" @click="confirmDeleteUser(user)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <!-- 分页 -->
      <div class="table-foot" v-if="totalCount > 0">
        <span class="foot-info">共 <strong>{{ totalCount }}</strong> 条</span>
        <div class="foot-pages">
          <button :disabled="pageNo <= 1" @click="changePage(pageNo - 1)">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="15 18 9 12 15 6"/></svg>
          </button>
          <button
            v-for="p in visiblePages"
            :key="p"
            :class="{ active: p === pageNo }"
            @click="changePage(p)"
          >{{ p }}</button>
          <button :disabled="pageNo >= totalPages" @click="changePage(pageNo + 1)">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="9 18 15 12 9 6"/></svg>
          </button>
        </div>
      </div>
    </div>

    <!-- ===== 绑定租户 Modal ===== -->
    <div v-if="showBindTenantModal" class="modal-overlay" @click.self="showBindTenantModal = false">
      <div class="modal-card">
        <div class="modal-head">
          <h3>绑定企业空间</h3>
          <button class="modal-close" @click="showBindTenantModal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="18" x2="18" y2="6"/></svg>
          </button>
        </div>
        <p class="modal-desc">为 <strong>{{ bindTargetUser?.username }}</strong> 绑定企业空间后，账号才可以正常进入工作台。</p>
        <div class="field-group">
          <label>所属租户 <span class="required">*</span></label>
          <select v-model="bindTenantId" class="filter-select">
            <option :value="undefined" disabled>请选择所属租户</option>
            <option v-for="t in tenants" :key="t.id" :value="t.id">{{ t.name }}</option>
          </select>
        </div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showBindTenantModal = false">取消</button>
          <button class="btn-confirm" :disabled="!bindTenantId" @click="submitBindTenant">确认绑定</button>
        </div>
      </div>
    </div>

    <!-- ===== 重置密码 Modal ===== -->
    <div v-if="showResetModal" class="modal-overlay" @click.self="showResetModal = false">
      <div class="modal-card">
        <div class="modal-head">
          <h3>重置密码</h3>
          <button class="modal-close" @click="showResetModal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
        <p class="modal-desc">为 <strong>{{ targetUser?.username }}</strong> 设置新登录密码</p>
        <div class="field-group">
          <label>新密码</label>
          <input v-model="newPassword" type="password" placeholder="至少 6 位字符" />
        </div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showResetModal = false">取消</button>
          <button class="btn-confirm" @click="submitResetPassword">确认重置</button>
        </div>
      </div>
    </div>

    <!-- ===== 创建用户 Modal ===== -->
    <div v-if="showCreateDialog" class="modal-overlay" @click.self="showCreateDialog = false">
      <div class="modal-card modal-wide">
        <div class="modal-head">
          <h3>新建用户</h3>
          <button class="modal-close" @click="showCreateDialog = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
        <div class="modal-grid">
          <div class="field-group">
            <label>用户名 <span class="required">*</span></label>
            <input v-model="createForm.username" type="text" placeholder="登录用户名" />
          </div>
          <div class="field-group">
            <label>密码 <span class="required">*</span></label>
            <div class="field-with-btn">
              <input v-model="createForm.password" type="text" placeholder="初始密码" />
              <button class="btn-small" @click="generateRandomPassword">生成</button>
            </div>
          </div>
          <div class="field-group">
            <label>真实姓名</label>
            <input v-model="createForm.realName" type="text" placeholder="企业联系人姓名" />
          </div>
          <div class="field-group">
            <label>邮箱地址</label>
            <input v-model="createForm.email" type="email" placeholder="example@company.com" />
          </div>
          <div class="field-group">
            <label>角色</label>
            <select v-model="createForm.role" class="filter-select">
              <option value="PLATFORM_ADMIN">超级管理员</option>
              <option value="TENANT_ADMIN">租户管理员</option>
              <option value="TENANT_MEMBER">普通成员</option>
            </select>
            <span class="field-hint">{{ roleHint }}</span>
          </div>
          <div class="field-group">
            <label>所属租户 {{ createForm.role === 'PLATFORM_ADMIN' ? '（系统预留）' : '' }} <span v-if="createForm.role !== 'PLATFORM_ADMIN'" class="required">*</span></label>
            <select v-model="createForm.tenantId" class="filter-select" :disabled="createForm.role === 'PLATFORM_ADMIN'">
              <option :value="undefined">{{ createForm.role === 'PLATFORM_ADMIN' ? '全平台 / 无限制' : '请选择所属租户' }}</option>
              <option v-for="t in tenants" :key="t.id" :value="t.id">{{ t.name }}</option>
            </select>
            <span v-if="createForm.role !== 'PLATFORM_ADMIN'" class="field-hint">普通成员和租户管理员必须绑定企业空间，否则无法登录工作台。</span>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showCreateDialog = false">取消</button>
          <button class="btn-confirm" :disabled="createSubmitDisabled" @click="submitCreateUser">确认创建</button>
        </div>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getUsers, updateUser, resetUserPassword, deleteUser, createUser, getUserStats, promoteUser, demoteUser, type User } from '@/api/user'
import { getTenants, type CurrentTenant } from '@/api/tenant'

const router = useRouter()

// ---------- state ----------
const users = ref<User[]>([])
const loading = ref(false)
const pageNo = ref(1)
const pageSize = ref(10)
const totalCount = ref(0)
const searchKeyword = ref('')
const statusFilter = ref('')

const totalUsers = ref(0)
const activeCount = ref(0)
const disabledCount = ref(0)
const tenantCount = ref(0)

const showResetModal = ref(false)
const showCreateDialog = ref(false)
const showBindTenantModal = ref(false)
const targetUser = ref<User | null>(null)
const bindTargetUser = ref<User | null>(null)
const bindTenantId = ref<number | string | undefined>(undefined)
const newPassword = ref('')

const createForm = ref({
  username: '', password: '', realName: '', email: '',
  role: 'TENANT_MEMBER' as 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER',
  tenantId: undefined as number | string | undefined
})

const tenants = ref<CurrentTenant[]>([])

// ---------- computed ----------
const totalPages = computed(() => Math.max(1, Math.ceil(totalCount.value / pageSize.value)))

const visiblePages = computed(() => {
  const pages: number[] = []
  const t = totalPages.value
  const c = pageNo.value
  let s = Math.max(1, c - 2)
  const e = Math.min(t, s + 4)
  if (e - s < 4) s = Math.max(1, e - 4)
  for (let i = s; i <= e; i++) pages.push(i)
  return pages
})

const roleHint = computed(() => {
  switch (createForm.value.role) {
    case 'PLATFORM_ADMIN': return '最高系统治理权限'
    case 'TENANT_ADMIN': return '可管理所属租户成员与算力'
    default: return '普通业务使用权限'
  }
})

const createSubmitDisabled = computed(() =>
  createForm.value.role !== 'PLATFORM_ADMIN' && !createForm.value.tenantId
)

// ---------- helpers ----------
function avatarLetter(u: User): string {
  return (u.realName || u.username || '?').charAt(0).toUpperCase()
}

const AVATAR_COLORS = ['#5b55e8','#129c8c','#3b82f6','#d49a3a','#d45770','#7c67e8','#0e8f82','#4f9de8']

function avatarColor(id: number | string): string {
  const n = typeof id === 'string' ? parseInt(id, 10) || 0 : id
  return AVATAR_COLORS[n % AVATAR_COLORS.length]
}

function roleText(role: string): string {
  return role === 'PLATFORM_ADMIN' ? '超级管理员' : role === 'TENANT_ADMIN' ? '租户管理员' : '普通成员'
}

function roleTag(role: string): string {
  return role === 'PLATFORM_ADMIN' ? 'tag-gold' : role === 'TENANT_ADMIN' ? 'tag-blue' : 'tag-gray'
}

function formatDate(dateStr: string): string {
  if (!dateStr) return '—'
  return new Date(dateStr).toLocaleDateString('zh-CN', { year:'numeric', month:'2-digit', day:'2-digit' })
}

// ---------- data ----------
async function loadStats() {
  try {
    const s = await getUserStats()
    totalUsers.value = s.totalUsers; activeCount.value = s.activeCount
    disabledCount.value = s.disabledCount; tenantCount.value = s.tenantCount
  } catch {}
}

async function loadUsers() {
  loading.value = true
  try {
    const d = await getUsers({ pageNo: pageNo.value, pageSize: pageSize.value, keyword: searchKeyword.value })
    users.value = d.records || []
    totalCount.value = d.total || 0
  } catch {} finally { loading.value = false }
}

function handleSearch() { pageNo.value = 1; loadUsers() }
function changePage(p: number) { pageNo.value = p; loadUsers() }

// ---------- actions ----------
async function toggleUserStatus(user: User) {
  const ns = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  try { await updateUser(user.id, { status: ns as any }); user.status = ns } catch {}
}

function openResetPasswordModal(user: User) {
  targetUser.value = user; newPassword.value = ''; showResetModal.value = true
}

function openBindTenantModal(user: User) {
  bindTargetUser.value = user
  bindTenantId.value = undefined
  showBindTenantModal.value = true
}

async function submitBindTenant() {
  if (!bindTargetUser.value || !bindTenantId.value) return
  try {
    const updated = await updateUser(bindTargetUser.value.id, { tenantId: bindTenantId.value })
    Object.assign(bindTargetUser.value, updated)
    alert('企业空间绑定成功，该账号现在可以登录了')
    showBindTenantModal.value = false
    loadStats()
  } catch (e: any) {
    alert(e?.response?.data?.message || e?.message || '绑定失败，请重试')
  }
}

async function submitResetPassword() {
  if (!newPassword.value || newPassword.value.length < 6) { alert('请输入至少6位新密码'); return }
  try {
    await resetUserPassword(targetUser.value!.id, newPassword.value)
    alert('密码重置成功')
    showResetModal.value = false
  } catch { alert('重置失败，请重试') }
}

async function confirmDeleteUser(user: User) {
  if (!confirm(`确定删除用户「${user.username}」？`)) return
  try { await deleteUser(user.id); loadUsers(); loadStats() } catch (e: any) { alert(e?.message || '删除失败') }
}

async function handlePromoteUser(user: User) {
  if (!confirm(`确定将「${user.username}」提升为租户管理员？`)) return
  try { await promoteUser(user.id); alert('提升成功'); loadUsers() } catch (e: any) { alert(e?.response?.data?.message || e?.message || '失败') }
}

async function handleDemoteUser(user: User) {
  if (!confirm(`确定将「${user.username}」降级为普通成员？`)) return
  try { await demoteUser(user.id); alert('降级成功'); loadUsers() } catch (e: any) { alert(e?.response?.data?.message || e?.message || '失败') }
}

function viewUserContent(user: User) {
  router.push({ path: '/platform/content', query: { authorId: String(user.id), authorName: user.realName || user.username } })
}

function generateRandomPassword() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%^&'
  let p = ''; for (let i = 0; i < 12; i++) p += chars[Math.floor(Math.random() * chars.length)]
  createForm.value.password = p
}

async function submitCreateUser() {
  const u = createForm.value.username?.trim()
  const p = createForm.value.password?.trim()
  if (!u || !p) { alert('请填写用户名和密码'); return }
  if (p.length < 6) { alert('密码至少6位'); return }
  if (createForm.value.role !== 'PLATFORM_ADMIN' && !createForm.value.tenantId) {
    alert('普通成员或租户管理员必须选择所属企业空间')
    return
  }
  try {
    await createUser({
      tenantId: createForm.value.role === 'PLATFORM_ADMIN' ? undefined : createForm.value.tenantId,
      username: u, password: p,
      realName: createForm.value.realName?.trim() || undefined,
      email: createForm.value.email?.trim() || undefined,
      role: createForm.value.role
    })
    alert(`用户「${u}」创建成功`)
    showCreateDialog.value = false
    createForm.value = { username:'', password:'', realName:'', email:'', role:'TENANT_MEMBER', tenantId:undefined }
    loadUsers(); loadStats()
  } catch (e: any) { alert(e?.response?.data?.message || e?.message || '创建失败') }
}

async function loadTenantsData() {
  try { tenants.value = (await getTenants({ pageSize: 200 })).records || [] } catch {}
}

onMounted(() => { loadStats(); loadUsers(); loadTenantsData() })
</script>

<style scoped>
/* ===== LAYOUT ===== */
.platform-users { padding: 24px 28px; max-width: 1400px; margin: 0 auto; }

/* ===== HEADER ===== */
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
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

/* ===== STATS ===== */
.stats-row { display: grid; grid-template-columns: repeat(4,1fr); gap: 16px; margin-bottom: 24px; }
.stat-card {
  background: #fff; border: 1px solid #e5e7eb; border-radius: 12px;
  padding: 16px 20px; display: flex; align-items: center; gap: 14px;
}
.stat-icon-wrap {
  width: 44px; height: 44px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.stat-body { display: flex; flex-direction: column; min-width: 0; }
.stat-label { font-size: 12px; color: #6b7280; font-weight: 500; }
.stat-value { font-size: 22px; font-weight: 700; color: #2a1a12; }
.green { color: #15803d !important; }
.red   { color: #dc2626 !important; }
.indigo{ color: #be123c !important; }

/* ===== TOOLBAR ===== */
.toolbar {
  display: flex; justify-content: space-between; align-items: center;
  background: #fff; border: 1px solid #e5e7eb; border-radius: 12px;
  padding: 10px 16px; margin-bottom: 16px; gap: 12px;
}
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; max-width: 360px; }
.search-icon { flex-shrink: 0; }
.search-box input {
  flex: 1; border: none; outline: none; font-size: 13px; color: #3b342b;
  background: transparent; min-width: 0;
}
.search-box input::placeholder { color: #9ca3af; }
.toolbar-right { display: flex; align-items: center; gap: 8px; }
.filter-select {
  padding: 7px 28px 7px 12px; border: 1px solid #e5e7eb; border-radius: 8px;
  font-size: 12px; font-weight: 500; color: #3b342b; background: #fff;
  cursor: pointer; outline: none; appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg width='10' height='6' viewBox='0 0 10 6' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M1 1l4 4 4-4' stroke='%239ca3af' stroke-width='1.5' stroke-linecap='round'/%3E%3C/svg%3E");
  background-repeat: no-repeat; background-position: right 10px center;
}
.btn-icon {
  width: 36px; height: 36px; display: flex; align-items: center; justify-content: center;
  border: 1px solid #e5e7eb; border-radius: 8px; background: #fff;
  cursor: pointer; color: #6b7280; transition: color .15s, border-color .15s;
}
.btn-icon:hover { color: #be123c; border-color: #93c5fd; }

/* ===== TABLE ===== */
.table-card {
  background: #fff; border: 1px solid #e5e7eb; border-radius: 12px;
  overflow: hidden;
}
.data-table { width: 100%; border-collapse: collapse; table-layout: auto; }
.data-table th {
  padding: 12px 20px; font-size: 11px; font-weight: 600;
  color: #6b7280; background: #fafbfc;
  border-bottom: 1px solid #e5e7eb; text-align: left;
  text-transform: none; letter-spacing: 0;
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

/* user cell */
.user-cell { display: flex; align-items: center; gap: 12px; }
.avatar {
  width: 36px; height: 36px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 13px; font-weight: 700; flex-shrink: 0;
}
.user-meta { display: flex; flex-direction: column; min-width: 0; }
.user-primary { display: flex; align-items: baseline; gap: 4px; min-width: 0; }
.user-name { font-weight: 600; color: #2a1a12; font-size: 13px; }
.user-real { font-size: 12px; color: #6b7280; }
.user-id { font-size: 11px; color: #9ca3af; font-family: ui-monospace, monospace; margin-top: 2px; }

/* tags */
.tag {
  display: inline-block; padding: 2px 10px; border-radius: 6px;
  font-size: 11px; font-weight: 600; white-space: nowrap;
}
.tag-muted { background: #f3f4f6; color: #6b7280; }
.tag-blue { background: #fde9ec; color: #be123c; }
.tag-warn { background: #fef3c7; color: #d97706; }
.tag-gold { background: #fef3c7; color: #b45309; }
.tag-gray { background: #f3f4f6; color: #4b5563; }

/* contact */
.contact { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.contact-email { font-size: 12px; color: #3b342b; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.contact-phone { font-size: 11px; color: #9ca3af; }

/* status */
.status-wrap { display: flex; align-items: center; gap: 10px; }
.switch { position: relative; display: inline-block; width: 34px; height: 18px; flex-shrink: 0; }
.switch input { opacity: 0; width: 0; height: 0; }
.slider {
  position: absolute; cursor: pointer; inset: 0;
  background: #d1d5db; border-radius: 18px; transition: .2s;
}
.slider::before {
  content: ''; position: absolute; height: 14px; width: 14px; left: 2px; bottom: 2px;
  background: #fff; border-radius: 50%; transition: .2s;
  box-shadow: 0 1px 2px rgba(0,0,0,.2);
}
input:checked + .slider { background: #16a34a; }
input:checked + .slider::before { transform: translateX(16px); }
.status-label { font-size: 12px; font-weight: 500; }
.status-label.on { color: #15803d; }
.status-label.off { color: #dc2626; }

/* actions - subtle text buttons */
.actions { display: flex; gap: 14px; justify-content: flex-end; }
.link-btn {
  background: none; border: none; padding: 0;
  font-size: 12px; font-weight: 500; color: #6b7280;
  cursor: pointer; transition: color .15s; white-space: nowrap;
}
.link-btn:hover { color: #2a1a12; }
.link-btn.link-green { color: #15803d; }
.link-btn.link-green:hover { color: #047857; }
.link-btn.link-orange { color: #d97706; }
.link-btn.link-orange:hover { color: #b45309; }
.link-btn.link-danger { color: #dc2626; }
.link-btn.link-danger:hover { color: #991b1b; text-decoration: underline; }

/* ===== PAGINATION ===== */
.table-foot {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12px 20px; border-top: 1px solid #f3f4f6;
}
.foot-info { font-size: 12px; color: #6b7280; }
.foot-info strong { color: #2a1a12; }
.foot-pages { display: flex; gap: 4px; }
.foot-pages button {
  min-width: 32px; height: 32px; display: flex; align-items: center; justify-content: center;
  border: 1px solid #e5e7eb; border-radius: 6px; background: #fff;
  color: #3b342b; font-size: 12px; font-weight: 500; cursor: pointer; transition: all .15s;
}
.foot-pages button:hover:not(:disabled):not(.active) { border-color: #93c5fd; color: #be123c; }
.foot-pages button.active { background: #be123c; color: #fff; border-color: #be123c; }
.foot-pages button:disabled { opacity: .4; cursor: not-allowed; }

/* ===== MODALS ===== */
.modal-overlay {
  position: fixed; inset: 0; background: rgba(15,23,42,.5);
  display: flex; align-items: center; justify-content: center;
  z-index: 1000; backdrop-filter: blur(4px);
}
.modal-card {
  background: #fff; border-radius: 16px; padding: 24px;
  width: 440px; max-width: 94vw; box-shadow: 0 24px 64px rgba(0,0,0,.2);
}
.modal-wide { width: 560px; }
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

.field-group { display: flex; flex-direction: column; gap: 5px; margin-bottom: 14px; }
.field-group label { font-size: 12px; font-weight: 700; color: #475569; }
.field-group input, .field-group select {
  padding: 10px 12px; border: 1px solid #e6dccb; border-radius: 9px;
  font-size: 13px; color: #0f172a; outline: none; background: #fff;
  transition: border-color .15s; width: 100%; box-sizing: border-box;
}
.field-group input:focus, .field-group select:focus { border-color: #be123c; }
.field-group input::placeholder { color: #94a3b8; }

.field-with-btn { display: flex; gap: 8px; }
.field-with-btn input { flex: 1; }

.btn-small {
  padding: 0 14px; border: 1px solid #be123c; border-radius: 9px;
  background: #fff; color: #be123c; font-size: 12px; font-weight: 700;
  cursor: pointer; white-space: nowrap; transition: all .15s;
}
.btn-small:hover { background: #fde9ec; }

.required { color: #dc2626; font-weight: 400; }
.field-hint { font-size: 11px; color: #94a3b8; line-height: 1.4; }

.modal-foot { display: flex; justify-content: flex-end; gap: 10px; margin-top: 18px; padding-top: 16px; border-top: 1px solid #f1f5f9; }
.btn-cancel {
  padding: 9px 20px; border: 1px solid #e6dccb; border-radius: 9px;
  background: #fff; color: #475569; font-size: 13px; font-weight: 700; cursor: pointer;
}
.btn-cancel:hover { background: #f8fafc; }
.btn-confirm {
  padding: 9px 20px; border: none; border-radius: 9px;
  background: #be123c; color: #fff; font-size: 13px; font-weight: 700; cursor: pointer;
}
.btn-confirm:hover { background: #1d4ed8; }
.btn-confirm:disabled { opacity: .55; cursor: not-allowed; box-shadow: none; }
.btn-confirm:disabled:hover { background: #be123c; }

/* ===== LOADER ===== */
.loading-spinner {
  display: inline-block; width: 20px; height: 20px; border: 2px solid #e6dccb;
  border-top-color: #be123c; border-radius: 50%; animation: spin .6s linear infinite;
  margin-right: 8px; vertical-align: middle;
}
@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 1024px) { .stats-row { grid-template-columns: repeat(2,1fr); } }
@media (max-width: 768px) {
  .platform-users { padding: 16px; }
  .stats-row { grid-template-columns: 1fr 1fr; }
  .toolbar { flex-direction: column; align-items: stretch; }
  .search-box { max-width: none; }
  .modal-grid { grid-template-columns: 1fr; }
}

/* 用户与租户管理视觉升级 */
.platform-users {
  padding: 30px 32px 44px;
  color: #17223b;
}

.platform-users .page-header {
  margin-bottom: 22px;
}

.platform-users .page-header h1 {
  color: #1b2743;
  font-size: 25px;
  letter-spacing: -0.035em;
}

.platform-users .subtitle {
  color: #7b879d;
}

.platform-users .btn-primary {
  border-radius: 11px;
  background: linear-gradient(135deg, #5b55e8 0%, #129c8c 100%);
  box-shadow: 0 9px 20px rgba(91, 85, 232, 0.2);
}

.platform-users .btn-primary:hover {
  background: linear-gradient(135deg, #4842c8 0%, #08796f 100%);
  box-shadow: 0 12px 25px rgba(91, 85, 232, 0.28);
}

.platform-users .stats-row {
  gap: 16px;
  margin-bottom: 20px;
}

.platform-users .stat-card,
.platform-users .toolbar,
.platform-users .table-card {
  border-color: #e4e9f2;
  border-radius: 17px;
  box-shadow: 0 5px 16px rgba(23, 34, 59, 0.045);
}

.platform-users .stat-card {
  padding: 18px 20px;
  transition: border-color 150ms ease, box-shadow 150ms ease, transform 150ms ease;
}

.platform-users .stat-card:hover {
  border-color: rgba(91, 85, 232, 0.24);
  box-shadow: 0 12px 26px rgba(23, 34, 59, 0.08);
  transform: translateY(-2px);
}

.platform-users .stat-label,
.platform-users .subtitle,
.platform-users .foot-info,
.platform-users .text-muted {
  color: #7b879d;
}

.platform-users .stat-value,
.platform-users .user-name,
.platform-users .foot-info strong {
  color: #27324b;
}

.platform-users .toolbar {
  padding: 11px 16px;
  background: rgba(255, 255, 255, 0.92);
}

.platform-users .filter-select,
.platform-users .btn-icon {
  border-color: #e4e9f2;
  border-radius: 10px;
  color: #53617a;
}

.platform-users .btn-icon:hover {
  color: #5b55e8;
  border-color: rgba(91, 85, 232, 0.28);
  background: #f7f8ff;
}

.platform-users .data-table th {
  color: #7b879d;
  background: #f7f8fc;
  border-bottom-color: #edf1f7;
}

.platform-users .data-table td {
  color: #53617a;
  border-bottom-color: #edf1f7;
}

.platform-users .data-row:hover {
  background: #f8f9ff;
}

.platform-users .tag-blue,
.platform-users .tag-gold {
  color: #4c46cd;
  background: #f0efff;
}

.platform-users .tag-warn {
  color: #a36c1d;
  background: #fff8e8;
}

.platform-users .actions {
  gap: 12px;
}

.platform-users .link-btn:hover {
  color: #5b55e8;
}

.platform-users .foot-pages button,
.platform-users .btn-cancel,
.platform-users .btn-small {
  border-color: #e4e9f2;
  border-radius: 10px;
}

.platform-users .foot-pages button.active,
.platform-users .btn-confirm {
  border-color: transparent;
  background: linear-gradient(135deg, #5b55e8 0%, #129c8c 100%);
}

.platform-users .modal-card {
  border: 1px solid #e4e9f2;
  border-radius: 20px;
  box-shadow: 0 22px 50px rgba(23, 34, 59, 0.14);
}

.platform-users .modal-close:hover,
.platform-users .btn-small:hover {
  background: #f0efff;
  color: #5b55e8;
}

@media (max-width: 768px) {
  .platform-users { padding: 18px 16px 32px; }
}
</style>

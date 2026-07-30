<template>
  <main class="platform-users">
    <!-- 页头标题与统计指标 -->
    <header class="page-header">
      <div>
        <h1>普通用户与租户管理</h1>
        <p class="subtitle">管理全平台租户与成员账号。新建普通成员完成企业实名认证后，可提升为租户管理员</p>
      </div>

      <div class="header-actions">
        <button class="primary-btn" @click="showCreateDialog = true">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
            <path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/>
          </svg>
          新建普通用户
        </button>
      </div>
    </header>

    <!-- 指标卡片面板 -->
    <section class="metrics-grid">
      <div class="metric-card">
        <div class="metric-icon users-icon">👥</div>
        <div class="metric-info">
          <span class="label">注册用户总数</span>
          <span class="value">{{ totalUsers }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon active-icon">✅</div>
        <div class="metric-info">
          <span class="label">正常运行账号</span>
          <span class="value text-success">{{ activeCount }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon disabled-icon">⛔</div>
        <div class="metric-info">
          <span class="label">已冻结账号</span>
          <span class="value text-danger">{{ disabledCount }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon tenant-icon">🏢</div>
        <div class="metric-info">
          <span class="label">独立数据隔离租户</span>
          <span class="value text-primary">{{ tenantCount }}</span>
        </div>
      </div>
    </section>

    <!-- 筛选搜索条 -->
    <section class="filter-bar">
      <div class="search-input-wrap">
        <input 
          v-model="searchKeyword" 
          type="text" 
          placeholder="搜索用户名、姓名或邮箱..." 
          @keyup.enter="handleSearch"
        />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>

      <div class="filter-options">
        <select v-model="statusFilter" @change="handleSearch" class="select-filter">
          <option value="">全部账号状态</option>
          <option value="ACTIVE">正常 (ACTIVE)</option>
          <option value="DISABLED">已冻结 (DISABLED)</option>
        </select>

        <button class="refresh-icon-btn" @click="loadUsers" title="刷新列表">
          🔄
        </button>
      </div>
    </section>

    <!-- 用户列表数据表格 -->
    <section class="table-container">
      <table class="user-table">
        <thead>
          <tr>
            <th>用户 ID</th>
            <th>租户 ID (数据隔离)</th>
            <th>用户名 / 姓名</th>
            <th>联系邮箱 / 电话</th>
            <th>角色权限</th>
            <th>账号状态</th>
            <th>注册时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="8" class="text-center py-6">数据加载中...</td>
          </tr>
          <tr v-else-if="users.length === 0">
            <td colspan="8" class="text-center py-6 text-muted">暂无符合条件的用户数据</td>
          </tr>
          <tr v-for="user in users" :key="user.id">
            <td class="font-mono text-muted">#{{ user.id }}</td>
            <td>
              <span :class="['tenant-badge', !user.tenantId && user.role !== 'PLATFORM_ADMIN' ? 'badge-pending' : '']">
                {{ user.tenantId ? 'Tenant #' + user.tenantId : (user.role === 'PLATFORM_ADMIN' ? '系统预留' : '待实名认证 / 无租户') }}
              </span>
            </td>
            <td>
              <div class="user-cell">
                <span class="username">{{ user.username }}</span>
                <span v-if="user.realName" class="real-name">{{ user.realName }}</span>
              </div>
            </td>
            <td>
              <div class="contact-cell">
                <span>{{ user.email || '-' }}</span>
                <span v-if="user.phone" class="phone-sub">{{ user.phone }}</span>
              </div>
            </td>
            <td>
              <span :class="['role-tag', user.role === 'PLATFORM_ADMIN' ? 'role-admin' : 'role-user']">
                {{ user.role === 'PLATFORM_ADMIN' ? '超级管理员' : (user.role === 'TENANT_ADMIN' ? '租户管理员' : '普通成员') }}
              </span>
            </td>
            <td>
              <label class="switch">
                <input 
                  type="checkbox" 
                  :checked="user.status === 'ACTIVE'"
                  @change="toggleUserStatus(user)"
                />
                <span class="slider round"></span>
              </label>
              <span :class="['status-label', user.status === 'ACTIVE' ? 'status-active' : 'status-disabled']">
                {{ user.status === 'ACTIVE' ? '正常' : '已冻结' }}
              </span>
            </td>
            <td class="text-muted">{{ formatDate(user.createdAt) }}</td>
            <td>
              <div class="action-btns">
                <button class="action-btn text-teal" @click="viewUserContent(user)">
                  查看内容
                </button>
                <button v-if="user.role === 'TENANT_MEMBER'" class="action-btn text-teal" @click="handlePromoteUser(user)">
                  提升为管理员
                </button>
                <button v-else-if="user.role === 'TENANT_ADMIN'" class="action-btn text-orange" @click="handleDemoteUser(user)">
                  降级为普通成员
                </button>
                <button class="action-btn text-blue" @click="openResetPasswordModal(user)">
                  重置密码
                </button>
                <button class="action-btn text-red" @click="confirmDeleteUser(user)">
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <!-- 分页控制 -->
      <footer class="pagination-footer">
        <span>共 {{ totalCount }} 条数据，页码 {{ pageNo }} / {{ totalPages }}</span>
        <div class="pagination-btns">
          <button :disabled="pageNo <= 1" @click="changePage(pageNo - 1)">上一页</button>
          <button :disabled="pageNo >= totalPages" @click="changePage(pageNo + 1)">下一页</button>
        </div>
      </footer>
    </section>

    <!-- 重置密码 Modal -->
    <div v-if="showResetModal" class="modal-overlay">
      <div class="modal-card">
        <h3>重置用户密码</h3>
        <p class="modal-tip">正在为用户 <strong>{{ targetUser?.username }}</strong> 重置登录凭证</p>
        <div class="modal-field">
          <label>新密码</label>
          <input v-model="newPassword" type="password" placeholder="请输入至少6位新密码" />
        </div>
        <div class="modal-actions">
          <button class="cancel-btn" @click="showResetModal = false">取消</button>
          <button class="confirm-btn" @click="submitResetPassword">确认重置</button>
        </div>
      </div>
    </div>

    <!-- 创建普通用户 Modal -->
    <div v-if="showCreateDialog" class="modal-overlay">
      <div class="modal-card">
        <h3>新建系统用户</h3>
        <div class="modal-field">
          <label>所属租户 / 企业 {{ createForm.role === 'PLATFORM_ADMIN' ? '（系统预留）' : '（选填）' }}</label>
          <select v-model="createForm.tenantId" class="select-filter" style="width:100%" :disabled="createForm.role === 'PLATFORM_ADMIN'">
            <option :value="undefined">{{ createForm.role === 'PLATFORM_ADMIN' ? '-- 全平台 / 无租户限制 --' : '-- 暂不绑定（待企业实名认证） --' }}</option>
            <option v-for="t in tenants" :key="t.id" :value="t.id">
              {{ t.name }} (ID: {{ t.id }})
            </option>
          </select>
        </div>
        <div class="modal-field">
          <label>用户名 *</label>
          <input v-model="createForm.username" type="text" placeholder="输入登录用户名" />
        </div>
        <div class="modal-field">
          <label>密码 *</label>
          <div style="display: flex; gap: 8px;">
            <input v-model="createForm.password" type="text" placeholder="输入初始登录密码" style="flex: 1;" />
            <button type="button" class="action-btn text-blue" @click="generateRandomPassword">生成强密码</button>
          </div>
        </div>
        <div class="modal-field">
          <label>真实姓名 / 企业联系人</label>
          <input v-model="createForm.realName" type="text" placeholder="如：张三" />
        </div>
        <div class="modal-field">
          <label>邮箱地址</label>
          <input v-model="createForm.email" type="email" placeholder="example@company.com" />
        </div>
        <div class="modal-field">
          <label>角色</label>
          <select v-model="createForm.role" class="select-filter" style="width:100%">
            <option value="PLATFORM_ADMIN">超级管理员 (Platform Admin)</option>
            <option value="TENANT_ADMIN">租户管理员 (Tenant Admin)</option>
            <option value="TENANT_MEMBER">普通成员 (Tenant Member)</option>
          </select>
          <small class="role-hint" style="color: #0d5c52; margin-top: 4px; display: block;">
            {{ createForm.role === 'PLATFORM_ADMIN' ? '具备最高系统治理权限' : (createForm.role === 'TENANT_ADMIN' ? '可管理所属租户的成员与算力' : '具备本租户普通业务使用权限') }}
          </small>
        </div>
        <div class="modal-actions">
          <button class="cancel-btn" @click="showCreateDialog = false">取消</button>
          <button class="confirm-btn" @click="submitCreateUser">确认创建</button>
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

const users = ref<User[]>([])
const loading = ref(false)
const pageNo = ref(1)
const pageSize = ref(10)
const totalCount = ref(0)
const searchKeyword = ref('')
const statusFilter = ref('')

// 全量统计数据（从后端获取）
const totalUsers = ref(0)
const activeCount = ref(0)
const disabledCount = ref(0)
const tenantCount = ref(0)

const showResetModal = ref(false)
const showCreateDialog = ref(false)
const targetUser = ref<User | null>(null)
const newPassword = ref('')

const createForm = ref({
  username: '',
  password: '',
  realName: '',
  email: '',
  role: 'TENANT_MEMBER' as 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER',
  tenantId: undefined as number | string | undefined
})

const tenants = ref<CurrentTenant[]>([])
const loadingTenants = ref(false)

const totalPages = computed(() => Math.ceil(totalCount.value / pageSize.value) || 1)

async function loadStats() {
  try {
    const stats = await getUserStats()
    totalUsers.value = stats.totalUsers
    activeCount.value = stats.activeCount
    disabledCount.value = stats.disabledCount
    tenantCount.value = stats.tenantCount
  } catch (err) {
    console.error('加载统计数据失败:', err)
  }
}

async function loadUsers() {
  loading.value = true
  try {
    const data = await getUsers({
      pageNo: pageNo.value,
      pageSize: pageSize.value,
      keyword: searchKeyword.value
    })
    users.value = data.records || []
    totalCount.value = data.total || 0
  } catch (err) {
    console.error('加载用户失败:', err)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pageNo.value = 1
  loadUsers()
}

function changePage(newPage: number) {
  pageNo.value = newPage
  loadUsers()
}

async function toggleUserStatus(user: User) {
  const newStatus = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  try {
    await updateUser(user.id, { status: newStatus as any })
    user.status = newStatus
  } catch (err) {
    alert('操作失败，请重置')
  }
}

function openResetPasswordModal(user: User) {
  targetUser.value = user
  newPassword.value = ''
  showResetModal.value = true
}

async function submitResetPassword() {
  if (!targetUser.value || !newPassword.value || newPassword.value.length < 6) {
    alert('请输入至少6位的新密码')
    return
  }
  try {
    await resetUserPassword(targetUser.value.id, newPassword.value)
    alert(`成功将用户 ${targetUser.value.username} 的密码重置`)
    showResetModal.value = false
  } catch (err) {
    alert('重置密码失败，请重试')
  }
}

async function confirmDeleteUser(user: User) {
  if (!confirm(`确定要删除用户 ${user.username} 吗？`)) return
  try {
    await deleteUser(user.id)
    loadUsers()
    loadStats()
  } catch (err: any) {
    alert(err?.message || '删除失败')
  }
}

async function handlePromoteUser(user: User) {
  if (!confirm(`确定要将成员「${user.username}」提升为租户管理员吗？`)) return
  try {
    await promoteUser(user.id)
    alert(`成功将「${user.username}」提升为租户管理员！`)
    loadUsers()
  } catch (err: any) {
    alert(err?.response?.data?.message || err?.message || '提升管理员失败')
  }
}

async function handleDemoteUser(user: User) {
  if (!confirm(`确定要将管理员「${user.username}」降级为普通成员吗？`)) return
  try {
    await demoteUser(user.id)
    alert(`已将「${user.username}」调整为普通成员`)
    loadUsers()
  } catch (err: any) {
    alert(err?.response?.data?.message || err?.message || '降级操作失败')
  }
}

function viewUserContent(user: User) {
  router.push({
    path: '/platform/content',
    query: {
      authorId: String(user.id),
      authorName: user.realName || user.username
    }
  })
}

function generateRandomPassword() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%^&*()'
  let pwd = ''
  for (let i = 0; i < 12; i++) {
    pwd += chars.charAt(Math.floor(Math.random() * chars.length))
  }
  createForm.value.password = pwd
}

async function submitCreateUser() {
  const username = createForm.value.username?.trim()
  const password = createForm.value.password?.trim()
  const email = createForm.value.email?.trim()
  const realName = createForm.value.realName?.trim()

  if (!username || !password) {
    alert('请填写必填项（用户名和密码）')
    return
  }
  if (password.length < 6) {
    alert('密码长度不能少于6位')
    return
  }

  try {
    await createUser({
      tenantId: createForm.value.role === 'PLATFORM_ADMIN' ? undefined : createForm.value.tenantId,
      username,
      password,
      realName: realName || undefined,
      email: email || undefined,
      role: createForm.value.role
    })
    alert(`成功创建用户「${username}」！`)
    showCreateDialog.value = false
    createForm.value = { username: '', password: '', realName: '', email: '', role: 'TENANT_MEMBER', tenantId: undefined }
    loadUsers()
    loadStats()
  } catch (err: any) {
    alert(err?.response?.data?.message || err?.message || '创建用户失败')
  }
}

async function loadTenants() {
  loadingTenants.value = true
  try {
    const data = await getTenants({ pageSize: 200 })
    tenants.value = data.records || []
  } catch (err) {
    console.error('加载租户列表失败:', err)
  } finally {
    loadingTenants.value = false
  }
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  })
}

onMounted(() => {
  loadStats()
  loadUsers()
  loadTenants()
})
</script>

<style scoped>
.platform-users {
  padding: 32px;
  max-width: 1300px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 28px;
}

.page-header h1 {
  font-size: 26px;
  font-weight: 700;
  color: #0f172a;
  margin: 0 0 6px 0;
}

.subtitle {
  color: #64748b;
  font-size: 14px;
  margin: 0;
}

.primary-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background: #0284c7;
  color: #ffffff;
  border: none;
  padding: 10px 18px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.primary-btn:hover {
  background: #0369a1;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  margin-bottom: 24px;
}

.metric-card {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.metric-icon {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  background: #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}

.metric-info {
  display: flex;
  flex-direction: column;
}

.metric-info .label {
  font-size: 13px;
  color: #64748b;
  margin-bottom: 4px;
}

.metric-info .value {
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
}

.text-success { color: #16a34a !important; }
.text-danger { color: #dc2626 !important; }
.text-primary { color: #0284c7 !important; }

.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #ffffff;
  padding: 16px 20px;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  margin-bottom: 20px;
}

.search-input-wrap {
  display: flex;
  gap: 10px;
}

.search-input-wrap input {
  width: 300px;
  padding: 8px 14px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 14px;
}

.search-btn {
  background: #0f172a;
  color: #fff;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
}

.filter-options {
  display: flex;
  align-items: center;
  gap: 12px;
}

.select-filter {
  padding: 8px 14px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
}

.refresh-icon-btn {
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  padding: 8px 12px;
  border-radius: 6px;
  cursor: pointer;
}

.table-container {
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.user-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
  font-size: 14px;
}

.user-table th {
  background: #f8fafc;
  color: #475569;
  font-weight: 600;
  padding: 14px 18px;
  border-bottom: 1px solid #e2e8f0;
}

.user-table td {
  padding: 14px 18px;
  border-bottom: 1px solid #f1f5f9;
  color: #1e293b;
}

.font-mono { font-family: monospace; }
.text-muted { color: #94a3b8; }
.text-center { text-align: center; }

.tenant-badge {
  display: inline-block;
  padding: 3px 8px;
  background: #e0f2fe;
  color: #0369a1;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
}

.user-cell {
  display: flex;
  flex-direction: column;
}

.user-cell .username { font-weight: 600; }
.user-cell .real-name { font-size: 12px; color: #64748b; }

.contact-cell {
  display: flex;
  flex-direction: column;
}

.contact-cell .phone-sub { font-size: 12px; color: #64748b; }

.role-tag {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.role-admin { background: #fef3c7; color: #d97706; }
.role-user { background: #f1f5f9; color: #475569; }

.status-label {
  margin-left: 8px;
  font-size: 12px;
}

.status-active { color: #16a34a; }
.status-disabled { color: #dc2626; }

/* Switch Toggle Component */
.switch {
  position: relative;
  display: inline-block;
  width: 36px;
  height: 20px;
  vertical-align: middle;
}

.switch input { opacity: 0; width: 0; height: 0; }

.slider {
  position: absolute;
  cursor: pointer;
  inset: 0;
  background-color: #cbd5e1;
  transition: .2s;
  border-radius: 20px;
}

.slider:before {
  position: absolute;
  content: "";
  height: 14px;
  width: 14px;
  left: 3px;
  bottom: 3px;
  background-color: white;
  transition: .2s;
  border-radius: 50%;
}

input:checked + .slider { background-color: #16a34a; }
input:checked + .slider:before { transform: translateX(16px); }

.action-btns {
  display: flex;
  gap: 10px;
}

.action-btn {
  background: none;
  border: none;
  font-size: 13px;
  cursor: pointer;
  padding: 0;
}

.text-blue { color: #0284c7; }
.text-red { color: #ef4444; }

.pagination-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 20px;
  background: #f8fafc;
  color: #64748b;
  font-size: 13px;
}

.pagination-btns {
  display: flex;
  gap: 8px;
}

.pagination-btns button {
  padding: 6px 12px;
  border: 1px solid #cbd5e1;
  background: #fff;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
}

.pagination-btns button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  width: 100%;
  max-width: 440px;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1);
}

.modal-card h3 {
  margin: 0 0 12px 0;
  font-size: 18px;
  color: #0f172a;
}

.modal-tip {
  font-size: 13px;
  color: #64748b;
  margin-bottom: 18px;
}

.modal-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 16px;
}

.modal-field label {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.modal-field input {
  padding: 10px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 14px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 20px;
}

.cancel-btn {
  padding: 8px 16px;
  background: #f1f5f9;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}

.confirm-btn {
  padding: 8px 16px;
  background: #0284c7;
  color: #fff;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}

.role-hint {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.4;
}

.text-teal {
  color: #0d9488 !important;
  font-weight: 600;
}
.text-teal:hover {
  color: #0f766e !important;
}

.text-orange {
  color: #ea580c !important;
  font-weight: 600;
}
.text-orange:hover {
  color: #c2410c !important;
}

.badge-pending {
  background-color: #fef3c7 !important;
  color: #d97706 !important;
  border: 1px solid #fcd34d !important;
}
</style>

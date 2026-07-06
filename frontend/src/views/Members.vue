<template>
  <div>
    <div class="page-head">
      <div>
        <span>MEMBER MANAGEMENT</span>
        <h1>成员权限</h1>
        <p>管理团队成员和权限分配</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          添加成员
        </button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>成员列表</h3>
          <p>所有团队成员</p>
        </div>
        <div class="page-actions">
          <input v-model="searchKeyword" placeholder="搜索成员..." class="search-input" @keyup.enter="loadUsers" />
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>用户名</th>
              <th>姓名</th>
              <th>邮箱</th>
              <th>手机</th>
              <th>角色</th>
              <th>状态</th>
              <th>最后登录</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in users" :key="user.id">
              <td><b>{{ user.username }}</b></td>
              <td>{{ user.realName || '-' }}</td>
              <td>{{ user.email || '-' }}</td>
              <td>{{ user.phone || '-' }}</td>
              <td><span class="badge neutral">{{ getRoleLabel(user.role) }}</span></td>
              <td><span :class="['badge', user.status?.toLowerCase() === 'active' ? 'success' : 'neutral']">{{ user.status?.toLowerCase() === 'active' ? '正常' : '停用' }}</span></td>
              <td>{{ formatDate(user.lastLoginAt) }}</td>
              <td class="row-actions">
                <button @click="openEditDialog(user)" title="编辑">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="handleDelete(user)" title="删除">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M3 6h18"></path><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                  </svg>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && users.length === 0" class="empty">暂无成员</div>
    </section>

    <div v-if="showDialog" class="dialog-overlay" @click.self="showDialog = false">
      <div class="dialog">
        <h3>{{ editingUser ? '编辑成员' : '添加成员' }}</h3>
        <div v-if="!editingUser" class="dialog-field">
          <label>用户名 *</label>
          <input v-model="form.username" placeholder="请输入用户名" />
        </div>
        <div v-if="!editingUser" class="dialog-field">
          <label>密码 *</label>
          <input type="password" v-model="form.password" placeholder="请输入密码" />
        </div>
        <div class="dialog-field">
          <label>姓名</label>
          <input v-model="form.realName" placeholder="请输入姓名" />
        </div>
        <div class="dialog-field">
          <label>邮箱</label>
          <input v-model="form.email" placeholder="请输入邮箱" />
        </div>
        <div class="dialog-field">
          <label>手机</label>
          <input v-model="form.phone" placeholder="请输入手机号" />
        </div>
        <div class="dialog-field">
          <label>角色 *</label>
          <select v-model="form.role" class="filter-select" style="width:100%">
            <option value="TENANT_MEMBER">普通成员</option>
            <option value="TENANT_ADMIN">租户管理员</option>
          </select>
        </div>
        <div v-if="editingUser" class="dialog-field">
          <label>状态</label>
          <select v-model="form.status" class="filter-select" style="width:100%">
            <option value="ACTIVE">正常</option>
            <option value="INACTIVE">停用</option>
          </select>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getUsers, createUser, updateUser, deleteUser, roleLabels, type User, type UserCreateRequest, type UserUpdateRequest } from '@/api/user'

const users = ref<User[]>([])
const loading = ref(true)
const searchKeyword = ref('')
const showDialog = ref(false)
const editingUser = ref<User | null>(null)
const saving = ref(false)

const form = ref<UserCreateRequest & UserUpdateRequest>({
  username: '', password: '', realName: '', email: '', phone: '', role: 'TENANT_MEMBER', status: 'ACTIVE'
})

onMounted(async () => {
  await loadUsers()
})

async function loadUsers() {
  loading.value = true
  try {
    const result = await getUsers({ pageNo: 1, pageSize: 50, keyword: searchKeyword.value || undefined })
    users.value = result.records
  } catch {
    users.value = []
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingUser.value = null
  form.value = { username: '', password: '', realName: '', email: '', phone: '', role: 'TENANT_MEMBER', status: 'ACTIVE' }
  showDialog.value = true
}

function openEditDialog(user: User) {
  editingUser.value = user
  form.value = {
    username: user.username,
    password: '',
    realName: user.realName || '',
    email: user.email || '',
    phone: user.phone || '',
    role: normalizeRole(user.role),
    status: normalizeStatus(user.status)
  }
  showDialog.value = true
}

async function handleSave() {
  if (!editingUser.value && (!form.value.username || !form.value.password)) return
  saving.value = true
  try {
    if (editingUser.value) {
      const updateData: UserUpdateRequest = {
        email: form.value.email, phone: form.value.phone,
        realName: form.value.realName, role: form.value.role, status: form.value.status
      }
      await updateUser(editingUser.value.id, updateData)
    } else {
      await createUser(form.value)
    }
    showDialog.value = false
    await loadUsers()
  } catch (error: unknown) {
    const err = error as { response?: { data?: { message?: string } }, message?: string }
    const message = err.response?.data?.message || err.message || '保存失败'
    alert(message)
    console.error('保存失败:', message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(user: User) {
  if (confirm(`确定要删除成员「${user.username}」吗？`)) {
    try {
      await deleteUser(user.id)
      await loadUsers()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }
}

function formatDate(date: string | null | undefined) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

function getRoleLabel(role: string) {
  return roleLabels[role] || role
}

function normalizeRole(role: string): 'TENANT_ADMIN' | 'TENANT_MEMBER' {
  return role === 'TENANT_ADMIN' ? 'TENANT_ADMIN' : 'TENANT_MEMBER'
}

function normalizeStatus(status: string): 'ACTIVE' | 'DISABLED' | 'INACTIVE' {
  if (status === 'DISABLED' || status === 'INACTIVE') return status
  return 'ACTIVE'
}

</script>

<style scoped>
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 200px; }
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 440px; max-width: 90vw; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field select { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field select:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>

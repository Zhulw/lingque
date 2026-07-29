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

    <MemberTable
      v-model:keyword="searchKeyword"
      :users="users"
      :loading="loading"
      @search="loadUsers"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <MemberDialog
      v-model="showDialog"
      :editing="!!editingUser"
      :saving="saving"
      :form="form"
      @submit="handleSave"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { User } from '@/api/user'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import MemberDialog from './components/MemberDialog.vue'
import MemberTable from './components/MemberTable.vue'
import { useMembersPage } from './composables/useMembersPage'
import type { MemberForm } from './utils'

const showDialog = ref(false)
const {
  users,
  loading,
  searchKeyword,
  editingUser,
  saving,
  errorMessage,
  form,
  loadUsers,
  prepareCreate,
  prepareEdit,
  saveUser,
  removeUser
} = useMembersPage()

onMounted(loadUsers)

function openCreateDialog() {
  prepareCreate()
  showDialog.value = true
}

function openEditDialog(user: User) {
  prepareEdit(user)
  showDialog.value = true
}

async function handleSave(payload: MemberForm) {
  const saved = await saveUser(payload)
  if (saved) {
    showDialog.value = false
    notifySuccess(editingUser.value ? '成员信息已更新' : '成员已添加')
    return
  }

  if (errorMessage.value) {
    notifyError(errorMessage.value, '保存成员失败')
  }
}

async function handleDelete(user: User) {
  const confirmed = await confirmAction(`确定要删除成员「${user.username}」吗？`, {
    title: '删除成员',
    confirmButtonText: '删除',
    tone: 'error'
  })
  if (!confirmed) return

  if (await removeUser(user)) {
    notifySuccess('成员已删除')
  }
}
</script>

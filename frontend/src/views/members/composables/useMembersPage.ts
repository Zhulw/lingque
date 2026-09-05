import { ref } from 'vue'
import {
  createUser,
  deleteUser,
  getUsers,
  updateUser,
  type User,
  type UserUpdateRequest
} from '@/api/user'
import { createDefaultMemberForm, userToForm, type MemberForm } from '../utils'
import { notifyError } from '@/utils/feedback'

export function useMembersPage() {
  const users = ref<User[]>([])
  const loading = ref(true)
  const searchKeyword = ref('')
  const editingUser = ref<User | null>(null)
  const saving = ref(false)
  const errorMessage = ref('')
  const form = ref<MemberForm>(createDefaultMemberForm())
  const lastCreatedUser = ref<User | null>(null)

  async function loadUsers() {
    loading.value = true

    try {
      const result = await getUsers({
        pageNo: 1,
        pageSize: 50,
        keyword: searchKeyword.value || undefined
      })
      users.value = result.records || []
    } catch (error: unknown) {
      users.value = []
      notifyError(error, '成员列表加载失败')
    } finally {
      loading.value = false
    }
  }

  function prepareCreate() {
    editingUser.value = null
    form.value = createDefaultMemberForm()
    lastCreatedUser.value = null
  }

  function prepareEdit(user: User) {
    editingUser.value = user
    form.value = userToForm(user)
    lastCreatedUser.value = null
  }

  async function saveUser(payload: MemberForm): Promise<boolean> {
    errorMessage.value = ''

    if (!editingUser.value && (!payload.username || !payload.password)) {
      errorMessage.value = '请填写用户名与密码'
      return false
    }

    saving.value = true

    try {
      if (editingUser.value) {
        const updateData: UserUpdateRequest = {
          email: payload.email || undefined,
          phone: payload.phone || undefined,
          realName: payload.realName || undefined,
          role: payload.role,
          status: payload.status
        }
        await updateUser(editingUser.value.id, updateData)
      } else {
        const created = await createUser({
          tenantId: payload.tenantId,
          username: payload.username.trim(),
          password: payload.password.trim(),
          email: payload.email ? payload.email.trim() : undefined,
          phone: payload.phone ? payload.phone.trim() : undefined,
          realName: payload.realName ? payload.realName.trim() : undefined,
          role: payload.role
        })
        lastCreatedUser.value = created
      }

      await loadUsers()
      return true
    } catch (error: unknown) {
      const err = error as { response?: { data?: { message?: string } }, message?: string }
      errorMessage.value = err.response?.data?.message || err.message || '保存失败'
      console.error('保存失败:', errorMessage.value)
      return false
    } finally {
      saving.value = false
    }
  }

  async function removeUser(user: User) {
    try {
      await deleteUser(user.id)
      await loadUsers()
      return true
    } catch (error: unknown) {
      notifyError(error, '删除成员失败')
      return false
    }
  }

  return {
    users,
    loading,
    searchKeyword,
    editingUser,
    saving,
    errorMessage,
    form,
    lastCreatedUser,
    loadUsers,
    prepareCreate,
    prepareEdit,
    saveUser,
    removeUser
  }
}

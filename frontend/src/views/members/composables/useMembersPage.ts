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

  async function loadUsers() {
    loading.value = true

    try {
      const result = await getUsers({
        pageNo: 1,
        pageSize: 50,
        keyword: searchKeyword.value || undefined
      })
      users.value = result.records
    } catch {
      users.value = []
    } finally {
      loading.value = false
    }
  }

  function prepareCreate() {
    editingUser.value = null
    form.value = createDefaultMemberForm()
  }

  function prepareEdit(user: User) {
    editingUser.value = user
    form.value = userToForm(user)
  }

  async function saveUser(payload: MemberForm) {
    errorMessage.value = ''

    if (!editingUser.value && (!payload.username || !payload.password)) {
      return false
    }

    saving.value = true

    try {
      if (editingUser.value) {
        const updateData: UserUpdateRequest = {
          email: payload.email,
          phone: payload.phone,
          realName: payload.realName,
          role: payload.role,
          status: payload.status
        }
        await updateUser(editingUser.value.id, updateData)
      } else {
        await createUser(payload)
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
    loadUsers,
    prepareCreate,
    prepareEdit,
    saveUser,
    removeUser
  }
}

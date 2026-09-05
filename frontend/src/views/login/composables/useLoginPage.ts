import { ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import type { LoginRequest, UserInfo } from '@/api/auth'

const SAVED_USERNAME_KEY = 'lingque_saved_username'

export function useLoginPage() {
  const authStore = useAuthStore()

  const form = ref<LoginRequest>({
    username: localStorage.getItem(SAVED_USERNAME_KEY) || '',
    password: ''
  })

  const loading = ref(false)
  const errorMsg = ref('')
  const remember = ref(false)
  const showToast = ref(false)

  async function login(): Promise<UserInfo | null> {
    if (!form.value.username || !form.value.password) {
      errorMsg.value = '请输入账号和密码'
      return null
    }

    loading.value = true
    errorMsg.value = ''

    try {
      const response = await authStore.login({
        username: form.value.username,
        password: form.value.password,
        captchaVerifyParam: form.value.captchaVerifyParam
      })

      if (remember.value) {
        localStorage.setItem(
          SAVED_USERNAME_KEY,
          form.value.username
        )
      } else {
        localStorage.removeItem(SAVED_USERNAME_KEY)
      }

      showToast.value = true
      return response.user
    } catch (error: unknown) {
      errorMsg.value =
        error instanceof Error
          ? error.message
          : '登录失败，请检查账号密码'

      return null
    } finally {
      loading.value = false
    }
  }

  return {
    form,
    loading,
    errorMsg,
    remember,
    showToast,
    login
  }
}
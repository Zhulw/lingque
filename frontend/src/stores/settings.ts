import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { listAiProviders, type AiProviderConfig } from '@/api/ai-providers'
import { getNotificationSettings, type NotificationSettingResponse } from '@/api/notifications'
import { useAuthStore } from './auth'

function preferenceKey(userId?: string | number) {
  return `lingque_preferred_provider_${userId || 'anonymous'}`
}

export const useSettingsStore = defineStore('settings', () => {
  const authStore = useAuthStore()
  const providers = ref<AiProviderConfig[]>([])
  const notificationSettings = ref<NotificationSettingResponse | null>(null)
  const preferredProvider = ref('')
  const loading = ref(false)
  const loaded = ref(false)
  const errorMessage = ref('')

  const availableProviders = computed(() => providers.value.filter(
    (provider) => provider.enabled && provider.apiKeyStatus === 'configured'
  ))

  const defaultProvider = computed(() => {
    const preferred = availableProviders.value.find(
      (provider) => provider.code === preferredProvider.value
    )
    return preferred?.code || availableProviders.value[0]?.code || ''
  })

  const effectiveNotificationEmail = computed(() => {
    return notificationSettings.value?.recipientEmail || authStore.user?.email || ''
  })

  function restorePreferredProvider() {
    preferredProvider.value = localStorage.getItem(preferenceKey(authStore.user?.id)) || ''
  }

  function setPreferredProvider(code: string) {
    if (code && !availableProviders.value.some((provider) => provider.code === code)) return
    preferredProvider.value = code
    const key = preferenceKey(authStore.user?.id)
    if (code) localStorage.setItem(key, code)
    else localStorage.removeItem(key)
  }

  function setProviders(value: AiProviderConfig[]) {
    providers.value = value || []
    if (preferredProvider.value && !availableProviders.value.some(
      (provider) => provider.code === preferredProvider.value
    )) {
      setPreferredProvider(availableProviders.value[0]?.code || '')
    }
  }

  function setNotificationSettings(value: NotificationSettingResponse | null) {
    notificationSettings.value = value
  }

  async function load(force = false) {
    if (loading.value || (loaded.value && !force)) return
    loading.value = true
    errorMessage.value = ''
    restorePreferredProvider()

    try {
      const requests: Promise<unknown>[] = [listAiProviders()]
      if (authStore.isTenantAdmin || authStore.isTenantMember) requests.push(getNotificationSettings())
      const results = await Promise.allSettled(requests)

      const providerResult = results[0]
      if (providerResult?.status === 'fulfilled') {
        setProviders(providerResult.value as AiProviderConfig[])
      } else {
        errorMessage.value = '模型配置加载失败'
      }

      const notificationResult = results[1]
      if (notificationResult?.status === 'fulfilled') {
        setNotificationSettings(notificationResult.value as NotificationSettingResponse)
      }
      loaded.value = true
    } finally {
      loading.value = false
    }
  }

  function reset() {
    providers.value = []
    notificationSettings.value = null
    preferredProvider.value = ''
    loaded.value = false
    errorMessage.value = ''
  }

  return {
    providers,
    notificationSettings,
    preferredProvider,
    loading,
    loaded,
    errorMessage,
    availableProviders,
    defaultProvider,
    effectiveNotificationEmail,
    load,
    reset,
    setProviders,
    setNotificationSettings,
    setPreferredProvider
  }
})

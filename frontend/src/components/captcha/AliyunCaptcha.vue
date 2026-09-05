<template>
  <div class="captcha-shell">
    <div class="captcha-header">
      <span>{{ statusText }}</span>
      <button
        class="refresh-btn"
        type="button"
        :disabled="loading"
        title="重新加载安全验证"
        @click="reset"
      >
        <svg viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none">
          <path d="M23 4v6h-6M1 20v-6h6"></path>
          <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
        </svg>
      </button>
    </div>

    <div :id="elementId" class="aliyun-captcha-host"></div>
    <button :id="buttonId" class="captcha-trigger" type="button" tabindex="-1" aria-hidden="true"></button>

    <div v-if="loading" class="captcha-loading">正在加载安全验证...</div>
    <div v-if="errorMessage" class="captcha-error">{{ errorMessage }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { getCaptchaConfig, type CaptchaPublicConfig } from '@/api/auth'

interface AliyunCaptchaInstance {
  hide?: () => void
}

interface AliyunCaptchaError {
  code?: string | number
  msg?: string
}

interface AliyunCaptchaOptions {
  SceneId: string
  mode: 'popup' | 'embed'
  element: string
  button: string
  success: (captchaVerifyParam: string) => void
  fail?: (result: unknown) => void
  getInstance: (instance: AliyunCaptchaInstance) => void
  onError?: (errorInfo: AliyunCaptchaError) => void
  slideStyle?: { width: number; height: number }
  language?: string
  delayBeforeSuccess?: boolean
}

declare global {
  interface Window {
    AliyunCaptchaConfig?: {
      region: string
      prefix: string
    }
    initAliyunCaptcha?: (options: AliyunCaptchaOptions) => void
  }
}

const emit = defineEmits<{
  (event: 'success', captchaVerifyParam: string): void
  (event: 'fail'): void
}>()

const SCRIPT_ID = 'aliyun-captcha-v3-script'
const SCRIPT_SRC = 'https://o.alicdn.com/captcha-frontend/aliyunCaptcha/AliyunCaptcha.js'
let scriptPromise: Promise<void> | null = null
let componentSequence = 0

const componentId = ++componentSequence
const elementId = `aliyun-captcha-element-${componentId}`
const buttonId = `aliyun-captcha-button-${componentId}`
const loading = ref(true)
const verified = ref(false)
const errorMessage = ref('')
const publicConfig = ref<CaptchaPublicConfig | null>(null)
let captchaInstance: AliyunCaptchaInstance | null = null
let initGeneration = 0

const statusText = computed(() => {
  if (verified.value) return '安全验证已完成'
  if (errorMessage.value) return '安全验证加载失败'
  return '请完成阿里云安全验证'
})

function loadAliyunScript(config: CaptchaPublicConfig) {
  window.AliyunCaptchaConfig = {
    region: config.region,
    prefix: config.prefix
  }

  if (window.initAliyunCaptcha) {
    return Promise.resolve()
  }
  if (scriptPromise) {
    return scriptPromise
  }

  scriptPromise = new Promise<void>((resolve, reject) => {
    const existing = document.getElementById(SCRIPT_ID) as HTMLScriptElement | null
    const script = existing || document.createElement('script')

    const handleLoad = () => {
      if (window.initAliyunCaptcha) {
        resolve()
      } else {
        scriptPromise = null
        reject(new Error('阿里云验证码脚本未正确初始化'))
      }
    }
    const handleError = () => {
      script.remove()
      scriptPromise = null
      reject(new Error('阿里云验证码脚本加载失败'))
    }

    script.addEventListener('load', handleLoad, { once: true })
    script.addEventListener('error', handleError, { once: true })
    if (!existing) {
      script.id = SCRIPT_ID
      script.src = SCRIPT_SRC
      script.async = true
      document.head.appendChild(script)
    }
  })

  return scriptPromise
}

async function initialize() {
  const generation = ++initGeneration
  loading.value = true
  verified.value = false
  errorMessage.value = ''

  try {
    const config = publicConfig.value || await getCaptchaConfig()
    publicConfig.value = config
    if (!config.enabled || config.provider !== 'aliyun') {
      throw new Error('安全验证服务尚未启用')
    }
    if (!config.prefix || !config.sceneId) {
      throw new Error('安全验证公开配置不完整')
    }

    await loadAliyunScript(config)
    await nextTick()
    if (generation !== initGeneration || !window.initAliyunCaptcha) return

    const host = document.getElementById(elementId)
    if (host) host.replaceChildren()

    window.initAliyunCaptcha({
      SceneId: config.sceneId,
      mode: 'embed',
      element: `#${elementId}`,
      button: `#${buttonId}`,
      success: (captchaVerifyParam: string) => {
        if (generation !== initGeneration) return
        verified.value = true
        errorMessage.value = ''
        emit('success', captchaVerifyParam)
      },
      fail: () => {
        if (generation !== initGeneration) return
        verified.value = false
        emit('fail')
      },
      getInstance: (instance: AliyunCaptchaInstance) => {
        if (generation !== initGeneration) {
          instance.hide?.()
          return
        }
        captchaInstance = instance
        loading.value = false
      },
      onError: (errorInfo: AliyunCaptchaError) => {
        if (generation !== initGeneration) return
        loading.value = false
        verified.value = false
        errorMessage.value = errorInfo.msg || '安全验证加载失败，请刷新重试'
        emit('fail')
      },
      slideStyle: {
        width: 320,
        height: 40
      },
      language: 'cn',
      delayBeforeSuccess: false
    })
  } catch (error) {
    if (generation !== initGeneration) return
    loading.value = false
    verified.value = false
    errorMessage.value = error instanceof Error ? error.message : '安全验证加载失败，请刷新重试'
    emit('fail')
  }
}

async function reset() {
  ++initGeneration
  captchaInstance?.hide?.()
  captchaInstance = null
  verified.value = false
  emit('fail')
  await nextTick()
  await initialize()
}

onMounted(initialize)

onBeforeUnmount(() => {
  ++initGeneration
  captchaInstance?.hide?.()
  captchaInstance = null
})

defineExpose({ reset })
</script>

<style scoped>
.captcha-shell {
  width: 100%;
  min-height: 76px;
  padding: 12px 14px;
  border: 1px solid #e2e8e5;
  border-radius: 12px;
  background: #fff;
}

.captcha-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 22px;
  margin-bottom: 8px;
  color: #5c4d3c;
  font-size: 12px;
  font-weight: 700;
}

.refresh-btn {
  display: grid;
  place-items: center;
  width: 26px;
  height: 26px;
  padding: 0;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #78908a;
  cursor: pointer;
}

.refresh-btn:hover:not(:disabled) {
  background: #f6f4ec;
  color: #c28e20;
}

.refresh-btn:disabled {
  cursor: wait;
  opacity: 0.5;
}

.aliyun-captcha-host {
  min-height: 40px;
}

.captcha-trigger {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  border: 0;
  clip: rect(0 0 0 0);
}

.captcha-loading,
.captcha-error {
  padding: 9px 10px;
  border-radius: 8px;
  font-size: 12px;
  line-height: 1.5;
}

.captcha-loading {
  background: #f6f4ec;
  color: #5c4d3c;
}

.captcha-error {
  background: #fef2f2;
  color: #dc2626;
}

@media (max-width: 420px) {
  .captcha-shell {
    padding-inline: 8px;
  }
}
</style>

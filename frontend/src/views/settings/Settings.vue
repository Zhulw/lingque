<template>
  <div class="settings-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-glow"></div>
      <div class="page-title-area">
        <div class="page-title-icon">⚙️</div>
        <div>
          <h1>个人设置</h1>
          <p>配置你自己的 AI 模型、邮箱通知与运行参数；所有配置仅对当前账号生效</p>
        </div>
      </div>
      <div class="header-stats">
        <div class="header-stat">
          <strong>{{ enabledCount }}</strong>
          <span>已启用引擎</span>
        </div>
        <div class="header-stat">
          <strong>{{ providers.length }}</strong>
          <span>可用引擎</span>
        </div>
        <div class="header-stat">
          <strong>{{ configuredKeyCount }}</strong>
          <span>已配置 Key</span>
        </div>
      </div>
    </div>

    <!-- Tab 导航 -->
    <div class="settings-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        :class="['tab-btn', { active: activeTab === tab.key }]"
        @click="switchTab(tab.key)"
      >
        <span class="tab-icon">{{ tab.icon }}</span>
        <span>{{ tab.label }}</span>
      </button>
    </div>

    <div class="settings-content">
      <!-- ===== AI 引擎配置 ===== -->
      <template v-if="activeTab === 'ai-engines'">
        <div class="section-head">
          <div>
            <h2>AI 引擎配置</h2>
            <p>配置各 AI 服务商的 API Key、模型与调用参数，配置后可测试连通性</p>
          </div>
        </div>
        <div class="engine-list">
          <div
            v-for="provider in providers"
            :key="provider.code"
            class="engine-card"
            :class="{ disabled: !provider.enabled }"
          >
            <div class="engine-header">
              <span class="engine-icon">{{ provider.icon }}</span>
              <div class="engine-info">
                <div class="engine-name-row">
                  <h3>{{ provider.name }}</h3>
                  <span class="model-tag" v-if="provider.model">{{ provider.model }}</span>
                  <span v-if="settingsStore.defaultProvider === provider.code" class="default-tag">我的默认</span>
                </div>
                <div class="engine-status-row">
                  <span
                    v-if="provider.apiKeyStatus === 'configured'"
                    class="status-badge key-ready"
                  >
                    已配置 Key
                  </span>
                  <span
                    v-else
                    class="status-badge key-missing"
                  >
                    未配置 Key
                  </span>
                  <span
                    class="status-badge"
                    :class="provider.enabled ? 'enabled' : 'disabled'"
                  >
                    {{ provider.enabled ? '已启用' : '已停用' }}
                  </span>
                </div>
                <div class="engine-meta">
                  <span>每日限额 {{ provider.dailyLimit ?? '不限制' }}</span>
                  <span>并发 {{ provider.concurrencyLimit ?? 1 }}</span>
                  <span>超时 {{ provider.timeoutSeconds ?? 60 }}s</span>
                  <span>重试 {{ provider.maxRetries ?? 2 }} 次</span>
                </div>
              </div>
              <div class="engine-actions">
                <button
                  class="default-provider-btn"
                  type="button"
                  :disabled="!provider.enabled || provider.apiKeyStatus !== 'configured'"
                  @click="settingsStore.setPreferredProvider(provider.code)"
                >
                  {{ settingsStore.defaultProvider === provider.code ? '默认模型' : '设为默认' }}
                </button>
                <button
                  class="enable-toggle"
                  :class="{ on: provider.enabled }"
                  :disabled="togglingCode === provider.code"
                  @click="toggleProviderEnabled(provider)"
                >
                  <span class="toggle-dot"></span>
                  {{ provider.enabled ? '已启用' : '已停用' }}
                </button>
                <button
                  class="config-btn"
                  :class="{ active: editingCode === provider.code }"
                  @click="toggleConfig(provider.code)"
                >
                  {{ editingCode === provider.code ? '收起配置' : '配置' }}
                </button>
              </div>
            </div>

            <div v-if="editingCode === provider.code" class="engine-config">
              <div class="config-grid">
                <div class="config-row">
                  <label>API Key</label>
                  <div class="input-group">
                    <input
                      type="password"
                      v-model="getFormItem(provider.code).apiKey"
                      :placeholder="provider.apiKeyStatus === 'configured' ? '已配置 (输入以更新 API Key)' : '输入 API Key'"
                    />
                    <span v-if="provider.apiKeyStatus === 'configured'" class="configured-hint">
                      已配置
                    </span>
                  </div>
                </div>
                <div class="config-row">
                  <label>Base URL</label>
                  <input
                    type="text"
                    v-model="getFormItem(provider.code).baseUrl"
                    placeholder="https://api.example.com"
                  />
                </div>
                <div class="config-row">
                  <label>模型</label>
                  <input
                    type="text"
                    v-model="getFormItem(provider.code).model"
                    placeholder="例如: deepseek-chat"
                  />
                </div>
                <div class="config-row">
                  <label>超时时间(秒)</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).timeoutSeconds"
                    min="10"
                    max="300"
                  />
                </div>
                <div class="config-row">
                  <label>重试次数</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).maxRetries"
                    min="0"
                    max="5"
                  />
                </div>
                <div class="config-row">
                  <label>每日限额(次)</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).dailyLimit"
                    min="0"
                    placeholder="0 表示不限制"
                  />
                </div>
                <div class="config-row">
                  <label>并发限制</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).concurrencyLimit"
                    min="1"
                    max="50"
                  />
                </div>
                <div class="config-row">
                  <label>启用引擎</label>
                  <button
                    class="enable-toggle config-enable"
                    :class="{ on: getFormItem(provider.code).enabled }"
                    @click="getFormItem(provider.code).enabled = !getFormItem(provider.code).enabled"
                  >
                    <span class="toggle-dot"></span>
                    {{ getFormItem(provider.code).enabled ? '启用' : '停用' }}
                  </button>
                </div>
              </div>
              <div class="config-actions">
                <button
                  class="test-btn"
                  :disabled="testingCode === provider.code"
                  @click="testProvider(provider.code)"
                >
                  <span v-if="testingCode === provider.code" class="spinner"></span>
                  {{ testingCode === provider.code ? '测试中...' : '测试连通性' }}
                </button>
                <button
                  class="save-btn"
                  :disabled="savingCode === provider.code"
                  @click="saveProvider(provider.code)"
                >
                  <span v-if="savingCode === provider.code" class="spinner light"></span>
                  {{ savingCode === provider.code ? '保存中...' : '保存配置' }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- ===== 通知设置 ===== -->
      <template v-else-if="activeTab === 'notifications'">
        <div class="section-head">
          <div>
            <h2>通知设置</h2>
            <p>配置预警触发条件与推送渠道，品牌可见度异常时第一时间获知</p>
          </div>
          <button
            class="save-btn"
            :disabled="savingNotifications"
            @click="saveNotificationSettings"
          >
            <span v-if="savingNotifications" class="spinner light"></span>
            {{ savingNotifications ? '保存中...' : '保存设置' }}
          </button>
        </div>

        <div class="settings-group">
          <div class="group-title">
            <span class="group-icon">🔔</span>
            通知触发
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>可见度变化通知</h3>
              <p>当品牌可见度发生变化时接收通知</p>
            </div>
            <button
              :class="['toggle', { on: notificationSettings.visibilityChange }]"
              @click="notificationSettings.visibilityChange = !notificationSettings.visibilityChange"
            >
              <span class="toggle-dot"></span>
              {{ notificationSettings.visibilityChange ? '开启' : '关闭' }}
            </button>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>竞品替代预警</h3>
              <p>当品牌被竞品替代时接收通知</p>
            </div>
            <button
              :class="['toggle', { on: notificationSettings.competitorReplace }]"
              @click="notificationSettings.competitorReplace = !notificationSettings.competitorReplace"
            >
              <span class="toggle-dot"></span>
              {{ notificationSettings.competitorReplace ? '开启' : '关闭' }}
            </button>
          </div>
        </div>

        <div class="settings-group">
          <div class="group-title">
            <span class="group-icon">📨</span>
            告警推送
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>告警阈值(%)</h3>
              <p>当品牌可见度低于此百分比时触发告警通知</p>
            </div>
            <div class="setting-control">
              <input
                type="number"
                v-model.number="notificationSettings.alertThreshold"
                min="0"
                max="100"
                class="number-input"
              />
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>收件邮箱</h3>
              <p>预警邮件与监测报告将同步发送到此邮箱地址</p>
            </div>
            <input
              v-model="notificationSettings.recipientEmail"
              type="email"
              class="text-input"
              placeholder="多个邮箱用英文逗号分隔"
            />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>Webhook 地址</h3>
              <p>触发告警时推送通知到指定 Webhook（支持钉钉、企微、飞书）</p>
            </div>
            <input
              v-model="notificationSettings.webhookUrl"
              type="url"
              class="text-input"
              placeholder="https://hooks.example.com/..."
            />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>邮件通知</h3>
              <p>预警触发时同步发送邮件到指定邮箱</p>
            </div>
            <button
              :class="['toggle', { on: notificationSettings.emailNotification }]"
              @click="notificationSettings.emailNotification = !notificationSettings.emailNotification"
            >
              <span class="toggle-dot"></span>
              {{ notificationSettings.emailNotification ? '开启' : '关闭' }}
            </button>
          </div>
        </div>

        <div class="settings-group">
          <div class="group-title">
            <span class="group-icon">✉️</span>
            发件人 SMTP 服务器配置
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>SMTP 主机地址</h3>
              <p>如 smtp.qq.com / smtp.163.com / smtp.qiye.aliyun.com</p>
            </div>
            <input
              v-model="notificationSettings.smtpHost"
              type="text"
              class="text-input"
              placeholder="如 smtp.qq.com"
            />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>SMTP 端口号</h3>
              <p>SSL 加密端口推荐 465 或 994；TLS 端口推荐 587 或 25</p>
            </div>
            <input
              v-model.number="notificationSettings.smtpPort"
              type="number"
              class="number-input"
              placeholder="465"
            />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>发件人邮箱账号</h3>
              <p>SMTP 登录账号，例如 2364692332@qq.com</p>
            </div>
            <input
              v-model="notificationSettings.smtpUsername"
              type="text"
              class="text-input"
              placeholder="例如 2364692332@qq.com"
            />
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>授权码或密码</h3>
              <p>QQ/163 邮箱须使用 16 位 POP3/SMTP 授权码，而非登录密码</p>
            </div>
            <input
              v-model="notificationSettings.smtpPassword"
              type="password"
              class="text-input"
              :placeholder="smtpPasswordConfigured ? '已安全保存（留空表示不修改）' : '输入授权码或新密码'"
            />
            <span v-if="smtpPasswordConfigured && !notificationSettings.smtpPassword" class="secret-status">已配置</span>
          </div>
          <div class="setting-item smtp-actions">
            <button
              class="test-btn"
              type="button"
              :disabled="testingMail"
              @click="handleSendTestMail"
            >
              <span v-if="testingMail" class="spinner"></span>
              {{ testingMail ? '发送中...' : '发送测试邮件 📩' }}
            </button>
            <span class="smtp-hint">保存配置后，可先发送测试邮件验证发件通道是否可用</span>
          </div>
        </div>
      </template>

      <!-- ===== 高级设置 ===== -->
      <template v-else>
        <div class="section-head">
          <div>
            <h2>高级设置</h2>
            <p>调整平台运行参数，以下选项会同步到服务器并保留浏览器降级备份</p>
          </div>
          <button
            class="save-btn"
            :disabled="savingAdvanced"
            @click="saveAdvancedSettings"
          >
            <span v-if="savingAdvanced" class="spinner light"></span>
            {{ savingAdvanced ? '保存中...' : '保存高级设置' }}
          </button>
        </div>

        <div class="settings-group">
          <div class="setting-item">
            <div class="setting-info">
              <h3>并发请求限制</h3>
              <p>同时向 AI 引擎发送的最大请求数，过高可能触发服务商限流</p>
            </div>
            <div class="setting-control">
              <input
                type="number"
                v-model.number="advancedSettings.concurrencyLimit"
                min="1"
                max="20"
                class="number-input"
              />
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>可见度下降阈值(%)</h3>
              <p>当品牌可见度低于此阈值时触发告警</p>
            </div>
            <div class="setting-control">
              <input
                type="number"
                v-model.number="advancedSettings.visibilityThreshold"
                min="0"
                max="100"
                class="number-input"
              />
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>竞品替代敏感度</h3>
              <p>竞品排名变化幅度超过此百分比时触发通知</p>
            </div>
            <div class="setting-control">
              <select v-model="advancedSettings.competitorSensitivity" class="select-input">
                <option value="low">低（变化 &gt;20% 通知）</option>
                <option value="medium">中（变化 &gt;10% 通知）</option>
                <option value="high">高（变化 &gt;5% 通知）</option>
              </select>
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>历史数据保留天数</h3>
              <p>超过此天数的监测数据将被自动清理</p>
            </div>
            <div class="setting-control">
              <select v-model.number="advancedSettings.dataRetentionDays" class="select-input">
                <option :value="30">30 天</option>
                <option :value="90">90 天</option>
                <option :value="180">180 天</option>
                <option :value="365">365 天</option>
              </select>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, reactive, onMounted } from 'vue'
import { listAiProviders, testAiProvider, updateAiProvider, type AiProviderConfig, type ProviderUpdateRequest } from '@/api/ai-providers'
import { getNotificationSettings, sendTestMail, updateNotificationSettings, type NotificationSettingUpdateRequest } from '@/api/notifications'
import { getAdvancedSettings, updateAdvancedSettings, type SystemSettingsUpdateRequest } from '@/api/settings'
import { useUnsavedChangesGuard } from '@/composables/useUnsavedChangesGuard'
import { notifyError, notifySuccess } from '@/utils/feedback'
import { useSettingsStore } from '@/stores/settings'

interface ProviderEditForm {
  apiKey?: string
  baseUrl?: string
  model?: string
  timeoutSeconds?: number
  maxRetries?: number
  dailyLimit?: number
  concurrencyLimit?: number
  enabled?: boolean
}

const tabs = [
  { key: 'ai-engines', label: 'AI引擎配置', icon: '🤖' },
  { key: 'notifications', label: '通知设置', icon: '🔔' },
  { key: 'advanced', label: '高级设置', icon: '🚀' }
]

const settingsStore = useSettingsStore()

const activeTab = ref('ai-engines')
const providers = ref<AiProviderConfig[]>([])
const editingCode = ref<string | null>(null)
const editForm = reactive<Record<string, ProviderEditForm>>({})
const testingMail = ref(false)
const savingNotifications = ref(false)
const savingAdvanced = ref(false)
const testingCode = ref<string | null>(null)
const savingCode = ref<string | null>(null)
const togglingCode = ref<string | null>(null)
const smtpPasswordConfigured = ref(false)

const enabledCount = computed(() => providers.value.filter(p => p.enabled).length)
const configuredKeyCount = computed(() => providers.value.filter(p => p.apiKeyStatus === 'configured').length)

function getFormItem(code: string) {
  if (!editForm[code]) {
    const provider = providers.value.find(p => p.code === code)
    editForm[code] = {
      apiKey: '',
      baseUrl: provider?.baseUrl || '',
      model: provider?.model || '',
      timeoutSeconds: provider?.timeoutSeconds || 60,
      maxRetries: provider?.maxRetries ?? 2,
      dailyLimit: provider?.dailyLimit ?? 0,
      concurrencyLimit: provider?.concurrencyLimit ?? 1,
      enabled: provider?.enabled ?? true
    }
  }
  return editForm[code]
}

const notificationSettings = reactive({
  visibilityChange: true,
  competitorReplace: true,
  emailNotification: false,
  recipientEmail: '',
  alertThreshold: 30,
  webhookUrl: '',
  smtpHost: '',
  smtpPort: 465,
  smtpUsername: '',
  smtpPassword: ''
})

const advancedSettings = reactive({
  concurrencyLimit: 5,
  visibilityThreshold: 30,
  competitorSensitivity: 'medium',
  dataRetentionDays: 90
})
const notificationBaseline = ref('')
const advancedBaseline = ref('')

const providerFormDirty = computed(() => {
  if (!editingCode.value) return false
  const provider = providers.value.find((item) => item.code === editingCode.value)
  const form = editForm[editingCode.value]
  if (!provider || !form) return false

  return !!form.apiKey
    || (form.baseUrl || '') !== (provider.baseUrl || '')
    || (form.model || '') !== (provider.model || '')
    || Number(form.timeoutSeconds || 60) !== Number(provider.timeoutSeconds || 60)
    || Number(form.maxRetries ?? 2) !== Number(provider.maxRetries ?? 2)
    || Number(form.dailyLimit || 0) !== Number(provider.dailyLimit || 0)
    || Number(form.concurrencyLimit || 1) !== Number(provider.concurrencyLimit || 1)
    || Boolean(form.enabled) !== Boolean(provider.enabled)
})

const notificationSettingsDirty = computed(() => {
  return !!notificationBaseline.value
    && JSON.stringify(notificationSettings) !== notificationBaseline.value
})

const hasUnsavedChanges = computed(() => {
  return providerFormDirty.value
    || notificationSettingsDirty.value
    || (!!advancedBaseline.value
      && JSON.stringify(advancedSettings) !== advancedBaseline.value)
})

useUnsavedChangesGuard(hasUnsavedChanges)

function switchTab(key: string) {
  activeTab.value = key
}

async function loadProviders() {
  try {
    providers.value = await listAiProviders()
    settingsStore.setProviders(providers.value)
  } catch (error) {
    notifyError(error, 'AI 引擎配置加载失败')
  }
}

async function loadNotificationSettings() {
  try {
    const result = await getNotificationSettings()
    if (result) {
      settingsStore.setNotificationSettings(result)
      notificationSettings.visibilityChange = result.visibilityChange ?? true
      notificationSettings.competitorReplace = result.competitorReplace ?? true
      notificationSettings.emailNotification = result.emailNotification ?? false
      notificationSettings.recipientEmail = result.recipientEmail ?? ''
      notificationSettings.alertThreshold = result.alertThreshold ?? 30
      notificationSettings.webhookUrl = result.webhookUrl ?? ''
      notificationSettings.smtpHost = result.smtpHost ?? ''
      notificationSettings.smtpPort = result.smtpPort ?? 465
      notificationSettings.smtpUsername = result.smtpUsername ?? ''
      notificationSettings.smtpPassword = ''
      smtpPasswordConfigured.value = Boolean(result.smtpPasswordConfigured)
    }
    notificationBaseline.value = JSON.stringify(notificationSettings)
  } catch (error) {
    notifyError(error, '通知设置加载失败')
  }
}

async function saveNotificationSettings() {
  const validationError = validateNotificationSettings()
  if (validationError) {
    notifyError('', validationError)
    return
  }
  savingNotifications.value = true
  try {
    const request: NotificationSettingUpdateRequest = {
      visibilityChange: notificationSettings.visibilityChange,
      competitorReplace: notificationSettings.competitorReplace,
      emailNotification: notificationSettings.emailNotification,
      recipientEmail: notificationSettings.recipientEmail || undefined,
      alertThreshold: notificationSettings.alertThreshold,
      webhookUrl: notificationSettings.webhookUrl || undefined,
      smtpHost: notificationSettings.smtpHost || undefined,
      smtpPort: notificationSettings.smtpPort || undefined,
      smtpUsername: notificationSettings.smtpUsername || undefined,
      smtpPassword: notificationSettings.smtpPassword || undefined
    }
    const result = await updateNotificationSettings(request)
    settingsStore.setNotificationSettings(result)
    if (notificationSettings.smtpPassword) {
      smtpPasswordConfigured.value = Boolean(result.smtpPasswordConfigured)
      notificationSettings.smtpPassword = ''
    }
    notificationBaseline.value = JSON.stringify(notificationSettings)
    notifySuccess('通知设置已保存')
  } catch (error) {
    notifyError(error, '保存通知设置失败，请重试')
  } finally {
    savingNotifications.value = false
  }
}

async function handleSendTestMail() {
  if (!notificationSettings.recipientEmail) {
    notifyError('', '请先输入收件邮箱')
    return
  }
  if (notificationSettingsDirty.value) {
    notifyError('', '请先保存通知与 SMTP 配置，再发送测试邮件')
    return
  }
  testingMail.value = true
  try {
    const res = await sendTestMail(notificationSettings.recipientEmail)
    notifySuccess(res || '测试邮件发送成功！请检查收件箱。')
  } catch (error) {
    notifyError(error, '测试邮件发送失败，请检查发件人账号、端口及授权码')
  } finally {
    testingMail.value = false
  }
}

async function loadAdvancedSettings() {
  try {
    const result = await getAdvancedSettings()
    if (result) {
      advancedSettings.concurrencyLimit = result.concurrencyLimit ?? 5
      advancedSettings.visibilityThreshold = result.visibilityThreshold ?? 30
      advancedSettings.competitorSensitivity = result.competitorSensitivity ?? 'medium'
      advancedSettings.dataRetentionDays = result.dataRetentionDays ?? 90
    }
  } catch (error) {
    notifyError(error, '高级设置加载失败')
  } finally {
    advancedBaseline.value = JSON.stringify(advancedSettings)
  }
}

async function saveAdvancedSettings() {
  const validationError = validateAdvancedSettings()
  if (validationError) {
    notifyError('', validationError)
    return
  }
  savingAdvanced.value = true
  try {
    const request: SystemSettingsUpdateRequest = {
      concurrencyLimit: advancedSettings.concurrencyLimit,
      visibilityThreshold: advancedSettings.visibilityThreshold,
      competitorSensitivity: advancedSettings.competitorSensitivity,
      dataRetentionDays: advancedSettings.dataRetentionDays
    }
    await updateAdvancedSettings(request)
    advancedBaseline.value = JSON.stringify(advancedSettings)
    notifySuccess('高级设置已保存')
  } catch (error) {
    notifyError(error, '保存高级设置失败，请重试')
  } finally {
    savingAdvanced.value = false
  }
}

function toggleConfig(code: string) {
  if (editingCode.value === code) {
    editingCode.value = null
  } else {
    editingCode.value = code
    delete editForm[code]
    getFormItem(code)
  }
}

/** 卡片上的启用/停用快捷开关 */
async function toggleProviderEnabled(provider: AiProviderConfig) {
  if (!provider.enabled && provider.apiKeyStatus !== 'configured') {
    editingCode.value = provider.code
    delete editForm[provider.code]
    getFormItem(provider.code)
    notifyError('', '请先填写并保存 API Key，再启用该模型')
    return
  }
  togglingCode.value = provider.code
  try {
    await updateAiProvider(provider.code, { enabled: !provider.enabled })
    await loadProviders()
    notifySuccess(`${provider.name} 已${provider.enabled ? '停用' : '启用'}`)
  } catch (error) {
    notifyError(error, '切换引擎状态失败')
  } finally {
    togglingCode.value = null
  }
}

async function testProvider(code: string) {
  const form = editForm[code]
  const request: ProviderUpdateRequest = {
    enabled: true,
    baseUrl: form?.baseUrl || undefined,
    model: form?.model || undefined,
    apiKey: form?.apiKey || undefined,
    timeoutSeconds: form?.timeoutSeconds || undefined,
    maxRetries: form?.maxRetries || undefined
  }

  testingCode.value = code
  try {
    const result = await testAiProvider(code, request)
    if (result.available) {
      notifySuccess(result.message || `${code} 连通性测试通过，API Key 真实有效！`)
    } else {
      notifyError('', result.message || `${code} 测试失败，请检查 API Key 配置`)
    }
  } catch (error: any) {
    notifyError(error, `${code} 连通性测试失败`)
  } finally {
    testingCode.value = null
  }
}

async function saveProvider(code: string) {
  const form = editForm[code]
  if (!form) return

  const validationError = validateProviderForm(form)
  if (validationError) {
    notifyError('', validationError)
    return
  }

  const request: ProviderUpdateRequest = {
    enabled: form.enabled,
    baseUrl: form.baseUrl || undefined,
    model: form.model || undefined,
    apiKey: form.apiKey || undefined,
    timeoutSeconds: form.timeoutSeconds || undefined,
    maxRetries: form.maxRetries || undefined,
    dailyLimit: form.dailyLimit,
    concurrencyLimit: form.concurrencyLimit || undefined
  }

  savingCode.value = code
  try {
    await updateAiProvider(code, request)
    editingCode.value = null
    delete editForm[code]
    await loadProviders()
    notifySuccess('AI 引擎配置已保存')
  } catch (error) {
    notifyError(error, 'AI 引擎配置保存失败')
  } finally {
    savingCode.value = null
  }
}

function validateProviderForm(form: ProviderEditForm) {
  if ((form.timeoutSeconds ?? 60) < 10 || (form.timeoutSeconds ?? 60) > 300) {
    return 'AI 引擎超时时间必须在 10–300 秒之间'
  }
  if ((form.maxRetries ?? 2) < 0 || (form.maxRetries ?? 2) > 5) {
    return 'AI 引擎重试次数必须在 0–5 次之间'
  }
  if ((form.dailyLimit ?? 0) < 0) return '每日限额不能小于 0'
  if ((form.concurrencyLimit ?? 1) < 1 || (form.concurrencyLimit ?? 1) > 50) {
    return '单引擎并发限制必须在 1–50 之间'
  }
  return ''
}

function validateNotificationSettings() {
  if (notificationSettings.alertThreshold < 0 || notificationSettings.alertThreshold > 100) {
    return '告警阈值必须在 0–100% 之间'
  }
  if (notificationSettings.smtpPort < 1 || notificationSettings.smtpPort > 65535) {
    return 'SMTP 端口必须在 1–65535 之间'
  }
  if (notificationSettings.emailNotification) {
    if (!notificationSettings.recipientEmail.trim()) return '启用邮件通知前，请填写收件邮箱'
    if (!notificationSettings.smtpHost.trim() || !notificationSettings.smtpUsername.trim()) {
      return '启用邮件通知前，请完整填写 SMTP 服务器和账号'
    }
    if (!smtpPasswordConfigured.value && !notificationSettings.smtpPassword.trim()) {
      return '启用邮件通知前，请填写 SMTP 授权码或密码'
    }
  }
  const emails = notificationSettings.recipientEmail.split(',').map((item) => item.trim()).filter(Boolean)
  if (emails.some((email) => !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email))) {
    return '收件邮箱格式不正确，多个邮箱请用英文逗号分隔'
  }
  if (notificationSettings.webhookUrl) {
    try {
      const url = new URL(notificationSettings.webhookUrl)
      if (!['http:', 'https:'].includes(url.protocol)) return 'Webhook 地址必须使用 HTTP 或 HTTPS'
    } catch {
      return 'Webhook 地址格式不正确'
    }
  }
  return ''
}

function validateAdvancedSettings() {
  if (advancedSettings.concurrencyLimit < 1 || advancedSettings.concurrencyLimit > 20) {
    return '全局并发请求限制必须在 1–20 之间'
  }
  if (advancedSettings.visibilityThreshold < 0 || advancedSettings.visibilityThreshold > 100) {
    return '可见度预警阈值必须在 0–100% 之间'
  }
  if (advancedSettings.dataRetentionDays < 7 || advancedSettings.dataRetentionDays > 730) {
    return '数据保留周期必须在 7–730 天之间'
  }
  return ''
}

onMounted(() => {
  loadProviders()
  loadNotificationSettings()
  loadAdvancedSettings()
})
</script>

<style scoped>
.settings-page {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

/* ===== 页面头部 ===== */
.page-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px;
  margin-bottom: 24px;
  border-radius: 18px;
  background: linear-gradient(120deg, #0f172a 0%, #1e3a8a 60%, #2563eb 100%);
  color: #fff;
  overflow: hidden;
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.25);
}

.header-glow {
  position: absolute;
  top: -60px;
  right: -40px;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.35) 0%, transparent 70%);
  pointer-events: none;
}

.page-title-area {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  z-index: 1;
}

.page-title-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border-radius: 14px;
  font-size: 26px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.18);
  flex-shrink: 0;
}

.page-title-area h1 {
  font-size: 24px;
  font-weight: 800;
  margin: 0 0 4px;
}

.page-title-area p {
  margin: 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.75);
}

.header-stats {
  position: relative;
  display: flex;
  gap: 28px;
  z-index: 1;
}

.header-stat {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.header-stat strong {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.1;
  color: #7dd3fc;
}

.header-stat span {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
}

/* ===== Tab 导航 ===== */
.settings-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  padding: 6px;
  background: #f1f5f9;
  border-radius: 14px;
  border: 1px solid #eef0f4;
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  justify-content: center;
  padding: 11px 16px;
  border: none;
  border-radius: 10px;
  background: transparent;
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s;
}

.tab-btn:hover {
  color: #2563eb;
}

.tab-btn.active {
  background: #fff;
  color: #2563eb;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.15);
}

.tab-icon {
  font-size: 16px;
}

/* ===== 内容区 ===== */
.settings-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.section-head h2 {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  margin: 0 0 4px;
}

.section-head p {
  margin: 0;
  font-size: 13px;
  color: #94a3b8;
}

/* ===== AI 引擎卡片 ===== */
.engine-list {
  display: grid;
  gap: 16px;
}

.engine-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
  transition: box-shadow 0.2s, border-color 0.2s;
}

.engine-card:hover {
  box-shadow: 0 6px 20px rgba(15, 23, 42, 0.08);
  border-color: #c7d2fe;
}

.engine-card.disabled {
  opacity: 0.72;
}

.engine-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 22px;
}

.engine-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  font-size: 24px;
  background: #f1f5f9;
  flex-shrink: 0;
}

.engine-info {
  flex: 1;
  min-width: 0;
}

.engine-name-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}

.engine-name-row h3 {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  margin: 0;
}

.model-tag {
  padding: 2px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  color: #1d4ed8;
  background: #dbeafe;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.engine-status-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.status-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
}

.status-badge.key-ready {
  background: #ecfdf5;
  color: #059669;
}

.status-badge.key-missing {
  background: #fff7ed;
  color: #ea580c;
}

.status-badge.enabled {
  background: #eff6ff;
  color: #2563eb;
}

.status-badge.disabled {
  background: #f3f4f6;
  color: #6b7280;
}

.engine-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 18px;
  font-size: 12px;
  color: #94a3b8;
}

.engine-meta span::before {
  content: '·';
  margin-right: 6px;
  color: #cbd5e1;
}

.engine-meta span:first-child::before {
  content: '';
  margin: 0;
}

.engine-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

/* ===== 启用/停用开关 ===== */
.enable-toggle {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 20px;
  border: 1px solid #e5e7eb;
  background: #f9fafb;
  font-size: 12px;
  font-weight: 600;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.2s;
}

.enable-toggle .toggle-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #9ca3af;
  transition: background 0.2s;
}

.enable-toggle.on {
  background: #eff6ff;
  border-color: #bfdbfe;
  color: #2563eb;
}

.enable-toggle.on .toggle-dot {
  background: #2563eb;
}

.enable-toggle:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.config-btn {
  padding: 8px 16px;
  border: 1px solid #d1d5db;
  background: #fff;
  color: #374151;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.2s;
  white-space: nowrap;
}

.config-btn:hover {
  border-color: #2563eb;
  color: #2563eb;
  background: #eff6ff;
}

.config-btn.active {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

/* ===== 引擎配置表单 ===== */
.engine-config {
  padding: 20px 22px;
  border-top: 1px solid #f1f5f9;
  background: #fafbff;
}

.config-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
}

@media (max-width: 768px) {
  .config-grid {
    grid-template-columns: 1fr;
  }
}

.config-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.config-row label {
  width: 96px;
  font-size: 13px;
  color: #64748b;
  flex-shrink: 0;
}

.config-row input {
  flex: 1;
  min-width: 0;
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.config-row input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.input-group {
  flex: 1;
  position: relative;
  min-width: 0;
}

.input-group input {
  width: 100%;
}

.configured-hint {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  color: #059669;
  font-size: 12px;
  font-weight: 600;
}

.config-enable {
  flex: 1;
  justify-content: center;
}

.config-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed #e2e8f0;
}

/* ===== 按钮 ===== */
.test-btn,
.save-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 9px 20px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.2s;
}

.test-btn {
  background: #f1f5f9;
  color: #475569;
  border: 1px solid #e2e8f0;
}

.test-btn:hover:not(:disabled) {
  background: #e2e8f0;
}

.save-btn {
  background: #2563eb;
  color: #fff;
}

.save-btn:hover:not(:disabled) {
  background: #1d4ed8;
}

.test-btn:disabled,
.save-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* ===== 通知/高级设置分组 ===== */
.settings-group {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 8px 24px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 0 6px;
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.group-icon {
  font-size: 16px;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 16px 0;
  border-bottom: 1px solid #f1f5f9;
}

.setting-item:last-child {
  border-bottom: none;
}

.setting-info h3 {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  margin: 0 0 4px;
}

.setting-info p {
  font-size: 12px;
  color: #94a3b8;
  margin: 0;
}

.setting-control {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.toggle {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 16px;
  border-radius: 20px;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
  color: #94a3b8;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  transition: all 0.2s;
  flex-shrink: 0;
}

.toggle .toggle-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #cbd5e1;
  transition: background 0.2s;
}

.toggle.on {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

.toggle.on .toggle-dot {
  background: #fff;
}

.number-input {
  width: 120px;
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  text-align: center;
  outline: none;
  transition: border-color 0.2s;
}

.number-input:focus,
.select-input:focus,
.text-input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.select-input {
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  background: #fff;
  min-width: 200px;
  outline: none;
}

.text-input {
  width: 320px;
  max-width: 60%;
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.smtp-actions {
  align-items: center;
  gap: 16px;
}

.smtp-hint {
  font-size: 12px;
  color: #94a3b8;
}

.default-tag {
  padding: 2px 9px;
  border-radius: 999px;
  background: #ede9fe;
  color: #6d28d9;
  font-size: 11px;
  font-weight: 700;
}

.secret-status {
  flex-shrink: 0;
  padding: 4px 9px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #047857;
  font-size: 12px;
  font-weight: 700;
}

.spinner {
  width: 13px;
  height: 13px;
  border: 2px solid rgba(37, 99, 235, 0.25);
  border-top-color: #2563eb;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  flex-shrink: 0;
}

.spinner.light {
  border-color: rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 900px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-stats {
    gap: 24px;
  }

  .header-stat {
    align-items: flex-start;
  }

  .engine-header {
    flex-wrap: wrap;
  }

.engine-actions {
    width: 100%;
    justify-content: flex-end;
  }

  .text-input {
    width: 100%;
    max-width: 100%;
  }

  .setting-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .setting-control {
    width: 100%;
  }
}

.default-provider-btn {
  padding: 8px 12px;
  border: 1px solid #ddd6fe;
  border-radius: 8px;
  background: #f5f3ff;
  color: #6d28d9;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.default-provider-btn:disabled {
  border-color: #e5e7eb;
  background: #f9fafb;
  color: #9ca3af;
  cursor: not-allowed;
}
</style>

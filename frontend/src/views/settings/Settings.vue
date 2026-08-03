<template>
  <div class="settings-page">
    <div class="page-header">
      <h1>系统设置</h1>
      <p>管理AI引擎配置、通知设置等系统参数</p>
    </div>

    <div class="settings-tabs">
      <button 
        v-for="tab in tabs" 
        :key="tab.key"
        :class="['tab-btn', { active: activeTab === tab.key }]"
        @click="activeTab = tab.key"
      >
        {{ tab.label }}
      </button>
    </div>

    <div class="settings-content">
      <template v-if="activeTab === 'ai-engines'">
        <div class="engine-list">
          <div 
            v-for="provider in providers" 
            :key="provider.code"
            class="engine-card"
          >
            <div class="engine-header">
              <span class="engine-icon">{{ provider.icon }}</span>
              <div class="engine-info">
                <h3>{{ provider.name }}</h3>
                <span :class="['status-badge', provider.enabled ? 'active' : 'disabled']">
                  {{ provider.enabled ? '已配置' : '未配置' }}
                </span>
              </div>
              <button 
                class="config-btn" 
                @click="toggleConfig(provider.code)"
              >
                {{ editingCode === provider.code ? '收起' : '配置' }}
              </button>
            </div>

            <div v-if="editingCode === provider.code" class="engine-config">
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
                  placeholder="例如: gpt-4o"
                />
              </div>
              <div class="config-row">
                <label>超时时间(秒)</label>
                <input 
                  type="number" 
                  v-model="getFormItem(provider.code).timeoutSeconds" 
                  min="10" max="300"
                />
              </div>
              <div class="config-row">
                <label>重试次数</label>
                <input 
                  type="number" 
                  v-model="getFormItem(provider.code).maxRetries" 
                  min="0" max="5"
                />
              </div>
              <div class="config-row actions">
                <button class="test-btn" @click="testProvider(provider.code)">
                  测试连通性
                </button>
                <button class="save-btn" @click="saveProvider(provider.code)">
                  保存配置
                </button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <template v-else-if="activeTab === 'notifications'">
        <div class="notification-settings">
          <div class="notification-header">
            <h2>通知设置</h2>
            <button class="save-btn" @click="saveNotificationSettings">保存设置</button>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>可见度变化通知</h3>
              <p>当品牌可见度发生变化时接收通知</p>
            </div>
            <div class="setting-toggle">
              <button :class="['toggle', { on: notificationSettings.visibilityChange }]" 
                      @click="notificationSettings.visibilityChange = !notificationSettings.visibilityChange">
                {{ notificationSettings.visibilityChange ? '开启' : '关闭' }}
              </button>
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>竞品替代预警</h3>
              <p>当品牌被竞品替代时接收通知</p>
            </div>
            <div class="setting-toggle">
              <button :class="['toggle', { on: notificationSettings.competitorReplace }]" 
                      @click="notificationSettings.competitorReplace = !notificationSettings.competitorReplace">
                {{ notificationSettings.competitorReplace ? '开启' : '关闭' }}
              </button>
            </div>
          </div>

          <div class="setting-item">
            <div class="setting-info">
              <h3>邮件通知</h3>
              <p>预警触发时同步发送邮件到指定邮箱</p>
            </div>
            <div class="setting-toggle">
              <button :class="['toggle', { on: notificationSettings.emailNotification }]" 
                      @click="notificationSettings.emailNotification = !notificationSettings.emailNotification">
                {{ notificationSettings.emailNotification ? '开启' : '关闭' }}
              </button>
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
              placeholder="请输入收件邮箱，多个邮箱用英文逗号分隔"
              style="width: 100%; max-width: 480px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 8px; font-size: 14px;"
            />
          </div>

          <div class="setting-item">
            <div class="setting-info">
              <h3>告警阈值(%)</h3>
              <p>当品牌可见度低于此百分比时触发告警通知</p>
            </div>
            <div class="setting-control">
              <input type="number" v-model="notificationSettings.alertThreshold" min="0" max="100" class="number-input" />
            </div>
          </div>

          <div class="setting-item">
            <div class="setting-info">
              <h3>Webhook URL</h3>
              <p>触发告警时推送通知到指定的 Webhook 地址（支持钉钉、企微、飞书等）</p>
            </div>
            <div class="setting-control" style="flex: 1;">
              <input
                v-model="notificationSettings.webhookUrl"
                type="url"
                placeholder="请输入 Webhook 地址，如 https://hooks.example.com/..."
                style="width: 100%; max-width: 480px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 8px; font-size: 14px;"
              />
            </div>
          </div>

          <div class="smtp-config-section" style="margin-top: 24px; padding-top: 20px; border-top: 1px dashed #e2e8f0;">
            <h3 style="font-size: 15px; font-weight: 600; margin-bottom: 14px; color: #0f172a; display: flex; align-items: center; gap: 6px;">
              ✉️ 发件人 SMTP 服务器配置
            </h3>
            <div class="setting-item">
              <div class="setting-info">
                <h3>SMTP 主机地址</h3>
                <p>如 smtp.qq.com / smtp.163.com / smtp.qiye.aliyun.com</p>
              </div>
              <input
                v-model="notificationSettings.smtpHost"
                type="text"
                placeholder="如 smtp.qq.com"
                style="width: 100%; max-width: 480px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 8px; font-size: 14px;"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>SMTP 端口号</h3>
                <p>SSL 加密端口推荐为 465 或 994；TLS 端口推荐为 587 或 25</p>
              </div>
              <input
                v-model.number="notificationSettings.smtpPort"
                type="number"
                placeholder="465"
                style="width: 100%; max-width: 480px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 8px; font-size: 14px;"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>发件人邮箱账号</h3>
                <p>例如 2364692332@qq.com</p>
              </div>
              <input
                v-model="notificationSettings.smtpUsername"
                type="text"
                placeholder="例如 2364692332@qq.com"
                style="width: 100%; max-width: 480px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 8px; font-size: 14px;"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>POP3/SMTP 授权码或密码</h3>
                <p>QQ/163 邮箱须使用 16 位 POP3/SMTP 授权码，而非登录密码</p>
              </div>
              <input
                v-model="notificationSettings.smtpPassword"
                type="password"
                placeholder="输入授权码或新密码"
                style="width: 100%; max-width: 480px; padding: 10px 14px; border: 1px solid #d1d5db; border-radius: 8px; font-size: 14px;"
              />
            </div>
            <div class="setting-item" style="justify-content: flex-end; gap: 12px; border-bottom: none; padding-top: 12px;">
              <button
                class="test-btn"
                type="button"
                :disabled="testingMail"
                @click="handleSendTestMail"
                style="padding: 9px 20px; border-radius: 6px; cursor: pointer; font-size: 14px; background: #f1f5f9; color: #334155; border: 1px solid #cbd5e1;"
              >
                {{ testingMail ? '发送中...' : '发送测试邮件 📩' }}
              </button>
            </div>
          </div>
        </div>
      </template>

      <template v-else>
        <div class="advanced-settings">
          <h2>高级设置</h2>
          <p class="local-settings-notice">
            以下选项会同步到服务器，并在当前浏览器保留一份降级备份。
          </p>
          <div class="setting-item">
            <div class="setting-info">
              <h3>并发请求限制</h3>
              <p>同时向AI引擎发送的最大请求数</p>
            </div>
            <div class="setting-control">
              <input type="number" v-model="advancedSettings.concurrencyLimit" min="1" max="20" class="number-input" />
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>可见度下降阈值(%)</h3>
              <p>当品牌可见度低于此阈值时触发告警</p>
            </div>
            <div class="setting-control">
              <input type="number" v-model="advancedSettings.visibilityThreshold" min="0" max="100" class="number-input" />
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>竞品替代敏感度</h3>
              <p>竞品排名变化幅度超过此百分比时触发通知</p>
            </div>
            <div class="setting-control">
              <select v-model="advancedSettings.competitorSensitivity" class="select-input">
                <option value="low">低（变化>20%通知）</option>
                <option value="medium">中（变化>10%通知）</option>
                <option value="high">高（变化>5%通知）</option>
              </select>
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>历史数据保留天数</h3>
              <p>超过此天数的监测数据将被自动清理</p>
            </div>
            <div class="setting-control">
              <select v-model="advancedSettings.dataRetentionDays" class="select-input">
                <option :value="30">30天</option>
                <option :value="90">90天</option>
                <option :value="180">180天</option>
                <option :value="365">365天</option>
              </select>
            </div>
          </div>
          <button class="save-btn" @click="saveAdvancedSettings" style="margin-top: 20px;">保存高级设置</button>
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

const tabs = [
  { key: 'ai-engines', label: 'AI引擎配置' },
  { key: 'notifications', label: '通知设置' },
  { key: 'advanced', label: '高级设置' }
]

const activeTab = ref('ai-engines')
const providers = ref<AiProviderConfig[]>([])
const editingCode = ref<string | null>(null)
const editForm = reactive<Record<string, { apiKey?: string; baseUrl?: string; model?: string; timeoutSeconds?: number; maxRetries?: number }>>({})
const testingMail = ref(false)

function getFormItem(code: string) {
  if (!editForm[code]) {
    const provider = providers.value.find(p => p.code === code)
    if (provider) {
      editForm[code] = {
        apiKey: '',
        baseUrl: provider.baseUrl || '',
        model: provider.model || '',
        timeoutSeconds: provider.timeoutSeconds || 60,
        maxRetries: provider.maxRetries || 2
      }
    } else {
      editForm[code] = { apiKey: '', baseUrl: '', model: '', timeoutSeconds: 60, maxRetries: 2 }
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
    || Number(form.maxRetries || 2) !== Number(provider.maxRetries || 2)
})

const hasUnsavedChanges = computed(() => {
  return providerFormDirty.value
    || (!!notificationBaseline.value
      && JSON.stringify(notificationSettings) !== notificationBaseline.value)
    || (!!advancedBaseline.value
      && JSON.stringify(advancedSettings) !== advancedBaseline.value)
})

useUnsavedChangesGuard(hasUnsavedChanges)

async function loadProviders() {
  try {
    providers.value = await listAiProviders()
  } catch (error) {
    notifyError(error, 'AI 引擎配置加载失败')
  }
}

async function loadNotificationSettings() {
  try {
    const result = await getNotificationSettings()
    if (result) {
      notificationSettings.visibilityChange = result.visibilityChange ?? true
      notificationSettings.competitorReplace = result.competitorReplace ?? true
      notificationSettings.emailNotification = result.emailNotification ?? false
      notificationSettings.recipientEmail = result.recipientEmail ?? ''
      notificationSettings.alertThreshold = result.alertThreshold ?? 30
      notificationSettings.webhookUrl = result.webhookUrl ?? ''
      notificationSettings.smtpHost = result.smtpHost ?? ''
      notificationSettings.smtpPort = result.smtpPort ?? 465
      notificationSettings.smtpUsername = result.smtpUsername ?? ''
      notificationSettings.smtpPassword = result.smtpPassword ?? ''
    }
    notificationBaseline.value = JSON.stringify(notificationSettings)
  } catch (error) {
    notifyError(error, '通知设置加载失败')
  }
}

async function saveNotificationSettings() {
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
    await updateNotificationSettings(request)
    notificationBaseline.value = JSON.stringify(notificationSettings)
    notifySuccess('通知设置已保存')
  } catch (error) {
    notifyError(error, '保存通知设置失败，请重试')
  }
}

async function handleSendTestMail() {
  if (!notificationSettings.recipientEmail) {
    notifyError('', '请先输入收件邮箱')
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
    // 优先从后端 API 加载
    const result = await getAdvancedSettings()
    if (result) {
      advancedSettings.concurrencyLimit = result.concurrencyLimit ?? 5
      advancedSettings.visibilityThreshold = result.visibilityThreshold ?? 30
      advancedSettings.competitorSensitivity = result.competitorSensitivity ?? 'medium'
      advancedSettings.dataRetentionDays = result.dataRetentionDays ?? 90
    }
  } catch (error) {
    // 降级：从 localStorage 加载旧数据
    try {
      const saved = localStorage.getItem('lingque_advanced_settings')
      if (saved) {
        const parsed = JSON.parse(saved)
        Object.assign(advancedSettings, parsed)
      }
    } catch (fallbackError) {
      notifyError(fallbackError, '高级设置加载失败')
    }
    notifyError(error, '服务器高级设置加载失败，已尝试读取浏览器备份')
  } finally {
    advancedBaseline.value = JSON.stringify(advancedSettings)
  }
}

async function saveAdvancedSettings() {
  try {
    const request: SystemSettingsUpdateRequest = {
      concurrencyLimit: advancedSettings.concurrencyLimit,
      visibilityThreshold: advancedSettings.visibilityThreshold,
      competitorSensitivity: advancedSettings.competitorSensitivity,
      dataRetentionDays: advancedSettings.dataRetentionDays
    }
    await updateAdvancedSettings(request)
    // 同步到 localStorage 作为降级备份
    localStorage.setItem('lingque_advanced_settings', JSON.stringify(advancedSettings))
    advancedBaseline.value = JSON.stringify(advancedSettings)
    notifySuccess('高级设置已保存')
  } catch (error) {
    notifyError(error, '保存高级设置失败，请重试')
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

  try {
    const result = await testAiProvider(code, request)
    if (result.available) {
      notifySuccess(result.message || `${code} 连通性测试通过，API Key 真实有效！`)
    } else {
      notifyError('', result.message || `${code} 测试失败，请检查 API Key 配置`)
    }
  } catch (error: any) {
    notifyError(error, `${code} 连通性测试失败`)
  }
}

async function saveProvider(code: string) {
  const form = editForm[code]
  if (!form) return

  const request: ProviderUpdateRequest = {
    enabled: true,
    baseUrl: form.baseUrl || undefined,
    model: form.model || undefined,
    apiKey: form.apiKey || undefined,
    timeoutSeconds: form.timeoutSeconds || undefined,
    maxRetries: form.maxRetries || undefined
  }

  try {
    await updateAiProvider(code, request)
    editingCode.value = null
    delete editForm[code]
    await loadProviders()
    notifySuccess('AI 引擎配置已保存')
  } catch (error) {
    notifyError(error, 'AI 引擎配置保存失败')
  }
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

.local-settings-notice {
  margin: 0 0 18px;
  padding: 12px 14px;
  border: 1px solid #fde7b0;
  border-radius: 10px;
  background: #fffaf0;
  color: #8a5a12;
  font-size: 13px;
  line-height: 1.6;
}

.page-header {
  margin-bottom: 24px;
}

.page-header h1 {
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 8px;
}

.page-header p {
  color: #666;
}

.settings-tabs {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #eee;
}

.tab-btn {
  padding: 8px 16px;
  border: none;
  background: transparent;
  font-size: 14px;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  color: #666;
}

.tab-btn.active {
  color: #1890ff;
  border-bottom-color: #1890ff;
}

.settings-content {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
}

.engine-list {
  display: grid;
  gap: 16px;
}

.engine-card {
  border: 1px solid #eee;
  border-radius: 8px;
  overflow: hidden;
}

.engine-header {
  display: flex;
  align-items: center;
  padding: 16px;
  background: #fafafa;
}

.engine-icon {
  font-size: 28px;
  margin-right: 12px;
}

.engine-info {
  flex: 1;
}

.engine-info h3 {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 4px;
}

.status-badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 12px;
}

.status-badge.active {
  background: #f6ffed;
  color: #52c41a;
}

.status-badge.disabled {
  background: #fff2f0;
  color: #ff4d4f;
}

.config-btn {
  padding: 6px 12px;
  border: 1px solid #1890ff;
  background: #fff;
  color: #1890ff;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
}

.config-btn:hover {
  background: #e6f7ff;
}

.engine-config {
  padding: 16px;
  border-top: 1px solid #eee;
}

.config-row {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
}

.config-row label {
  width: 120px;
  font-size: 14px;
  color: #666;
}

.config-row input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 14px;
}

.input-group {
  flex: 1;
  position: relative;
}

.input-group input {
  width: 100%;
}

.configured-hint {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  color: #52c41a;
  font-size: 12px;
}

.config-row.actions {
  justify-content: flex-end;
  gap: 12px;
}

.test-btn, .save-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
}

.test-btn {
  background: #f5f5f5;
  color: #666;
}

.save-btn {
  background: #1890ff;
  color: #fff;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.notification-header h2 {
  font-size: 18px;
  margin-bottom: 0;
}

.notification-header .save-btn {
  padding: 6px 16px;
  background: #1890ff;
  color: #fff;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
}

.notification-header .save-btn:hover {
  background: #40a9ff;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 0;
  border-bottom: 1px solid #eee;
}

.setting-info h3 {
  font-size: 16px;
  margin-bottom: 4px;
}

.setting-info p {
  font-size: 13px;
  color: #666;
}

.toggle {
  padding: 6px 16px;
  border-radius: 16px;
  border: 1px solid #ddd;
  background: #f5f5f5;
  color: #999;
  cursor: pointer;
  font-size: 13px;
}

.toggle.on {
  background: #1890ff;
  color: #fff;
  border-color: #1890ff;
}

.feature-placeholder {
  text-align: center;
  padding: 60px 20px;
  color: #999;
}

.feature-placeholder .icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.feature-placeholder h3 {
  font-size: 18px;
  margin-bottom: 8px;
  color: #666;
}

.advanced-settings h2 {
  font-size: 18px;
  margin-bottom: 24px;
  color: #0f172a;
}

.setting-control {
  display: flex;
  align-items: center;
}

.number-input {
  width: 120px;
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 14px;
  text-align: center;
}

.select-input {
  padding: 8px 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 14px;
  background: #fff;
  min-width: 200px;
}

.advanced-settings .save-btn {
  padding: 10px 24px;
  background: #1890ff;
  color: #fff;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
}

.advanced-settings .save-btn:hover {
  background: #40a9ff;
}
</style>

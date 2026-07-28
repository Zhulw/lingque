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
        </div>
      </template>

      <template v-else>
        <div class="advanced-settings">
          <h2>高级设置</h2>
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listAiProviders, testAiProvider, updateAiProvider, type AiProviderConfig, type ProviderUpdateRequest } from '@/api/ai-providers'
import { getNotificationSettings, updateNotificationSettings, type NotificationSettingResponse, type NotificationSettingUpdateRequest } from '@/api/notifications'
import { getAdvancedSettings, updateAdvancedSettings, type SystemSettingsResponse, type SystemSettingsUpdateRequest } from '@/api/settings'

const tabs = [
  { key: 'ai-engines', label: 'AI引擎配置' },
  { key: 'notifications', label: '通知设置' },
  { key: 'advanced', label: '高级设置' }
]

const activeTab = ref('ai-engines')
const providers = ref<AiProviderConfig[]>([])
const editingCode = ref<string | null>(null)
const editForm = reactive<Record<string, { apiKey?: string; baseUrl?: string; model?: string; timeoutSeconds?: number; maxRetries?: number }>>({})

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
  webhookUrl: ''
})

const advancedSettings = reactive({
  concurrencyLimit: 5,
  visibilityThreshold: 30,
  competitorSensitivity: 'medium',
  dataRetentionDays: 90
})

async function loadProviders() {
  try {
    providers.value = await listAiProviders()
  } catch (error) {
    console.error('加载 AI Provider 失败:', error)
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
    }
  } catch (error) {
    console.error('加载通知设置失败:', error)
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
      webhookUrl: notificationSettings.webhookUrl || undefined
    }
    await updateNotificationSettings(request)
    ElMessage.success('通知设置已保存')
  } catch (error) {
    console.error('保存通知设置失败:', error)
    ElMessage.error('保存通知设置失败，请重试')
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
  } catch {
    // 降级：从 localStorage 加载旧数据
    try {
      const saved = localStorage.getItem('lingque_advanced_settings')
      if (saved) {
        const parsed = JSON.parse(saved)
        Object.assign(advancedSettings, parsed)
      }
    } catch { /* ignore */ }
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
    ElMessage.success('高级设置已保存')
  } catch (error) {
    console.error('保存高级设置失败:', error)
    ElMessage.error('保存失败，请重试')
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
  try {
    const result = await testAiProvider(code)
    if (result.available) {
      ElMessage.success(`${code} 连通性测试通过`)
    } else {
      ElMessage.warning(`${code} 测试失败，请检查 API Key 配置`)
    }
  } catch (error: any) {
    ElMessage.error(`${code} 测试失败: ` + (error?.message || '网络或配置异常'))
  }
}

async function saveProvider(code: string) {
  const form = editForm[code]
  if (!form) return
  
  try {
    const request: ProviderUpdateRequest = {
      enabled: true,
      baseUrl: form.baseUrl || undefined,
      model: form.model || undefined,
      apiKey: form.apiKey || undefined,
      timeoutSeconds: form.timeoutSeconds || undefined,
      maxRetries: form.maxRetries || undefined
    }
    
    await updateAiProvider(code, request)
    editingCode.value = null
    delete editForm[code]
    await loadProviders()
    ElMessage.success('配置已保存')
  } catch (error: any) {
    ElMessage.error('保存失败: ' + (error?.message || '未知错误'))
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

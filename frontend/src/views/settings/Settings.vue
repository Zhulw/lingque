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
                    placeholder="输入API Key"
                    :disabled="provider.apiKeyStatus === 'configured'"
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
                  :value="provider.maxRetries"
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
        </div>
      </template>

      <template v-else>
        <div class="feature-placeholder">
          <div class="icon">⚙️</div>
          <h3>更多设置功能开发中</h3>
          <p>此功能正在开发中，敬请期待</p>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { listAiProviders, testAiProvider, updateAiProvider, type AiProviderConfig, type ProviderUpdateRequest } from '@/api/ai-providers'
import { getNotificationSettings, updateNotificationSettings, type NotificationSettingResponse, type NotificationSettingUpdateRequest } from '@/api/notifications'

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
  competitorReplace: true
})

async function loadProviders() {
  providers.value = await listAiProviders()
}

async function loadNotificationSettings() {
  try {
    const result = await getNotificationSettings()
    if (result) {
      notificationSettings.visibilityChange = result.visibilityChange ?? true
      notificationSettings.competitorReplace = result.competitorReplace ?? true
    }
  } catch (error) {
    console.error('加载通知设置失败:', error)
  }
}

async function saveNotificationSettings() {
  try {
    const request: NotificationSettingUpdateRequest = {
      visibilityChange: notificationSettings.visibilityChange,
      competitorReplace: notificationSettings.competitorReplace
    }
    await updateNotificationSettings(request)
    alert('通知设置已保存')
  } catch (error) {
    console.error('保存通知设置失败:', error)
    alert('保存通知设置失败，请重试')
  }
}

function toggleConfig(code: string) {
  editingCode.value = editingCode.value === code ? null : code
  getFormItem(code)
}

async function testProvider(code: string) {
  const result = await testAiProvider(code)
  if (result.available) {
    alert(`${code} 连通性测试通过`)
  } else {
    alert(`${code} 测试失败，请检查API Key配置`)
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
  
  await updateAiProvider(code, request)
  editingCode.value = null
  await loadProviders()
  alert('配置已保存')
}

onMounted(() => {
  loadProviders()
  loadNotificationSettings()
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
</style>

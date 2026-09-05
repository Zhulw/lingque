<template>
  <div class="integration-page">
    <div class="page-header">
      <div class="page-title-area">
        <div class="page-title-icon">🔗</div>
        <div>
          <h1>集成中心</h1>
          <p>对接 Webhook、办公机器人等第三方服务，实现内容通知、发布回调与运营自动化</p>
        </div>
      </div>
      <div class="header-stats">
        <div class="header-stat">
          <strong>{{ configs.length }}</strong>
          <span>集成总数</span>
        </div>
        <div class="header-stat">
          <strong>{{ enabledCount }}</strong>
          <span>已启用</span>
        </div>
        <div class="header-stat">
          <strong>{{ connectedCount }}</strong>
          <span>已连通</span>
        </div>
      </div>
    </div>

    <section class="integration-card">
      <div class="card-head">
        <div>
          <h2>第三方集成</h2>
          <p>所有集成按租户隔离，配置与测试结果仅当前企业可见</p>
        </div>
        <button class="primary-btn" type="button" @click="openForm()">+ 新建集成</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>
      <p v-if="errorText" class="error-text">{{ errorText }}</p>

      <div v-if="configs.length === 0 && !loading" class="empty">
        暂无集成配置。点击「新建集成」接入 Webhook 或办公机器人。
      </div>

      <div class="integration-grid">
        <div v-for="cfg in configs" :key="cfg.id" class="integration-item">
          <div class="item-head">
            <span class="item-icon">{{ typeIcon(cfg.type) }}</span>
            <div class="item-info">
              <div class="item-name-row">
                <h3>{{ cfg.name }}</h3>
                <span class="type-tag">{{ typeLabel(cfg.type) }}</span>
              </div>
              <div class="status-row">
                <span class="status-badge" :class="cfg.enabled ? 'enabled' : 'disabled'">
                  {{ cfg.enabled ? '已启用' : '已停用' }}
                </span>
                <span class="status-badge" :class="connClass(cfg.status)">
                  {{ statusLabel(cfg.status) }}
                </span>
              </div>
            </div>
          </div>

          <div class="config-preview">
            <div v-if="cfg.config?.url" class="kv"><span>地址</span><code>{{ cfg.config.url }}</code></div>
            <div v-if="cfg.config?.token" class="kv"><span>Token</span><code>{{ maskToken(String(cfg.config.token)) }}</code></div>
            <div v-if="cfg.lastTestAt" class="kv"><span>上次测试</span><code>{{ formatTime(cfg.lastTestAt) }}</code></div>
            <div v-if="cfg.lastTestMessage" class="kv"><span>测试结果</span><code>{{ cfg.lastTestMessage }}</code></div>
          </div>

          <div class="item-actions">
            <button class="ghost-btn" type="button" :disabled="testingId === cfg.id" @click="handleTest(cfg)">
              {{ testingId === cfg.id ? '测试中...' : '测试连通性' }}
            </button>
            <button class="ghost-btn" type="button" @click="toggleEnabled(cfg)">{{ cfg.enabled ? '停用' : '启用' }}</button>
            <button class="ghost-btn" type="button" @click="openForm(cfg)">编辑</button>
            <button class="link-btn btn-delete" type="button" @click="handleDelete(cfg)">删除</button>
          </div>
        </div>
      </div>
    </section>

    <!-- 新建/编辑弹窗 -->
    <div v-if="formVisible" class="modal-mask" @click.self="closeForm">
      <div class="modal-panel">
        <div class="modal-head">
          <h2>{{ editingId ? '编辑集成' : '新建集成' }}</h2>
          <button class="close-btn" type="button" @click="closeForm">×</button>
        </div>

        <div class="form-grid">
          <label>
            <span>集成名称</span>
            <input v-model="form.name" placeholder="例如：内容发布通知" />
          </label>
          <label>
            <span>集成类型</span>
            <select v-model="form.type">
              <option value="webhook">Webhook 回调</option>
              <option value="feishu">飞书机器人</option>
              <option value="wecom">企业微信机器人</option>
              <option value="dingtalk">钉钉机器人</option>
              <option value="api">开放 API</option>
              <option value="other">其他</option>
            </select>
          </label>
          <label>
            <span>Webhook / 接口地址</span>
            <input v-model="form.url" placeholder="https://example.com/hook" />
          </label>
          <label>
            <span>Token / Secret（可选）</span>
            <input v-model="form.token" placeholder="签名或访问令牌" />
          </label>
        </div>

        <div class="option-row">
          <label><input v-model="form.enabled" type="checkbox" /> 立即启用</label>
        </div>

        <p v-if="formError" class="error-text">{{ formError }}</p>

        <div class="modal-actions">
          <button class="ghost-btn" type="button" @click="closeForm">取消</button>
          <button class="primary-btn" type="button" :disabled="saving" @click="handleSave">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createIntegration,
  deleteIntegration,
  getIntegrations,
  testIntegration,
  updateIntegration,
  type IntegrationConfig
} from '@/api/integration'

const configs = ref<IntegrationConfig[]>([])
const loading = ref(false)
const saving = ref(false)
const testingId = ref<number | string | null>(null)
const errorText = ref('')
const formError = ref('')
const formVisible = ref(false)
const editingId = ref<number | string | null>(null)

const form = reactive({
  name: '',
  type: 'webhook',
  url: '',
  token: '',
  enabled: true
})

const enabledCount = computed(() => configs.value.filter(c => c.enabled).length)
const connectedCount = computed(() => configs.value.filter(c => c.status === 'connected').length)

const typeLabels: Record<string, string> = {
  webhook: 'Webhook',
  feishu: '飞书机器人',
  wecom: '企业微信机器人',
  dingtalk: '钉钉机器人',
  api: '开放 API',
  other: '其他'
}

const typeIcons: Record<string, string> = {
  webhook: '🔔',
  feishu: '🕊️',
  wecom: '🏢',
  dingtalk: '🔷',
  api: '🔌',
  other: '📦'
}

function typeLabel(type: string) {
  return typeLabels[type] || type
}

function typeIcon(type: string) {
  return typeIcons[type] || '🔗'
}

function statusLabel(status?: string) {
  if (status === 'connected') return '已连通'
  if (status === 'failed') return '连接失败'
  return '未测试'
}

function connClass(status?: string) {
  if (status === 'connected') return 'conn-ok'
  if (status === 'failed') return 'conn-err'
  return 'conn-idle'
}

function maskToken(token: string) {
  if (token.length <= 6) return '******'
  return token.slice(0, 4) + '****' + token.slice(-2)
}

function formatTime(value?: string) {
  if (!value) return '-'
  const d = new Date(value)
  if (isNaN(d.getTime())) return value
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function loadAll() {
  loading.value = true
  errorText.value = ''
  try {
    configs.value = await getIntegrations()
  } catch (error: any) {
    errorText.value = error?.message || '加载集成配置失败'
  } finally {
    loading.value = false
  }
}

function openForm(cfg?: IntegrationConfig) {
  formError.value = ''
  if (cfg) {
    editingId.value = cfg.id
    form.name = cfg.name
    form.type = cfg.type
    form.url = typeof cfg.config?.url === 'string' ? cfg.config.url : ''
    form.token = typeof cfg.config?.token === 'string' ? cfg.config.token : ''
    form.enabled = cfg.enabled
  } else {
    editingId.value = null
    Object.assign(form, { name: '', type: 'webhook', url: '', token: '', enabled: true })
  }
  formVisible.value = true
}

function closeForm() {
  formVisible.value = false
  formError.value = ''
}

function buildPayload() {
  const config: Record<string, any> = {}
  if (form.url) config.url = form.url.trim()
  if (form.token) config.token = form.token.trim()
  return {
    name: form.name.trim(),
    type: form.type,
    enabled: form.enabled,
    config
  }
}

async function handleSave() {
  formError.value = ''
  if (!form.name) {
    formError.value = '请填写集成名称'
    return
  }
  saving.value = true
  try {
    if (editingId.value != null) {
      await updateIntegration(editingId.value, buildPayload())
    } else {
      await createIntegration(buildPayload())
    }
    closeForm()
    await loadAll()
  } catch (error: any) {
    formError.value = error?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function handleTest(cfg: IntegrationConfig) {
  testingId.value = cfg.id
  try {
    await testIntegration(cfg.id)
    await loadAll()
  } catch (error: any) {
    errorText.value = error?.message || '测试失败'
  } finally {
    testingId.value = null
  }
}

async function toggleEnabled(cfg: IntegrationConfig) {
  try {
    await updateIntegration(cfg.id, {
      name: cfg.name,
      type: cfg.type,
      enabled: !cfg.enabled,
      config: cfg.config
    })
    await loadAll()
  } catch (error: any) {
    errorText.value = error?.message || '操作失败'
  }
}

async function handleDelete(cfg: IntegrationConfig) {
  if (!confirm(`确认删除集成「${cfg.name}」？`)) return
  try {
    await deleteIntegration(cfg.id)
    await loadAll()
  } catch (error: any) {
    errorText.value = error?.message || '删除失败'
  }
}

onMounted(loadAll)
</script>

<style scoped>
.integration-page {
  padding: 24px 28px 40px;
  max-width: 1080px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin-bottom: 22px;
  flex-wrap: wrap;
}

.page-title-area {
  display: flex;
  align-items: center;
  gap: 16px;
}

.page-title-icon {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  background: linear-gradient(135deg, #fef3c7, #fde68a);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
}

.page-title-area h1 {
  margin: 0;
  font-size: 24px;
}

.page-title-area p {
  margin: 6px 0 0;
  color: #6b7280;
  line-height: 1.6;
  max-width: 620px;
}

.header-stats {
  display: flex;
  gap: 14px;
}

.header-stat {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 14px 20px;
  text-align: center;
  min-width: 90px;
}

.header-stat strong {
  display: block;
  font-size: 22px;
}

.header-stat span {
  font-size: 12px;
  color: #6b7280;
}

.integration-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  padding: 24px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.card-head h2 {
  margin: 0;
  font-size: 18px;
}

.card-head p {
  margin: 6px 0 0;
  color: #6b7280;
  font-size: 13px;
}

.integration-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 14px;
}

.integration-item {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 16px;
  background: #fafafa;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.item-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.item-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: #fff;
  border: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.item-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.item-name-row h3 {
  margin: 0;
  font-size: 15px;
}

.type-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: #fde9ec;
  color: #4338ca;
  font-size: 11px;
  font-weight: 700;
}

.status-row {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}

.status-badge {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}

.status-badge.enabled,
.conn-ok {
  background: #dcfce7;
  color: #166534;
}

.status-badge.disabled,
.conn-idle {
  background: #f3f4f6;
  color: #6b7280;
}

.conn-err {
  background: #fee2e2;
  color: #b91c1c;
}

.config-preview {
  display: flex;
  flex-direction: column;
  gap: 6px;
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  padding: 10px 12px;
}

.kv {
  display: flex;
  gap: 8px;
  font-size: 12px;
}

.kv span {
  color: #9ca3af;
  flex-shrink: 0;
}

.kv code {
  word-break: break-all;
  color: #3b342b;
}

.item-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.primary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 700;
}

.primary-btn {
  padding: 12px 18px;
  background: #2a1a12;
  color: #fff;
}

.primary-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.ghost-btn {
  padding: 8px 14px;
  background: #f3f4f6;
  color: #3b342b;
  font-size: 13px;
}

.ghost-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.link-btn {
  padding: 8px 12px;
  background: transparent;
  color: #be123c;
  font-size: 13px;
}

.link-btn.btn-delete {
  color: #ef4444;
}

.empty {
  padding: 48px 24px;
  text-align: center;
  color: #6b7280;
}

.error-text {
  color: #ef4444;
  margin: 8px 0;
  font-size: 13px;
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  padding: 20px;
}

.modal-panel {
  width: min(560px, 100%);
  background: #fff;
  border-radius: 22px;
  padding: 26px;
  box-shadow: 0 30px 80px rgba(15, 23, 42, 0.25);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}

.modal-head h2 {
  margin: 0;
  font-size: 19px;
}

.close-btn {
  border: none;
  background: transparent;
  font-size: 22px;
  cursor: pointer;
  color: #6b7280;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
}

label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: #3b342b;
}

input,
select {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  font-weight: 400;
  background: #fff;
  color: #2a1a12;
}

.option-row {
  margin-top: 16px;
}

.option-row label {
  flex-direction: row;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 20px;
}
</style>

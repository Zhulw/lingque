<template>
  <div class="sso-page">
    <div class="page-header">
      <div class="page-title-area">
        <div class="page-title-icon">🔐</div>
        <div>
          <h1>企业单点登录（SSO）</h1>
          <p>通过 OAuth2 / OIDC 授权码流对接企业身份源，成员可在登录页一键使用企业账号登录</p>
        </div>
      </div>
      <div class="header-stats">
        <div class="header-stat">
          <strong>{{ configs.length }}</strong>
          <span>配置总数</span>
        </div>
        <div class="header-stat">
          <strong>{{ enabledCount }}</strong>
          <span>已启用</span>
        </div>
      </div>
    </div>

    <!-- 已启用的提供方（登录页可见） -->
    <section class="info-card" v-if="providers.length > 0">
      <h3>登录页已展示</h3>
      <p>以下提供方将出现在登录页的「企业账号登录」入口中，点击后跳转对应身份源完成授权。</p>
      <div class="provider-chips">
        <span v-for="p in providers" :key="p.providerType" class="chip">{{ p.providerName }}</span>
      </div>
    </section>

    <div v-if="loading" class="empty">加载中...</div>
    <p v-if="errorText" class="error-text">{{ errorText }}</p>

    <!-- 配置列表 -->
    <section class="sso-card">
      <div class="card-head">
        <div>
          <h2>SSO 提供方</h2>
          <p>每个租户独立维护自己的身份源配置，互不影响</p>
        </div>
        <button class="primary-btn" type="button" @click="openForm()">+ 新建配置</button>
      </div>

      <div v-if="configs.length === 0 && !loading" class="empty">
        暂无 SSO 配置。点击「新建配置」接入企业身份源（如飞书、企业微信、自建 OIDC 等）。
      </div>

      <div class="sso-list">
        <div v-for="cfg in configs" :key="cfg.id" class="sso-item">
          <div class="sso-main">
            <span class="provider-logo">{{ providerIcon(cfg.providerType) }}</span>
            <div class="sso-info">
              <div class="sso-name-row">
                <h3>{{ cfg.providerName }}</h3>
                <span class="type-tag">{{ cfg.providerType }}</span>
                <span class="status-badge" :class="cfg.enabled ? 'on' : 'off'">
                  {{ cfg.enabled ? '已启用' : '已停用' }}
                </span>
                <span v-if="cfg.autoCreateUser" class="auto-tag">自动建号</span>
              </div>
              <div class="sso-meta">
                <span>Client ID：{{ cfg.clientId }}</span>
                <span>Scopes：{{ cfg.scopes || 'openid profile email' }}</span>
              </div>
              <div class="sso-uris">
                <span>授权：{{ cfg.authorizationUri }}</span>
                <span>令牌：{{ cfg.tokenUri }}</span>
                <span>用户信息：{{ cfg.userinfoUri }}</span>
              </div>
            </div>
          </div>
          <div class="sso-actions">
            <button class="ghost-btn" type="button" @click="openForm(cfg)">编辑</button>
            <button class="link-btn btn-delete" type="button" @click="handleDelete(cfg)">删除</button>
          </div>
        </div>
      </div>
    </section>

    <!-- 新建/编辑抽屉 -->
    <div v-if="formVisible" class="modal-mask" @click.self="closeForm">
      <div class="modal-panel">
        <div class="modal-head">
          <h2>{{ editingId ? '编辑 SSO 配置' : '新建 SSO 配置' }}</h2>
          <button class="close-btn" type="button" @click="closeForm">×</button>
        </div>

        <div class="form-grid">
          <label>
            <span>提供方名称</span>
            <input v-model="form.providerName" placeholder="例如：飞书企业登录" />
          </label>
          <label>
            <span>提供方类型</span>
            <select v-model="form.providerType">
              <option value="generic">通用 OIDC</option>
              <option value="feishu">飞书</option>
              <option value="wecom">企业微信</option>
              <option value="dingtalk">钉钉</option>
              <option value="google">Google</option>
              <option value="github">GitHub</option>
            </select>
          </label>
          <label>
            <span>Client ID</span>
            <input v-model="form.clientId" placeholder="在身份源应用后台获取" />
          </label>
          <label>
            <span>Client Secret（留空则不修改）</span>
            <input v-model="form.clientSecret" type="password" placeholder="••••••••" />
          </label>
          <label>
            <span>授权地址 Authorization URI</span>
            <input v-model="form.authorizationUri" placeholder="https://idp.example.com/oauth2/authorize" />
          </label>
          <label>
            <span>令牌地址 Token URI</span>
            <input v-model="form.tokenUri" placeholder="https://idp.example.com/oauth2/token" />
          </label>
          <label>
            <span>用户信息地址 UserInfo URI</span>
            <input v-model="form.userinfoUri" placeholder="https://idp.example.com/oauth2/userinfo" />
          </label>
          <label>
            <span>Scopes（空格分隔）</span>
            <input v-model="form.scopes" placeholder="openid profile email" />
          </label>
        </div>

        <div class="option-row">
          <label><input v-model="form.enabled" type="checkbox" /> 启用（显示在登录页）</label>
          <label><input v-model="form.autoCreateUser" type="checkbox" /> 自动创建新用户（未注册时）</label>
        </div>

        <div class="callback-hint">
          回调地址（Callback URL）请在企业身份源中注册为：<code>{{ callbackUrl }}</code>
        </div>

        <p v-if="formError" class="error-text">{{ formError }}</p>

        <div class="modal-actions">
          <button class="ghost-btn" type="button" @click="closeForm">取消</button>
          <button class="primary-btn" type="button" :disabled="saving" @click="handleSave">
            {{ saving ? '保存中...' : '保存配置' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createSsoConfig,
  deleteSsoConfig,
  getSsoConfigs,
  getSsoProviders,
  updateSsoConfig,
  type SsoConfig,
  type SsoConfigRequest
} from '@/api/sso'

const configs = ref<SsoConfig[]>([])
const providers = ref<Awaited<ReturnType<typeof getSsoProviders>>>([])
const loading = ref(false)
const saving = ref(false)
const errorText = ref('')
const formError = ref('')
const formVisible = ref(false)
const editingId = ref<number | string | null>(null)

const form = reactive<SsoConfigRequest>({
  providerName: '',
  providerType: 'generic',
  clientId: '',
  clientSecret: '',
  authorizationUri: '',
  tokenUri: '',
  userinfoUri: '',
  scopes: 'openid profile email',
  enabled: true,
  autoCreateUser: true
})

const enabledCount = computed(() => configs.value.filter(c => c.enabled).length)
const callbackUrl = computed(() => `${window.location.origin}/api/v1/sso/callback`)

const providerIcons: Record<string, string> = {
  generic: '🌐',
  feishu: '🕊️',
  wecom: '🏢',
  dingtalk: '🔷',
  google: '🅖',
  github: '🐙'
}

function providerIcon(type: string) {
  return providerIcons[type] || '🌐'
}

async function loadAll() {
  loading.value = true
  errorText.value = ''
  try {
    const [cfgList, providerList] = await Promise.all([getSsoConfigs(), getSsoProviders()])
    configs.value = cfgList
    providers.value = providerList
  } catch (error: any) {
    errorText.value = error?.message || '加载 SSO 配置失败'
  } finally {
    loading.value = false
  }
}

function openForm(cfg?: SsoConfig) {
  formError.value = ''
  if (cfg) {
    editingId.value = cfg.id
    form.providerName = cfg.providerName
    form.providerType = cfg.providerType
    form.clientId = cfg.clientId
    form.clientSecret = ''
    form.authorizationUri = cfg.authorizationUri
    form.tokenUri = cfg.tokenUri
    form.userinfoUri = cfg.userinfoUri
    form.scopes = cfg.scopes
    form.enabled = cfg.enabled
    form.autoCreateUser = cfg.autoCreateUser
  } else {
    editingId.value = null
    Object.assign(form, {
      providerName: '',
      providerType: 'generic',
      clientId: '',
      clientSecret: '',
      authorizationUri: '',
      tokenUri: '',
      userinfoUri: '',
      scopes: 'openid profile email',
      enabled: true,
      autoCreateUser: true
    })
  }
  formVisible.value = true
}

function closeForm() {
  formVisible.value = false
  formError.value = ''
}

async function handleSave() {
  formError.value = ''
  if (!form.providerName || !form.clientId || !form.authorizationUri || !form.tokenUri || !form.userinfoUri) {
    formError.value = '请填写提供方名称、Client ID、授权/令牌/用户信息地址'
    return
  }
  saving.value = true
  try {
    const payload: SsoConfigRequest = { ...form }
    if (!payload.clientSecret) {
      delete payload.clientSecret
    }
    if (editingId.value != null) {
      await updateSsoConfig(editingId.value, payload)
    } else {
      await createSsoConfig(payload)
    }
    closeForm()
    await loadAll()
  } catch (error: any) {
    formError.value = error?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function handleDelete(cfg: SsoConfig) {
  if (!confirm(`确认删除 SSO 配置「${cfg.providerName}」？`)) return
  try {
    await deleteSsoConfig(cfg.id)
    await loadAll()
  } catch (error: any) {
    errorText.value = error?.message || '删除失败'
  }
}

onMounted(loadAll)
</script>

<style scoped>
.sso-page {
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
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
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

.info-card,
.sso-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  padding: 24px;
  margin-bottom: 18px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.info-card h3 {
  margin: 0 0 8px;
  font-size: 16px;
}

.info-card p {
  margin: 0 0 12px;
  color: #6b7280;
  font-size: 13px;
}

.provider-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  padding: 6px 14px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #047857;
  font-size: 13px;
  font-weight: 700;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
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

.sso-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sso-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #fafafa;
}

.sso-main {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.provider-logo {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: #fff;
  border: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}

.sso-info {
  min-width: 0;
}

.sso-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.sso-name-row h3 {
  margin: 0;
  font-size: 15px;
}

.type-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: #eef2ff;
  color: #4338ca;
  font-size: 11px;
  font-weight: 700;
}

.status-badge {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}

.status-badge.on {
  background: #dcfce7;
  color: #166534;
}

.status-badge.off {
  background: #f3f4f6;
  color: #6b7280;
}

.auto-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: #fef3c7;
  color: #92400e;
  font-size: 11px;
  font-weight: 700;
}

.sso-meta {
  margin-top: 4px;
  color: #6b7280;
  font-size: 12px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.sso-uris {
  margin-top: 4px;
  color: #9ca3af;
  font-size: 12px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  max-width: 720px;
}

.sso-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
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
  background: #073b36;
  color: #fff;
}

.primary-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.ghost-btn {
  padding: 10px 16px;
  background: #f3f4f6;
  color: #374151;
}

.link-btn {
  padding: 10px 14px;
  background: transparent;
  color: #2563eb;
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
  width: min(720px, 100%);
  max-height: 90vh;
  overflow: auto;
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
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: #374151;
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
  color: #111827;
}

.option-row {
  display: flex;
  gap: 20px;
  margin: 16px 0 0;
}

.option-row label {
  flex-direction: row;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.callback-hint {
  margin-top: 16px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f2f8f5;
  color: #526b66;
  font-size: 13px;
  line-height: 1.7;
}

.callback-hint code {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  word-break: break-all;
  color: #065f46;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 20px;
}

@media (max-width: 720px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .sso-item {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

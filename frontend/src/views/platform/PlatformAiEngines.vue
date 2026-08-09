<template>
  <main class="engine-admin">
    <header class="hero">
      <div>
        <span>AI INFRASTRUCTURE</span>
        <h1>AI 引擎管理</h1>
        <p>平台统一维护模型、接口和调用策略；客户只需填写自己的 API Key。</p>
      </div>
      <div class="hero-stats">
        <strong>{{ enabledCount }}/{{ providers.length }}</strong>
        <small>已启用引擎</small>
      </div>
    </header>

    <section class="principle">
      <div class="principle-icon">🔐</div>
      <div>
        <strong>配置与凭证分离</strong>
        <p>这里的参数对所有租户统一生效。用户 API Key 独立加密保存，平台管理员无法查看。</p>
      </div>
    </section>

    <div v-if="loading" class="state-card">正在加载 AI 引擎配置…</div>
    <div v-else-if="providers.length === 0" class="state-card">暂无可配置引擎</div>
    <section v-else class="engine-grid">
      <article v-for="provider in providers" :key="provider.code" class="engine-card">
        <header>
          <div class="identity">
            <span class="provider-icon">{{ provider.icon }}</span>
            <div><h2>{{ provider.name }}</h2><small>{{ provider.code }}</small></div>
          </div>
          <button class="switch" :class="{ on: form(provider).enabled }"
            @click="form(provider).enabled = !form(provider).enabled">
            <i></i>{{ form(provider).enabled ? '已启用' : '已停用' }}
          </button>
        </header>

        <div class="fields">
          <label class="wide"><span>Base URL</span><input v-model.trim="form(provider).baseUrl" placeholder="https://api.example.com/v1" /></label>
          <label><span>模型名称</span><input v-model.trim="form(provider).model" placeholder="模型 ID" /></label>
          <label><span>超时（秒）</span><input v-model.number="form(provider).timeoutSeconds" type="number" min="10" max="300" /></label>
          <label><span>重试次数</span><input v-model.number="form(provider).maxRetries" type="number" min="0" max="5" /></label>
          <label><span>并发限制</span><input v-model.number="form(provider).concurrencyLimit" type="number" min="1" max="50" /></label>
          <label><span>每日限额</span><input v-model.number="form(provider).dailyLimit" type="number" min="0" placeholder="0 = 不限制" /></label>
        </div>
        <footer>
          <span>修改后对所有用户生效</span>
          <button :disabled="savingCode === provider.code" @click="save(provider)">
            {{ savingCode === provider.code ? '保存中…' : '保存平台配置' }}
          </button>
        </footer>
      </article>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { listPlatformAiProviders, updatePlatformAiProvider, type AiProviderConfig, type ProviderUpdateRequest } from '@/api/ai-providers'
import { notifyError, notifySuccess } from '@/utils/feedback'

const providers = ref<AiProviderConfig[]>([])
const loading = ref(true)
const savingCode = ref('')
const forms = reactive<Record<string, ProviderUpdateRequest>>({})
const enabledCount = computed(() => providers.value.filter(item => form(item).enabled).length)

function form(provider: AiProviderConfig) {
  if (!forms[provider.code]) {
    forms[provider.code] = {
      enabled: provider.enabled,
      baseUrl: provider.baseUrl,
      model: provider.model,
      timeoutSeconds: provider.timeoutSeconds ?? 60,
      maxRetries: provider.maxRetries ?? 2,
      dailyLimit: provider.dailyLimit ?? 0,
      concurrencyLimit: provider.concurrencyLimit ?? 1
    }
  }
  return forms[provider.code]
}

function validate(config: ProviderUpdateRequest) {
  if (!config.baseUrl?.trim()) return '请填写 Base URL'
  if (!/^https?:\/\//i.test(config.baseUrl)) return 'Base URL 必须以 http:// 或 https:// 开头'
  if (!config.model?.trim()) return '请填写模型名称'
  if ((config.timeoutSeconds ?? 0) < 10 || (config.timeoutSeconds ?? 0) > 300) return '超时时间应为 10–300 秒'
  if ((config.maxRetries ?? 0) < 0 || (config.maxRetries ?? 0) > 5) return '重试次数应为 0–5 次'
  if ((config.concurrencyLimit ?? 0) < 1 || (config.concurrencyLimit ?? 0) > 50) return '并发限制应为 1–50'
  return ''
}

async function save(provider: AiProviderConfig) {
  const config = form(provider)
  const error = validate(config)
  if (error) return notifyError('', error)
  savingCode.value = provider.code
  try {
    const updated = await updatePlatformAiProvider(provider.code, config)
    const index = providers.value.findIndex(item => item.code === provider.code)
    providers.value[index] = updated
    delete forms[provider.code]
    notifySuccess(`${provider.name} 平台配置已生效`)
  } catch (error) {
    notifyError(error, '平台配置保存失败')
  } finally {
    savingCode.value = ''
  }
}

onMounted(async () => {
  try { providers.value = await listPlatformAiProviders() }
  catch (error) { notifyError(error, 'AI 引擎配置加载失败') }
  finally { loading.value = false }
})
</script>

<style scoped>
.engine-admin{padding:28px;color:#172033}.hero{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:27px 30px;border-radius:20px;color:#fff;background:linear-gradient(128deg,#111827,#312e81 58%,#2563eb);box-shadow:0 18px 45px rgba(37,54,110,.22)}.hero span{font-size:11px;font-weight:800;letter-spacing:.16em;color:#bfdbfe}.hero h1{margin:7px 0 5px;font-size:28px}.hero p{margin:0;color:#dbeafe}.hero-stats{min-width:130px;padding:14px 20px;text-align:center;border:1px solid rgba(255,255,255,.2);border-radius:14px;background:rgba(255,255,255,.1)}.hero-stats strong,.hero-stats small{display:block}.hero-stats strong{font-size:26px}.hero-stats small{margin-top:3px;color:#dbeafe}.principle{display:flex;gap:14px;align-items:center;margin:18px 0;padding:15px 18px;border:1px solid #dbeafe;border-radius:14px;background:#eff6ff}.principle-icon{font-size:24px}.principle strong{font-size:14px}.principle p{margin:4px 0 0;color:#64748b;font-size:12px}.engine-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:17px}.engine-card{padding:21px;border:1px solid #e5eaf2;border-radius:17px;background:#fff;box-shadow:0 6px 20px rgba(15,23,42,.045)}.engine-card>header,.engine-card>footer,.identity,.switch{display:flex;align-items:center}.engine-card>header,.engine-card>footer{justify-content:space-between;gap:14px}.identity{gap:11px}.provider-icon{display:grid;place-items:center;width:42px;height:42px;border-radius:13px;background:#f1f5f9}.identity h2{margin:0;font-size:17px}.identity small{color:#94a3b8}.switch{gap:7px;padding:7px 11px;border:1px solid #e2e8f0;border-radius:20px;background:#f8fafc;color:#64748b;cursor:pointer}.switch i{width:8px;height:8px;border-radius:50%;background:#94a3b8}.switch.on{color:#047857;border-color:#a7f3d0;background:#ecfdf5}.switch.on i{background:#10b981}.fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:13px;margin:20px 0}.fields label{display:flex;flex-direction:column;gap:6px}.fields label.wide{grid-column:1/-1}.fields span{font-size:12px;font-weight:650;color:#64748b}.fields input{min-width:0;padding:10px 11px;border:1px solid #dce3ed;border-radius:9px;outline:none}.fields input:focus{border-color:#6366f1;box-shadow:0 0 0 3px rgba(99,102,241,.1)}.engine-card>footer{padding-top:15px;border-top:1px solid #eef2f7;color:#94a3b8;font-size:12px}.engine-card>footer button{padding:9px 15px;border:0;border-radius:9px;color:#fff;background:#4f46e5;font-weight:700;cursor:pointer}.engine-card>footer button:disabled{opacity:.55}.state-card{padding:50px;text-align:center;border:1px solid #e5eaf2;border-radius:17px;background:#fff;color:#64748b}@media(max-width:1000px){.engine-grid{grid-template-columns:1fr}}@media(max-width:680px){.engine-admin{padding:16px}.hero{align-items:flex-start;flex-direction:column}.fields{grid-template-columns:1fr}.fields label.wide{grid-column:auto}}
</style>

<template>
  <main class="platform-auth-admin">
    <header class="hero">
      <div><span>OFFICIAL OAUTH SETTINGS</span><h1>获客平台设置</h1><p>统一维护官方授权协议，客户只填写本企业 App ID 与 App Secret。</p></div>
      <strong>{{ readyCount }}/{{ items.length }}<small>可用官方模板</small></strong>
    </header>

    <section class="notice">
      <b>真实接入原则</b>
      <p>系统已自动配置经官方文档核验的基础授权参数。平台的评论、搜索、私信或发布能力仍须应用审核通过并取得对应 Scope；不支持通用 OAuth 的平台不会伪造接口地址。</p>
    </section>

    <section v-if="loading" class="state">正在加载平台模板…</section>
    <section v-else class="grid">
      <article v-for="item in items" :key="item.platform" :class="{ disabled: !form(item).enabled }">
        <header>
          <div class="identity"><i>{{ item.label.slice(0, 1) }}</i><div><h2>{{ item.label }}</h2><small>{{ item.platform }}</small></div></div>
          <button class="switch" :class="{ on: form(item).enabled }" @click="form(item).enabled = !form(item).enabled">{{ form(item).enabled ? '已开启' : '已关闭' }}</button>
        </header>

        <p v-if="form(item).integrationNote" class="integration-note">{{ form(item).integrationNote }}</p>
        <div class="fields">
          <label class="wide"><span>官方授权地址</span><input v-model.trim="form(item).authorizationUrl" placeholder="https://官方域名/oauth/authorize" /></label>
          <label class="wide"><span>Token 地址</span><input v-model.trim="form(item).tokenUrl" placeholder="https://官方域名/oauth/token" /></label>
          <label><span>Token 请求方式</span><select v-model="form(item).tokenMethod"><option value="GET">GET</option><option value="POST">POST</option></select></label>
          <label><span>默认 Scopes</span><input v-model.trim="form(item).scopes" placeholder="user_info" /></label>
          <label><span>App ID 参数名称</span><input v-model.trim="form(item).clientIdParameter" /></label>
          <label><span>App Secret 参数名称</span><input v-model.trim="form(item).clientSecretParameter" /></label>
          <label><span>Access Token 返回字段路径</span><input v-model.trim="form(item).accessTokenField" /></label>
          <label><span>Refresh Token 返回字段路径</span><input v-model.trim="form(item).refreshTokenField" /></label>
          <label><span>Token 有效期字段路径</span><input v-model.trim="form(item).expiresInField" /></label>
          <label class="wide"><span>官方文档</span><input v-model.trim="form(item).officialDocUrl" placeholder="https://官方文档地址" /></label>
        </div>

        <footer>
          <div><span :class="item.ready && item.enabled ? 'ready' : 'waiting'">{{ item.ready && item.enabled ? '可发起授权' : '未开放授权' }}</span><a v-if="item.officialDocUrl" :href="item.officialDocUrl" target="_blank" rel="noopener noreferrer">查看官方文档 ↗</a></div>
          <button :disabled="saving === item.platform" @click="save(item)">{{ saving === item.platform ? '保存中…' : '保存设置' }}</button>
        </footer>
      </article>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { listPlatformAcquisitionTemplates, updatePlatformAcquisitionTemplate, type AcquisitionPlatformTemplate } from '@/api/acquisition'
import { notifyError, notifySuccess } from '@/utils/feedback'

type TemplateForm = AcquisitionPlatformTemplate & { authorizationUrl: string; tokenUrl: string; scopes: string; officialDocUrl: string; integrationNote: string }
const items = ref<AcquisitionPlatformTemplate[]>([])
const loading = ref(true)
const saving = ref('')
const forms = reactive<Record<string, TemplateForm>>({})
const readyCount = computed(() => items.value.filter(item => item.enabled && item.ready).length)

function form(item: AcquisitionPlatformTemplate): TemplateForm {
  return forms[item.platform] || (forms[item.platform] = {
    ...item,
    authorizationUrl: item.authorizationUrl || '', tokenUrl: item.tokenUrl || '', scopes: item.scopes || '',
    tokenMethod: item.tokenMethod || 'POST', clientIdParameter: item.clientIdParameter || 'client_id',
    clientSecretParameter: item.clientSecretParameter || 'client_secret', accessTokenField: item.accessTokenField || 'access_token',
    refreshTokenField: item.refreshTokenField || 'refresh_token', expiresInField: item.expiresInField || 'expires_in',
    officialDocUrl: item.officialDocUrl || '', integrationNote: item.integrationNote || ''
  })
}

async function save(item: AcquisitionPlatformTemplate) {
  const value = form(item)
  if (value.enabled && (!value.authorizationUrl.startsWith('https://') || !value.tokenUrl.startsWith('https://'))) {
    notifyError('', '开启平台前，授权地址和 Token 地址必须使用官方 HTTPS 地址')
    return
  }
  saving.value = item.platform
  try {
    const updated = await updatePlatformAcquisitionTemplate(item.platform, value)
    items.value[items.value.findIndex(current => current.platform === item.platform)] = updated
    delete forms[item.platform]
    notifySuccess(`${item.label} 获客授权设置已保存`)
  } catch (error) { notifyError(error, '保存失败') } finally { saving.value = '' }
}

onMounted(async () => {
  try { items.value = await listPlatformAcquisitionTemplates() }
  catch (error) { notifyError(error, '平台模板加载失败') }
  finally { loading.value = false }
})
</script>

<style scoped>
.platform-auth-admin{padding:28px;color:#172033}.hero{display:flex;justify-content:space-between;align-items:center;padding:28px 30px;border-radius:22px;color:#fff;background:radial-gradient(circle at 88% 10%,rgba(45,212,191,.34),transparent 31%),linear-gradient(128deg,#0f172a,#064e3b 62%,#0f766e);box-shadow:0 20px 50px rgba(6,78,59,.22)}.hero span{font-size:11px;font-weight:800;letter-spacing:.17em;color:#99f6e4}.hero h1{margin:8px 0 6px;font-size:29px}.hero p{margin:0;color:#ccfbf1}.hero>strong{font-size:30px;text-align:center}.hero>strong small{display:block;font-size:11px;color:#ccfbf1}.notice{margin:18px 0;padding:16px 18px;border:1px solid #a7f3d0;border-radius:15px;background:linear-gradient(135deg,#ecfdf5,#f0fdfa)}.notice p{margin:5px 0 0;color:#47675e;font-size:13px;line-height:1.6}.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:17px}.grid article{padding:22px;border:1px solid #e2e8f0;border-radius:18px;background:#fff;box-shadow:0 8px 25px rgba(15,23,42,.045);transition:.2s}.grid article:hover{transform:translateY(-2px);box-shadow:0 14px 35px rgba(15,23,42,.08)}.grid article.disabled{background:#fbfcfd}.grid article>header,.grid article>footer,.identity{display:flex;align-items:center}.grid article>header,.grid article>footer{justify-content:space-between;gap:12px}.identity{gap:11px}.identity i{display:grid;place-items:center;width:43px;height:43px;border-radius:14px;background:linear-gradient(145deg,#ccfbf1,#e6fffa);color:#087f73;font-style:normal;font-weight:800}.identity h2{margin:0;font-size:18px}.identity small{color:#94a3b8}.switch{padding:7px 12px;border:1px solid #e2e8f0;border-radius:20px;background:#f8fafc;color:#64748b}.switch.on{background:#ecfdf5;border-color:#86efac;color:#047857}.integration-note{min-height:42px;margin:16px 0 2px;padding:10px 12px;border-left:3px solid #2dd4bf;border-radius:0 8px 8px 0;background:#f0fdfa;color:#526c65;font-size:12px;line-height:1.55}.fields{display:grid;grid-template-columns:1fr 1fr;gap:12px;margin:17px 0}.fields label{display:flex;flex-direction:column;gap:6px}.fields .wide{grid-column:1/-1}.fields span{font-size:12px;font-weight:650;color:#64748b}.fields input,.fields select{min-width:0;padding:10px;border:1px solid #dce3ed;border-radius:9px;background:#fff;color:#172033;outline:none}.fields input:focus,.fields select:focus{border-color:#14b8a6;box-shadow:0 0 0 3px rgba(20,184,166,.1)}.grid footer{padding-top:16px;border-top:1px solid #eef2f7}.grid footer>div{display:flex;flex-direction:column;gap:4px}.grid footer span,.grid footer a{font-size:12px}.grid footer a{color:#0f766e;text-decoration:none}.ready{color:#047857}.waiting{color:#b45309}.grid footer>button{padding:9px 15px;border:0;border-radius:9px;background:#0f766e;color:#fff;font-weight:700}.grid footer>button:disabled{opacity:.55}.state{padding:50px;text-align:center;background:#fff;border-radius:17px;color:#64748b}@media(max-width:1050px){.grid{grid-template-columns:1fr}}@media(max-width:680px){.platform-auth-admin{padding:16px}.hero{align-items:flex-start;flex-direction:column;gap:18px}.fields{grid-template-columns:1fr}.fields .wide{grid-column:auto}}
</style>

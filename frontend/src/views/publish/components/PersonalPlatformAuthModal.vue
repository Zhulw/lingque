<template>
  <div class="auth-overlay" @click.self="emit('close')">
    <section class="auth-panel" role="dialog" aria-modal="true">
      <header class="auth-head">
        <div>
          <span class="eyebrow">PERSONAL ACCOUNT · 本机发布助手</span>
          <h2>{{ account ? '重新连接' : '连接' }}{{ platform.displayName }}个人号</h2>
          <p>登录动作在你的电脑本机完成，灵雀只同步任务状态，不保存平台密码、Cookie 或浏览器会话。</p>
        </div>
        <button class="close" type="button" aria-label="关闭" @click="emit('close')">×</button>
      </header>

      <div class="notice">
        <b>安全提示</b>
        <span>个人号没有“代替用户发布”的通用网页授权时，系统会使用官方创作者中心 + 本地助手协同。最终发布仍由你在平台页面确认。</span>
      </div>

      <div class="steps">
        <div class="step" :class="{ active: !pairing }"><i>1</i><div><b>生成配对码</b><small>在当前浏览器创建一次性连接</small></div></div>
        <div class="step" :class="{ active: pairing && pairing.status !== 'READY' }"><i>2</i><div><b>启动发布助手</b><small>打开官方{{ platform.displayName }}创作者中心并登录</small></div></div>
        <div class="step" :class="{ active: pairing?.status === 'READY' }"><i>3</i><div><b>确认连接</b><small>助手回传账号状态后即可创建发布任务</small></div></div>
      </div>

      <div v-if="!pairing" class="setup-card">
        <label>账号备注昵称<input v-model.trim="accountName" maxlength="60" :placeholder="`例如：我的${platform.displayName}号`" /></label>
        <button class="primary" type="button" :disabled="loading || !accountName" @click="createPairing">{{ loading ? '正在生成…' : (account ? '生成重连配对码' : '生成配对码') }}</button>
      </div>

      <div v-else class="pairing-card">
        <div class="pairing-status" :class="pairing.status.toLowerCase()"><span></span>{{ statusLabel }}</div>
        <div class="pairing-code"><small>一次性配对码（15 分钟内完成连接）</small><strong>{{ pairingToken }}</strong><button type="button" @click="copyToken">复制</button></div>
        <div class="pairing-id"><span>配对 ID：{{ pairing.pairingId }}</span><button type="button" @click="copyCommand">复制助手命令</button></div>
        <div class="actions"><button type="button" class="primary" @click="openOfficial">打开{{ platform.displayName }}创作者中心 ↗</button><button type="button" class="secondary" @click="refresh">刷新状态</button></div>
        <p class="hint">请在本机运行“灵雀发布助手”，粘贴配对码后完成官方登录。连接成功后 30 天内可继续接收任务；助手不会上传登录凭据。</p>
        <p v-if="pairing.lastError" class="error">{{ pairing.lastError }}</p>
      </div>

      <footer><span>配对完成后账号会显示为“已连接”，未完成连接的账号不能提交发布任务。</span><button type="button" class="secondary" @click="emit('close')">完成</button></footer>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createAssistantPairing, getAssistantPairing, type AssistantPairing, type AssistantPairingStatus, type OmnichannelAccount, type OmnichannelPlatform } from '@/api/omnichannel'

const props = defineProps<{ platform: OmnichannelPlatform; account?: OmnichannelAccount | null }>()
const emit = defineEmits<{ (event: 'close'): void; (event: 'success', account: NonNullable<AssistantPairingStatus['account']>): void }>()
const accountName = ref(props.account?.accountName || '')
const pairing = ref<AssistantPairing | AssistantPairingStatus | null>(null)
const pairingToken = ref('')
const loading = ref(false)
let timer: ReturnType<typeof setInterval> | undefined

const statusLabel = computed(() => {
  if (!pairing.value) return ''
  return ({ WAITING: '等待发布助手连接', READY: '已连接，可创建发布任务', ERROR: '连接失败', EXPIRED: '配对码已过期' } as Record<string, string>)[pairing.value.status] || pairing.value.status
})

async function createPairing() {
  loading.value = true
  try {
    const created = await createAssistantPairing({ platform: props.platform.platform, accountName: accountName.value, accountId: props.account?.id })
    pairing.value = created
    pairingToken.value = created.pairingToken
    startPolling()
  } catch (error) { ElMessage.error(error instanceof Error ? error.message : '配对码生成失败') } finally { loading.value = false }
}

function startPolling() {
  stopPolling()
  timer = setInterval(refresh, 2500)
}
function stopPolling() { if (timer) { clearInterval(timer); timer = undefined } }
async function refresh() {
  if (!pairing.value) return
  try {
    const next = await getAssistantPairing(pairing.value.pairingId)
    pairing.value = next
    if (next.status === 'READY') {
      stopPolling()
      if (next.account) emit('success', next.account)
    }
  } catch { /* keep the current state visible */ }
}
function openOfficial() { if (pairing.value) window.open(pairing.value.officialUrl, '_blank', 'noopener,noreferrer') }
async function copyToken() { if (!pairing.value) return; await navigator.clipboard?.writeText(pairingToken.value || pairing.value.pairingId); ElMessage.success('配对码已复制') }
async function copyCommand() {
  if (!pairing.value) return
  const token = pairingToken.value
  const api = `${window.location.origin}/api/v1`
  await navigator.clipboard?.writeText(`node src/index.mjs --pairing-id ${pairing.value.pairingId} --pairing-token ${token} --server ${api}`)
  ElMessage.success('助手启动命令已复制')
}
onBeforeUnmount(stopPolling)
</script>

<style scoped>
.auth-overlay{position:fixed;inset:0;z-index:2100;display:grid;place-items:center;padding:20px;background:rgba(15,23,42,.62);backdrop-filter:blur(8px)}
.auth-panel{width:min(680px,100%);overflow:hidden;border:1px solid #e2e8f0;border-radius:24px;background:#fff;box-shadow:0 28px 80px rgba(15,23,42,.28);color:#17223b}
.auth-head{display:flex;justify-content:space-between;gap:18px;padding:28px 30px 20px;border-bottom:1px solid #eef2f7}.eyebrow{font-size:11px;font-weight:900;letter-spacing:.13em;color:#0f766e}.auth-head h2{margin:8px 0 5px;font-size:25px}.auth-head p{max-width:560px;margin:0;color:#64748b;font-size:13px;line-height:1.6}.close{border:0;background:#f1f5f9;width:32px;height:32px;border-radius:50%;font-size:22px;color:#64748b;cursor:pointer}
.notice{display:flex;gap:12px;margin:20px 30px;padding:13px 15px;border:1px solid #bae6fd;border-radius:13px;background:#f0f9ff;color:#475569;font-size:12px;line-height:1.55}.notice b{color:#0369a1;white-space:nowrap}
.steps{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;padding:0 30px 20px}.step{display:flex;gap:8px;align-items:center;padding:10px;border:1px solid #e2e8f0;border-radius:12px;color:#94a3b8}.step.active{border-color:#99f6e4;background:#f0fdfa;color:#0f766e}.step i{display:grid;place-items:center;width:24px;height:24px;border-radius:50%;background:#e2e8f0;font-style:normal;font-weight:800;font-size:12px}.step.active i{background:#0f766e;color:#fff}.step b,.step small{display:block}.step b{font-size:11px}.step small{margin-top:2px;font-size:10px}
.setup-card,.pairing-card{margin:0 30px;padding:20px;border:1px solid #e2e8f0;border-radius:16px;background:#f8fafc}.setup-card label{display:flex;flex-direction:column;gap:7px;color:#64748b;font-size:12px;font-weight:700}.setup-card input{height:40px;padding:0 12px;border:1px solid #cbd5e1;border-radius:10px;background:#fff;font-size:13px;outline:none}.primary,.secondary{border:0;border-radius:10px;padding:10px 14px;font-weight:800;cursor:pointer}.primary{background:linear-gradient(135deg,#5b55e8,#129c8c);color:#fff}.secondary{border:1px solid #dbe3ef;background:#fff;color:#475569}.setup-card .primary{margin-top:14px;width:100%}.primary:disabled{opacity:.5;cursor:not-allowed}
.pairing-status{display:flex;align-items:center;gap:8px;font-weight:800;font-size:13px}.pairing-status span{width:9px;height:9px;border-radius:50%;background:#f59e0b}.pairing-status.ready{color:#047857}.pairing-status.ready span{background:#10b981}.pairing-status.error,.pairing-status.expired{color:#b91c1c}.pairing-status.error span,.pairing-status.expired span{background:#ef4444}.pairing-code{display:flex;align-items:center;gap:12px;margin:18px 0 14px;padding:14px;border:1px dashed #94a3b8;border-radius:12px;background:#fff}.pairing-code small{color:#64748b}.pairing-code strong{flex:1;overflow:hidden;color:#17223b;font:700 16px ui-monospace,monospace;text-overflow:ellipsis}.pairing-code button{border:0;background:#eef2ff;color:#4338ca;border-radius:8px;padding:7px 10px;font-weight:700;cursor:pointer}.actions{display:flex;gap:9px}.actions .primary{flex:1}.hint,.error{margin:13px 0 0;font-size:12px;line-height:1.55}.hint{color:#64748b}.error{color:#b91c1c}footer{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-top:20px;padding:16px 30px 22px;border-top:1px solid #eef2f7;color:#64748b;font-size:11px}footer .secondary{white-space:nowrap}@media(max-width:620px){.steps{grid-template-columns:1fr}.pairing-code{align-items:flex-start;flex-wrap:wrap}.pairing-code strong{flex-basis:100%}.auth-head{padding:22px}.notice,.steps,.setup-card,.pairing-card{margin-left:22px;margin-right:22px;padding-left:0;padding-right:0;border-left:0;border-right:0;border-radius:0}footer{padding-left:22px;padding-right:22px}}
.pairing-id{display:flex;align-items:center;justify-content:space-between;gap:8px;margin:-4px 0 14px;color:#64748b;font:11px ui-monospace,monospace}.pairing-id button{border:0;background:transparent;color:#4338ca;font-size:11px;font-weight:800;cursor:pointer}
</style>

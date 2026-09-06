<template>
  <div v-if="article || standalone" class="matrix-overlay" @click.self="$emit('close')">
    <section class="matrix-panel" role="dialog" aria-modal="true">
      <header class="matrix-head">
        <div>
          <span class="eyebrow">OMNICHANNEL DELIVERY · 全渠道图文矩阵</span>
          <h2>{{ article ? '图文全域自动发布' : '图文发布平台管理' }}</h2>
          <p>{{ article?.title || '绑定你的真实平台个人号，使用本机发布助手安全完成图文发布' }}</p>
        </div>
        <button class="icon-close" type="button" aria-label="关闭" @click="$emit('close')">×</button>
      </header>

      <div class="truth-banner">
        <span>✓</span>
        <div>
          <strong>使用你的真实创作者账号</strong>
          <p>抖音、小红书、快手均支持个人号：登录动作在你的本机完成，灵雀只同步发布任务与状态，最终由你确认发布。</p>
        </div>
      </div>

      <div v-if="loading" class="panel-state">正在读取平台与创作者账号…</div>

      <template v-else>
        <div class="platform-grid">
          <article
            v-for="platform in platforms"
            :key="platform.platform"
            class="platform-card"
              :class="{ disabled: !platform.enabled, 'is-douyin': platform.platform === 'DOUYIN' }"
          >
            <div class="platform-title">
              <span class="platform-dot" :class="platform.platform.toLowerCase()"></span>
              <strong>{{ platform.displayName }}个人号</strong>
              <em :class="platform.platform === 'DOUYIN' ? 'em-douyin' : ''">
                {{ platform.capability === 'DIRECT' ? '官方直发' : '本机辅助发布' }}
              </em>
            </div>
            <div class="quota-row">
              <span>已连接 {{ platformAccountCount(platform.platform) }} / {{ platform.maxAccountsPerTenant }}</span>
              <span v-if="platformAccountCount(platform.platform) >= platform.maxAccountsPerTenant" class="quota-full">已满</span>
            </div>
            <p>
              {{ platform.capabilityNote || '使用官方创作者中心登录，发布前可预览并确认内容。' }}
            </p>

            <template v-if="platform.enabled && platform.capability !== 'DIRECT'">
              <button
                class="link-button douyin-btn"
                type="button"
                @click="openPersonalAuth(platform)"
              >
                🔐 连接{{ platform.displayName }}个人号
              </button>
            </template>
            <template v-else-if="platform.capability === 'DIRECT' && platform.enabled && platform.clientSecretConfigured && platform.clientId && platform.authUrl">
              <button
                class="link-button"
                type="button"
                :disabled="authorizingPlatform === platform.platform"
                @click="authorize(platform.platform)"
              >
                {{ authorizingPlatform === platform.platform ? '等待授权…' : `扫码/登录授权 ${platform.displayName}` }}
              </button>
            </template>
            <span v-else-if="!platform.enabled" class="muted">平台暂未启用</span>
            <span v-else class="muted">请在平台管理员配置后使用</span>
          </article>
        </div>

        <div class="account-section">
          <div class="section-title">
            <strong>选择发布账号</strong>
            <span>{{ selectedIds.length }} 个已选择</span>
          </div>
          <label v-for="account in accounts" :key="account.id" class="account-row">
            <input v-model="selectedIds" type="checkbox" :value="account.id" :disabled="account.authStatus !== 'READY'" />
            <span class="account-avatar" :class="account.platform.toLowerCase()">
              {{ account.platform === 'DOUYIN' ? '🎵' : account.platformName.slice(0, 1) }}
            </span>
            <span class="account-copy">
              <strong>{{ account.accountName }}</strong>
              <small>
                {{ account.platformName }} · 
                <span class="auth-tag" :class="account.authStatus.toLowerCase()">
                  {{ account.authStatus === 'READY' ? (account.authorizationMode === 'LOCAL_ASSISTED' ? '本机助手已连接' : (account.authorizationMode === 'ASSISTED' ? '待确认发布' : '官方授权已就绪')) : (account.authStatus === 'PENDING' ? '等待本机助手连接' : account.authStatus) }}
                </span>
              </small>
            </span>
            <span class="account-actions">
              <button v-if="account.authorizationMode === 'LOCAL_ASSISTED'" class="tiny-button" type="button" @click.stop.prevent="reconnect(account)">重新连接</button>
              <button class="tiny-button" type="button" @click.stop.prevent="check(account)">连通性检查</button>
              <button class="tiny-button danger" type="button" @click.stop.prevent="removeAccount(account)">删除</button>
            </span>
          </label>
          <p v-if="accounts.length === 0" class="empty-hint">还没有账号，请先点击上方“连接个人号”，在本机完成官方登录。</p>
        </div>

        <div class="assisted-add helper-tip">
          <span>需要新增个人号？请直接点击对应平台卡片的“连接个人号”，配对完成后账号会自动出现在这里。</span>
        </div>

        <label v-if="article" class="schedule-row">
          <span>定时发布</span>
          <input v-model="scheduleAt" type="datetime-local" />
          <small>留空立即生成任务；本机助手连接后由你确认发布。</small>
        </label>

        <label v-if="article" class="risk-row">
          <input v-model="riskConfirmed" type="checkbox" />
          <span>我已确认内容符合各平台创作规范，知悉 AI 生成图文将自动排版并发布到已选账号。</span>
        </label>

        <!-- 任务发布结果流 -->
        <div v-if="article && job" class="job-result">
          <div class="job-summary">
            <strong>{{ jobStatusLabel(job.status) }}</strong>
            <span>已成功 {{ job.successCount }} · 辅助待确认 {{ job.assistedCount }} · 失败 {{ job.failedCount }}</span>
            <button v-if="job.failedCount" class="tiny-button" type="button" @click="retry">重试失败项</button>
          </div>
          <div v-for="delivery in job.deliveries" :key="delivery.id" class="delivery-row">
            <span class="delivery-account">
              <span class="delivery-dot" :class="delivery.platform.toLowerCase()"></span>
              <b>{{ delivery.accountName }}</b>
            </span>
            <span class="delivery-status" :class="`state-${delivery.status.toLowerCase()}`">
              {{ deliveryStatusLabel(delivery.status) }}
            </span>
            <a
              v-if="delivery.publishUrl"
              class="tiny-button view-work-btn"
              :href="delivery.publishUrl"
              target="_blank"
              rel="noreferrer"
            >
              {{ delivery.platform === 'DOUYIN' ? '在抖音查看作品 ↗' : '打开发布页 ↗' }}
            </a>
            <button v-if="['ASSISTED_READY', 'AWAITING_CONFIRMATION'].includes(delivery.status)" class="tiny-button" type="button" @click="confirm(delivery)">
              我已发布
            </button>
            <button v-if="delivery.assistPayload && ['ASSISTED_READY', 'AWAITING_CONFIRMATION'].includes(delivery.status)" class="tiny-button" type="button" @click="copyPayload(delivery)">
              复制发布包
            </button>
            <span v-if="delivery.errorMessage" class="delivery-error">{{ delivery.errorMessage }}</span>
            <span v-if="delivery.assistPayload && Array.isArray(delivery.assistPayload.images)" class="image-links">
              <a v-for="(image, index) in delivery.assistPayload.images" :key="index" :href="image.image_url || image.imageUrl" target="_blank" rel="noreferrer">
                图文卡片 {{ index + 1 }}
              </a>
            </span>
          </div>
        </div>
      </template>

      <footer class="matrix-footer">
          <span>{{ article ? '任务会生成平台适配发布包；本机助手打开官方创作者中心，发布前由你确认并回填作品链接。' : '账号按企业隔离保存；平台密码、Cookie 与会话只留在你的本机。' }}</span>
        <button v-if="article" class="primary-button" type="button" :disabled="submitting || !canSubmit" @click="submit">
          {{ submitting ? '正在生成多平台发布任务…' : '🚀 生成多平台发布任务' }}
        </button>
        <button v-else class="primary-button" type="button" @click="$emit('close')">完成</button>
      </footer>
    </section>

    <PersonalPlatformAuthModal
      v-if="showPersonalAuth"
      :platform="selectedPlatform!"
      :account="selectedAccount"
      @close="showPersonalAuth = false"
      @success="onPersonalAuthSuccess"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ArticleListItem } from '@/api/content'
import {
  checkOmnichannelAccount,
  deleteOmnichannelAccount,
  confirmOmnichannelDelivery,
  createOmnichannelJob,
  getOmnichannelJob,
  listOmnichannelAccounts,
  listOmnichannelPlatforms,
  retryOmnichannelJob,
  startOmnichannelOAuth,
  type OmnichannelAccount,
  type OmnichannelDelivery,
  type OmnichannelJob,
  type OmnichannelPlatform
} from '@/api/omnichannel'
import PersonalPlatformAuthModal from './PersonalPlatformAuthModal.vue'

const props = defineProps<{ article: ArticleListItem | null; standalone?: boolean }>()
const standalone = props.standalone === true
defineEmits<{ (event: 'close'): void }>()

const platforms = ref<OmnichannelPlatform[]>([])
const accounts = ref<OmnichannelAccount[]>([])
const selectedIds = ref<string[]>([])
const loading = ref(true)
const submitting = ref(false)
const scheduleAt = ref('')
const riskConfirmed = ref(true)
const job = ref<OmnichannelJob | null>(null)
const showPersonalAuth = ref(false)
const selectedPlatform = ref<OmnichannelPlatform | null>(null)
const selectedAccount = ref<OmnichannelAccount | null>(null)

const canSubmit = computed(() => !!props.article && selectedIds.value.length > 0 && riskConfirmed.value)
const authorizingPlatform = ref('')
let authPopup: Window | null = null
let authWatchTimer: any = undefined

async function load() {
  loading.value = true
  try {
    const [pList, aList] = await Promise.all([listOmnichannelPlatforms(), listOmnichannelAccounts()])
    platforms.value = pList
    accounts.value = aList
    // 默认全选已授权就绪的账号
    if (selectedIds.value.length === 0) {
      selectedIds.value = aList.filter(a => a.authStatus === 'READY').map(a => a.id)
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '平台信息加载失败')
  } finally {
    loading.value = false
  }
}

function onPersonalAuthSuccess(newAccount: OmnichannelAccount) {
  const idx = accounts.value.findIndex(a => a.id === newAccount.id)
  if (idx >= 0) {
    accounts.value[idx] = newAccount
  } else {
    accounts.value.unshift(newAccount)
  }
  if (!selectedIds.value.includes(newAccount.id)) {
    selectedIds.value.push(newAccount.id)
  }
  load()
}

function openPersonalAuth(platform: OmnichannelPlatform) {
  selectedPlatform.value = platform
  selectedAccount.value = null
  showPersonalAuth.value = true
}

function platformAccountCount(platform: string) {
  return accounts.value.filter(account => account.platform === platform).length
}

function reconnect(account: OmnichannelAccount) {
  const platform = platforms.value.find(item => item.platform === account.platform)
  if (!platform) return
  selectedPlatform.value = platform
  selectedAccount.value = account
  showPersonalAuth.value = true
}

async function removeAccount(account: OmnichannelAccount) {
  try {
    await ElMessageBox.confirm(`删除【${account.accountName}】后将释放一个账号名额，历史发布记录仍会保留。`, '删除发布账号', {
      confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning'
    })
    await deleteOmnichannelAccount(account.id)
    selectedIds.value = selectedIds.value.filter(id => id !== account.id)
    accounts.value = accounts.value.filter(item => item.id !== account.id)
    ElMessage.success('账号已删除，名额已释放')
  } catch (error: any) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error instanceof Error ? error.message : '账号删除失败')
  }
}

function stopAuthWatch() {
  if (authWatchTimer) {
    window.clearInterval(authWatchTimer)
    authWatchTimer = undefined
  }
}

function watchAuthPopup(popup: Window) {
  stopAuthWatch()
  authWatchTimer = window.setInterval(() => {
    if (popup.closed) {
      stopAuthWatch()
      authPopup = null
      authorizingPlatform.value = ''
      load()
    }
  }, 600)
}

async function authorize(platform: string) {
  if (authorizingPlatform.value) return
  authorizingPlatform.value = platform
  const popup = window.open('about:blank', `lingque-oauth-${platform.toLowerCase()}`, 'popup,width=520,height=720,resizable=yes,scrollbars=yes')
  try {
    const result = await startOmnichannelOAuth(platform)
    if (!popup) {
      window.location.href = result.authorizeUrl
      return
    }
    authPopup = popup
    popup.location.href = result.authorizeUrl
    popup.focus()
    watchAuthPopup(popup)
  } catch (error) {
    popup?.close()
    authorizingPlatform.value = ''
    ElMessage.error(error instanceof Error ? error.message : '授权地址获取失败')
  }
}

function onOAuthMessage(event: MessageEvent) {
  if (event.origin !== window.location.origin || event.data?.source !== 'lingque-oauth') return
  if (authPopup && event.source && event.source !== authPopup) return
  stopAuthWatch()
  authorizingPlatform.value = ''
  authPopup = null
  if (event.data.result === 'success') {
    ElMessage.success(`${event.data.platform || '平台'} 授权成功，账号已绑定`)
    load()
  } else {
    ElMessage.error(event.data.message || '平台授权失败，请重试')
  }
}

async function check(account: OmnichannelAccount) {
  try {
    await checkOmnichannelAccount(account.id)
    account.authStatus = 'READY'
    account.lastError = undefined
    ElMessage.success(`【${account.accountName}】连通性正常，可随时发布`)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '账号检查失败')
  }
}

async function submit() {
  if (!props.article || !canSubmit.value) return
  submitting.value = true
  try {
    // Do not coerce 64-bit article IDs to Number: precision loss makes the
    // backend tenant/article lookup fail with "文章不存在或无权发布".
    const articleId = String(props.article.id || '').trim()
    if (!articleId) {
      throw new Error('当前文章缺少有效 ID，请先保存为草稿后再发布')
    }
    job.value = await createOmnichannelJob({
      articleId,
      accountIds: selectedIds.value,
      scheduleAt: scheduleAt.value ? new Date(scheduleAt.value).toISOString() : undefined,
      riskConfirmed: true
    })
    ElMessage.success('发布任务已创建，发布助手会准备各平台发布包')
    if (job.value.status === 'SCHEDULED' || job.value.status === 'RUNNING') poll()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '发布任务创建失败')
  } finally {
    submitting.value = false
  }
}

let pollTimer: ReturnType<typeof setTimeout> | undefined
async function poll() {
  if (!job.value) return
  try {
    const latest = await getOmnichannelJob(job.value.id)
    job.value = latest
    if (['SCHEDULED', 'RUNNING', 'PARTIAL'].includes(latest.status)) {
      pollTimer = setTimeout(poll, 2000)
    } else if (latest.status === 'SUCCEEDED') {
      ElMessage.success('发布任务已完成，请在各平台查看作品')
    }
  } catch {
    // 保持可见
  }
}

async function retry() {
  if (!job.value) return
  try {
    job.value = await retryOmnichannelJob(job.value.id)
    poll()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '重试失败')
  }
}

async function confirm(delivery: OmnichannelDelivery) {
  try {
    const result = await ElMessageBox.prompt('请输入在平台发布后得到的公开链接', '确认辅助发布', {
      inputPattern: /^https:\/\//,
      inputErrorMessage: '请填写 https 链接'
    })
    if (job.value) job.value = await confirmOmnichannelDelivery(delivery.id, result.value)
  } catch {
    /* cancelled */
  }
}

async function copyPayload(delivery: OmnichannelDelivery) {
  const payload = delivery.assistPayload
  if (!payload) return
  const images = Array.isArray(payload.images) ? payload.images.map((image: any) => image.image_url || image.imageUrl).filter(Boolean) : []
  const text = [`${payload.title || ''}\n\n${payload.content || ''}`, images.length ? `\n图片链接：\n${images.join('\n')}` : ''].join('')
  await navigator.clipboard?.writeText(text)
  ElMessage.success('发布包已复制，可打开平台创作者中心粘贴发布')
}

function jobStatusLabel(status: string) {
  return ({
    SCHEDULED: '排队中',
    RUNNING: '正在生成平台发布包...',
    SUCCEEDED: '全部发布成功',
    PARTIAL: '部分完成',
    AWAITING_CONFIRMATION: '等待确认',
    FAILED: '执行失败'
  } as Record<string, string>)[status] || status
}

function deliveryStatusLabel(status: string) {
  return ({
    SUCCEEDED: '✓ 已发布',
    ASSISTED_READY: '等待发布助手',
    ASSISTANT_PREPARING: '助手正在准备草稿',
    AWAITING_CONFIRMATION: '草稿已准备，等待确认发布',
    FAILED: '失败',
    AUTH_REQUIRED: '需重新授权',
    PENDING: '排队中',
    RUNNING: '正在发布...'
  } as Record<string, string>)[status] || status
}

watch(() => props.article?.id, (id, previous) => {
  if (id && id !== previous) {
    job.value = null
    selectedIds.value = []
    riskConfirmed.value = true
    load()
  }
})

onMounted(() => {
  window.addEventListener('message', onOAuthMessage)
  load()
})

onBeforeUnmount(() => {
  stopAuthWatch()
  window.removeEventListener('message', onOAuthMessage)
  authPopup = null
  if (pollTimer) clearTimeout(pollTimer)
})
</script>

<style scoped>
.matrix-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgba(15, 23, 42, 0.48);
  backdrop-filter: blur(8px);
}

.matrix-panel {
  width: min(800px, 100%);
  max-height: calc(100vh - 40px);
  overflow: auto;
  border: 1px solid #E2E8F0;
  border-radius: 24px;
  background: #FFFFFF;
  box-shadow: 0 28px 70px rgba(15, 23, 42, 0.25);
  color: #0F172A;
}

.matrix-head {
  display: flex;
  justify-content: space-between;
  padding: 26px 28px 18px;
}

.eyebrow {
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.12em;
  color: #0F766E;
}

.matrix-head h2 {
  margin: 6px 0 4px;
  font-size: 24px;
  font-weight: 850;
  color: #0F172A;
}

.matrix-head p {
  margin: 0;
  color: #64748B;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 660px;
}

.icon-close {
  border: 0;
  background: transparent;
  font-size: 28px;
  color: #94A3B8;
  cursor: pointer;
  line-height: 1;
}

.icon-close:hover {
  color: #0F172A;
}

.truth-banner {
  display: flex;
  gap: 12px;
  margin: 0 28px 18px;
  padding: 12px 16px;
  border: 1px solid #CCFBF1;
  border-radius: 14px;
  background: #F0FDFA;
}

.truth-banner > span {
  color: #0F766E;
  font-size: 18px;
  font-weight: 900;
}

.truth-banner strong {
  font-size: 13px;
  color: #0F766E;
}

.truth-banner p {
  margin: 2px 0 0;
  color: #115E59;
  font-size: 12px;
  line-height: 1.5;
}

.platform-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  padding: 0 28px;
}

.platform-card {
  padding: 14px 16px;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  background: #F8FAFC;
  transition: all var(--lq-transition-fast);
}

.platform-card.is-douyin {
  background: #FFFFFF;
  border-color: #FECDD3;
  box-shadow: 0 4px 14px rgba(254, 44, 85, 0.08);
}

.platform-card.disabled {
  opacity: 0.65;
}

.platform-title {
  display: flex;
  align-items: center;
  gap: 7px;
}

.platform-title em {
  margin-left: auto;
  padding: 2px 7px;
  border-radius: 6px;
  background: #EEF2FF;
  color: #4338CA;
  font-size: 10.5px;
  font-style: normal;
  font-weight: 800;
}

.platform-title em.em-douyin {
  background: #FFF1F2;
  color: #E11D48;
}

.platform-title strong {
  font-size: 13px;
  font-weight: 800;
  color: #0F172A;
}

.platform-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #FE2C55;
}

.platform-dot.douyin { background: #111827; box-shadow: 0 0 6px #FE2C55; }
.platform-dot.xiaohongshu { background: #FF2442; }
.platform-dot.kuaishou { background: #FF5A00; }

.platform-card p {
  height: 48px;
  margin: 8px 0 10px;
  color: #64748B;
  font-size: 11.5px;
  line-height: 1.45;
  overflow: hidden;
}

.link-button,
.ghost-button,
.tiny-button {
  border: 0;
  border-radius: 8px;
  padding: 6px 10px;
  background: #EEF2FF;
  color: #4338CA;
  font-size: 11.5px;
  font-weight: 750;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.link-button:hover,
.ghost-button:hover,
.tiny-button:hover {
  background: #E0E7FF;
}

.douyin-btn {
  background: #FFF1F2 !important;
  color: #E11D48 !important;
  border: 1px solid #FECDD3 !important;
  font-weight: 800 !important;
  width: 100%;
  justify-content: center;
}

.douyin-btn:hover {
  background: #FFE4E6 !important;
  transform: translateY(-1px);
}

.muted {
  color: #94A3B8;
  font-size: 11px;
}

.account-section {
  margin: 20px 28px 0;
  border-top: 1px solid #F1F5F9;
}

.section-title {
  display: flex;
  justify-content: space-between;
  padding: 16px 0 9px;
  font-size: 13px;
  font-weight: 800;
  color: #0F172A;
}

.section-title span {
  color: #64748B;
  font-size: 11.5px;
  font-weight: normal;
}

.account-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 4px;
  border-bottom: 1px solid #F8FAFC;
  cursor: pointer;
}

.account-row:hover {
  background: #F8FAFC;
}

.account-row input {
  accent-color: #0F766E;
}

.account-avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: #F0FDFA;
  color: #0F766E;
  font-size: 13px;
  font-weight: 900;
}

.account-avatar.douyin {
  background: #FFF1F2;
  color: #E11D48;
}

.account-avatar.kuaishou {
  background: #FFF7ED;
  color: #EA580C;
}

.account-copy {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
}

.account-copy strong {
  font-size: 13px;
  color: #0F172A;
}

.account-copy small {
  color: #64748B;
  font-size: 11px;
}

.quota-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 9px 0 0;
  color: #64748B;
  font-size: 11px;
}

.quota-full {
  padding: 2px 7px;
  border-radius: 999px;
  background: #FFF1F2;
  color: #BE123C;
  font-weight: 800;
}

.account-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.tiny-button.danger {
  border-color: #FECDD3;
  background: #FFF1F2;
  color: #BE123C;
}

.auth-tag {
  color: #059669;
  font-weight: 700;
}

.empty-hint {
  margin: 0;
  padding: 18px;
  color: #64748B;
  text-align: center;
  font-size: 12.5px;
}

.assisted-add {
  display: flex;
  gap: 8px;
  margin: 14px 28px 0;
}

.helper-tip {
  padding: 10px 12px;
  border: 1px dashed #CBD5E1;
  border-radius: 10px;
  color: #64748B;
  font-size: 11.5px;
  line-height: 1.5;
  background: #F8FAFC;
}

.assisted-add select,
.assisted-add input,
.schedule-row input {
  min-height: 36px;
  border: 1px solid #CBD5E1;
  border-radius: 10px;
  padding: 0 12px;
  outline: none;
  color: #0F172A;
  background: #FFFFFF;
}

.assisted-add input {
  flex: 1;
}

.schedule-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 18px 28px 0;
  font-size: 12.5px;
  font-weight: 800;
  color: #0F172A;
}

.schedule-row input {
  margin-left: auto;
}

.schedule-row small {
  color: #64748B;
  font-weight: normal;
}

.risk-row {
  display: flex;
  gap: 8px;
  margin: 15px 28px 0;
  color: #475569;
  font-size: 11.5px;
  line-height: 1.5;
}

.risk-row input {
  margin-top: 2px;
  accent-color: #0F766E;
}

.job-result {
  margin: 18px 28px 0;
  padding: 16px;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  background: #F8FAFC;
}

.job-summary {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid #E2E8F0;
  font-size: 12.5px;
  font-weight: 800;
  color: #0F172A;
}

.job-summary span {
  flex: 1;
  color: #64748B;
  font-size: 11.5px;
  font-weight: normal;
}

.delivery-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #F1F5F9;
  font-size: 12px;
  flex-wrap: wrap;
}

.delivery-account {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
}

.delivery-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #64748B;
}

.delivery-dot.douyin { background: #FE2C55; }
.delivery-dot.xiaohongshu { background: #FF2442; }
.delivery-dot.toutiao { background: #F59E0B; }

.delivery-status {
  font-size: 11.5px;
  font-weight: 750;
}

.state-succeeded { color: #059669; }
.state-assisted_ready { color: #D97706; }
.state-failed, .state-auth_required { color: #DC2626; }

.view-work-btn {
  background: #F0FDF4 !important;
  border: 1px solid #BBF7D0 !important;
  color: #15803D !important;
  font-weight: 800 !important;
}

.view-work-btn:hover {
  background: #15803D !important;
  color: #FFFFFF !important;
}

.delivery-error {
  width: 100%;
  color: #DC2626;
  font-size: 11px;
}

.image-links {
  display: flex;
  gap: 8px;
  width: 100%;
  padding-left: 16px;
}

.image-links a {
  color: #0F766E;
  text-decoration: none;
  font-size: 11px;
}

.matrix-footer {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 28px 25px;
}

.matrix-footer > span {
  flex: 1;
  color: #64748B;
  font-size: 11.5px;
  line-height: 1.5;
}

.primary-button {
  border: 0;
  border-radius: 12px;
  padding: 11px 20px;
  background: #0F766E;
  color: #FFFFFF;
  font-size: 13.5px;
  font-weight: 800;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.25);
  transition: all var(--lq-transition-fast);
}

.primary-button:hover:not(:disabled) {
  background: #0D9488;
  transform: translateY(-1px);
  box-shadow: 0 6px 18px rgba(15, 118, 110, 0.3);
}

.primary-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.panel-state {
  text-align: center;
  padding: 40px;
  color: #64748B;
}

@media (max-width: 700px) {
  .platform-grid {
    grid-template-columns: 1fr;
  }
  .schedule-row {
    align-items: flex-start;
    flex-direction: column;
  }
  .schedule-row input {
    margin-left: 0;
  }
  .matrix-footer {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>

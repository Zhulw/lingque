<template>
  <div class="floating-assistant">
    <Transition name="assistant-panel">
      <section v-show="isOpen" class="assistant-panel" aria-label="灵雀 GEO 智能顾问">
        <header class="assistant-header">
          <div class="assistant-avatar"><AssistantLogo /></div>
          <div class="assistant-title">
            <div><h4>灵雀 AI 顾问</h4><span class="online-dot">在线</span></div>
            <p>懂业务、懂数据、懂 GEO 增长</p>
          </div>
          <button v-if="messages.length" class="header-button" title="开启新对话" @click="handleClearSession">
            <svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg>
          </button>
          <button class="header-button" aria-label="关闭" @click="close">
            <svg viewBox="0 0 24 24"><path d="m6 6 12 12M18 6 6 18"/></svg>
          </button>
        </header>

        <div class="context-strip">
          <span><i></i>正在协助</span><strong>{{ currentPageLabel }}</strong>
          <button @click="handleAnalyzePage">分析本页</button>
        </div>

        <div ref="bodyRef" class="assistant-body">
          <template v-if="messages.length === 0">
            <section class="welcome-card">
              <div class="welcome-logo"><AssistantLogo /></div>
              <span class="eyebrow">YOUR GEO COPILOT</span>
              <h3>{{ welcomeTitle }}</h3>
              <p>我已了解你所在的页面，可以分析数据、定位问题，也能带你完成下一步操作。</p>
            </section>

            <section v-if="briefing" class="briefing-card" :class="briefing.tone">
              <header><span>今日经营简报</span><small>实时数据</small></header>
              <strong>{{ briefing.headline }}</strong>
              <div class="briefing-metrics">
                <span><b>{{ briefing.urgentCount }}</b> 紧急</span>
                <span><b>{{ briefing.attentionCount }}</b> 待推进</span>
                <span><b>{{ briefing.actionCount }}</b> 建议</span>
              </div>
              <button v-if="briefing.focus" @click="handleBriefingFocus">分析首要问题 <i>→</i></button>
            </section>

            <section v-if="showProactiveBanner && proactiveSuggestions.length" class="proactive-banner">
              <header><span>今日行动建议</span><small>{{ proactiveSuggestions.length }} 项待关注</small></header>
              <button v-for="suggestion in proactiveSuggestions.slice(0, 3)" :key="suggestion.type"
                class="suggestion-item" @click="handleSuggestionAction(suggestion)">
                <span class="suggestion-level" :class="suggestion.level">{{ getLevelLabel(suggestion.level) }}</span>
                <span><strong>{{ suggestion.title }}</strong><small>{{ suggestion.description }}</small></span>
                <i>→</i>
              </button>
            </section>

            <div v-if="quickCommands.length" class="assistant-quick-commands">
              <button v-for="cmd in quickCommands" :key="cmd.label" class="quick-cmd" @click="send(cmd.text)">{{ cmd.label }}</button>
            </div>

            <section class="starter-section">
              <span>你可以这样问</span>
              <button v-for="question in suggestions.slice(0, 3)" :key="question" @click="send(question)">
                <span>{{ question }}</span><i>↗</i>
              </button>
            </section>
          </template>

          <div v-for="msg in messages" :key="msg.id" :class="['message-row', msg.role]">
            <div v-if="msg.role === 'assistant'" class="message-avatar"><AssistantLogo /></div>
            <div class="message-stack">
              <span class="message-author">{{ msg.role === 'assistant' ? '灵雀 AI 顾问' : '你' }}</span>
              <div v-if="msg.role === 'assistant'" class="message-content" v-html="renderMarkdown(msg.content)"></div>
              <div v-else class="message-content">{{ msg.content }}</div>
              <section v-if="msg.role === 'assistant' && msg.actionDraft" class="action-draft">
                <header>
                  <span>建议执行任务</span>
                  <i :class="msg.actionDraft.priority.toLowerCase()">{{ priorityLabel(msg.actionDraft.priority) }}</i>
                </header>
                <strong>{{ msg.actionDraft.title }}</strong>
                <p>{{ msg.actionDraft.description }}</p>
                <small>建议 {{ msg.actionDraft.dueDays }} 天内完成</small>
                <div>
                  <button :disabled="msg.taskState === 'creating' || msg.taskState === 'created'" @click="createTaskFromDraft(msg)">
                    {{ msg.taskState === 'created' ? actionDoneLabel(msg) : msg.taskState === 'creating' ? '正在执行…' : actionButtonLabel(msg) }}
                  </button>
                  <button v-if="msg.actionDraft.actionUrl" class="secondary" @click="handleDraftAction(msg)">查看相关数据</button>
                </div>
              </section>
              <div v-if="msg.role === 'assistant' && !msg.failed" class="message-tools">
                <button v-if="msg.actionUrl" class="action-primary" @click="handleActionUrl(msg)">立即去处理 <span>→</span></button>
                <button title="复制回复" @click="copyMessage(msg)">{{ copiedMessageId === msg.id ? '已复制' : '复制' }}</button>
                <button :class="{ active: msg.rating === 'helpful' }" title="有帮助" @click="rateMessage(msg, 'helpful')">👍</button>
                <button :class="{ active: msg.rating === 'unhelpful' }" title="没解决" @click="rateMessage(msg, 'unhelpful')">👎</button>
              </div>
              <div v-if="msg.failed" class="message-retry"><button @click="retryLast">重新发送</button></div>
            </div>
          </div>

          <div v-if="loading" class="message-row assistant">
            <div class="message-avatar"><AssistantLogo /></div>
            <div class="message-stack"><span class="message-author">正在分析</span><div class="message-content loading"><i></i><i></i><i></i><span>结合当前数据生成建议</span></div></div>
          </div>

          <div v-if="messages.length && !loading && aiSuggestions.length" class="follow-up">
            <span>继续追问</span>
            <button v-for="question in aiSuggestions.slice(0, 3)" :key="question" @click="send(question)">{{ question }}</button>
          </div>
        </div>

        <footer class="assistant-footer">
          <div class="input-shell">
            <textarea v-model="input" rows="1" maxlength="1000" placeholder="告诉我你想分析什么…" :disabled="loading"
              @keydown.enter.exact.prevent="send(input)"></textarea>
            <button :disabled="!input.trim() || loading" aria-label="发送" @click="send(input)">
              <svg viewBox="0 0 24 24"><path d="m5 12 14-7-4 14-3-6-7-1Z"/><path d="m12 13 7-8"/></svg>
            </button>
          </div>
          <small>AI 建议仅供参考，重要决策请结合业务实际</small>
        </footer>
      </section>
    </Transition>

    <Transition name="launcher">
      <button v-show="!isOpen" class="assistant-launcher" aria-label="打开灵雀 AI 顾问" @click="open">
        <span class="launcher-logo"><AssistantLogo /></span>
        <span class="launcher-copy"><strong>问问灵雀</strong><small>{{ launcherHint }}</small></span>
        <i v-if="proactiveSuggestions.length" class="launcher-badge">{{ Math.min(proactiveSuggestions.length, 9) }}</i>
        <span class="assistant-pulse"></span>
      </button>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { sendAssistantMessage, getProactiveSuggestions, getAssistantBriefing, clearAssistantSession, submitAssistantFeedback, executeAssistantAction, type PageData, type ProactiveSuggestion, type AssistantBriefing, type AssistantActionDraft } from '@/api/assistant'
import { ElMessage, ElMessageBox } from 'element-plus'
import { renderMarkdown } from '@/views/public-article/utils'
import { useAuthStore } from '@/stores/auth'
import AssistantLogo from './AssistantLogo.vue'

interface Message {
  id: number
  role: 'user' | 'assistant'
  content: string
  actionUrl?: string | null
  actionDraft?: AssistantActionDraft | null
  taskState?: 'idle' | 'creating' | 'created' | 'failed'
  failed?: boolean
  rating?: 'helpful' | 'unhelpful'
}

const STORAGE_KEY = 'lingque_assistant_open'
const SESSION_KEY = 'lingque_assistant_session'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const isOpen = ref(false)
const input = ref('')
const loading = ref(false)
const messages = ref<Message[]>([])
const bodyRef = ref<HTMLElement | null>(null)
const sessionId = ref('')
const aiSuggestions = ref<string[]>([])
const currentPageData = ref<PageData | null>(null)
const proactiveSuggestions = ref<ProactiveSuggestion[]>([])
const showProactiveBanner = ref(false)
const copiedMessageId = ref<number | null>(null)
const briefing = ref<AssistantBriefing | null>(null)

const emit = defineEmits<{
  (e: 'requestPageData'): void
}>()

function setPageData(data: PageData) {
  currentPageData.value = data
}

defineExpose({ setPageData })

const pageLabels: Record<string, string> = {
  dashboard: 'GEO 运营驾驶舱', monitoring: 'AI 可见度', crawler: 'AI 收录检测',
  competitor: '竞品情报', articles: '内容创作', keywords: '关键词与问题库',
  brand: '企业知识库', alert: '实时预警',
  'monitoring/records': '内容回测', settings: '设置中心',
}

const currentPageLabel = computed(() => {
  const key = Object.keys(pageLabels).find(item => route.path.includes(`/${item}`))
  return key ? pageLabels[key] : '当前工作台'
})
const welcomeTitle = computed(() => {
  const name = authStore.displayName?.trim()
  return name ? `${name}，今天想先推进什么？` : '今天想先推进什么？'
})
const launcherHint = computed(() => proactiveSuggestions.value.length
  ? `有 ${proactiveSuggestions.value.length} 条运营建议`
  : `分析${currentPageLabel.value}`)

// Page-context-aware suggestions
const pageSuggestions = computed(() => {
  const path = route.path
  if (path.includes('/dashboard')) {
    return ['帮我分析当前运营数据', '最近的可见度趋势怎么样？', '有哪些待处理的预警？']
  }
  if (path.includes('/crawler/report')) {
    return ['帮我分析这份检测报告', '这个 GEO 总分算高吗？', '报告里的风险诊断怎么解决？']
  }
  if (path.includes('/crawler')) {
    return ['AI 收录检测怎么用？', '如何提高 AI 收录覆盖率？', '报告里的各项指标代表什么？']
  }
  if (path.includes('/competitor')) {
    return ['怎么添加竞品进行监控？', '如何分析竞品的内容差距？', '竞品对标雷达图怎么看？']
  }
  if (path.includes('/alert')) {
    return ['怎么创建预警规则？', '当前有哪些活跃预警？', '预警触发后怎么处理？']
  }
  if (path.includes('/monitoring/records')) {
    return ['内容健康评分的五个维度是什么？', '怎么批量审计已有文章？', '健康分低于 60 分怎么优化？']
  }
  if (path.includes('/monitoring')) {
    return ['帮我看看最近的可见度数据', '哪个平台表现最好？', '如何提升品牌推荐率？']
  }
  if (path.includes('/articles') || path.includes('/keywords')) {
    return ['内容工坊怎么创建文章？', '怎么挖掘新的 GEO 关键词？', '如何优化已有文章？']
  }
  if (path.includes('/brand') || path.includes('/identity')) {
    return ['企业知识库怎么添加知识条目？', '知识库对 AI 可见度有什么用？', '企业认证有什么作用？']
  }
  if (path.includes('/settings') || path.includes('/members') || path.includes('/sso') || path.includes('/audit-logs')) {
    return ['设置中心包含哪些功能？', '如何配置 AI 引擎 API Key？', '组织成员和 SSO 怎么管理？']
  }
  if (path.includes('/wallet')) {
    return ['套餐额度是怎么扣减的？', '如何给账户充值？', '额度不够了怎么办？']
  }
  return ['我还有哪些额度？', '帮我看看最近的可见度数据', '内容工坊怎么创建文章？', '如何提升品牌 AI 可见度？']
})

// Use AI suggestions when available, otherwise use page-context suggestions
const suggestions = computed(() => {
  if (aiSuggestions.value.length > 0) return aiSuggestions.value
  return pageSuggestions.value
})

// Quick commands based on current page
const quickCommands = computed(() => {
  const path = route.path
  const commands: { label: string; text: string }[] = []
  if (path.includes('/dashboard')) {
    commands.push({ label: '📊 运营概览', text: '帮我分析当前驾驶舱的运营数据' })
  }
  if (path.includes('/crawler/report')) {
    commands.push({ label: '📋 报告分析', text: '帮我分析这份检测报告的数据和优化建议' })
  }
  if (path.includes('/crawler')) {
    commands.push({ label: '🔍 收录分析', text: '帮我分析 AI 收录检测的结果并给出提升建议' })
  }
  if (path.includes('/competitor')) {
    commands.push({ label: '⚔ 竞品分析', text: '帮我分析当前竞品的表现和差距' })
  }
  if (path.includes('/alert')) {
    commands.push({ label: '⚠ 预警分析', text: '帮我分析当前的预警事件和建议' })
  }
  if (path.includes('/content-health')) {
    commands.push({ label: '❤ 健康审计', text: '帮我分析内容健康评分并给出优化建议' })
  }
  if (path.includes('/articles')) {
    commands.push({ label: '✍ 写作建议', text: '给我一些 GEO 内容写作的建议' })
  }
  if (path.includes('/monitoring')) {
    commands.push({ label: '📈 可见度分析', text: '帮我详细分析品牌的 AI 可见度数据' })
  }
  if (path.includes('/settings') || path.includes('/members') || path.includes('/sso') || path.includes('/audit-logs')) {
    commands.push({ label: '⚙ 设置指引', text: '设置中心里有哪些功能，怎么用？' })
    commands.push({ label: '🔑 API Key', text: '组织 API Key 怎么创建和使用？' })
  }
  return commands.slice(0, 3)
})

function open() {
  isOpen.value = true
  localStorage.setItem(STORAGE_KEY, '1')
  nextTick(scrollToBottom)
}

function close() {
  isOpen.value = false
  localStorage.setItem(STORAGE_KEY, '0')
}

function scrollToBottom() {
  const el = bodyRef.value
  if (el) {
    el.scrollTop = el.scrollHeight
  }
}

const lastFailedText = ref('')

async function send(text: string) {
  const content = text.trim()
  if (!content || loading.value) return

  input.value = ''
  const userMsg: Message = { id: Date.now(), role: 'user', content }
  messages.value.push(userMsg)
  loading.value = true
  nextTick(scrollToBottom)

  try {
    const pageUrl = window.location.pathname
    const pageTitle = document.title
    const reply = await sendAssistantMessage(content, sessionId.value || undefined, pageUrl, pageTitle, currentPageData.value || undefined)
    messages.value.push({
      id: Date.now() + 1,
      role: 'assistant',
      content: reply.reply,
      actionUrl: reply.actionUrl || null,
      actionDraft: reply.actionDraft || null,
      taskState: 'idle'
    })
    if (reply.sessionId) {
      sessionId.value = reply.sessionId
      localStorage.setItem(SESSION_KEY, reply.sessionId)
    }
    if (reply.suggestions && reply.suggestions.length > 0) {
      aiSuggestions.value = reply.suggestions
    } else {
      aiSuggestions.value = []
    }
  } catch (err) {
    userMsg.failed = true
    lastFailedText.value = content
    messages.value.push({
      id: Date.now() + 1,
      role: 'assistant',
      content: '抱歉，服务暂时不可用，请稍后再试。您可以点击下方"重试"按钮重新发送。',
      failed: true
    })
  } finally {
    loading.value = false
    nextTick(scrollToBottom)
  }
}

function retryLast() {
  if (!lastFailedText.value) return
  // 移除失败的错误气泡
  const last = messages.value[messages.value.length - 1]
  if (last && last.failed && last.role === 'assistant') {
    messages.value.pop()
  }
  // 取消用户消息的失败标记
  for (let i = messages.value.length - 1; i >= 0; i--) {
    if (messages.value[i].role === 'user' && messages.value[i].failed) {
      messages.value[i].failed = false
      break
    }
  }
  const text = lastFailedText.value
  lastFailedText.value = ''
  send(text)
}

async function copyMessage(msg: Message) {
  try {
    await navigator.clipboard.writeText(msg.content)
    copiedMessageId.value = msg.id
    window.setTimeout(() => { if (copiedMessageId.value === msg.id) copiedMessageId.value = null }, 1600)
  } catch (e) {
    console.warn('复制回复失败:', e)
  }
}

async function rateMessage(msg: Message, rating: 'helpful' | 'unhelpful') {
  if (msg.rating === rating) return
  const index = messages.value.findIndex(item => item.id === msg.id)
  let question = ''
  for (let i = index - 1; i >= 0; i--) {
    if (messages.value[i].role === 'user') { question = messages.value[i].content; break }
  }
  const previous = msg.rating
  msg.rating = rating
  try {
    await submitAssistantFeedback({
      sessionId: sessionId.value || undefined,
      rating,
      message: msg.content,
      question: question || undefined,
      pageUrl: route.fullPath
    })
  } catch (e) {
    msg.rating = previous
    console.warn('提交助理反馈失败:', e)
  }
}

async function handleClearSession() {
  try {
    await clearAssistantSession(sessionId.value || undefined)
  } catch (e) {
    console.warn('清空会话失败:', e)
  }
  sessionId.value = ''
  localStorage.removeItem(SESSION_KEY)
  messages.value = []
  aiSuggestions.value = []
  lastFailedText.value = ''
}

function handleActionUrl(msg: Message) {
  if (msg.actionUrl) {
    router.push(msg.actionUrl)
    close()
  }
}

function handleAnalyzePage() {
  emit('requestPageData')
  setTimeout(() => {
    send('帮我分析这个页面的数据')
  }, 100)
}

function getLevelLabel(level: string) {
  const labels: Record<string, string> = {
    'high': '紧急',
    'medium': '建议',
    'low': '提示'
  }
  return labels[level] || level
}

function handleSuggestionAction(suggestion: ProactiveSuggestion) {
  if (suggestion.actionUrl) {
    router.push(suggestion.actionUrl)
    close()
  }
}

function priorityLabel(priority: AssistantActionDraft['priority']) {
  return priority === 'HIGH' ? '高优先级' : priority === 'LOW' ? '低优先级' : '中优先级'
}

function dueAtAfter(days: number) {
  const due = new Date()
  due.setDate(due.getDate() + Math.max(1, Math.min(30, days || 3)))
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${due.getFullYear()}-${pad(due.getMonth() + 1)}-${pad(due.getDate())} 18:00`
}

async function createTaskFromDraft(msg: Message) {
  if (!msg.actionDraft || msg.taskState === 'creating' || msg.taskState === 'created') return
  if (msg.actionDraft.draftId && msg.actionDraft.requiresConfirmation) {
    try {
      await ElMessageBox.confirm(
        `${msg.actionDraft.description}\n\n系统只会执行卡片中展示的操作，不会自动发送消息、发布内容或产生付费。`,
        `确认执行：${msg.actionDraft.title}`,
        { confirmButtonText: '确认执行', cancelButtonText: '暂不执行', type: 'warning' }
      )
    } catch { return }
    msg.taskState = 'creating'
    try {
      const result = await executeAssistantAction(msg.actionDraft.draftId)
      msg.taskState = 'created'
      msg.actionUrl = result.actionUrl || msg.actionDraft.actionUrl || null
      messages.value.push({
        id: Date.now() + 2,
        role: 'assistant',
        content: `✅ ${result.message}。${result.replayed ? '该操作此前已执行，本次没有重复创建。' : '执行结果已经写入企业数据。'}`,
        actionUrl: result.actionUrl || null
      })
      ElMessage.success(result.message)
    } catch (e) {
      msg.taskState = 'failed'
      ElMessage.error(e instanceof Error ? e.message : '执行失败')
    } finally { nextTick(scrollToBottom) }
    return
  }
  // 协作任务模块已下线，所有非 START_VISIBILITY_RUN 的 action draft 都直接给出提示
  msg.taskState = 'failed'
  ElMessage.warning('该操作类型已下线，建议改为前往 AI 可见度执行相应诊断')
}

function actionButtonLabel(msg: Message) {
  return msg.actionDraft?.draftId ? '确认并执行' : '加入任务清单'
}

function actionDoneLabel(msg: Message) {
  return msg.actionDraft?.draftId ? '已安全执行' : '已加入任务清单'
}

function handleDraftAction(msg: Message) {
  const actionUrl = msg.actionDraft?.actionUrl
  if (actionUrl) router.push(actionUrl)
}

function handleBriefingFocus() {
  if (!briefing.value?.focus) return
  const focus = briefing.value.focus
  send(`请分析这个首要问题并给出可执行任务：${focus.title}。${focus.description}`)
}

async function loadProactiveSuggestions() {
  try {
    const suggestions = await getProactiveSuggestions()
    proactiveSuggestions.value = suggestions
    showProactiveBanner.value = suggestions.length > 0
  } catch (e) {
    console.warn('加载主动建议失败:', e)
  }
}

async function loadBriefing() {
  try {
    briefing.value = await getAssistantBriefing()
  } catch (e) {
    briefing.value = null
    console.warn('加载 AI 顾问简报失败:', e)
  }
}

onMounted(() => {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved === '1') {
    isOpen.value = true
  }

  const savedSession = localStorage.getItem(SESSION_KEY)
  if (savedSession) {
    sessionId.value = savedSession
  }

  window.addEventListener('open-assistant-analyze', handleOpenAssistantAnalyze)
  window.addEventListener('open-assistant', open)

  loadProactiveSuggestions()
  loadBriefing()
})

onUnmounted(() => {
  window.removeEventListener('open-assistant-analyze', handleOpenAssistantAnalyze)
  window.removeEventListener('open-assistant', open)
})

function handleOpenAssistantAnalyze(event: Event) {
  const customEvent = event as CustomEvent<{ type: string; data: PageData | null }>
  if (customEvent.detail?.data) {
    currentPageData.value = customEvent.detail.data
  }
  isOpen.value = true
  setTimeout(() => {
    send('帮我分析这个报告的数据')
  }, 300)
}

// Reset AI suggestions when route changes to show page-context suggestions
watch(() => route.path, () => {
  aiSuggestions.value = []
  currentPageData.value = null
  loadProactiveSuggestions()
  loadBriefing()
})
</script>

<style scoped>
.floating-assistant{position:fixed;right:24px;bottom:24px;z-index:2500;font-family:inherit}
.assistant-panel{position:absolute;right:0;bottom:0;display:flex;width:420px;height:min(720px,calc(100vh - 48px));flex-direction:column;border-radius:20px;border:1px solid #E2E8F0;background:#FFFFFF;color:#0F172A;box-shadow:var(--lq-shadow-xl);overflow:hidden}
.assistant-header{display:flex;align-items:center;gap:12px;padding:16px 20px;border-bottom:1px solid #E2E8F0;background:#F8FAFC}
.assistant-avatar{width:36px;height:36px;border-radius:10px;background:#EEF2FF;border:1px solid #C7D2FE;display:grid;place-items:center}
.assistant-title{flex:1;min-width:0}
.assistant-title div{display:flex;align-items:center;gap:8px}
.assistant-title h4{margin:0;font-size:14.5px;font-weight:800;color:#0F172A}
.online-dot{font-size:10px;padding:1px 6px;border-radius:99px;background:#ECFDF5;color:#059669;border:1px solid #A7F3D0;font-weight:700}
.assistant-title p{margin:2px 0 0;font-size:11.5px;color:#64748B}
.header-button{width:30px;height:30px;border-radius:8px;border:1px solid #E2E8F0;background:#FFFFFF;color:#64748B;cursor:pointer;display:grid;place-items:center;transition:.15s}
.header-button:hover{background:#F1F5F9;color:#0F172A}
.header-button svg{width:15px;height:15px;stroke:currentColor;fill:none;stroke-width:2}
.context-strip{display:flex;align-items:center;gap:8px;padding:8px 16px;background:#EEF2FF;border-bottom:1px solid #E0E7FF;font-size:11.5px;color:#4338CA}
.context-strip i{width:6px;height:6px;border-radius:50%;background:#4F46E5;display:inline-block}
.context-strip strong{color:#4F46E5;font-weight:700}
.context-strip button{margin-left:auto;padding:3px 8px;border-radius:6px;background:#FFFFFF;border:1px solid #C7D2FE;color:#4F46E5;font-size:10.5px;font-weight:700;cursor:pointer}
.assistant-body{flex:1;overflow-y:auto;padding:18px;display:flex;flex-direction:column;gap:14px;background:#FFFFFF}
.welcome-card{padding:18px;border-radius:16px;background:#F8FAFC;border:1px solid #E2E8F0;text-align:center}
.welcome-logo{width:44px;height:44px;margin:0 auto 10px;border-radius:12px;background:linear-gradient(135deg,#4F46E5,#6366F1);display:grid;place-items:center;color:#FFFFFF}
.welcome-card .eyebrow{font-size:10px;font-weight:800;color:#4F46E5;letter-spacing:.08em}
.welcome-card h3{margin:4px 0 6px;font-size:15px;color:#0F172A;font-weight:800}
.welcome-card p{margin:0;font-size:12px;color:#64748B;line-height:1.55}
.briefing-card{padding:14px;border-radius:14px;background:#F8FAFC;border:1px solid #E2E8F0}
.briefing-card header{display:flex;justify-content:space-between;color:#4F46E5;font-size:11px;font-weight:800;margin-bottom:6px}
.briefing-card>strong{display:block;color:#0F172A;font-size:13px;line-height:1.45}
.briefing-metrics{display:grid;grid-template-columns:repeat(3,1fr);gap:6px;margin:10px 0}
.briefing-metrics span{padding:6px;border-radius:8px;background:#FFFFFF;border:1px solid #E2E8F0;color:#64748B;text-align:center;font-size:10.5px}
.briefing-metrics b{display:block;color:#0F172A;font-size:14px}
.briefing-card>button{width:100%;padding:8px;border-radius:8px;background:#EEF2FF;border:1px solid #C7D2FE;color:#4F46E5;font-size:11.5px;font-weight:700;cursor:pointer}
.starter-section{display:flex;flex-direction:column;gap:6px}
.starter-section>span{font-size:11px;font-weight:750;color:#64748B}
.starter-section button{display:flex;align-items:center;justify-content:space-between;padding:9px 12px;border:1px solid #E2E8F0;border-radius:10px;background:#FFFFFF;color:#334155;font-size:12px;cursor:pointer;transition:.15s}
.starter-section button:hover{background:#F8FAFC;border-color:#CBD5E1;color:#4F46E5}
.message-row{display:flex;align-items:flex-start;gap:8px}
.message-row.user{justify-content:flex-end}
.message-avatar{width:28px;height:28px;border-radius:8px;background:#EEF2FF;border:1px solid #C7D2FE;display:grid;place-items:center;flex-shrink:0}
.message-stack{display:flex;max-width:85%;flex-direction:column}
.message-author{font-size:9.5px;color:#94A3B8;margin-bottom:4px}
.message-row .message-content{padding:10px 14px;border-radius:12px;background:#F8FAFC;border:1px solid #E2E8F0;color:#334155;font-size:12.5px;line-height:1.65}
.message-row.user .message-content{background:linear-gradient(135deg,#4F46E5,#4338CA);color:#FFFFFF;font-weight:600;border:0}
.message-content :deep(strong){color:#0F172A}
.message-content :deep(a){color:#4F46E5}
.assistant-footer{padding:12px 16px;border-top:1px solid #E2E8F0;background:#F8FAFC}
.input-shell{display:flex;align-items:flex-end;gap:8px;padding:6px 6px 6px 12px;border:1px solid #E2E8F0;border-radius:12px;background:#FFFFFF}
.input-shell:focus-within{border-color:#4F46E5;box-shadow:0 0 0 3px rgba(79, 70, 229, 0.1)}
.input-shell textarea{flex:1;max-height:80px;min-height:32px;padding:6px 0;border:0;outline:0;resize:none;background:transparent;color:#0F172A;font-size:12.5px}
.input-shell textarea::placeholder{color:#94A3B8}
.input-shell button{width:32px;height:32px;border-radius:8px;background:#4F46E5;color:#FFFFFF;border:0;cursor:pointer;display:grid;place-items:center;font-weight:800}
.input-shell button:disabled{opacity:.35;cursor:not-allowed}
.assistant-launcher{display:flex;align-items:center;gap:10px;padding:8px 14px 8px 8px;border-radius:16px;background:#FFFFFF;border:1px solid #E2E8F0;box-shadow:var(--lq-shadow-lg);color:#0F172A;cursor:pointer;transition:all .2s}
.assistant-launcher:hover{transform:translateY(-2px);border-color:#CBD5E1;box-shadow:var(--lq-shadow-xl)}
.launcher-logo{width:38px;height:38px;border-radius:10px;background:linear-gradient(135deg,#4F46E5,#6366F1);display:grid;place-items:center;color:#FFFFFF}
.launcher-copy strong{display:block;font-size:13px;color:#0F172A;font-weight:800}
.launcher-copy small{font-size:10.5px;color:#4F46E5;font-weight:600}
</style>

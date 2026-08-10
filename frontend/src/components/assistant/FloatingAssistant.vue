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
import { createCollaborationTask } from '@/api/collaboration'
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
  brand: '企业知识库', flywheel: 'GEO 飞轮', alert: '实时预警',
  'content-health': '内容健康', settings: '设置中心', schema: 'Schema 工具',
  'cross-border': '跨境 GEO'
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
  if (path.includes('/content-health')) {
    return ['内容健康评分的五个维度是什么？', '怎么批量审计已有文章？', '健康分低于 60 分怎么优化？']
  }
  if (path.includes('/cross-border')) {
    return ['怎么发起跨境 AI 可见度检测？', '目前支持哪些海外市场？', '跨境检测结果怎么解读？']
  }
  if (path.includes('/schema')) {
    return ['Schema 工具怎么生成结构化数据？', '怎么把 Schema 绑定到文章？', '支持哪些 Schema 类型？']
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
  if (path.includes('/flywheel')) {
    return ['飞轮健康分是怎么计算的？', '如何开启 Autopilot 全自动托管？', '7 个阶段分别代表什么意思？', '飞轮推进后数据多久更新一次？']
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
  if (path.includes('/cross-border')) {
    commands.push({ label: '🌐 跨境建议', text: '给我一些跨境 GEO 策略建议' })
  }
  if (path.includes('/schema')) {
    commands.push({ label: '🏷 绑定 Schema', text: '帮我为文章生成并绑定合适的 Schema 标记' })
  }
  if (path.includes('/flywheel')) {
    commands.push({ label: '🔄 飞轮分析', text: '帮我分析飞轮引擎的当前状态和健康得分' })
    commands.push({ label: '🚀 推进建议', text: '飞轮健康分比较低，该怎么提升？' })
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
  msg.taskState = 'creating'
  try {
    await createCollaborationTask({
      title: `[AI顾问] ${msg.actionDraft.title}`,
      description: `${msg.actionDraft.description}\n\n优先级：${priorityLabel(msg.actionDraft.priority)}${msg.actionDraft.actionUrl ? `\n相关页面：${msg.actionDraft.actionUrl}` : ''}`,
      dueAt: dueAtAfter(msg.actionDraft.dueDays)
    })
    msg.taskState = 'created'
  } catch (e) {
    msg.taskState = 'failed'
    console.warn('创建 AI 顾问任务失败:', e)
  }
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
.floating-assistant {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 9999;
  font-family: "Noto Sans SC", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
}

.assistant-ball {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(135deg, #29a78f, #1d8a75);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 24px rgba(29, 138, 117, 0.35);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  position: relative;
}

.assistant-ball:hover {
  transform: translateY(-2px) scale(1.05);
  box-shadow: 0 12px 32px rgba(29, 138, 117, 0.45);
}

.assistant-ball svg {
  width: 26px;
  height: 26px;
}

.assistant-pulse {
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  border: 2px solid rgba(41, 167, 143, 0.35);
  animation: pulse-ring 2s infinite;
}

@keyframes pulse-ring {
  0% {
    transform: scale(1);
    opacity: 1;
  }
  100% {
    transform: scale(1.35);
    opacity: 0;
  }
}

.assistant-panel {
  width: 380px;
  height: 560px;
  max-height: calc(100vh - 48px);
  background: linear-gradient(180deg, #0f2532 0%, #0a1926 100%);
  border-radius: 20px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.45);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: #e2e8f0;
}

.assistant-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.assistant-avatar {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: linear-gradient(135deg, #29a78f, #1d8a75);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.assistant-avatar.small {
  width: 32px;
  height: 32px;
  border-radius: 10px;
}

.assistant-avatar svg {
  width: 22px;
  height: 22px;
}

.assistant-avatar.small svg {
  width: 18px;
  height: 18px;
}

.assistant-title {
  flex: 1;
  min-width: 0;
}

.assistant-title h4 {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: #fff;
}

.assistant-title span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.55);
}

.assistant-close {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  border: none;
  background: rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.7);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s ease, color 0.2s ease;
}

.assistant-clear {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  border: none;
  background: rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.7);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s ease, color 0.2s ease;
}

.assistant-clear:hover {
  background: rgba(239, 68, 68, 0.18);
  color: #f87171;
}

.assistant-clear svg {
  width: 17px;
  height: 17px;
}

.assistant-close:hover {
  background: rgba(255, 255, 255, 0.15);
  color: #fff;
}

.assistant-close svg {
  width: 18px;
  height: 18px;
}

.assistant-body {
  flex: 1;
  overflow-y: auto;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.proactive-banner {
  background: linear-gradient(135deg, rgba(41, 167, 143, 0.15), rgba(41, 167, 143, 0.05));
  border: 1px solid rgba(41, 167, 143, 0.3);
  border-radius: 12px;
  padding: 12px;
}

.banner-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.banner-icon {
  font-size: 16px;
}

.banner-title {
  font-size: 12px;
  font-weight: 600;
  color: #29a78f;
}

.banner-content {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.suggestion-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.2);
}

.suggestion-level {
  font-size: 10px;
  font-weight: 700;
  padding: 2px 6px;
  border-radius: 999px;
}

.suggestion-level.high {
  background: rgba(239, 68, 68, 0.2);
  color: #ef4444;
}

.suggestion-level.medium {
  background: rgba(245, 158, 11, 0.2);
  color: #f59e0b;
}

.suggestion-level.low {
  background: rgba(59, 130, 246, 0.2);
  color: #3b82f6;
}

.suggestion-title {
  flex: 1;
  font-size: 12px;
  color: #e2e8f0;
}

.suggestion-action {
  font-size: 11px;
  color: #29a78f;
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  transition: opacity 0.2s;
}

.suggestion-action:hover {
  opacity: 0.8;
}

.assistant-body::-webkit-scrollbar {
  width: 4px;
}

.assistant-body::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.12);
  border-radius: 999px;
}

.assistant-welcome {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.welcome-bubble {
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 14px;
  border-top-left-radius: 4px;
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.7;
  color: #e2e8f0;
  white-space: pre-wrap;
}

.assistant-suggestions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-left: 42px;
}

.assistant-suggestions button {
  text-align: left;
  padding: 10px 14px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.05);
  color: #e2e8f0;
  font-size: 13px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: space-between;
  transition: background 0.2s ease, border-color 0.2s ease;
}

.assistant-suggestions button:hover {
  background: rgba(41, 167, 143, 0.15);
  border-color: rgba(41, 167, 143, 0.4);
}

.assistant-suggestions .arrow {
  color: rgba(255, 255, 255, 0.4);
  transition: transform 0.2s ease, color 0.2s ease;
}

.assistant-suggestions button:hover .arrow {
  color: #29a78f;
  transform: translateX(3px);
}

.assistant-quick-commands {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  padding-left: 42px;
}

.assistant-quick-commands .quick-cmd {
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid rgba(41, 167, 143, 0.25);
  background: rgba(41, 167, 143, 0.08);
  color: #29a78f;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.2s ease, border-color 0.2s ease;
}

.assistant-quick-commands .quick-cmd:hover {
  background: rgba(41, 167, 143, 0.2);
  border-color: rgba(41, 167, 143, 0.5);
}

.analyze-button-section {
  padding-left: 42px;
}

.btn-analyze-page {
  width: 100%;
  padding: 10px 14px;
  border-radius: 10px;
  border: 1px solid rgba(41, 167, 143, 0.3);
  background: linear-gradient(135deg, rgba(41, 167, 143, 0.12), rgba(41, 167, 143, 0.05));
  color: #29a78f;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}

.btn-analyze-page:hover {
  background: linear-gradient(135deg, rgba(41, 167, 143, 0.2), rgba(41, 167, 143, 0.1));
  border-color: rgba(41, 167, 143, 0.5);
  transform: translateY(-1px);
}

.message {
  display: flex;
}

.message.assistant {
  flex-direction: column;
  align-items: flex-start;
}

.message.user {
  justify-content: flex-end;
}

.message-content {
  max-width: 80%;
  padding: 10px 14px;
  border-radius: 14px;
  font-size: 13px;
  line-height: 1.7;
  word-break: break-word;
  white-space: pre-wrap;
}

.message.assistant .message-content {
  white-space: normal;
}

/* 助手气泡内的 Markdown 渲染样式 */
.message-content :deep(p) {
  margin: 0 0 8px;
}

.message-content :deep(p:last-child) {
  margin-bottom: 0;
}

.message-content :deep(h1),
.message-content :deep(h2),
.message-content :deep(h3) {
  margin: 10px 0 6px;
  font-size: 14px;
  font-weight: 700;
  color: #fff;
}

.message-content :deep(ul),
.message-content :deep(ol) {
  margin: 0 0 8px;
  padding-left: 18px;
}

.message-content :deep(li) {
  margin-bottom: 4px;
}

.message-content :deep(strong) {
  color: #fff;
  font-weight: 700;
}

.message-content :deep(code) {
  background: rgba(255, 255, 255, 0.12);
  padding: 1px 5px;
  border-radius: 4px;
  font-size: 12px;
}

.message-action,
.message-retry {
  margin-top: 6px;
}

.message-action button,
.message-retry button {
  padding: 5px 12px;
  border-radius: 8px;
  border: 1px solid rgba(41, 167, 143, 0.4);
  background: rgba(41, 167, 143, 0.12);
  color: #29a78f;
  font-size: 12px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  transition: background 0.2s ease, border-color 0.2s ease;
}

.message-action button:hover,
.message-retry button:hover {
  background: rgba(41, 167, 143, 0.22);
  border-color: rgba(41, 167, 143, 0.6);
}

.message.user .message-content {
  background: linear-gradient(135deg, #29a78f, #1d8a75);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.message.assistant .message-content {
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.08);
  color: #e2e8f0;
  border-bottom-left-radius: 4px;
}

.message-content.loading {
  display: flex;
  gap: 4px;
  padding: 14px 16px;
}

.message-content.loading i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.5);
  animation: loading-dot 1.4s infinite ease-in-out both;
}

.message-content.loading i:nth-child(1) {
  animation-delay: -0.32s;
}

.message-content.loading i:nth-child(2) {
  animation-delay: -0.16s;
}

@keyframes loading-dot {
  0%, 80%, 100% {
    transform: scale(0.6);
    opacity: 0.5;
  }
  40% {
    transform: scale(1);
    opacity: 1;
  }
}

.assistant-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.assistant-footer input {
  flex: 1;
  min-width: 0;
  height: 42px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.06);
  color: #fff;
  padding: 0 14px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s ease, background 0.2s ease;
}

.assistant-footer input::placeholder {
  color: rgba(255, 255, 255, 0.35);
}

.assistant-footer input:focus {
  border-color: rgba(41, 167, 143, 0.5);
  background: rgba(255, 255, 255, 0.09);
}

.assistant-footer button {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  border: none;
  background: linear-gradient(135deg, #29a78f, #1d8a75);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.assistant-footer button:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.assistant-footer button:not(:disabled):hover {
  transform: translateY(-1px);
  opacity: 0.92;
}

.assistant-footer button svg {
  width: 18px;
  height: 18px;
}

.assistant-panel-enter-active,
.assistant-panel-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
  transform-origin: bottom right;
}

.assistant-panel-enter-from,
.assistant-panel-leave-to {
  opacity: 0;
  transform: scale(0.92) translateY(12px);
}

@media (max-width: 480px) {
  .floating-assistant {
    right: 16px;
    bottom: 16px;
  }

  .assistant-panel {
    width: calc(100vw - 32px);
    height: 520px;
    right: 16px;
    bottom: 16px;
  }
}

/* 2026 灵雀 AI 顾问：轻量、专业、客户成功导向 */
.floating-assistant{right:26px;bottom:24px;font-family:"Inter","PingFang SC","Microsoft YaHei",sans-serif}
.assistant-panel{width:430px;height:min(680px,calc(100vh - 48px));max-height:none;border:1px solid rgba(148,163,184,.24);border-radius:24px;background:#f8fafc;color:#172033;box-shadow:0 30px 80px rgba(15,23,42,.24),0 8px 24px rgba(15,23,42,.1)}
.assistant-header{gap:11px;padding:15px 16px;border:0;background:linear-gradient(125deg,#0f172a 0%,#172554 58%,#3730a3 100%);position:relative;overflow:hidden}
.assistant-header::after{content:"";position:absolute;width:160px;height:160px;right:-60px;top:-95px;border-radius:50%;background:rgba(34,211,238,.13)}
.assistant-avatar{width:44px;height:44px;padding:5px;border:1px solid rgba(255,255,255,.18);border-radius:14px;background:rgba(255,255,255,.1);backdrop-filter:blur(8px);z-index:1}
.assistant-title{z-index:1}.assistant-title>div{display:flex;align-items:center;gap:8px}.assistant-title h4{font-size:16px;letter-spacing:.01em}.assistant-title p{margin:3px 0 0;font-size:11px;color:#bfdbfe}.online-dot{display:inline-flex!important;align-items:center;gap:4px;padding:2px 7px;border-radius:999px;background:rgba(16,185,129,.16);color:#6ee7b7!important;font-size:10px!important}.online-dot::before{content:"";width:5px;height:5px;border-radius:50%;background:#34d399;box-shadow:0 0 0 3px rgba(52,211,153,.13)}
.header-button{display:grid;place-items:center;width:31px;height:31px;padding:0;border:1px solid rgba(255,255,255,.12);border-radius:9px;background:rgba(255,255,255,.08);color:#dbeafe;cursor:pointer;z-index:1}.header-button:hover{background:rgba(255,255,255,.16);color:white}.header-button svg{width:16px;height:16px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round}
.context-strip{display:flex;align-items:center;gap:7px;padding:9px 16px;border-bottom:1px solid #e8edf4;background:#fff;font-size:11px;color:#64748b}.context-strip span{display:flex;align-items:center;gap:5px}.context-strip span i{width:6px;height:6px;border-radius:50%;background:#22c55e}.context-strip strong{flex:1;color:#334155;font-size:11px}.context-strip button{padding:5px 9px;border:1px solid #c7d2fe;border-radius:7px;background:#eef2ff;color:#4f46e5;font-size:11px;font-weight:700;cursor:pointer}
.assistant-body{gap:16px;padding:17px;background:linear-gradient(180deg,#f8fafc,#f4f7fb);scroll-behavior:smooth}.assistant-body::-webkit-scrollbar-thumb{background:#cbd5e1}
.welcome-card{position:relative;padding:21px 18px 18px;border:1px solid #dbeafe;border-radius:18px;background:linear-gradient(145deg,#fff 12%,#eff6ff 66%,#eef2ff);overflow:hidden;box-shadow:0 6px 18px rgba(59,130,246,.06)}.welcome-card::after{content:"";position:absolute;width:110px;height:110px;right:-35px;bottom:-55px;border-radius:50%;background:rgba(99,102,241,.1)}.welcome-logo{width:48px;height:48px;padding:5px;margin-bottom:12px;border-radius:15px;background:linear-gradient(135deg,#172554,#4338ca)}.eyebrow{font-size:10px;font-weight:850;letter-spacing:.15em;color:#6366f1}.welcome-card h3{margin:6px 0 7px;font-size:18px;line-height:1.35;color:#172033}.welcome-card p{max-width:330px;margin:0;color:#64748b;font-size:12px;line-height:1.65}
.proactive-banner{padding:13px;border:1px solid #e2e8f0;border-radius:15px;background:#fff;box-shadow:0 3px 12px rgba(15,23,42,.035)}.proactive-banner>header{display:flex;align-items:center;justify-content:space-between;margin-bottom:9px}.proactive-banner>header span{font-size:13px;font-weight:800;color:#1e293b}.proactive-banner>header small{color:#94a3b8;font-size:10px}.suggestion-item{width:100%;display:grid;grid-template-columns:auto 1fr auto;align-items:center;gap:9px;padding:9px 8px;border:0;border-top:1px solid #f1f5f9;border-radius:0;background:#fff;text-align:left;cursor:pointer}.suggestion-item>span:nth-child(2){display:flex;min-width:0;flex-direction:column;gap:2px}.suggestion-item strong{overflow:hidden;color:#334155;font-size:12px;text-overflow:ellipsis;white-space:nowrap}.suggestion-item small{overflow:hidden;color:#94a3b8;font-size:10px;text-overflow:ellipsis;white-space:nowrap}.suggestion-item>i{color:#94a3b8}.suggestion-level{font-size:9px;padding:3px 6px}.suggestion-level.high{color:#dc2626;background:#fef2f2}.suggestion-level.medium{color:#d97706;background:#fffbeb}.suggestion-level.low{color:#2563eb;background:#eff6ff}
.assistant-quick-commands{padding:0;gap:7px}.assistant-quick-commands .quick-cmd{padding:8px 11px;border-color:#dbeafe;border-radius:9px;background:#fff;color:#334155;box-shadow:0 2px 7px rgba(15,23,42,.03)}.assistant-quick-commands .quick-cmd:hover{color:#4f46e5;border-color:#a5b4fc;background:#eef2ff}
.starter-section{display:flex;flex-direction:column;gap:7px}.starter-section>span,.follow-up>span{font-size:11px;font-weight:750;color:#94a3b8}.starter-section button{display:flex;align-items:center;justify-content:space-between;padding:11px 13px;border:1px solid #e2e8f0;border-radius:11px;background:#fff;color:#334155;text-align:left;font-size:12px;cursor:pointer;transition:.18s ease}.starter-section button:hover{transform:translateX(2px);border-color:#a5b4fc;color:#4338ca;box-shadow:0 5px 14px rgba(79,70,229,.07)}.starter-section button i{font-style:normal;color:#94a3b8}
.message-row{display:flex;align-items:flex-start;gap:8px}.message-row.user{justify-content:flex-end}.message-avatar{flex:0 0 auto;width:29px;height:29px;padding:3px;border-radius:9px;background:linear-gradient(135deg,#172554,#4338ca)}.message-stack{display:flex;max-width:86%;flex-direction:column;align-items:flex-start}.message-row.user .message-stack{align-items:flex-end}.message-author{margin:0 4px 5px;color:#94a3b8;font-size:9px;font-weight:650}.message-row .message-content{max-width:100%;padding:11px 13px;border:1px solid #e2e8f0;border-radius:4px 15px 15px 15px;background:#fff;color:#334155;font-size:12.5px;line-height:1.72;box-shadow:0 3px 10px rgba(15,23,42,.035)}.message-row.user .message-content{border:0;border-radius:15px 4px 15px 15px;background:linear-gradient(135deg,#4f46e5,#2563eb);color:#fff;box-shadow:0 6px 16px rgba(79,70,229,.18)}.message-content :deep(h1),.message-content :deep(h2),.message-content :deep(h3),.message-content :deep(strong){color:#172033}.message-content :deep(a){color:#4f46e5}.message-tools{display:flex;align-items:center;gap:5px;margin-top:6px}.message-tools button,.message-retry button{padding:4px 7px;border:1px solid transparent;border-radius:6px;background:transparent;color:#94a3b8;font-size:10px;cursor:pointer}.message-tools button:hover,.message-tools button.active{color:#4f46e5;background:#eef2ff}.message-tools .action-primary{padding:5px 9px;border-color:#c7d2fe;background:#eef2ff;color:#4338ca;font-weight:750}.message-tools .action-primary span{margin-left:3px}.message-retry{margin-top:5px}.message-retry button{color:#dc2626;background:#fef2f2}
.message-content.loading{align-items:center;color:#64748b}.message-content.loading i{background:#6366f1}.message-content.loading span{margin-left:5px;font-size:10px}.follow-up{display:flex;flex-wrap:wrap;gap:6px;padding:11px;border:1px solid #e2e8f0;border-radius:13px;background:#fff}.follow-up>span{width:100%}.follow-up button{padding:6px 9px;border:1px solid #e0e7ff;border-radius:8px;background:#f8fafc;color:#475569;font-size:10.5px;cursor:pointer}.follow-up button:hover{color:#4338ca;background:#eef2ff}
.assistant-footer{display:block;padding:11px 14px 12px;border-top:1px solid #e2e8f0;background:#fff}.input-shell{display:flex;align-items:flex-end;gap:8px;padding:7px 7px 7px 12px;border:1px solid #dbe3ee;border-radius:14px;background:#f8fafc;transition:.18s ease}.input-shell:focus-within{border-color:#818cf8;background:#fff;box-shadow:0 0 0 3px rgba(99,102,241,.1)}.input-shell textarea{flex:1;max-height:84px;min-height:34px;padding:8px 0 3px;border:0;outline:0;resize:none;background:transparent;color:#1e293b;font:inherit;font-size:12.5px}.input-shell textarea::placeholder{color:#94a3b8}.input-shell button{display:grid;place-items:center;flex:0 0 auto;width:35px;height:35px;border:0;border-radius:10px;background:linear-gradient(135deg,#4f46e5,#2563eb);color:#fff;cursor:pointer}.input-shell button:disabled{opacity:.35;cursor:not-allowed}.input-shell button svg{width:17px;height:17px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}.assistant-footer>small{display:block;margin-top:6px;text-align:center;color:#b1bac8;font-size:9px}
.assistant-launcher{position:relative;display:flex;align-items:center;gap:10px;min-width:178px;padding:8px 13px 8px 8px;border:1px solid rgba(255,255,255,.22);border-radius:18px;background:linear-gradient(125deg,#0f172a,#312e81);color:#fff;box-shadow:0 16px 38px rgba(30,41,100,.28);cursor:pointer;transition:.2s ease}.assistant-launcher:hover{transform:translateY(-3px);box-shadow:0 21px 46px rgba(30,41,100,.36)}.launcher-logo{width:43px;height:43px;padding:4px;border-radius:13px;background:rgba(255,255,255,.1)}.launcher-copy{display:flex;min-width:96px;flex-direction:column;align-items:flex-start}.launcher-copy strong{font-size:13px}.launcher-copy small{max-width:125px;margin-top:2px;overflow:hidden;color:#bfdbfe;font-size:9.5px;text-overflow:ellipsis;white-space:nowrap}.launcher-badge{position:absolute;right:-5px;top:-6px;display:grid;place-items:center;min-width:19px;height:19px;padding:0 4px;border:2px solid #fff;border-radius:999px;background:#ef4444;color:#fff;font-size:9px;font-style:normal;font-weight:800}.assistant-launcher .assistant-pulse{inset:-3px;border-radius:20px;border-color:rgba(99,102,241,.28);pointer-events:none}.launcher-enter-active,.launcher-leave-active{transition:.2s}.launcher-enter-from,.launcher-leave-to{opacity:0;transform:scale(.9)}
@media(max-width:480px){.floating-assistant{right:10px;bottom:10px}.assistant-panel{width:calc(100vw - 20px);height:calc(100dvh - 20px);border-radius:20px}.assistant-launcher{min-width:0}.launcher-copy{display:none}.assistant-body{padding:14px}.message-stack{max-width:88%}}
.briefing-card{padding:14px;border:1px solid #dbeafe;border-radius:16px;background:linear-gradient(145deg,#fff,#f5f8ff);box-shadow:0 8px 22px rgba(30,64,175,.06)}
.briefing-card.risk{border-color:#fecaca;background:linear-gradient(145deg,#fff,#fff7f7)}
.briefing-card.attention{border-color:#fde68a;background:linear-gradient(145deg,#fff,#fffdf5)}
.briefing-card.healthy{border-color:#bbf7d0;background:linear-gradient(145deg,#fff,#f5fff8)}
.briefing-card header{display:flex;align-items:center;justify-content:space-between;margin-bottom:7px;color:#475569;font-size:11px;font-weight:700}.briefing-card header small{color:#94a3b8;font-weight:500}
.briefing-card>strong{display:block;color:#172033;font-size:14px;line-height:1.45}.briefing-metrics{display:grid;grid-template-columns:repeat(3,1fr);gap:7px;margin:11px 0}.briefing-metrics span{padding:7px;border-radius:9px;background:rgba(255,255,255,.8);color:#64748b;text-align:center;font-size:10px}.briefing-metrics b{display:block;color:#1e293b;font-size:15px}
.briefing-card>button{width:100%;padding:8px 10px;border:0;border-radius:9px;background:#eef2ff;color:#4338ca;font-size:11px;font-weight:700;cursor:pointer}.briefing-card>button i{float:right;font-style:normal}
.action-draft{width:100%;margin-top:8px;padding:12px;border:1px solid #c7d2fe;border-radius:14px;background:linear-gradient(145deg,#fff,#f5f7ff);box-sizing:border-box}.action-draft header{display:flex;align-items:center;justify-content:space-between;margin-bottom:7px;color:#6366f1;font-size:10px;font-weight:800}.action-draft header i{padding:3px 7px;border-radius:999px;background:#fef3c7;color:#92400e;font-style:normal}.action-draft header i.high{background:#fee2e2;color:#b91c1c}.action-draft header i.low{background:#dcfce7;color:#166534}.action-draft>strong{display:block;color:#1e293b;font-size:12px}.action-draft>p{margin:5px 0;color:#64748b;font-size:10.5px;line-height:1.55}.action-draft>small{color:#94a3b8;font-size:9.5px}.action-draft>div{display:flex;gap:7px;margin-top:9px}.action-draft button{flex:1;padding:7px 9px;border:0;border-radius:8px;background:#4f46e5;color:#fff;font-size:10.5px;font-weight:700;cursor:pointer}.action-draft button.secondary{border:1px solid #dbe3ee;background:#fff;color:#475569}.action-draft button:disabled{opacity:.58;cursor:not-allowed}
</style>

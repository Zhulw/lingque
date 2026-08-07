<template>
  <div class="floating-assistant">
    <Transition name="assistant-panel">
      <div v-show="isOpen" class="assistant-panel">
        <div class="assistant-header">
          <div class="assistant-avatar">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path
                d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-1-13h2v6h-2zm0 8h2v2h-2z"
                fill="currentColor"
              />
            </svg>
          </div>
          <div class="assistant-title">
            <h4>GEO 运营小助理</h4>
            <span>24 小时实时响应，为您出谋划策</span>
          </div>
          <button
            v-if="messages.length > 0"
            class="assistant-clear"
            type="button"
            title="清空对话"
            @click="handleClearSession"
          >
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M3 6h18M8 6V4a1 1 0 011-1h6a1 1 0 011 1v2m3 0v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6h14zM10 11v6M14 11v6" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
          <button class="assistant-close" aria-label="关闭" @click="close">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path
                d="M18.3 5.71a.996.996 0 00-1.41 0L12 10.59 7.11 5.7A.996.996 0 105.7 7.11L10.59 12 5.7 16.89a.996.996 0 101.41 1.41L12 13.41l4.89 4.89a.996.996 0 101.41-1.41L13.41 12l4.89-4.89a.996.996 0 000-1.4z"
                fill="currentColor"
              />
            </svg>
          </button>
        </div>

        <div ref="bodyRef" class="assistant-body">
          <div v-if="showProactiveBanner && proactiveSuggestions.length > 0" class="proactive-banner">
            <div class="banner-header">
              <span class="banner-icon">💡</span>
              <span class="banner-title">智能建议</span>
            </div>
            <div class="banner-content">
              <div v-for="(suggestion, index) in proactiveSuggestions.slice(0, 3)" :key="index" class="suggestion-item">
                <span class="suggestion-level" :class="suggestion.level">{{ getLevelLabel(suggestion.level) }}</span>
                <span class="suggestion-title">{{ suggestion.title }}</span>
                <button class="suggestion-action" @click="handleSuggestionAction(suggestion)">查看 →</button>
              </div>
            </div>
          </div>

          <div class="assistant-welcome">
            <div class="assistant-avatar small">
              <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path
                  d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-1-13h2v6h-2zm0 8h2v2h-2z"
                  fill="currentColor"
                />
              </svg>
            </div>
            <div class="welcome-bubble">
              <p>Hi，我是您的“GEO 运营”小助理，我可以 24 小时实时响应，为您出谋划策~</p>
            </div>
          </div>

          <div class="assistant-suggestions">
            <button
              v-for="question in suggestions"
              :key="question"
              type="button"
              @click="send(question)"
            >
              {{ question }}
              <span class="arrow">→</span>
            </button>
          </div>

          <div v-if="quickCommands.length > 0" class="assistant-quick-commands">
            <button
              v-for="cmd in quickCommands"
              :key="cmd.label"
              type="button"
              class="quick-cmd"
              @click="send(cmd.text)"
            >
              {{ cmd.label }}
            </button>
          </div>

          <div class="analyze-button-section">
            <button class="btn-analyze-page" type="button" @click="handleAnalyzePage">
              🔍 分析当前页面数据
            </button>
          </div>

          <div
            v-for="msg in messages"
            :key="msg.id"
            :class="['message', msg.role === 'user' ? 'user' : 'assistant']"
          >
            <div v-if="msg.role === 'assistant'" class="message-content" v-html="renderMarkdown(msg.content)"></div>
            <div v-else class="message-content">{{ msg.content }}</div>
            <div v-if="msg.role === 'assistant' && msg.actionUrl" class="message-action">
              <button type="button" @click="handleActionUrl(msg)">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M7 17L17 7"/><polyline points="8 7 17 7 17 16"/></svg>
                去处理
              </button>
            </div>
            <div v-if="msg.failed" class="message-retry">
              <button type="button" @click="retryLast">重试</button>
            </div>
          </div>

          <div v-if="loading" class="message assistant">
            <div class="message-content loading">
              <i></i><i></i><i></i>
            </div>
          </div>
        </div>

        <div class="assistant-footer">
          <input
            v-model="input"
            type="text"
            placeholder="请输入您的问题，我来为您解答…"
            :disabled="loading"
            @keydown.enter.prevent="send(input)"
          />
          <button
            type="button"
            :disabled="!input.trim() || loading"
            aria-label="发送"
            @click="send(input)"
          >
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path
                d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"
                fill="currentColor"
              />
            </svg>
          </button>
        </div>
      </div>
    </Transition>

    <button
      v-show="!isOpen"
      type="button"
      class="assistant-ball"
      aria-label="打开运营小助理"
      @click="open"
    >
      <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
        <path
          d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-1-13h2v6h-2zm0 8h2v2h-2z"
          fill="currentColor"
        />
      </svg>
      <span class="assistant-pulse"></span>
    </button>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { sendAssistantMessage, getProactiveSuggestions, clearAssistantSession, type PageData, type ProactiveSuggestion } from '@/api/assistant'
import { renderMarkdown } from '@/views/public-article/utils'

interface Message {
  id: number
  role: 'user' | 'assistant'
  content: string
  actionUrl?: string | null
  failed?: boolean
}

const STORAGE_KEY = 'lingque_assistant_open'
const SESSION_KEY = 'lingque_assistant_session'

const route = useRoute()
const router = useRouter()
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

const emit = defineEmits<{
  (e: 'requestPageData'): void
}>()

function setPageData(data: PageData) {
  currentPageData.value = data
}

defineExpose({ setPageData })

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
      actionUrl: reply.actionUrl || null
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

async function loadProactiveSuggestions() {
  try {
    const suggestions = await getProactiveSuggestions()
    proactiveSuggestions.value = suggestions
    showProactiveBanner.value = suggestions.length > 0
  } catch (e) {
    console.warn('加载主动建议失败:', e)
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

  loadProactiveSuggestions()
})

onUnmounted(() => {
  window.removeEventListener('open-assistant-analyze', handleOpenAssistantAnalyze)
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
</style>

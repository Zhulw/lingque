<template>
  <section class="image-studio">
    <button class="studio-trigger" type="button" @click="expanded = !expanded">
      <span class="trigger-icon">✦</span>
      <span>
        <strong>AI 视觉工作室</strong>
        <small>封面、段落配图、平台尺寸和品牌风格</small>
      </span>
      <span class="trigger-meta">{{ stats.succeeded }} 张素材 · {{ expanded ? '收起' : '展开' }}</span>
    </button>

    <div v-if="expanded" class="studio-body">
      <header class="studio-head">
        <div>
          <span class="studio-eyebrow">IMAGE COPILOT</span>
          <h3>让每一段内容都有对应画面</h3>
          <p>AI 会先生成可编辑的配图方案，确认后才消耗生图额度。</p>
        </div>
        <span class="compliance-chip">AI生成·创意示意图</span>
      </header>

      <div class="studio-config">
        <label>
          <span>发布平台</span>
          <select v-model="config.platform">
            <option value="GENERAL">通用内容</option>
            <option value="CTRIP">携程笔记</option>
            <option value="XIAOHONGSHU">小红书</option>
            <option value="WECHAT">微信公众号</option>
            <option value="WEBSITE">品牌官网</option>
          </select>
        </label>
        <label>
          <span>视觉风格</span>
          <select v-model="config.style">
            <option value="TRAVEL_PHOTO">真实旅行摄影</option>
            <option value="PREMIUM_COMMERCIAL">高级商业摄影</option>
            <option value="SOCIAL_NOTE">旅行种草笔记</option>
            <option value="CHINESE_ILLUSTRATION">现代国风插画</option>
            <option value="HAND_DRAWN_MAP">手绘攻略地图</option>
          </select>
        </label>
        <label>
          <span>品牌模板</span>
          <select v-model="config.brandTemplateId">
            <option value="">不使用模板</option>
            <option v-for="item in templates" :key="item.id" :value="item.id">{{ item.name }}</option>
          </select>
        </label>
        <label>
          <span>规划数量</span>
          <select v-model.number="config.count">
            <option :value="2">2 张</option>
            <option :value="3">3 张</option>
            <option :value="4">4 张</option>
            <option :value="6">6 张</option>
          </select>
        </label>
      </div>

      <div class="studio-actions">
        <button class="plan-btn" type="button" :disabled="planning || !content.trim()" @click="buildPlan">
          {{ planning ? '正在分析文章…' : '智能生成配图方案' }}
        </button>
        <button class="ghost-btn" type="button" @click="showManual = !showManual">自定义生图</button>
        <button class="ghost-btn" type="button" @click="showTemplate = !showTemplate">品牌模板</button>
        <span>已插入 {{ stats.usedCount }} 次 · 预估成本 ¥{{ Number(stats.estimatedCost || 0).toFixed(2) }}</span>
      </div>

      <div v-if="showManual" class="manual-panel">
        <textarea v-model="manual.prompt" rows="3" placeholder="描述想要的画面：主体、地点、时间、构图和氛围……" />
        <div class="manual-row">
          <input v-model="manual.altText" placeholder="图片描述（用于无障碍与 SEO）" />
          <select v-model="manual.useType">
            <option value="COVER">文章封面</option>
            <option value="SECTION">段落插图</option>
          </select>
          <select v-model="manual.size">
            <option value="1024*1024">方形 1:1</option>
            <option value="720*1280">竖版 9:16</option>
            <option value="1280*720">横版 16:9</option>
          </select>
          <button class="plan-btn" type="button" :disabled="!manual.prompt.trim()" @click="generateManual">开始生成</button>
        </div>
      </div>

      <form v-if="showTemplate" class="template-panel" @submit.prevent="saveTemplate">
        <input v-model="templateForm.name" required placeholder="模板名称，例如：灵雀翡翠旅行风" />
        <input v-model="templateForm.primaryColor" placeholder="品牌主色，例如 #0f766e" />
        <textarea v-model="templateForm.stylePrompt" required rows="2" placeholder="品牌光线、色彩、构图和质感要求" />
        <button class="ghost-btn" type="submit">保存品牌模板</button>
      </form>

      <p v-if="error" class="studio-error">{{ error }}</p>

      <div v-if="tasks.length" class="asset-grid">
        <article v-for="task in tasks" :key="task.id" class="asset-card" :class="task.status.toLowerCase()">
          <div class="asset-visual">
            <img v-if="task.status === 'SUCCEEDED' && previewUrls[task.id]" :src="previewUrls[task.id]" :alt="task.altText || 'AI配图'" />
            <div v-else-if="task.status === 'QUEUED' || task.status === 'RUNNING'" class="generating-state">
              <span class="pulse-orb" />
              <strong>{{ task.status === 'QUEUED' ? '等待生成' : '正在绘制' }}</strong>
              <small>通常需要 20–90 秒</small>
            </div>
            <div v-else class="planned-state">
              <span>{{ task.useType === 'COVER' ? '封面' : '插图' }}</span>
              <strong>{{ task.insertAfter || '自定义位置' }}</strong>
            </div>
            <span class="asset-size">{{ task.size.replace('*', ' × ') }}</span>
          </div>
          <div class="asset-info">
            <div class="asset-title">
              <strong>{{ task.altText || 'AI 文章配图' }}</strong>
              <span :class="['status-dot', task.status.toLowerCase()]">{{ statusLabel(task.status) }}</span>
            </div>
            <textarea v-if="task.status === 'PLANNED'" v-model="task.prompt" rows="4" />
            <p v-else class="asset-prompt">{{ task.prompt }}</p>
            <p v-if="task.errorMessage" class="studio-error">{{ task.errorMessage }}</p>
            <div class="asset-actions">
              <button v-if="task.status === 'PLANNED'" type="button" @click="generatePlanned(task)">确认生成</button>
              <button v-if="task.status === 'SUCCEEDED'" type="button" @click="insertTask(task)">插入正文</button>
              <button v-if="task.status === 'SUCCEEDED' || task.status === 'FAILED'" type="button" @click="regenerate(task)">重新生成</button>
              <a v-if="task.status === 'SUCCEEDED' && previewUrls[task.id]" :href="previewUrls[task.id]" :download="`${task.altText || 'AI配图'}.png`">下载</a>
              <button type="button" class="danger-link" @click="removeTask(task)">删除</button>
            </div>
            <small class="disclosure">{{ task.aiDisclosure }}</small>
          </div>
        </article>
      </div>

      <div v-else class="studio-empty">
        <span>✦</span>
        <strong>还没有配图方案</strong>
        <p>点击“智能生成配图方案”，AI 将识别封面和重点段落。</p>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onBeforeUnmount, reactive, ref, watch } from 'vue'
import {
  createArticleImageTask,
  createBrandImageTemplate,
  deleteArticleImageTask,
  getArticleImageStats,
  getArticleImageTask,
  getArticleImages,
  getBrandImageTemplates,
  markArticleImageUsed,
  planArticleImages,
  regenerateArticleImage,
  type ArticleImageStatus,
  type ArticleImageTask,
  type BrandImageTemplate
} from '@/api/content'
import { getFileObjectUrl } from '@/api/file'
import { notifyError, notifySuccess } from '@/utils/feedback'

const props = defineProps<{ articleId: string; title: string; summary: string; content: string }>()
const emit = defineEmits<{ insert: [payload: { markdown: string; insertAfter?: string; useType: string }] }>()

const expanded = ref(false)
const planning = ref(false)
const showManual = ref(false)
const showTemplate = ref(false)
const error = ref('')
const tasks = ref<ArticleImageTask[]>([])
const templates = ref<BrandImageTemplate[]>([])
const previewUrls = reactive<Record<string, string>>({})
const stats = reactive({ total: 0, succeeded: 0, failed: 0, usedCount: 0, estimatedCost: 0, costCurrency: 'CNY' })
const config = reactive({ platform: 'CTRIP', style: 'TRAVEL_PHOTO', brandTemplateId: '', count: 3 })
const manual = reactive({ prompt: '', altText: '', useType: 'SECTION', size: '1024*1024' })
const templateForm = reactive({ name: '', primaryColor: '#0f766e', stylePrompt: '' })
let pollTimer: number | undefined

async function load() {
  if (!props.articleId) return
  try {
    const [imageItems, imageStats, brandTemplates] = await Promise.all([
      getArticleImages(props.articleId), getArticleImageStats(props.articleId), getBrandImageTemplates()
    ])
    tasks.value = imageItems
    Object.assign(stats, imageStats)
    templates.value = brandTemplates
    await hydratePreviews(imageItems)
    schedulePolling()
  } catch (e: any) {
    error.value = e?.message || '图片素材加载失败'
  }
}

async function hydratePreviews(items: ArticleImageTask[]) {
  for (const task of items) {
    if (task.status !== 'SUCCEEDED' || !task.imageUrl || previewUrls[task.id]) continue
    try { previewUrls[task.id] = await getFileObjectUrl(task.imageUrl) } catch { /* 单图失败不阻断列表 */ }
  }
}

async function buildPlan() {
  planning.value = true
  error.value = ''
  try {
    await planArticleImages(props.articleId, {
      title: props.title, summary: props.summary, content: props.content, count: config.count,
      platform: config.platform, style: config.style,
      brandTemplateId: config.brandTemplateId ? Number(config.brandTemplateId) : undefined
    })
    await load()
    notifySuccess('配图方案已生成，请确认提示词后开始生图')
  } catch (e: any) {
    error.value = e?.message || '配图方案生成失败'
  } finally { planning.value = false }
}

async function generatePlanned(task: ArticleImageTask) {
  await submitGeneration({
    prompt: task.prompt, negativePrompt: task.negativePrompt, altText: task.altText,
    insertAfter: task.insertAfter, useType: task.useType, platform: task.platform,
    style: task.style, size: task.size, sourceTaskId: Number(task.id)
  })
}

async function generateManual() {
  await submitGeneration({
    prompt: manual.prompt, altText: manual.altText, useType: manual.useType,
    platform: config.platform, style: config.style, size: manual.size,
    brandTemplateId: config.brandTemplateId ? Number(config.brandTemplateId) : undefined
  })
  manual.prompt = ''
}

async function submitGeneration(payload: Parameters<typeof createArticleImageTask>[1]) {
  error.value = ''
  try {
    const created = await createArticleImageTask(props.articleId, payload)
    tasks.value.unshift(created)
    schedulePolling()
    notifySuccess('生图任务已提交，可继续编辑文章')
  } catch (e: any) {
    error.value = e?.message || '生图任务提交失败'
    notifyError(e, '生图任务提交失败')
  }
}

async function regenerate(task: ArticleImageTask) {
  try {
    const created = await regenerateArticleImage(task.id)
    tasks.value.unshift(created)
    schedulePolling()
    notifySuccess('已提交重新生成')
  } catch (e: any) { notifyError(e, '重新生成失败') }
}

async function removeTask(task: ArticleImageTask) {
  try {
    await deleteArticleImageTask(task.id)
    tasks.value = tasks.value.filter(item => item.id !== task.id)
    if (previewUrls[task.id]) URL.revokeObjectURL(previewUrls[task.id])
    delete previewUrls[task.id]
  } catch (e: any) { notifyError(e, '删除失败') }
}

async function insertTask(task: ArticleImageTask) {
  if (!task.imageUrl) return
  const markdown = `![${task.altText || 'AI生成配图'}](${task.imageUrl})\n\n> ${task.aiDisclosure}`
  try {
    await markArticleImageUsed(task.id)
    emit('insert', { markdown, insertAfter: task.insertAfter, useType: task.useType })
    stats.usedCount += 1
    notifySuccess(task.useType === 'COVER' ? '封面已插入文章开头' : '图片已插入对应段落')
  } catch (e: any) { notifyError(e, '图片插入失败') }
}

async function saveTemplate() {
  try {
    const saved = await createBrandImageTemplate({ ...templateForm, platform: config.platform })
    templates.value.unshift(saved)
    config.brandTemplateId = saved.id
    templateForm.name = ''; templateForm.stylePrompt = ''
    showTemplate.value = false
    notifySuccess('品牌视觉模板已保存')
  } catch (e: any) { notifyError(e, '模板保存失败') }
}

function schedulePolling() {
  if (pollTimer) window.clearInterval(pollTimer)
  if (!tasks.value.some(item => ['QUEUED', 'RUNNING'].includes(item.status))) return
  pollTimer = window.setInterval(pollActive, 2200)
}

async function pollActive() {
  const active = tasks.value.filter(item => ['QUEUED', 'RUNNING'].includes(item.status))
  if (!active.length) { if (pollTimer) window.clearInterval(pollTimer); pollTimer = undefined; return }
  await Promise.all(active.map(async item => {
    try {
      const latest = await getArticleImageTask(item.id)
      const index = tasks.value.findIndex(task => task.id === item.id)
      if (index >= 0) tasks.value[index] = latest
      if (latest.status === 'SUCCEEDED') await hydratePreviews([latest])
    } catch { /* 下一轮继续 */ }
  }))
  Object.assign(stats, await getArticleImageStats(props.articleId))
}

function statusLabel(status: ArticleImageStatus) {
  return ({ PLANNED: '待确认', QUEUED: '排队中', RUNNING: '生成中', SUCCEEDED: '已完成', FAILED: '失败' })[status]
}

watch(() => props.articleId, load, { immediate: true })
onBeforeUnmount(() => {
  if (pollTimer) window.clearInterval(pollTimer)
  Object.values(previewUrls).forEach(url => URL.revokeObjectURL(url))
})
</script>

<style scoped>
.image-studio { margin: 18px 0; border: 1px solid rgba(15,118,110,.18); border-radius: 20px; overflow: hidden; background: linear-gradient(145deg,#f8fffd,#f3faf8); box-shadow: 0 16px 38px rgba(15,78,72,.08); }
.studio-trigger { width: 100%; border: 0; padding: 17px 20px; display: flex; align-items: center; gap: 13px; text-align: left; color: #123c38; background: transparent; cursor: pointer; }
.studio-trigger strong,.studio-trigger small { display:block; }.studio-trigger small { color:#64807c; margin-top:3px; }.trigger-icon { display:grid; place-items:center; width:38px; height:38px; border-radius:13px; color:white; background:linear-gradient(135deg,#0f766e,#14b8a6); box-shadow:0 8px 18px rgba(15,118,110,.25); }.trigger-meta { margin-left:auto; font-size:12px; color:#52736f; }
.studio-body { border-top:1px solid rgba(15,118,110,.12); padding:22px; }.studio-head { display:flex; justify-content:space-between; gap:20px; align-items:flex-start; }.studio-eyebrow { color:#0f766e; font-size:11px; letter-spacing:.14em; font-weight:800; }.studio-head h3 { margin:5px 0; font-size:22px; color:#123c38; }.studio-head p { margin:0; color:#65817d; }.compliance-chip { white-space:nowrap; padding:7px 11px; border-radius:999px; background:#e3f6f1; color:#0f766e; font-size:12px; font-weight:700; }
.studio-config { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:12px; margin:20px 0 14px; }.studio-config label>span { display:block; margin-bottom:6px; font-size:12px; color:#57746f; }.studio-config select,.manual-panel input,.manual-panel select,.manual-panel textarea,.template-panel input,.template-panel textarea { width:100%; box-sizing:border-box; border:1px solid #cfe2df; border-radius:11px; padding:10px 12px; background:white; color:#173f3b; outline:none; }.studio-config select:focus,.manual-panel :focus,.template-panel :focus { border-color:#14b8a6; box-shadow:0 0 0 3px rgba(20,184,166,.12); }
.studio-actions { display:flex; align-items:center; flex-wrap:wrap; gap:9px; }.studio-actions>span { margin-left:auto; color:#718985; font-size:12px; }.plan-btn,.ghost-btn,.asset-actions button,.asset-actions a { border:0; border-radius:10px; padding:9px 13px; font-weight:700; cursor:pointer; text-decoration:none; }.plan-btn { color:white; background:linear-gradient(135deg,#0f766e,#14b8a6); }.plan-btn:disabled { opacity:.55; cursor:not-allowed; }.ghost-btn,.asset-actions button,.asset-actions a { background:white; color:#1b5f58; border:1px solid #cfe2df; }
.manual-panel,.template-panel { margin-top:14px; padding:14px; border-radius:14px; background:rgba(255,255,255,.72); border:1px solid #dcece9; }.manual-row { display:grid; grid-template-columns:2fr 1fr 1fr auto; gap:9px; margin-top:9px; }.template-panel { display:grid; grid-template-columns:1.2fr .8fr 2fr auto; gap:9px; align-items:start; }
.asset-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:15px; margin-top:18px; }.asset-card { overflow:hidden; border-radius:17px; border:1px solid #d9e9e6; background:white; box-shadow:0 10px 24px rgba(25,77,70,.06); }.asset-visual { height:210px; position:relative; overflow:hidden; background:linear-gradient(145deg,#dff4ef,#edf8f5); }.asset-visual img { width:100%; height:100%; object-fit:cover; }.asset-size { position:absolute; right:9px; top:9px; padding:4px 7px; border-radius:7px; color:white; background:rgba(10,45,42,.68); font-size:10px; }.planned-state,.generating-state { height:100%; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:8px; color:#315f5a; }.planned-state span { padding:5px 9px; border-radius:999px; background:#0f766e; color:white; font-size:11px; }.pulse-orb { width:30px; height:30px; border-radius:50%; background:#14b8a6; box-shadow:0 0 0 0 rgba(20,184,166,.4); animation:pulse 1.5s infinite; }.generating-state small { color:#78908d; }
.asset-info { padding:14px; }.asset-title { display:flex; justify-content:space-between; gap:8px; align-items:center; }.status-dot { font-size:11px; padding:4px 7px; border-radius:999px; background:#eef4f3; color:#667f7b; }.status-dot.succeeded { color:#08745f; background:#e2f8f1; }.status-dot.failed { color:#b42318; background:#fff0ee; }.asset-info textarea { width:100%; box-sizing:border-box; margin-top:10px; border:1px solid #d6e6e3; border-radius:10px; padding:9px; resize:vertical; }.asset-prompt { color:#617c78; font-size:12px; line-height:1.55; display:-webkit-box; -webkit-line-clamp:3; -webkit-box-orient:vertical; overflow:hidden; }.asset-actions { display:flex; flex-wrap:wrap; gap:7px; margin-top:12px; }.asset-actions .danger-link { color:#b42318; }.disclosure { display:block; color:#8b9e9b; margin-top:10px; }.studio-error { color:#b42318; font-size:12px; }.studio-empty { margin-top:18px; padding:35px; text-align:center; border:1px dashed #bddbd6; border-radius:15px; color:#66827d; }.studio-empty>span { font-size:25px; color:#14b8a6; }.studio-empty strong { display:block; color:#285b55; margin:7px; }.studio-empty p { margin:0; }
@keyframes pulse { 70% { box-shadow:0 0 0 15px rgba(20,184,166,0); } 100% { box-shadow:0 0 0 0 rgba(20,184,166,0); } }
@media (max-width:900px) { .studio-config { grid-template-columns:repeat(2,1fr); }.asset-grid { grid-template-columns:1fr; }.manual-row,.template-panel { grid-template-columns:1fr 1fr; } }
@media (max-width:560px) { .studio-body { padding:16px; }.studio-head { flex-direction:column; }.studio-config,.manual-row,.template-panel { grid-template-columns:1fr; }.trigger-meta { display:none; }.asset-visual { height:190px; } }
@media (prefers-reduced-motion:reduce) { .pulse-orb { animation:none; } }
</style>

<template>
  <div class="lq-fw-page" :aria-busy="loading">
    <div v-if="loadError" class="lq-fw-alert" role="alert">
      <span>{{ loadError }}</span>
      <button type="button" @click="loadAll">重新加载</button>
    </div>

    <section class="lq-fw-summary" aria-label="飞轮运行概览">
      <div class="lq-fw-summary__progress">
        <span>本轮进度</span>
        <div class="lq-fw-summary__progress-row">
          <strong>{{ completionLabel }}</strong>
          <div class="lq-fw-progress" aria-hidden="true">
            <span :style="{ width: `${completionPercent}%` }"></span>
          </div>
        </div>
      </div>

      <div class="lq-fw-summary__item">
        <span>运行轮次</span>
        <strong>{{ cycleLabel }}</strong>
      </div>

      <div class="lq-fw-summary__item">
        <span>运行模式</span>
        <strong>{{ operationMode }}</strong>
      </div>

      <div class="lq-fw-summary__item">
        <span>健康度</span>
        <strong class="lq-fw-summary__health">{{ healthScoreLabel }}</strong>
      </div>

      <div class="lq-fw-summary__actions">
        <button
          class="lq-fw-button lq-fw-button--icon"
          type="button"
          :disabled="loading"
          title="刷新飞轮数据"
          aria-label="刷新飞轮数据"
          @click="loadAll"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M20 6v5h-5" />
            <path d="M4 18v-5h5" />
            <path d="M6.1 9a7 7 0 0 1 11.4-2.5L20 11" />
            <path d="m4 13 2.5 4.5A7 7 0 0 0 17.9 15" />
          </svg>
          <span>刷新</span>
        </button>

        <button
          class="lq-fw-button"
          :class="{ 'is-active': autopilotEnabled }"
          type="button"
          :disabled="togglingAutopilot"
          @click="handleToggleAutopilot"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <rect x="3" y="5" width="18" height="14" rx="2" />
            <path d="M8 9h8M8 13h5" />
          </svg>
          <span>{{ autopilotEnabled ? '自动巡检已开启' : '自动巡检' }}</span>
        </button>

        <button
          class="lq-fw-button lq-fw-button--primary"
          type="button"
          :disabled="completing"
          @click="handleCompleteCycle"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m5 12 4 4L19 6" />
          </svg>
          <span>{{ completing ? '正在执行' : '完成本轮' }}</span>
        </button>
      </div>
    </section>

    <section class="lq-fw-main-grid">
      <article class="lq-fw-card lq-fw-process-card">
        <header class="lq-fw-card__header">
          <h2>飞轮执行流程</h2>
          <span v-if="loading" class="lq-fw-syncing">数据更新中</span>
        </header>

        <div class="lq-fw-ring-wrap">
          <div class="lq-fw-ring" aria-label="七步飞轮流程">
            <div class="lq-fw-ring__track" aria-hidden="true"></div>

            <div class="lq-fw-ring__center">
              <strong>{{ completionLabel }}</strong>
              <span>本轮进度</span>
            </div>

            <button
              v-for="stage in ringStages"
              :key="stage.stageIndex"
              class="lq-fw-stage-node"
              :class="[
                `is-${stage.status}`,
                {
                  'is-current': stage.stageIndex === activeStageIndex,
                  'is-selected': stage.stageIndex === selectedStageIndex
                }
              ]"
              :style="stage.position"
              type="button"
              :aria-label="`查看阶段 ${stage.stageIndex}：${stage.name}`"
              :aria-pressed="stage.stageIndex === selectedStageIndex"
              @click="selectStage(stage.stageIndex)"
            >
              <span class="lq-fw-stage-node__number">{{ stage.stageIndex }}</span>
              <span v-if="stage.status === 'completed'" class="lq-fw-stage-node__check" aria-hidden="true">
                <svg viewBox="0 0 12 12"><path d="m3 6 2 2 4-4" /></svg>
              </span>
              <span class="lq-fw-stage-node__label">{{ stage.name }}</span>
            </button>
          </div>
        </div>

        <footer class="lq-fw-legend" aria-label="阶段状态说明">
          <span><i class="is-completed"></i>已完成</span>
          <span><i class="is-current"></i>当前阶段</span>
          <span><i></i>未开始</span>
        </footer>
      </article>

      <div class="lq-fw-side">
        <article v-if="currentStage" class="lq-fw-card lq-fw-stage-card">
          <header class="lq-fw-stage-card__header">
            <div>
              <span>阶段 {{ currentStage.stageIndex }}</span>
              <h2>{{ currentStage.name }}</h2>
            </div>
            <span class="lq-fw-status" :class="`is-${currentStage.status}`">
              {{ stageStatusLabel(currentStage) }}
            </span>
          </header>

          <p class="lq-fw-stage-card__description">
            {{ currentStage.description || '暂无阶段说明' }}
          </p>

          <div class="lq-fw-stage-data">
            <div>
              <span>关联数据</span>
              <strong>{{ currentStage.itemCount === null ? '--' : `${currentStage.itemCount} 项` }}</strong>
            </div>
            <div>
              <span>最近更新</span>
              <strong>{{ stageUpdatedAt }}</strong>
            </div>
          </div>

          <div class="lq-fw-stage-actions">
            <button
              class="lq-fw-button lq-fw-button--primary"
              type="button"
              :disabled="advancing"
              @click="handleAdvanceStage(currentStage.stageIndex)"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="m8 5 10 7-10 7V5Z" />
              </svg>
              <span>{{ advancing ? '正在推进' : (currentStage.actionLabel || '执行当前阶段') }}</span>
            </button>

            <button
              class="lq-fw-button"
              type="button"
              :disabled="!currentStage.targetRoute"
              @click="handleNavigateToStage(currentStage.targetRoute)"
            >
              <span>进入业务页面</span>
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="m9 18 6-6-6-6" />
              </svg>
            </button>
          </div>
        </article>

        <article class="lq-fw-card lq-fw-health-card">
          <header class="lq-fw-health-card__header">
            <div>
              <h2>飞轮健康度</h2>
              <div class="lq-fw-health-card__score">
                <strong>{{ healthScoreLabel }}</strong>
                <span v-if="healthScore !== null">/ 100</span>
              </div>
            </div>
            <span v-if="healthScore !== null" class="lq-fw-health-state" :class="healthStateClass">
              {{ healthStateText }}
            </span>
          </header>

          <div class="lq-fw-health-list">
            <div v-for="item in healthItems" :key="item.key" class="lq-fw-health-row">
              <div>
                <span>{{ item.label }}</span>
                <strong>{{ item.score === null ? '--' : Math.round(item.score) }}</strong>
              </div>
              <div class="lq-fw-health-track" aria-hidden="true">
                <span :style="{ width: `${scoreWidth(item.score)}%` }"></span>
              </div>
            </div>
          </div>
        </article>
      </div>
    </section>

    <section v-if="currentStage" class="lq-fw-card lq-fw-data-card">
      <header class="lq-fw-card__header">
        <h2>阶段数据流</h2>
        <span>随所选阶段同步更新</span>
      </header>

      <div class="lq-fw-data-flow">
        <div class="lq-fw-data-block">
          <div class="lq-fw-data-block__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M6 3h9l3 3v15H6V3Z" />
              <path d="M14 3v4h4M9 12h6M9 16h6" />
            </svg>
          </div>
          <div>
            <span>本阶段输入</span>
            <strong>{{ currentStage.inputSummary || '暂无阶段输入' }}</strong>
          </div>
        </div>

        <div class="lq-fw-transform" aria-label="自动转化">
          <span class="lq-fw-transform__line" aria-hidden="true"></span>
          <div>
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M20 7h-9a4 4 0 0 0-4 4v1" />
              <path d="m17 4 3 3-3 3" />
              <path d="M4 17h9a4 4 0 0 0 4-4v-1" />
              <path d="m7 20-3-3 3-3" />
            </svg>
          </div>
          <strong>自动转化</strong>
          <span class="lq-fw-transform__line" aria-hidden="true"></span>
        </div>

        <div class="lq-fw-data-block">
          <div class="lq-fw-data-block__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M6 3h9l3 3v15H6V3Z" />
              <path d="M14 3v4h4M9 12h6M9 16h6" />
            </svg>
          </div>
          <div>
            <span>本阶段产出</span>
            <strong>{{ currentStage.outputSummary || '等待阶段产出' }}</strong>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  advanceFlywheelStage,
  completeFlywheelCycle,
  fetchCycleProgress,
  fetchFlywheelPipeline,
  fetchStageConfig,
  toggleFlywheelAutopilot,
  type FlywheelCycleProgressResponse,
  type FlywheelPipelineResponse,
  type StageConfigItem
} from '@/api/flywheel'
import { notifyError, notifySuccess } from '@/utils/feedback'

type StageStatus = 'completed' | 'running' | 'ready' | 'pending'

interface StageViewModel {
  stageIndex: number
  name: string
  description: string
  status: StageStatus
  itemCount: number | null
  actionLabel: string
  targetRoute: string
  inputSummary: string
  outputSummary: string
  updatedAt: string
}

const FALLBACK_STAGES = [
  { stageIndex: 1, name: '监测发现', description: '监测品牌在主要 AI 引擎中的提及、推荐和引用情况。', targetRoute: '/workspace/monitoring' },
  { stageIndex: 2, name: '诊断分析', description: '分析可见度缺口、竞品表现和需要优先处理的问题。', targetRoute: '/workspace/optimizer' },
  { stageIndex: 3, name: '优化生成', description: '根据诊断结果生成 GEO 内容、FAQ 和结构化数据。', targetRoute: '/workspace/articles' },
  { stageIndex: 4, name: '发布分发', description: '将审核后的内容发布到可被搜索引擎与 AI 抓取的渠道。', targetRoute: '/workspace/publish' },
  { stageIndex: 5, name: '验证回溯', description: '在既定周期重新检测内容收录、引用与推荐变化。', targetRoute: '/workspace/records' },
  { stageIndex: 6, name: '预警报告', description: '汇总健康状态、异常变化和下一步处理建议。', targetRoute: '/workspace/alert' },
  { stageIndex: 7, name: '闭环迭代', description: '将回测结果和新问题写回下一轮监测与优化任务。', targetRoute: '/workspace/flywheel' }
] as const

const router = useRouter()
const loading = ref(false)
const advancing = ref(false)
const completing = ref(false)
const togglingAutopilot = ref(false)
const loadError = ref('')
const selectedStageIndex = ref(1)
const selectionTouched = ref(false)

const progress = ref<FlywheelCycleProgressResponse | null>(null)
const pipeline = ref<FlywheelPipelineResponse | null>(null)
const stageConfigs = ref<StageConfigItem[]>([])

const activeStageIndex = computed(() => {
  return pipeline.value?.activeStageIndex || progress.value?.currentStage || 1
})

function stripStageNumber(name?: string) {
  return (name || '').replace(/^\s*\d+[.、]\s*/, '').trim()
}

function cleanSummary(summary?: string) {
  return (summary || '').replace(/^\s*输入[：:]\s*/, '').trim()
}

function normalizeStatus(status: string | undefined, stageIndex: number): StageStatus {
  const value = (status || '').toLowerCase()
  if (value === 'completed' || value === 'complete' || value === 'done') return 'completed'
  if (value === 'running' || value === 'active' || value === 'processing') return 'running'
  if (value === 'ready') return 'ready'
  if (value === 'pending' || value === 'waiting') return 'pending'

  if (stageIndex < activeStageIndex.value) return 'completed'
  if (stageIndex === activeStageIndex.value) return 'running'
  return 'pending'
}

const stages = computed<StageViewModel[]>(() => {
  return FALLBACK_STAGES.map((fallback) => {
    const live = pipeline.value?.stages?.find((item) => item.stageIndex === fallback.stageIndex)
    const stageProgress = progress.value?.stageProgress?.find((item) => item.stageIndex === fallback.stageIndex)
    const config = stageConfigs.value.find((item) => item.stageIndex === fallback.stageIndex)
    const liveName = stripStageNumber(live?.stageName)

    return {
      stageIndex: fallback.stageIndex,
      name: fallback.stageIndex === 7
        ? '闭环迭代'
        : (liveName || config?.name || fallback.name),
      description: live?.description || config?.description || fallback.description,
      status: normalizeStatus(live?.status || stageProgress?.status, fallback.stageIndex),
      itemCount: live?.itemCount ?? stageProgress?.itemCount ?? null,
      actionLabel: live?.actionLabel || stageProgress?.quickActionLabel || config?.quickActions?.[0]?.label || '执行当前阶段',
      targetRoute: live?.targetRoute || config?.quickActionRoute || fallback.targetRoute,
      inputSummary: cleanSummary(live?.inputSummary),
      outputSummary: (live?.outputSummary || '').trim(),
      updatedAt: live?.updatedAt || ''
    }
  })
})

const ringStages = computed(() => {
  return stages.value.map((stage, index) => {
    const angle = (index * (360 / stages.value.length) - 90) * (Math.PI / 180)
    const radius = 39
    return {
      ...stage,
      position: {
        left: `${50 + Math.cos(angle) * radius}%`,
        top: `${50 + Math.sin(angle) * radius}%`
      }
    }
  })
})

const currentStage = computed(() => {
  return stages.value.find((stage) => stage.stageIndex === selectedStageIndex.value) || stages.value[0]
})

const completionPercent = computed(() => {
  if (!progress.value) return 0
  return Math.max(0, Math.min(100, Number(progress.value.completionPercent) || 0))
})

const completionLabel = computed(() => {
  if (!progress.value) return '-- / 7'
  return `${progress.value.completedStages || 0} / ${progress.value.totalStages || 7}`
})

const cycleLabel = computed(() => {
  const count = progress.value?.cycleCount
  return count ? `第 ${count} 轮` : '--'
})

const autopilotEnabled = computed(() => Boolean(pipeline.value?.isAutopilotEnabled))
const operationMode = computed(() => autopilotEnabled.value ? '自动巡检' : '手动协同')

const healthScore = computed<number | null>(() => {
  const score = progress.value?.healthBreakdown?.overallScore ?? pipeline.value?.overallHealthScore
  return typeof score === 'number' && Number.isFinite(score) ? score : null
})

const healthScoreLabel = computed(() => {
  return healthScore.value === null ? '--' : String(Math.round(healthScore.value))
})

const healthStateText = computed(() => {
  if (healthScore.value === null) return ''
  if (healthScore.value >= 80) return '状态良好'
  if (healthScore.value >= 60) return '需要关注'
  return '建议改善'
})

const healthStateClass = computed(() => {
  if (healthScore.value === null) return ''
  if (healthScore.value >= 80) return 'is-good'
  if (healthScore.value >= 60) return 'is-warning'
  return 'is-risk'
})

const healthItems = computed(() => {
  const breakdown = progress.value?.healthBreakdown
  return [
    { key: 'monitoring', label: '监测覆盖', score: breakdown?.monitoringScore ?? null },
    { key: 'content', label: '内容质量', score: breakdown?.contentScore ?? null },
    { key: 'visibility', label: 'AI 可见度', score: breakdown?.visibilityScore ?? null }
  ]
})

const stageUpdatedAt = computed(() => {
  const value = currentStage.value?.updatedAt || pipeline.value?.lastCycleAt
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '--'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(date)
})

function scoreWidth(score: number | null) {
  if (score === null || !Number.isFinite(score)) return 0
  return Math.max(0, Math.min(100, score))
}

function stageStatusLabel(stage: StageViewModel) {
  if (stage.stageIndex === activeStageIndex.value && stage.status !== 'completed') {
    return stage.status === 'running' ? '进行中' : '当前阶段'
  }
  if (stage.status === 'completed') return '已完成'
  if (stage.status === 'running') return '进行中'
  if (stage.status === 'ready') return '可执行'
  return '未开始'
}

function selectStage(stageIndex: number) {
  selectionTouched.value = true
  selectedStageIndex.value = stageIndex
}

async function loadAll() {
  loading.value = true
  loadError.value = ''

  try {
    const [progressResult, pipelineResult, configResult] = await Promise.allSettled([
      fetchCycleProgress(),
      fetchFlywheelPipeline(),
      fetchStageConfig()
    ])

    let loadedCount = 0

    if (progressResult.status === 'fulfilled' && progressResult.value) {
      progress.value = progressResult.value
      loadedCount += 1
    }

    if (pipelineResult.status === 'fulfilled' && pipelineResult.value) {
      pipeline.value = pipelineResult.value
      loadedCount += 1
    }

    if (configResult.status === 'fulfilled' && configResult.value?.stages) {
      stageConfigs.value = configResult.value.stages
      loadedCount += 1
    }

    if (loadedCount === 0) {
      loadError.value = '飞轮数据暂时无法加载，请稍后重试。'
    }

    if (!selectionTouched.value) {
      selectedStageIndex.value = Math.max(1, Math.min(7, activeStageIndex.value))
    }
  } catch (error) {
    console.error('加载飞轮数据失败:', error)
    loadError.value = '飞轮数据暂时无法加载，请稍后重试。'
  } finally {
    loading.value = false
  }
}

async function handleAdvanceStage(stageIndex: number) {
  advancing.value = true
  try {
    await advanceFlywheelStage(stageIndex)
    notifySuccess(`阶段 ${stageIndex} 已成功推进`)
    await loadAll()
  } catch (error) {
    notifyError(error, '推进阶段失败')
  } finally {
    advancing.value = false
  }
}

async function handleCompleteCycle() {
  completing.value = true
  try {
    await completeFlywheelCycle()
    notifySuccess('本轮飞轮已执行完成')
    selectionTouched.value = false
    await loadAll()
  } catch (error) {
    notifyError(error, '完成本轮失败')
  } finally {
    completing.value = false
  }
}

async function handleToggleAutopilot() {
  togglingAutopilot.value = true
  const nextEnabled = !autopilotEnabled.value

  try {
    await toggleFlywheelAutopilot(nextEnabled)
    notifySuccess(nextEnabled ? '自动巡检已开启' : '已切换为手动协同')
    await loadAll()
  } catch (error) {
    notifyError(error, '切换自动巡检失败')
  } finally {
    togglingAutopilot.value = false
  }
}

function handleNavigateToStage(route: string) {
  if (route) router.push(route)
}

onMounted(loadAll)
</script>

<style scoped>
.lq-fw-page {
  --fw-blue: #2563eb;
  --fw-blue-dark: #1d4ed8;
  --fw-blue-soft: #eff6ff;
  --fw-text: #0f172a;
  --fw-muted: #64748b;
  --fw-border: #e2e8f0;
  --fw-surface: #ffffff;
  display: flex;
  max-width: 1540px;
  margin: 0 auto;
  flex-direction: column;
  gap: 16px;
  color: var(--fw-text);
}

.lq-fw-page *,
.lq-fw-page *::before,
.lq-fw-page *::after {
  box-sizing: border-box;
}

.lq-fw-alert {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 44px;
  padding: 10px 14px;
  border: 1px solid #fecaca;
  border-radius: 10px;
  background: #fff7f7;
  color: #b91c1c;
  font-size: 13px;
}

.lq-fw-alert button {
  border: 0;
  background: transparent;
  color: #b91c1c;
  font-weight: 700;
  cursor: pointer;
}

.lq-fw-card,
.lq-fw-summary {
  border: 1px solid var(--fw-border);
  border-radius: 14px;
  background: var(--fw-surface);
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.035);
}

.lq-fw-summary {
  display: flex;
  min-height: 92px;
  align-items: center;
  gap: 0;
  padding: 16px 18px;
}

.lq-fw-summary__progress {
  min-width: 360px;
  flex: 1;
  padding-right: 24px;
}

.lq-fw-summary__progress > span,
.lq-fw-summary__item > span {
  display: block;
  margin-bottom: 6px;
  color: var(--fw-muted);
  font-size: 12px;
  font-weight: 600;
}

.lq-fw-summary__progress-row {
  display: flex;
  align-items: center;
  gap: 22px;
}

.lq-fw-summary__progress-row strong {
  min-width: 72px;
  color: var(--fw-blue);
  font-size: 27px;
  line-height: 1;
  letter-spacing: -0.04em;
}

.lq-fw-progress {
  height: 7px;
  overflow: hidden;
  flex: 1;
  border-radius: 999px;
  background: #e9eef5;
}

.lq-fw-progress span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--fw-blue);
  transition: width 300ms ease;
}

.lq-fw-summary__item {
  min-width: 142px;
  padding: 0 24px;
  border-left: 1px solid var(--fw-border);
}

.lq-fw-summary__item strong {
  font-size: 19px;
  font-weight: 750;
}

.lq-fw-summary__item .lq-fw-summary__health {
  color: #059669;
  font-size: 27px;
  line-height: 1;
}

.lq-fw-summary__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-left: 20px;
  border-left: 1px solid var(--fw-border);
}

.lq-fw-button {
  display: inline-flex;
  min-height: 40px;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 0 15px;
  border: 1px solid #cbd5e1;
  border-radius: 9px;
  background: #ffffff;
  color: #334155;
  font: inherit;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
  cursor: pointer;
  transition: border-color 160ms ease, color 160ms ease, background 160ms ease, transform 160ms ease;
}

.lq-fw-button svg {
  width: 16px;
  height: 16px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.lq-fw-button:hover:not(:disabled) {
  border-color: #93c5fd;
  color: var(--fw-blue);
  background: #f8fbff;
}

.lq-fw-button:active:not(:disabled) {
  transform: translateY(1px);
}

.lq-fw-button:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.lq-fw-button.is-active {
  border-color: #bfdbfe;
  background: var(--fw-blue-soft);
  color: var(--fw-blue);
}

.lq-fw-button--primary {
  border-color: var(--fw-blue);
  background: var(--fw-blue);
  color: #ffffff;
}

.lq-fw-button--primary:hover:not(:disabled) {
  border-color: var(--fw-blue-dark);
  background: var(--fw-blue-dark);
  color: #ffffff;
}

.lq-fw-main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.14fr) minmax(390px, 0.86fr);
  gap: 16px;
}

.lq-fw-card__header {
  display: flex;
  min-height: 28px;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.lq-fw-card__header h2,
.lq-fw-stage-card h2,
.lq-fw-health-card h2 {
  margin: 0;
  color: var(--fw-text);
  font-size: 17px;
  font-weight: 750;
  letter-spacing: -0.015em;
}

.lq-fw-card__header > span,
.lq-fw-syncing {
  color: #94a3b8;
  font-size: 12px;
}

.lq-fw-process-card {
  min-height: 490px;
  padding: 20px 24px 16px;
}

.lq-fw-ring-wrap {
  display: grid;
  min-height: 400px;
  place-items: center;
}

.lq-fw-ring {
  position: relative;
  width: 390px;
  height: 390px;
}

.lq-fw-ring__track {
  position: absolute;
  inset: 65px;
  border: 7px solid #e8eef7;
  border-radius: 50%;
}

.lq-fw-ring__center {
  position: absolute;
  top: 50%;
  left: 50%;
  display: grid;
  width: 132px;
  height: 132px;
  place-content: center;
  border-radius: 50%;
  background: #f8fafc;
  text-align: center;
  transform: translate(-50%, -50%);
}

.lq-fw-ring__center strong {
  font-size: 32px;
  line-height: 1;
  letter-spacing: -0.045em;
}

.lq-fw-ring__center span {
  margin-top: 9px;
  color: var(--fw-muted);
  font-size: 12px;
  font-weight: 600;
}

.lq-fw-stage-node {
  position: absolute;
  z-index: 2;
  display: flex;
  width: 104px;
  flex-direction: column;
  align-items: center;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--fw-muted);
  font: inherit;
  cursor: pointer;
  transform: translate(-50%, -50%);
}

.lq-fw-stage-node__number {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 2px solid #d7e0ec;
  border-radius: 50%;
  background: #f8fafc;
  color: #64748b;
  font-size: 14px;
  font-weight: 800;
  box-shadow: 0 0 0 5px #ffffff;
  transition: all 170ms ease;
}

.lq-fw-stage-node__label {
  margin-top: 8px;
  color: #334155;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.lq-fw-stage-node__check {
  position: absolute;
  top: -4px;
  left: calc(50% + 12px);
  display: grid;
  width: 17px;
  height: 17px;
  place-items: center;
  border: 2px solid #ffffff;
  border-radius: 50%;
  background: #10b981;
  color: #ffffff;
}

.lq-fw-stage-node__check svg {
  width: 10px;
  height: 10px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.lq-fw-stage-node.is-completed .lq-fw-stage-node__number,
.lq-fw-stage-node.is-running .lq-fw-stage-node__number {
  border-color: var(--fw-blue);
  background: var(--fw-blue);
  color: #ffffff;
}

.lq-fw-stage-node.is-current .lq-fw-stage-node__number {
  box-shadow: 0 0 0 4px #dbeafe, 0 0 0 6px var(--fw-blue), 0 0 0 11px #ffffff;
}

.lq-fw-stage-node.is-selected:not(.is-current) .lq-fw-stage-node__number {
  border-color: var(--fw-blue);
  background: #ffffff;
  color: var(--fw-blue);
  box-shadow: 0 0 0 4px #dbeafe, 0 0 0 9px #ffffff;
}

.lq-fw-stage-node:hover .lq-fw-stage-node__number {
  border-color: var(--fw-blue);
  color: var(--fw-blue);
}

.lq-fw-stage-node.is-completed:hover .lq-fw-stage-node__number,
.lq-fw-stage-node.is-running:hover .lq-fw-stage-node__number {
  color: #ffffff;
  background: var(--fw-blue-dark);
}

.lq-fw-legend {
  display: flex;
  justify-content: center;
  gap: 24px;
  color: var(--fw-muted);
  font-size: 11px;
}

.lq-fw-legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.lq-fw-legend i {
  width: 9px;
  height: 9px;
  border: 2px solid #cbd5e1;
  border-radius: 50%;
  background: #f8fafc;
}

.lq-fw-legend i.is-completed {
  border-color: var(--fw-blue);
  background: var(--fw-blue);
}

.lq-fw-legend i.is-current {
  border-color: var(--fw-blue);
  background: #ffffff;
  box-shadow: 0 0 0 2px #dbeafe;
}

.lq-fw-side {
  display: grid;
  min-width: 0;
  grid-template-rows: minmax(248px, auto) minmax(226px, auto);
  gap: 16px;
}

.lq-fw-stage-card,
.lq-fw-health-card {
  padding: 22px 24px;
}

.lq-fw-stage-card__header,
.lq-fw-health-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.lq-fw-stage-card__header > div > span {
  display: block;
  margin-bottom: 5px;
  color: var(--fw-blue);
  font-size: 12px;
  font-weight: 700;
}

.lq-fw-stage-card__header h2 {
  font-size: 21px;
}

.lq-fw-status,
.lq-fw-health-state {
  display: inline-flex;
  align-items: center;
  min-height: 26px;
  padding: 0 9px;
  border-radius: 7px;
  background: #f1f5f9;
  color: #64748b;
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
}

.lq-fw-status.is-completed,
.lq-fw-health-state.is-good {
  background: #ecfdf5;
  color: #047857;
}

.lq-fw-status.is-running,
.lq-fw-status.is-ready {
  background: var(--fw-blue-soft);
  color: var(--fw-blue);
}

.lq-fw-health-state.is-warning {
  background: #fffbeb;
  color: #b45309;
}

.lq-fw-health-state.is-risk {
  background: #fef2f2;
  color: #b91c1c;
}

.lq-fw-stage-card__description {
  min-height: 42px;
  margin: 12px 0 16px;
  color: var(--fw-muted);
  font-size: 13px;
  line-height: 1.65;
}

.lq-fw-stage-data {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  overflow: hidden;
  margin-bottom: 16px;
  border: 1px solid var(--fw-border);
  border-radius: 10px;
  background: #f8fafc;
}

.lq-fw-stage-data > div {
  padding: 12px 14px;
}

.lq-fw-stage-data > div + div {
  border-left: 1px solid var(--fw-border);
}

.lq-fw-stage-data span {
  display: block;
  margin-bottom: 5px;
  color: var(--fw-muted);
  font-size: 11px;
}

.lq-fw-stage-data strong {
  font-size: 15px;
}

.lq-fw-stage-actions {
  display: flex;
  gap: 10px;
}

.lq-fw-stage-actions .lq-fw-button {
  flex: 1;
}

.lq-fw-health-card__score {
  display: flex;
  align-items: baseline;
  gap: 5px;
  margin-top: 8px;
}

.lq-fw-health-card__score strong {
  color: #059669;
  font-size: 34px;
  line-height: 1;
  letter-spacing: -0.04em;
}

.lq-fw-health-card__score span {
  color: #94a3b8;
  font-size: 12px;
  font-weight: 600;
}

.lq-fw-health-list {
  display: grid;
  gap: 14px;
  margin-top: 20px;
}

.lq-fw-health-row > div:first-child {
  display: flex;
  justify-content: space-between;
  margin-bottom: 7px;
  color: #475569;
  font-size: 12px;
  font-weight: 650;
}

.lq-fw-health-row strong {
  color: #334155;
  font-size: 12px;
}

.lq-fw-health-track {
  height: 6px;
  overflow: hidden;
  border-radius: 999px;
  background: #e9eef5;
}

.lq-fw-health-track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--fw-blue);
  transition: width 300ms ease;
}

.lq-fw-data-card {
  padding: 18px 24px 22px;
}

.lq-fw-data-flow {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 220px minmax(0, 1fr);
  align-items: center;
  gap: 18px;
  margin-top: 14px;
}

.lq-fw-data-block {
  display: flex;
  min-height: 106px;
  align-items: center;
  gap: 16px;
  padding: 17px 19px;
  border: 1px solid var(--fw-border);
  border-radius: 11px;
  background: #fbfdff;
}

.lq-fw-data-block__icon {
  display: grid;
  width: 44px;
  height: 44px;
  flex: 0 0 44px;
  place-items: center;
  border-radius: 10px;
  background: var(--fw-blue-soft);
  color: var(--fw-blue);
}

.lq-fw-data-block__icon svg {
  width: 22px;
  height: 22px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.lq-fw-data-block span {
  display: block;
  margin-bottom: 7px;
  color: var(--fw-blue);
  font-size: 11px;
  font-weight: 700;
}

.lq-fw-data-block strong {
  display: block;
  color: #1e293b;
  font-size: 14px;
  line-height: 1.55;
}

.lq-fw-transform {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  grid-template-rows: auto auto;
  align-items: center;
  column-gap: 10px;
  color: var(--fw-blue);
}

.lq-fw-transform__line {
  height: 1px;
  background: #cbd5e1;
}

.lq-fw-transform > div {
  display: grid;
  width: 46px;
  height: 46px;
  place-items: center;
  border: 1px solid #bfdbfe;
  border-radius: 50%;
  background: #ffffff;
  box-shadow: 0 0 0 6px var(--fw-blue-soft);
}

.lq-fw-transform svg {
  width: 22px;
  height: 22px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.lq-fw-transform strong {
  grid-column: 1 / -1;
  margin-top: 11px;
  color: #334155;
  font-size: 11px;
  text-align: center;
}

@media (max-width: 1320px) {
  .lq-fw-summary {
    flex-wrap: wrap;
    row-gap: 16px;
  }

  .lq-fw-summary__progress {
    min-width: 320px;
  }

  .lq-fw-summary__actions {
    width: 100%;
    justify-content: flex-end;
    padding: 14px 0 0;
    border-top: 1px solid var(--fw-border);
    border-left: 0;
  }
}

@media (max-width: 1080px) {
  .lq-fw-main-grid {
    grid-template-columns: 1fr;
  }

  .lq-fw-side {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    grid-template-rows: auto;
  }

  .lq-fw-data-flow {
    grid-template-columns: minmax(0, 1fr) 150px minmax(0, 1fr);
  }
}

@media (max-width: 760px) {
  .lq-fw-page {
    gap: 12px;
  }

  .lq-fw-summary {
    padding: 15px;
  }

  .lq-fw-summary__progress {
    width: 100%;
    min-width: 0;
    padding-right: 0;
  }

  .lq-fw-summary__item {
    min-width: 33.333%;
    flex: 1;
    padding: 0 12px;
  }

  .lq-fw-summary__actions {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .lq-fw-summary__actions .lq-fw-button {
    min-width: 0;
    padding: 0 9px;
  }

  .lq-fw-button--icon span {
    display: none;
  }

  .lq-fw-process-card,
  .lq-fw-stage-card,
  .lq-fw-health-card,
  .lq-fw-data-card {
    padding: 18px;
  }

  .lq-fw-process-card {
    min-height: 430px;
  }

  .lq-fw-ring-wrap {
    min-height: 350px;
  }

  .lq-fw-ring {
    width: 330px;
    height: 330px;
  }

  .lq-fw-ring__track {
    inset: 57px;
  }

  .lq-fw-stage-node {
    width: 90px;
  }

  .lq-fw-stage-node__number {
    width: 36px;
    height: 36px;
  }

  .lq-fw-stage-node__label {
    font-size: 11px;
  }

  .lq-fw-ring__center {
    width: 110px;
    height: 110px;
  }

  .lq-fw-ring__center strong {
    font-size: 27px;
  }

  .lq-fw-side {
    grid-template-columns: 1fr;
  }

  .lq-fw-data-flow {
    grid-template-columns: 1fr;
  }

  .lq-fw-transform {
    grid-template-columns: 1fr;
    justify-items: center;
    gap: 8px;
  }

  .lq-fw-transform__line {
    display: none;
  }

  .lq-fw-transform strong {
    grid-column: auto;
    margin-top: 0;
  }
}

@media (max-width: 390px) {
  .lq-fw-ring {
    width: 290px;
    height: 290px;
  }

  .lq-fw-ring__track {
    inset: 52px;
  }

  .lq-fw-ring__center {
    width: 96px;
    height: 96px;
  }

  .lq-fw-stage-node {
    width: 78px;
  }

  .lq-fw-stage-node__label {
    font-size: 10px;
  }
}
</style>

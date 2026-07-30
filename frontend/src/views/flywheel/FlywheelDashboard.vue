<template>
  <div class="flywheel-page">
    <!-- ===== 顶部标题栏 ===== -->
    <header class="page-header">
      <div class="header-left">
        <span class="eyebrow">FLYWHEEL ENGINE</span>
        <h1>7 步飞轮引擎</h1>
        <p class="subtitle">AI 监测 → 智能诊断 → 内容生成 → 多渠道分发 → 效果回测 → 健康报告 → 闭环优化</p>
      </div>
      <div class="header-right">
        <button class="btn-ghost" @click="loadAll">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M23 4v6h-6"/><path d="M1 20v-6h6"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10"/><path d="M20.49 15A9 9 0 0 1 5.64 18.36L1 14"/></svg>
          刷新
        </button>
        <button class="btn-outline" :disabled="completing" @click="handleCompleteCycle">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="5 3 19 12 5 21 5 3"/></svg>
          {{ completing ? '推进中...' : '一键完成全周期' }}
        </button>
        <button :class="['btn-autopilot', { active: pipeline?.isAutopilotEnabled }]" @click="handleToggleAutopilot">
          <span class="pulse" v-if="pipeline?.isAutopilotEnabled"></span>
          {{ pipeline?.isAutopilotEnabled ? 'Autopilot 运行中' : '开启 Autopilot' }}
        </button>
      </div>
    </header>

    <!-- ===== 核心仪表盘 ===== -->
    <section class="dashboard">
      <!-- 左侧：环形进度可视化 -->
      <div class="progress-ring-card">
        <div class="ring-container">
          <svg class="progress-ring" viewBox="0 0 220 220">
            <circle cx="110" cy="110" r="88" fill="none" stroke="#f3f4f6" stroke-width="12" />
            <circle
              cx="110" cy="110" r="88" fill="none"
              stroke="url(#ringGradient)" stroke-width="12"
              stroke-linecap="round"
              :stroke-dasharray="circumference"
              :stroke-dashoffset="ringOffset"
              transform="rotate(-90 110 110)"
              style="transition: stroke-dashoffset .8s ease"
            />
            <defs>
              <linearGradient id="ringGradient" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stop-color="#3b82f6" />
                <stop offset="50%" stop-color="#8b5cf6" />
                <stop offset="100%" stop-color="#10b981" />
              </linearGradient>
            </defs>
          </svg>

          <!-- 中心内容 -->
          <div class="ring-center">
            <div class="ring-percent">{{ progress.completionPercent }}%</div>
            <div class="ring-label">周期完成度</div>
            <div class="ring-cycles">第 {{ progress.cycleCount }} 轮</div>
          </div>

          <!-- 7 个阶段节点 -->
          <div
            v-for="(stage, i) in stageNodes"
            :key="'node-' + i"
            :class="['stage-node', stage.status, { selected: selectedStageIndex === stage.stageIndex }]"
            :style="{ top: stage.y + '%', left: stage.x + '%' }"
            @click="selectedStageIndex = stage.stageIndex"
          >
            <span class="node-dot"></span>
            <span class="node-label">{{ stage.shortName }}</span>
            <span class="node-status" v-if="stage.status === 'completed'">✓</span>
          </div>
        </div>

        <div class="ring-footer">
          <div class="ring-stat">
            <span class="rs-num">{{ progress.completedStages }}/7</span>
            <span class="rs-label">已完成阶段</span>
          </div>
          <div class="ring-divider"></div>
          <div class="ring-stat">
            <span class="rs-num">{{ pipeline?.activeStageIndex || 1 }}</span>
            <span class="rs-label">当前阶段</span>
          </div>
          <div class="ring-divider"></div>
          <div class="ring-stat">
            <span class="rs-num" :style="{ color: healthColor }">{{ progress.healthBreakdown.overallScore }}</span>
            <span class="rs-label">健康分</span>
          </div>
        </div>
      </div>

      <!-- 右侧：健康分拆解 + 快速操作 -->
      <div class="health-panel">
        <div class="panel-block">
          <h3 class="panel-title">全域健康分</h3>
          <div class="health-items">
            <div class="health-item">
              <div class="hi-ring" :style="{ borderColor: scoreColor(progress.healthBreakdown.monitoringScore) }">
                {{ progress.healthBreakdown.monitoringScore }}
              </div>
              <span class="hi-label">监测</span>
            </div>
            <div class="health-item">
              <div class="hi-ring" :style="{ borderColor: scoreColor(progress.healthBreakdown.contentScore) }">
                {{ progress.healthBreakdown.contentScore }}
              </div>
              <span class="hi-label">内容</span>
            </div>
            <div class="health-item">
              <div class="hi-ring" :style="{ borderColor: scoreColor(progress.healthBreakdown.visibilityScore) }">
                {{ progress.healthBreakdown.visibilityScore }}
              </div>
              <span class="hi-label">可见度</span>
            </div>
          </div>
        </div>

        <div class="panel-block">
          <h3 class="panel-title">当前阶段</h3>
          <div v-if="activeStage" class="current-stage-card">
            <div class="csc-head">
              <span class="csc-icon" :style="{ background: currentStageConfig?.color + '20', color: currentStageConfig?.color }">
                {{ currentStageConfig?.icon }}
              </span>
              <div>
                <div class="csc-name">{{ activeStage.stageName }}</div>
                <div class="csc-desc">{{ activeStage.description }}</div>
              </div>
            </div>
            <div class="csc-actions">
              <button
                v-for="qa in currentStageConfig?.quickActions"
                :key="qa.action"
                class="chip-btn"
                @click="$router.push(qa.route)"
              >
                <span>{{ qa.icon }}</span>
                {{ qa.label }}
              </button>
            </div>
            <div class="csc-metrics">
              <span v-for="m in currentStageConfig?.keyMetrics" :key="m" class="metric-chip">{{ m }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ===== 阶段详情面板 ===== -->
    <section v-if="activeStage && currentStageConfig" class="detail-panel">
      <div class="detail-header">
        <div class="detail-title-row">
          <span class="stage-indicator" :style="{ background: currentStageConfig.color }"></span>
          <h3>{{ activeStage.stageName }}</h3>
          <span :class="['status-badge', activeStage.status.toLowerCase()]">{{ getStatusText(activeStage.status) }}</span>
        </div>
        <div class="detail-actions">
          <button class="btn-ghost-sm" @click="$router.push(currentStageConfig.quickActionRoute)">
            进入工具
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M5 12h14M12 5l7 7-7 7"/></svg>
          </button>
          <button class="btn-primary" :disabled="advancing" @click="handleAdvanceStage(activeStage.stageIndex)">
            <span v-if="advancing" class="spinner-sm"></span>
            {{ advancing ? '推进中...' : '⚡ 推进至下一阶段' }}
          </button>
        </div>
      </div>

      <div class="io-flow">
        <div class="io-card input">
          <div class="io-label">
            <span class="io-tag input">INPUT</span>
            <span class="io-desc">来自阶段 {{ getPrevStageIndex(activeStage.stageIndex) }}</span>
          </div>
          <p class="io-text">{{ activeStage.inputSummary }}</p>
        </div>

        <div class="io-transform">
          <div class="transform-ring">
            <svg width="40" height="40" viewBox="0 0 24 24" fill="none"><circle cx="12" cy="12" r="10" stroke="#8b5cf6" stroke-width="2" stroke-dasharray="4 3"><animateTransform attributeName="transform" type="rotate" from="0 12 12" to="360 12 12" dur="4s" repeatCount="indefinite"/></circle></svg>
          </div>
          <span class="transform-label">AI 处理</span>
        </div>

        <div class="io-card output">
          <div class="io-label">
            <span class="io-tag output">OUTPUT</span>
            <span class="io-desc">下发至阶段 {{ getNextStageIndex(activeStage.stageIndex) }}</span>
          </div>
          <p class="io-text">{{ activeStage.outputSummary }}</p>
          <div class="io-meta">
            <span class="count-badge">{{ activeStage.itemCount }} 项产出</span>
          </div>
        </div>
      </div>
    </section>

    <!-- ===== 阶段卡片网格 ===== -->
    <section class="stages-grid">
      <div
        v-for="stage in progress.stageProgress"
        :key="'card-' + stage.stageIndex"
        :class="['stage-card', stage.status.toLowerCase(), { selected: selectedStageIndex === stage.stageIndex }]"
        @click="selectedStageIndex = stage.stageIndex"
      >
        <div class="card-header-row">
          <span class="card-stage-num">阶段 {{ stage.stageIndex }}</span>
          <span :class="['card-status', stage.status.toLowerCase()]">{{ getStatusText(stage.status) }}</span>
        </div>
        <h4 class="card-stage-name">{{ stage.stageName }}</h4>
        <div class="card-progress-bar">
          <div class="card-progress-fill" :style="{ width: cardProgressWidth(stage) + '%', background: getStageConfig(stage.stageIndex)?.color }"></div>
        </div>
        <div class="card-footer">
          <span class="card-items">{{ stage.itemCount }} 项</span>
          <span v-if="stage.quickActionLabel" class="card-quick">⚡ {{ stage.quickActionLabel }}</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, h } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import {
  fetchFlywheelPipeline,
  fetchCycleProgress,
  fetchStageConfig,
  advanceFlywheelStage,
  toggleFlywheelAutopilot,
  completeFlywheelCycle,
  type FlywheelPipelineResponse,
  type FlywheelStageItem,
  type FlywheelCycleProgressResponse,
  type FlywheelStageConfigResponse,
  type StageConfigItem,
  type StageProgressItem
} from '@/api/flywheel'

const router = useRouter()
const pipeline = ref<FlywheelPipelineResponse | null>(null)
const progress = ref<FlywheelCycleProgressResponse>({
  totalStages: 7, completedStages: 0, currentStage: 1,
  completionPercent: 0, cycleCount: 1,
  cycleStartedAt: new Date().toISOString(), lastCompletedAt: new Date().toISOString(),
  stageProgress: [], healthBreakdown: { monitoringScore: 0, contentScore: 0, visibilityScore: 0, overallScore: 0 }
})
const stageConfig = ref<FlywheelStageConfigResponse | null>(null)
const selectedStageIndex = ref(1)
const advancing = ref(false)
const completing = ref(false)

// ---------- 计算属性 ----------
const circumference = 2 * Math.PI * 88
const ringOffset = computed(() => circumference * (1 - progress.value.completionPercent / 100))

const currentStageConfig = computed<StageConfigItem | null>(() => {
  return stageConfig.value?.stages.find(s => s.stageIndex === selectedStageIndex.value) || null
})

const activeStage = computed<FlywheelStageItem | undefined>(() => {
  return pipeline.value?.stages.find(s => s.stageIndex === selectedStageIndex.value)
})

const healthColor = computed(() => {
  const score = progress.value.healthBreakdown.overallScore
  if (score >= 85) return '#10b981'
  if (score >= 70) return '#f59e0b'
  return '#ef4444'
})

// ---------- 环形节点布局 ----------
const stageNodes = computed(() => {
  const stages = progress.value.stageProgress
  const result: Array<{ x: number; y: number; stageIndex: number; status: string; shortName: string }> = []
  const cx = 50, cy = 50
  const radius = 38
  stages.forEach((s, i) => {
    const angle = (i / 7) * 2 * Math.PI - Math.PI / 2
    result.push({
      x: cx + radius * Math.cos(angle),
      y: cy + radius * Math.sin(angle),
      stageIndex: s.stageIndex,
      status: s.status.toLowerCase(),
      shortName: getStageConfig(s.stageIndex)?.shortName || String(s.stageIndex)
    })
  })
  return result
})

// ---------- 辅助函数 ----------
function getStageConfig(stageIndex: number): StageConfigItem | null {
  return stageConfig.value?.stages.find(s => s.stageIndex === stageIndex) || null
}

function getStatusText(status: string) {
  const map: Record<string, string> = { COMPLETED: '已完成', RUNNING: '运行中', READY: '待触发', PENDING: '待处理' }
  return map[status] || status
}

function getPrevStageIndex(idx: number) { return idx === 1 ? 7 : idx - 1 }
function getNextStageIndex(idx: number) { return idx === 7 ? 1 : idx + 1 }

function cardProgressWidth(s: StageProgressItem) {
  if (s.status === 'COMPLETED') return 100
  if (s.status === 'RUNNING') return 50
  if (s.status === 'READY') return 10
  return 0
}

function scoreColor(score: number) {
  if (score >= 85) return '#10b981'
  if (score >= 70) return '#f59e0b'
  return '#ef4444'
}

// ---------- 数据加载 ----------
async function loadAll() {
  try {
    const [p, c, s] = await Promise.all([
      fetchFlywheelPipeline().catch(() => null),
      fetchCycleProgress().catch(() => progress.value),
      fetchStageConfig().catch(() => null)
    ])
    if (p) {
      pipeline.value = p
      if (p.activeStageIndex) selectedStageIndex.value = p.activeStageIndex
    }
    if (c) progress.value = c
    if (s) stageConfig.value = s
  } catch { /* */ }
}

// ---------- 操作 ----------
async function handleAdvanceStage(stageIndex: number) {
  advancing.value = true
  try {
    const msg = await advanceFlywheelStage(stageIndex)
    ElMessage.success(msg)
    await loadAll()
    const activeIdx = pipeline.value?.activeStageIndex ?? stageIndex
    selectedStageIndex.value = activeIdx < 7 ? activeIdx + 1 : 1
  } catch (err: any) {
    ElMessage.error(err?.response?.data?.message || err?.message || '推进失败')
  }
  advancing.value = false
}

async function handleToggleAutopilot() {
  if (!pipeline.value) return
  const target = !pipeline.value.isAutopilotEnabled
  try {
    await toggleFlywheelAutopilot(target)
    ElMessage.success(target ? '已开启 Autopilot 全自动飞轮托管' : '已调整为手动决策模式')
    await loadAll()
  } catch (err: any) {
    ElMessage.error(err?.response?.data?.message || err?.message || '切换失败')
  }
}

async function handleCompleteCycle() {
  completing.value = true
  try {
    const msg = await completeFlywheelCycle()
    ElMessage.success('全周期完成')
    await loadAll()
  } catch (err: any) {
    ElMessage.error(err?.message || '操作失败')
  }
  completing.value = false
}

onMounted(() => { loadAll() })
</script>

<style scoped>
.flywheel-page { padding: 24px 28px; max-width: 1360px; margin: 0 auto; }

/* ===== HEADER ===== */
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.eyebrow { font-size: 11px; font-weight: 700; color: #6b7280; letter-spacing: 1px; }
.page-header h1 { font-size: 24px; font-weight: 700; color: #111827; margin: 4px 0; }
.subtitle { font-size: 13px; color: #6b7280; margin: 0; }
.header-right { display: flex; gap: 10px; }
.btn-ghost, .btn-outline, .btn-autopilot {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 9px 16px; border-radius: 8px; font-size: 13px; font-weight: 500;
  cursor: pointer; transition: all .15s;
}
.btn-ghost { background: #fff; border: 1px solid #e5e7eb; color: #374151; }
.btn-ghost:hover { border-color: #9ca3af; }
.btn-outline { background: #fff; border: 1px solid #3b82f6; color: #2563eb; }
.btn-outline:hover:not(:disabled) { background: #eff6ff; }
.btn-outline:disabled { opacity: .5; cursor: not-allowed; }
.btn-autopilot { background: #fff; border: 1px solid #e5e7eb; color: #374151; position: relative; }
.btn-autopilot.active { background: linear-gradient(135deg, #10b981, #059669); border-color: transparent; color: #fff; }
.pulse {
  width: 8px; height: 8px; background: #fff; border-radius: 50%;
  animation: pulse 1.5s infinite;
}
@keyframes pulse { 0%,100%{opacity:1} 50%{opacity:.5} }

/* ===== DASHBOARD ===== */
.dashboard { display: grid; grid-template-columns: 1.1fr 0.9fr; gap: 20px; margin-bottom: 24px; }
@media (max-width: 1100px) { .dashboard { grid-template-columns: 1fr; } }

/* Progress ring */
.progress-ring-card {
  background: #fff; border: 1px solid #e5e7eb; border-radius: 16px;
  padding: 20px; display: flex; flex-direction: column;
}
.ring-container {
  position: relative; width: 100%; max-width: 380px; margin: 0 auto; aspect-ratio: 1;
}
.progress-ring { width: 100%; height: 100%; }
.ring-center {
  position: absolute; inset: 0; display: flex; flex-direction: column;
  align-items: center; justify-content: center;
}
.ring-percent { font-size: 42px; font-weight: 800; color: #111827; line-height: 1; }
.ring-label { font-size: 12px; color: #6b7280; margin-top: 4px; }
.ring-cycles { font-size: 11px; color: #9ca3af; margin-top: 8px; }

.stage-node {
  position: absolute; transform: translate(-50%, -50%);
  display: flex; flex-direction: column; align-items: center; gap: 2px;
  cursor: pointer; z-index: 2;
}
.node-dot {
  width: 14px; height: 14px; border-radius: 50%;
  background: #d1d5db; border: 2px solid #fff; box-shadow: 0 1px 3px rgba(0,0,0,.2);
  transition: all .2s;
}
.stage-node.completed .node-dot { background: #10b981; }
.stage-node.running .node-dot { background: #3b82f6; animation: ringPulse 2s infinite; }
.stage-node.ready .node-dot { background: #f59e0b; }
.stage-node.pending .node-dot { background: #d1d5db; }
.stage-node.selected .node-dot { transform: scale(1.3); box-shadow: 0 0 0 3px rgba(59,130,246,.3); }
@keyframes ringPulse { 0%,100%{box-shadow:0 0 0 0 rgba(59,130,246,.4)} 50%{box-shadow:0 0 0 6px rgba(59,130,246,0)} }
.node-label { font-size: 10px; font-weight: 600; color: #374151; white-space: nowrap; }
.node-status { position: absolute; top: -8px; right: -8px; font-size: 10px; color: #10b981; }

.ring-footer {
  display: flex; align-items: center; justify-content: center; gap: 24px;
  padding-top: 16px; border-top: 1px solid #f3f4f6; margin-top: 16px;
}
.ring-stat { text-align: center; }
.rs-num { font-size: 20px; font-weight: 700; color: #111827; display: block; }
.rs-label { font-size: 11px; color: #6b7280; }
.ring-divider { width: 1px; height: 28px; background: #e5e7eb; }

/* Health panel */
.health-panel { display: flex; flex-direction: column; gap: 16px; }
.panel-block {
  background: #fff; border: 1px solid #e5e7eb; border-radius: 16px; padding: 18px;
}
.panel-title { font-size: 14px; font-weight: 600; color: #111827; margin: 0 0 14px; }
.health-items { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.health-item { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.hi-ring {
  width: 52px; height: 52px; border-radius: 50%; border: 3px solid;
  display: flex; align-items: center; justify-content: center;
  font-size: 16px; font-weight: 700; color: #111827;
}
.hi-label { font-size: 11px; color: #6b7280; }

.current-stage-card {
  background: #f9fafb; border-radius: 10px; padding: 14px;
}
.csc-head { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.csc-icon {
  width: 40px; height: 40px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px; flex-shrink: 0;
}
.csc-name { font-size: 14px; font-weight: 600; color: #111827; }
.csc-desc { font-size: 12px; color: #6b7280; margin-top: 2px; }
.csc-actions { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 10px; }
.chip-btn {
  display: inline-flex; align-items: center; gap: 4px;
  padding: 5px 10px; border: 1px solid #e5e7eb; border-radius: 6px;
  background: #fff; font-size: 12px; font-weight: 500; color: #374151;
  cursor: pointer; transition: all .15s;
}
.chip-btn:hover { border-color: #3b82f6; color: #2563eb; background: #eff6ff; }
.csc-metrics { display: flex; flex-wrap: wrap; gap: 4px; }
.metric-chip { font-size: 10px; padding: 2px 8px; border-radius: 4px; background: #e0e7ff; color: #4338ca; }

/* ===== DETAIL PANEL ===== */
.detail-panel {
  background: #fff; border: 1px solid #e5e7eb; border-radius: 16px; padding: 20px; margin-bottom: 24px;
}
.detail-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.detail-title-row { display: flex; align-items: center; gap: 10px; }
.stage-indicator { width: 4px; height: 22px; border-radius: 2px; }
.detail-title-row h3 { font-size: 16px; font-weight: 700; color: #111827; margin: 0; }
.status-badge { font-size: 11px; padding: 3px 8px; border-radius: 4px; font-weight: 600; }
.status-badge.completed { background: #d1fae5; color: #059669; }
.status-badge.running { background: #dbeafe; color: #2563eb; }
.status-badge.ready, .status-badge.pending { background: #f3f4f6; color: #6b7280; }
.detail-actions { display: flex; gap: 10px; }
.btn-ghost-sm {
  display: inline-flex; align-items: center; gap: 4px;
  padding: 7px 14px; border: 1px solid #e5e7eb; border-radius: 8px;
  background: #fff; font-size: 12px; font-weight: 500; color: #374151;
  cursor: pointer;
}
.btn-ghost-sm:hover { border-color: #9ca3af; }
.btn-primary {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 7px 18px; border: none; border-radius: 8px;
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
  color: #fff; font-size: 12px; font-weight: 600; cursor: pointer;
}
.btn-primary:hover:not(:disabled) { opacity: .9; }
.btn-primary:disabled { opacity: .5; cursor: not-allowed; }
.spinner-sm {
  width: 12px; height: 12px; border: 2px solid rgba(255,255,255,.3);
  border-top-color: #fff; border-radius: 50%; animation: spin .6s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.io-flow { display: grid; grid-template-columns: 1fr 80px 1fr; gap: 12px; align-items: center; }
.io-card { border-radius: 10px; padding: 14px; }
.io-card.input { background: #eff6ff; border: 1px solid #dbeafe; }
.io-card.output { background: #f0fdf4; border: 1px solid #bbf7d0; }
.io-label { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.io-tag { font-size: 10px; font-weight: 700; padding: 2px 6px; border-radius: 3px; color: #fff; }
.io-tag.input { background: #3b82f6; }
.io-tag.output { background: #10b981; }
.io-desc { font-size: 11px; color: #6b7280; }
.io-text { font-size: 13px; color: #374151; line-height: 1.5; margin: 0; }
.io-meta { margin-top: 10px; }
.count-badge { font-size: 11px; padding: 3px 8px; border-radius: 4px; background: #fff; color: #059669; font-weight: 600; }

.io-transform { display: flex; flex-direction: column; align-items: center; gap: 4px; }
.transform-ring { display: flex; align-items: center; justify-content: center; }
.transform-label { font-size: 11px; color: #6b7280; font-weight: 500; }

/* ===== STAGES GRID ===== */
.stages-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(190px, 1fr)); gap: 12px; }
.stage-card {
  background: #fff; border: 1px solid #e5e7eb; border-radius: 12px;
  padding: 14px; cursor: pointer; transition: all .15s;
  border-left: 3px solid #e5e7eb;
}
.stage-card:hover { border-color: #9ca3af; transform: translateY(-1px); }
.stage-card.selected { border-color: #3b82f6; background: #eff6ff; }
.stage-card.completed { border-left-color: #10b981; }
.stage-card.running { border-left-color: #3b82f6; }
.stage-card.ready { border-left-color: #f59e0b; }
.stage-card.pending { border-left-color: #d1d5db; }

.card-header-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.card-stage-num { font-size: 10px; font-weight: 600; color: #6b7280; text-transform: uppercase; }
.card-status { font-size: 10px; font-weight: 600; padding: 2px 6px; border-radius: 3px; }
.card-status.completed { background: #d1fae5; color: #059669; }
.card-status.running { background: #dbeafe; color: #2563eb; }
.card-status.ready, .card-status.pending { background: #f3f4f6; color: #6b7280; }
.card-stage-name { font-size: 13px; font-weight: 600; color: #111827; margin: 0 0 10px; }
.card-progress-bar { height: 3px; background: #f3f4f6; border-radius: 2px; overflow: hidden; margin-bottom: 10px; }
.card-progress-fill { height: 100%; border-radius: 2px; transition: width .3s; }
.card-footer { display: flex; justify-content: space-between; align-items: center; }
.card-items { font-size: 11px; color: #6b7280; }
.card-quick { font-size: 10px; color: #3b82f6; font-weight: 600; white-space: nowrap; }
</style>

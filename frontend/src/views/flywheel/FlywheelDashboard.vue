<template>
  <div class="flywheel-dashboard-container">
    <!-- 头部 Banner 区域 -->
    <div class="flywheel-hero">
      <div class="hero-content">
        <div class="hero-badge">
          <span class="pulse-dot"></span>
          <span>GEO 7阶段全自动闭环引擎</span>
        </div>
        <h1 class="hero-title">“监测 → 诊断 → 生成 → 分发 → 回测 → 报告 → 监测” 永向飞轮</h1>
        <p class="hero-sub">
          上一模块的输出自动作为下一模块的输入。企业用户无需手动干预多个独立工具，只需在关键卡口一键确认或开启 Autopilot 全自动托管。
        </p>

        <!-- 飞轮状态控制条 -->
        <div class="hero-controls">
          <div class="status-chip">
            <span class="chip-label">所属企业实体：</span>
            <span class="chip-value">{{ pipeline?.tenantName || '待企业实名认证账号' }}</span>
          </div>

          <div class="status-chip">
            <span class="chip-label">闭环运行状态：</span>
            <span :class="['status-tag', pipeline?.isAutopilotEnabled ? 'tag-autopilot' : 'tag-manual']">
              {{ pipeline?.isAutopilotEnabled ? '⚡ Autopilot 全自动托管中' : '✋ 手动确认流转中' }}
            </span>
          </div>

          <div class="status-chip">
            <span class="chip-label">全域健康得分：</span>
            <span class="health-score">{{ pipeline?.overallHealthScore || 92 }} 分</span>
          </div>

          <button class="autopilot-toggle-btn" :class="{ active: pipeline?.isAutopilotEnabled }" @click="handleToggleAutopilot">
            <span class="btn-icon">{{ pipeline?.isAutopilotEnabled ? '⏸' : '🚀' }}</span>
            <span>{{ pipeline?.isAutopilotEnabled ? '暂停 Autopilot 托管' : '开启 Autopilot 全自动飞轮' }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 7阶段飞轮环形/线性流转图解 -->
    <div class="flywheel-pipeline-card">
      <div class="card-header">
        <h2 class="card-title">🔄 飞轮正向流转脉络（输出 ➔ 输入 自动链接）</h2>
        <span class="card-subtitle">点击任意阶段节点可查看“输出 ➔ 输入”数据链路并执行一键推进</span>
      </div>

      <div class="stages-track">
        <div 
          v-for="stage in pipeline?.stages" 
          :key="stage.stageIndex" 
          :class="[
            'stage-node',
            selectedStageIndex === stage.stageIndex ? 'node-selected' : '',
            stage.stageIndex === pipeline?.activeStageIndex ? 'node-active' : ''
          ]"
          @click="selectedStageIndex = stage.stageIndex"
        >
          <div class="node-badge">阶段 {{ stage.stageIndex }}</div>
          <div class="node-icon">{{ getStageIcon(stage.stageIndex) }}</div>
          <div class="node-name">{{ stage.stageName.split('. ')[1] }}</div>
          <div class="node-status">{{ getStatusText(stage.status) }}</div>
          <div v-if="stage.stageIndex < 7" class="node-connector">➔</div>
          <div v-else class="node-loop-back">↺ 闭环合流</div>
        </div>
      </div>
    </div>

    <!-- 选中阶段的“输出 ➔ 输入”深度联动面板 -->
    <div v-if="activeStage" class="stage-detail-panel">
      <div class="panel-header">
        <div class="stage-meta">
          <span class="stage-num">STAGE {{ activeStage.stageIndex }}</span>
          <h3 class="stage-title">{{ activeStage.stageName }} - {{ activeStage.description }}</h3>
        </div>
        <div class="panel-actions">
          <router-link :to="activeStage.targetRoute" class="view-tool-link">
            进入专属工具 ↗
          </router-link>
          <button class="advance-btn" :disabled="advancing" @click="handleAdvanceStage(activeStage.stageIndex)">
            {{ advancing ? '正在下发推导中...' : '⚡ 批准并推进至下一阶段' }}
          </button>
        </div>
      </div>

      <div class="stage-io-grid">
        <!-- 上一阶段输出转为本阶段输入 -->
        <div class="io-box input-box">
          <div class="box-header">
            <span class="box-tag tag-input">📥 本阶段输入 (Input Context)</span>
            <span class="box-source">来自阶段 {{ activeStage.stageIndex === 1 ? 7 : activeStage.stageIndex - 1 }} 的自动化输出</span>
          </div>
          <div class="box-content">
            <p>{{ activeStage.inputSummary }}</p>
          </div>
        </div>

        <!-- 转换箭头 -->
        <div class="transform-arrow">
          <span>⚙️ 自动处理与推导</span>
          <div class="arrow-line">➔</div>
        </div>

        <!-- 本阶段输出转为下一阶段输入 -->
        <div class="io-box output-box">
          <div class="box-header">
            <span class="box-tag tag-output">📤 本阶段输出 (Output Result)</span>
            <span class="box-target">自动下发至阶段 {{ activeStage.stageIndex === 7 ? 1 : activeStage.stageIndex + 1 }} 作为输入</span>
          </div>
          <div class="box-content">
            <p class="output-text">{{ activeStage.outputSummary }}</p>
            <div class="box-footer">
              <span class="item-count-badge">产生资产/任务数: {{ activeStage.itemCount }} 个</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 7 大阶段全景卡片列表 -->
    <div class="all-stages-grid">
      <div 
        v-for="stage in pipeline?.stages" 
        :key="'card-' + stage.stageIndex" 
        :class="['stage-card', selectedStageIndex === stage.stageIndex ? 'card-active' : '']"
        @click="selectedStageIndex = stage.stageIndex"
      >
        <div class="card-top">
          <span class="icon">{{ getStageIcon(stage.stageIndex) }}</span>
          <div class="info">
            <h4>{{ stage.stageName }}</h4>
            <p>{{ stage.description }}</p>
          </div>
        </div>

        <div class="card-middle">
          <div class="mini-io">
            <span class="label">输出:</span>
            <span class="val">{{ stage.outputSummary }}</span>
          </div>
        </div>

        <div class="card-bottom">
          <router-link :to="stage.targetRoute" class="card-link" @click.stop>
            {{ stage.actionLabel }} ➔
          </router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { 
  fetchFlywheelPipeline, 
  advanceFlywheelStage, 
  toggleFlywheelAutopilot, 
  type FlywheelPipelineResponse, 
  type FlywheelStageItem 
} from '@/api/flywheel'

const pipeline = ref<FlywheelPipelineResponse | null>(null)
const selectedStageIndex = ref(3)
const advancing = ref(false)

const activeStage = computed<FlywheelStageItem | undefined>(() => {
  return pipeline.value?.stages.find(s => s.stageIndex === selectedStageIndex.value)
})

function getStageIcon(index: number) {
  const icons = ['🔍', '📊', '✍️', '🚀', '🧪', '🔔', '🔄']
  return icons[index - 1] || '⚙️'
}

function getStatusText(status: string) {
  switch (status) {
    case 'COMPLETED': return '已就绪/完成'
    case 'RUNNING': return '运行中'
    case 'READY': return '等待触发'
    default: return '待处理'
  }
}

async function loadPipeline() {
  try {
    const data = await fetchFlywheelPipeline()
    pipeline.value = data
    if (data.activeStageIndex) {
      selectedStageIndex.value = data.activeStageIndex
    }
  } catch (err) {
    console.error('Failed to load flywheel pipeline:', err)
  }
}

async function handleAdvanceStage(stageIndex: number) {
  advancing.value = true
  try {
    const msg = await advanceFlywheelStage(stageIndex)
    ElMessage.success(msg)
    // 先加载最新管线数据
    await loadPipeline()
    // 基于加载后的实际 activeStageIndex 计算下一阶段
    const activeIdx = pipeline.value?.activeStageIndex ?? stageIndex
    selectedStageIndex.value = activeIdx < 7 ? activeIdx + 1 : 1
  } catch (err: any) {
    ElMessage.error(err?.response?.data?.message || err?.message || '推进失败')
  } finally {
    advancing.value = false
  }
}

async function handleToggleAutopilot() {
  if (!pipeline.value) return
  const target = !pipeline.value.isAutopilotEnabled
  try {
    const res = await toggleFlywheelAutopilot(target)
    ElMessage.success(res ? '已开启 Autopilot 全自动飞轮托管！系统将自动流转7大节点。' : '已调整为手动决策模式。')
    await loadPipeline()
  } catch (err: any) {
    ElMessage.error(err?.response?.data?.message || err?.message || '切换模式失败')
  }
}

onMounted(() => {
  loadPipeline()
})
</script>

<style scoped>
.flywheel-dashboard-container {
  padding: 24px;
  background: #f8fafc;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.flywheel-hero {
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
  border-radius: 16px;
  padding: 32px;
  color: #fff;
  box-shadow: 0 10px 25px -5px rgba(15, 23, 42, 0.3);
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  background: rgba(13, 148, 136, 0.2);
  border: 1px solid rgba(20, 184, 166, 0.4);
  border-radius: 20px;
  color: #2dd4bf;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 16px;
}

.pulse-dot {
  width: 8px;
  height: 8px;
  background-color: #2dd4bf;
  border-radius: 50%;
  box-shadow: 0 0 10px #2dd4bf;
  animation: pulse 1.8s infinite;
}

@keyframes pulse {
  0% { transform: scale(0.95); opacity: 0.8; }
  50% { transform: scale(1.4); opacity: 1; }
  100% { transform: scale(0.95); opacity: 0.8; }
}

.hero-title {
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 12px;
  letter-spacing: -0.5px;
}

.hero-sub {
  font-size: 15px;
  color: #94a3b8;
  max-width: 800px;
  line-height: 1.6;
  margin-bottom: 24px;
}

.hero-controls {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.status-chip {
  display: flex;
  align-items: center;
  gap: 6px;
  background: rgba(255, 255, 255, 0.05);
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 13px;
}

.chip-label { color: #94a3b8; }
.chip-value { color: #f8fafc; font-weight: 600; }

.status-tag {
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 600;
}
.tag-autopilot { background: #065f46; color: #34d399; }
.tag-manual { background: #1e3a8a; color: #60a5fa; }

.health-score {
  color: #38bdf8;
  font-weight: 700;
  font-size: 15px;
}

.autopilot-toggle-btn {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  background: #0284c7;
  color: #fff;
  border: none;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}
.autopilot-toggle-btn:hover { background: #0369a1; }
.autopilot-toggle-btn.active { background: #059669; }
.autopilot-toggle-btn.active:hover { background: #047857; }

/* 飞轮阶段流转轨 */
.flywheel-pipeline-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  border: 1px solid #e2e8f0;
}

.card-header {
  margin-bottom: 20px;
}
.card-title {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}
.card-subtitle {
  font-size: 13px;
  color: #64748b;
  margin-top: 4px;
  display: block;
}

.stages-track {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 12px;
  position: relative;
}

.stage-node {
  background: #f8fafc;
  border: 2px solid #e2e8f0;
  border-radius: 10px;
  padding: 16px 10px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  position: relative;
  cursor: pointer;
  transition: all 0.2s;
}

.stage-node:hover {
  border-color: #38bdf8;
  transform: translateY(-2px);
}

.node-selected {
  border-color: #0284c7 !important;
  background: #f0f9ff !important;
}

.node-active {
  box-shadow: 0 0 0 3px rgba(2, 132, 199, 0.2);
}

.node-badge {
  font-size: 11px;
  color: #64748b;
  font-weight: 600;
}
.node-icon { font-size: 24px; margin: 6px 0; }
.node-name { font-size: 13px; font-weight: 700; color: #1e293b; }
.node-status { font-size: 11px; color: #0d9488; margin-top: 4px; }

.node-connector {
  position: absolute;
  right: -10px;
  top: 40%;
  color: #94a3b8;
  font-weight: bold;
  z-index: 2;
}

.node-loop-back {
  font-size: 10px;
  color: #2563eb;
  font-weight: bold;
  margin-top: 4px;
}

/* IO Grid 面板 */
.stage-detail-panel {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  border: 1px solid #cbd5e1;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.04);
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.stage-num {
  font-size: 12px;
  font-weight: 800;
  color: #0284c7;
  letter-spacing: 1px;
}
.stage-title { font-size: 18px; font-weight: 700; color: #0f172a; margin-top: 2px; }

.panel-actions { display: flex; gap: 12px; }

.view-tool-link {
  padding: 8px 14px;
  background: #f1f5f9;
  color: #334155;
  border-radius: 6px;
  text-decoration: none;
  font-size: 13px;
  font-weight: 600;
}
.advance-btn {
  padding: 8px 18px;
  background: #0d9488;
  color: #fff;
  border: none;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}
.advance-btn:hover { background: #0f766e; }

.stage-io-grid {
  display: grid;
  grid-template-columns: 1fr 140px 1fr;
  gap: 16px;
  align-items: center;
}

.io-box {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px;
}

.box-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 12px;
}

.box-tag {
  font-size: 12px;
  font-weight: 700;
  padding: 4px 8px;
  border-radius: 4px;
  display: inline-block;
}
.tag-input { background: #e0f2fe; color: #0369a1; }
.tag-output { background: #ccfbf1; color: #0f766e; }

.box-source, .box-target {
  font-size: 11px;
  color: #64748b;
}

.box-content p {
  font-size: 14px;
  color: #334155;
  line-height: 1.5;
}
.output-text { font-weight: 600; color: #0f172a !important; }

.box-footer { margin-top: 12px; }
.item-count-badge {
  font-size: 11px;
  background: #e2e8f0;
  color: #475569;
  padding: 2px 8px;
  border-radius: 10px;
}

.transform-arrow {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #64748b;
  font-size: 12px;
  font-weight: 600;
}
.arrow-line { font-size: 24px; color: #0284c7; }

/* 阶段网格卡片 */
.all-stages-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stage-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.2s;
}
.stage-card:hover { border-color: #0284c7; transform: translateY(-2px); }
.card-active { border-color: #0284c7; background: #f0f9ff; }

.card-top { display: flex; gap: 12px; margin-bottom: 12px; }
.card-top .icon { font-size: 24px; }
.card-top h4 { font-size: 14px; font-weight: 700; color: #0f172a; }
.card-top p { font-size: 11px; color: #64748b; margin-top: 2px; }

.mini-io { font-size: 12px; color: #334155; line-height: 1.4; }
.mini-io .label { font-weight: 700; color: #0f766e; }

.card-bottom { margin-top: 12px; text-align: right; }
.card-link { font-size: 12px; color: #0284c7; text-decoration: none; font-weight: 600; }
</style>

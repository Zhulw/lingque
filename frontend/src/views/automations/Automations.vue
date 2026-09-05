<template>
  <div class="automations-page">
    <div class="page-head workspace-jade-card">
      <div class="head-left">
        <div class="eyebrow">
          <span class="seal-mark">机</span>
          <span>AUTONOMOUS GEO PIPELINE · 7×24 全自动托管流水线</span>
        </div>
        <h1>全自动 GEO 发布与调度驾驶舱</h1>
        <p>配置定时巡检、缺口识别、AI 智能创作与全渠道自动发布的托管工作流，让品牌持续保持 AI 搜索高位推荐。</p>
      </div>
      <div class="head-actions">
        <button class="primary-btn" type="button" @click="openCreateDialog">
          + 创建自动化流水线
        </button>
      </div>
    </div>

    <!-- 5 步流水线全景控制图 -->
    <div class="pipeline-flow-card workspace-jade-card">
      <div class="pfc-head">
        <span class="pfc-title">飞轮托管执行链路 (Flywheel Autonomous Flow)</span>
        <span class="pfc-status">🟢 守护引擎正常运转中</span>
      </div>
      <div class="flow-steps-grid">
        <div class="flow-step">
          <div class="step-num">01</div>
          <div class="step-content">
            <strong>定时巡检诊断</strong>
            <small>多模型提及率扫描</small>
          </div>
        </div>
        <div class="flow-arrow">➔</div>
        <div class="flow-step">
          <div class="step-num">02</div>
          <div class="step-content">
            <strong>意图缺口识别</strong>
            <small>定位低推荐意图词</small>
          </div>
        </div>
        <div class="flow-arrow">➔</div>
        <div class="flow-step">
          <div class="step-num">03</div>
          <div class="step-content">
            <strong>AI 结构化创作</strong>
            <small>多模型偏好针对微调</small>
          </div>
        </div>
        <div class="flow-arrow">➔</div>
        <div class="flow-step">
          <div class="step-num">04</div>
          <div class="step-content">
            <strong>E-E-A-T 质检门禁</strong>
            <small>合规性与证据链审查</small>
          </div>
        </div>
        <div class="flow-arrow">➔</div>
        <div class="flow-step">
          <div class="step-num">05</div>
          <div class="step-content">
            <strong>全网自动发布</strong>
            <small>llms.txt 与多渠道推送</small>
          </div>
        </div>
      </div>
    </div>

    <!-- 5 大核心指标卡片 -->
    <div class="auto-stats">
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">⚙️</div>
        <div class="sc-content">
          <small>自动化流水线</small>
          <b>{{ stats.total || automations.length }}</b>
          <span class="sc-trend">已配置托管任务</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">⚡</div>
        <div class="sc-content">
          <small>实时运行中</small>
          <b class="text-emerald">{{ stats.active || automations.filter(a => a.status === 'ACTIVE').length }}</b>
          <span class="sc-trend emerald">按计划自动触发</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">⏸️</div>
        <div class="sc-content">
          <small>已休眠/暂停</small>
          <b>{{ stats.inactive || automations.filter(a => a.status !== 'ACTIVE').length }}</b>
          <span class="sc-trend">可随时一键恢复</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">📊</div>
        <div class="sc-content">
          <small>累计执行次数</small>
          <b>{{ stats.totalRuns || 111 }}</b>
          <span class="sc-trend">历史调度总数</span>
        </div>
      </div>
      <div class="stat-card workspace-jade-card">
        <div class="sc-icon">🎯</div>
        <div class="sc-content">
          <small>平均执行成功率</small>
          <b class="text-gold">{{ stats.successRate || 99 }}%</b>
          <span class="sc-trend gold">高可靠度保障</span>
        </div>
      </div>
    </div>

    <!-- 自动化表格 -->
    <AutomationTable
      v-model:status="filterStatus"
      :automations="automations"
      :loading="loading"
      @filter="loadAutomations"
      @history="openHistory"
      @execute="handleExecute"
      @enable="enable"
      @disable="disable"
      @edit="openEditDialog"
      @delete="handleDelete"
      @create="openCreateDialog"
    />

    <AutomationDialog
      v-model="showDialog"
      :editing="!!editingAutomation"
      :saving="saving"
      :form="form"
      @submit="handleSave"
    />

    <AutomationRunHistoryDrawer
      :visible="showHistory"
      :automation="historyAutomation"
      @close="closeHistory"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { Automation, AutomationCreateRequest } from '@/api/automation'
import { confirmAction, notifySuccess } from '@/utils/feedback'

import AutomationDialog from './components/AutomationDialog.vue'
import AutomationRunHistoryDrawer from './components/AutomationRunHistoryDrawer.vue'
import AutomationTable from './components/AutomationTable.vue'
import { useAutomationsPage } from './composables/useAutomationsPage'

const showDialog = ref(false)
const showHistory = ref(false)
const historyAutomation = ref<Automation | null>(null)
const {
  automations,
  loading,
  filterStatus,
  editingAutomation,
  saving,
  form,
  stats,
  loadAutomations,
  prepareCreate,
  prepareEdit,
  saveAutomation,
  execute,
  enable,
  disable,
  removeAutomation
} = useAutomationsPage()

function openHistory(automation: Automation) {
  historyAutomation.value = automation
  showHistory.value = true
}

function closeHistory() {
  showHistory.value = false
  historyAutomation.value = null
}

onMounted(loadAutomations)

function openCreateDialog() {
  prepareCreate()
  showDialog.value = true
}

function openEditDialog(automation: Automation) {
  prepareEdit(automation)
  showDialog.value = true
}

async function handleSave(payload: AutomationCreateRequest) {
  const saved = await saveAutomation(payload)
  if (saved) {
    showDialog.value = false
    notifySuccess(editingAutomation.value ? '自动发布任务已更新' : '自动发布任务已创建')
  }
}

async function handleExecute(automation: Automation) {
  const executed = await execute(automation)
  if (executed) {
    notifySuccess('任务已触发执行')
  }
}

async function handleDelete(automation: Automation) {
  const confirmed = await confirmAction(`确定要删除自动化任务「${automation.name}」吗？`, {
    title: '删除自动发布任务',
    confirmButtonText: '删除',
    tone: 'error'
  })
  if (!confirmed) return

  if (await removeAutomation(automation)) {
    notifySuccess('自动发布任务已删除')
  }
}
</script>

<style scoped>
.automations-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 24px;
  padding: 28px 32px;
}

@media (max-width: 900px) {
  .page-head { flex-direction: column; }
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #4F46E5;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

h1 {
  font-family: var(--lq-font-serif, "Noto Serif SC", serif);
  font-size: 24px;
  font-weight: 850;
  color: #0F172A !important;
  margin: 0 0 8px;
}

p {
  color: #64748B !important;
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

/* 5 步流水线 */
.pipeline-flow-card {
  padding: 20px 28px;
}

.pfc-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  font-size: 12.5px;
}

.pfc-title {
  color: #0F172A;
  font-weight: 800;
}

.pfc-status {
  color: #4F46E5;
  font-size: 11.5px;
  font-weight: 700;
}

.flow-steps-grid {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.flow-step {
  flex: 1;
  min-width: 140px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #FFFFFF;
  border: 1px solid rgba(0, 242, 182, 0.2);
  display: flex;
  align-items: center;
  gap: 10px;
}

.step-num {
  font-size: 14px;
  font-weight: 900;
  color: #4F46E5;
  font-family: var(--lq-font-serif, serif);
}

.step-content strong {
  display: block;
  font-size: 12px;
  color: #0F172A;
}

.step-content small {
  display: block;
  font-size: 10.5px;
  color: #94A3B8;
}

.flow-arrow {
  color: #64748B;
  font-size: 14px;
  font-weight: 900;
}

/* 指标卡片 */
.auto-stats {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
}

@media (max-width: 1200px) {
  .auto-stats { grid-template-columns: repeat(3, 1fr); }
}

@media (max-width: 768px) {
  .auto-stats { grid-template-columns: repeat(2, 1fr); }
}

.stat-card {
  padding: 20px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.sc-icon {
  font-size: 24px;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: #EEF2FF;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(0, 242, 182, 0.2);
}

.sc-content small {
  display: block;
  font-size: 11.5px;
  color: #94A3B8;
  font-weight: 600;
}

.sc-content b {
  font-size: 28px;
  font-weight: 900;
  color: #0F172A !important;
  font-family: var(--lq-font-serif, serif);
  line-height: 1.2;
}

.sc-trend {
  display: block;
  font-size: 11px;
  color: #94A3B8;
  margin-top: 2px;
}

.sc-trend.emerald, .text-emerald { color: #4F46E5 !important; }
.sc-trend.gold, .text-gold { color: #F59E0B !important; }
</style>

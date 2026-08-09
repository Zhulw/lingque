<template>
  <section id="autopilot" class="panel autopilot-panel">
    <div class="section-heading">
      <div>
        <span class="section-kicker">GEO AUTOPILOT</span>
        <h2>运营智能体</h2>
      </div>
      <div class="heading-actions">
        <span class="hint-text">系统自动扫描数据并生成优化任务，确认后即可执行</span>
        <el-button
          type="primary"
          :loading="scanning"
          @click="handleScan"
        >
          {{ scanning ? '扫描中...' : '立即扫描' }}
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="message"
      :type="messageType"
      :title="message"
      show-icon
      :closable="true"
      @close="message = ''"
    />

    <div v-if="dashboard" class="autopilot-stats">
      <div class="stat-item pending">
        <strong>{{ dashboard.pending }}</strong>
        <span>待处理</span>
      </div>
      <div class="stat-item confirmed">
        <strong>{{ dashboard.confirmed }}</strong>
        <span>已确认</span>
      </div>
      <div class="stat-item executed">
        <strong>{{ dashboard.executed }}</strong>
        <span>已执行</span>
      </div>
      <div class="stat-item cancelled">
        <strong>{{ dashboard.cancelled }}</strong>
        <span>已取消</span>
      </div>
    </div>

    <div v-if="dashboard && dashboard.tasks.length" class="autopilot-tasks">
      <article v-for="task in dashboard.tasks" :key="task.id" class="task-card">
        <div class="task-top">
          <span :class="['status-badge', task.status]">{{ statusLabel(task.status) }}</span>
          <span :class="['priority-tag', task.priority]">{{ priorityLabel(task.priority) }}</span>
          <span class="task-score">机会分 {{ task.score }}</span>
          <span class="task-category">{{ categoryLabel(task.category) }}</span>
        </div>
        <h3>{{ task.title }}</h3>
        <p>{{ task.description }}</p>
        <div v-if="task.resultSummary" class="result-summary">✓ {{ task.resultSummary }}</div>
        <div class="task-actions">
          <el-button
            v-if="task.status === 'pending'"
            link
            type="success"
            @click="handleConfirm(task)"
          >确认</el-button>
          <el-button
            v-if="task.status === 'pending' || task.status === 'confirmed'"
            link
            type="primary"
            @click="handleExecute(task)"
          >执行</el-button>
          <el-button
            v-if="task.status === 'pending' || task.status === 'confirmed'"
            link
            type="danger"
            @click="handleCancel(task)"
          >取消</el-button>
          <el-button
            v-if="task.actionUrl && task.status !== 'cancelled'"
            link
            @click="go(task.actionUrl)"
          >前往处理 →</el-button>
        </div>
      </article>
    </div>
    <el-empty
      v-else-if="dashboard"
      description="暂无可执行任务，点击「立即扫描」让智能体分析你的数据"
      :image-size="80"
    />
  </section>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getAutopilotDashboard,
  scanAutopilot,
  confirmAutopilotTask,
  executeAutopilotTask,
  cancelAutopilotTask,
  type AutopilotDashboard,
  type AutopilotTask
} from '@/api/autopilot'

const router = useRouter()
const dashboard = ref<AutopilotDashboard | null>(null)
const scanning = ref(false)
const message = ref('')
const messageType = ref<'success' | 'error'>('success')

const statusLabel = (s: string) =>
  ({ pending: '待处理', confirmed: '已确认', executed: '已执行', cancelled: '已取消' })[s] || s
const priorityLabel = (p: string) =>
  ({ high: '高优先级', medium: '中优先级', low: '低优先级' })[p] || p
const categoryLabel = (c: string) =>
  ({
    onboarding: '启动配置',
    measurement: '监测诊断',
    visibility: '可见度',
    reputation: '品牌口碑',
    technical: '技术审计',
    content: '内容创作'
  })[c] || c

function go(url: string) {
  if (url.startsWith('/')) router.push(url)
  else window.open(url, '_blank')
}

async function load() {
  dashboard.value = await getAutopilotDashboard()
}

async function handleScan() {
  scanning.value = true
  message.value = ''
  try {
    const result = await scanAutopilot()
    messageType.value = 'success'
    message.value = result.created
      ? `扫描完成：发现 ${result.scanned} 个机会，生成 ${result.created} 个新任务`
      : '扫描完成：未发现新任务，当前优化建议已是最新'
    await load()
  } catch (e: any) {
    messageType.value = 'error'
    message.value = e?.message || '扫描失败，请稍后重试'
  } finally {
    scanning.value = false
  }
}

async function handleConfirm(task: AutopilotTask) {
  try {
    await confirmAutopilotTask(task.id)
    ElMessage.success('任务已确认，将在执行时生效')
    await load()
  } catch (e: any) {
    ElMessage.error(e?.message || '确认失败')
  }
}

async function handleExecute(task: AutopilotTask) {
  try {
    const updated = await executeAutopilotTask(task.id)
    ElMessage.success(updated.resultSummary || '任务已执行')
    if (updated.actionType === 'CREATE_ARTICLE' && updated.actionUrl) {
      go(updated.actionUrl)
      return
    }
    await load()
  } catch (e: any) {
    ElMessage.error(e?.message || '执行失败')
  }
}

async function handleCancel(task: AutopilotTask) {
  try {
    await cancelAutopilotTask(task.id)
    ElMessage.success('任务已取消')
    await load()
  } catch (e: any) {
    ElMessage.error(e?.message || '取消失败')
  }
}

onMounted(load)
</script>

<style scoped>
.autopilot-panel { scroll-margin-top: 90px; }
.heading-actions { display: flex; align-items: center; gap: 14px; }
.hint-text { color: #7a899b; font-size: 12px; }

.autopilot-stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-bottom: 18px; }
.stat-item { padding: 14px 16px; border-radius: 14px; background: #f6f8fa; text-align: center; }
.stat-item strong { display: block; font-size: 26px; line-height: 1.2; }
.stat-item span { color: #718096; font-size: 12px; }
.stat-item.pending strong { color: #b7791f; }
.stat-item.confirmed strong { color: #2b6cb0; }
.stat-item.executed strong { color: #0b806c; }
.stat-item.cancelled strong { color: #718096; }

.autopilot-tasks { display: grid; grid-template-columns: repeat(auto-fill, minmax(330px, 1fr)); gap: 14px; }
.task-card { padding: 18px; border: 1px solid rgba(27, 64, 92, .09); border-radius: 16px; background: #fff; box-shadow: 0 6px 22px rgba(28, 55, 77, .05); }
.task-top { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.status-badge { padding: 3px 9px; border-radius: 99px; font-size: 11px; font-weight: 700; }
.status-badge.pending { background: #fff3d6; color: #b7791f; }
.status-badge.confirmed { background: #e3effc; color: #2b6cb0; }
.status-badge.executed { background: #e7f7f3; color: #0b806c; }
.status-badge.cancelled { background: #eef0f3; color: #718096; }
.priority-tag { padding: 3px 8px; border-radius: 99px; font-size: 11px; font-weight: 700; }
.priority-tag.high { background: #fee2e2; color: #c53030; }
.priority-tag.medium { background: #fef3c7; color: #b7791f; }
.priority-tag.low { background: #e9f5fe; color: #2b6cb0; }
.task-score { margin-left: auto; color: #176b87; font-weight: 700; font-size: 12px; }
.task-category { color: #8492a6; font-size: 11px; }
.task-card h3 { margin: 0 0 8px; font-size: 15px; color: #17233c; }
.task-card p { margin: 0 0 12px; color: #637083; font-size: 13px; line-height: 1.6; }
.result-summary { margin: 0 0 12px; padding: 9px 11px; border-radius: 10px; background: #e7f7f3; color: #0b806c; font-size: 12px; line-height: 1.5; }
.task-actions { display: flex; gap: 2px; flex-wrap: wrap; }
</style>

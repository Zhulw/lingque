<template>
  <div>
    <div class="page-head">
      <div>
        <span>GEO OPTIMIZER</span>
        <h1>自动优化引擎</h1>
        <p>基于 AI 可见度数据和品牌画像，自动生成针对性的 GEO 优化建议和行动方案。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">
          新建优化任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <!-- 概览指标 -->
    <div class="metric-grid" v-if="tasks.length > 0">
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">✦</span></div>
        <small>累计优化任务</small>
        <strong>{{ tasks.length }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">↗</span></div>
        <small>平均优化分</small>
        <strong>{{ avgScore }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">!</span></div>
        <small>高优先级建议</small>
        <strong>{{ totalHighPriority }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">✓</span></div>
        <small>已采纳建议</small>
        <strong>{{ totalAdopted }}</strong>
      </article>
    </div>

    <!-- 任务列表 -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>优化任务列表</h3>
          <p>查看所有自动优化任务的执行结果和建议详情。</p>
        </div>
      </div>

      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务名称</th>
              <th>品牌</th>
              <th>状态</th>
              <th>优化分</th>
              <th>建议数</th>
              <th>高优先级</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="task in tasks" :key="task.id">
              <td><b>{{ task.name }}</b></td>
              <td>{{ task.brandName }}</td>
              <td>
                <span class="status-tag" :class="statusClass(task.status)">
                  {{ statusLabel(task.status) }}
                </span>
              </td>
              <td>
                <span class="score-pill-sm" :class="scoreClass(task.overallScore)">
                  {{ task.overallScore ? task.overallScore.toFixed(1) : '-' }}
                </span>
              </td>
              <td>{{ task.suggestionCount }}</td>
              <td>
                <span v-if="task.highPriorityCount > 0" class="high-count">
                  {{ task.highPriorityCount }}
                </span>
                <span v-else>-</span>
              </td>
              <td>{{ formatDate(task.createdAt) }}</td>
              <td>
                <button class="btn-link" type="button" @click="viewTask(task)">查看</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && tasks.length === 0" class="empty">暂无优化任务，点击右上角创建</div>
    </section>

    <!-- 任务详情抽屉 -->
    <div v-if="selectedTask" class="overlay" @click.self="selectedTask = null">
      <div class="drawer">
        <div class="drawer-head">
          <div>
            <h3>{{ selectedTask.name }}</h3>
            <p>{{ selectedTask.brandName }} · {{ formatDate(selectedTask.createdAt) }}</p>
          </div>
          <button class="btn-close" type="button" @click="selectedTask = null">×</button>
        </div>

        <div class="drawer-metrics">
          <div>
            <small>优化分</small>
            <span class="score-pill-sm" :class="scoreClass(selectedTask.overallScore)">
              {{ selectedTask.overallScore ? selectedTask.overallScore.toFixed(1) : '-' }}
            </span>
          </div>
          <div>
            <small>建议总数</small>
            <b>{{ selectedTask.suggestionCount }}</b>
          </div>
          <div>
            <small>高优先级</small>
            <b class="high-count">{{ selectedTask.highPriorityCount }}</b>
          </div>
          <div>
            <small>状态</small>
            <span class="status-tag" :class="statusClass(selectedTask.status)">
              {{ statusLabel(selectedTask.status) }}
            </span>
          </div>
        </div>

        <div class="suggestion-list">
          <div
            v-for="suggestion in selectedTask.suggestions"
            :key="suggestion.id"
            class="suggestion-card"
          >
            <div class="suggestion-head">
              <span class="category-tag" :class="categoryClass(suggestion.category)">
                {{ categoryLabel(suggestion.category) }}
              </span>
              <span class="priority-tag" :class="priorityClass(suggestion.priority)">
                {{ priorityLabel(suggestion.priority) }}
              </span>
              <span class="impact-score">影响分: {{ suggestion.impactScore?.toFixed(0) || 0 }}</span>
            </div>
            <h4>{{ suggestion.title }}</h4>
            <p class="suggestion-desc">{{ suggestion.description }}</p>
            <div class="suggestion-action">
              <b>行动建议：</b>
              <span>{{ suggestion.action }}</span>
            </div>
            <div class="suggestion-footer">
              <span class="status-tag" :class="suggestionStatusClass(suggestion.status)">
                {{ suggestionStatusLabel(suggestion.status) }}
              </span>
              <div class="suggestion-actions">
                <button
                  v-if="suggestion.status === 'OPEN'"
                  class="btn-sm btn-soft"
                  type="button"
                  @click="adoptSuggestion(suggestion)"
                >采纳</button>
                <button
                  v-if="suggestion.status !== 'IGNORED'"
                  class="btn-sm btn-ghost"
                  type="button"
                  @click="ignoreSuggestion(suggestion)"
                >忽略</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 创建任务对话框 -->
    <div v-if="showCreateDialog" class="overlay" @click.self="showCreateDialog = false">
      <div class="dialog">
        <div class="dialog-head">
          <h3>新建优化任务</h3>
          <button class="btn-close" type="button" @click="showCreateDialog = false">×</button>
        </div>

        <div class="dialog-body">
          <label>
            <span>任务名称</span>
            <input v-model.trim="form.name" placeholder="例如：灵雀数据Q3优化" />
          </label>

          <label>
            <span>品牌名称</span>
            <input v-model.trim="form.brandName" placeholder="例如：灵雀数据科技" />
          </label>

          <label>
            <span>行业</span>
            <input v-model.trim="form.industry" placeholder="例如：GEO优化和AI可见度提升" />
          </label>

          <label>
            <span>目标关键词</span>
            <textarea
              v-model.trim="keywordsInput"
              rows="3"
              placeholder="多个关键词用逗号或换行分隔"
            ></textarea>
          </label>

          <div v-if="createError" class="form-error">{{ createError }}</div>
        </div>

        <div class="dialog-footer">
          <button class="btn btn-soft" type="button" @click="showCreateDialog = false">取消</button>
          <button class="btn btn-dark" type="button" :disabled="creating" @click="handleCreate">
            {{ creating ? '生成中...' : '开始优化' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  createOptimizerTask,
  getOptimizerTasks,
  updateSuggestionStatus,
  type OptimizerTask
} from '@/api/optimizer'

const tasks = ref<OptimizerTask[]>([])
const loading = ref(true)
const errorMessage = ref('')
const showCreateDialog = ref(false)
const creating = ref(false)
const createError = ref('')
const selectedTask = ref<OptimizerTask | null>(null)

const form = ref({
  name: '',
  brandName: '灵雀数据科技',
  industry: 'GEO优化和AI可见度提升'
})
const keywordsInput = ref('')

onMounted(async () => {
  await loadTasks()
})

async function loadTasks() {
  loading.value = true
  try {
    const result = await getOptimizerTasks(1, 50)
    tasks.value = result.records
  } catch {
    tasks.value = []
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  createError.value = ''
  if (!form.value.name.trim()) {
    createError.value = '请输入任务名称'
    return
  }
  if (!form.value.brandName.trim()) {
    createError.value = '请输入品牌名称'
    return
  }

  creating.value = true
  try {
    const keywords = keywordsInput.value
      .split(/[,\n，、；;\s]+/)
      .map((s) => s.trim())
      .filter(Boolean)

    const task = await createOptimizerTask({
      name: form.value.name,
      brandName: form.value.brandName,
      industry: form.value.industry || undefined,
      targetKeywords: keywords.length > 0 ? keywords : undefined
    })

    tasks.value.unshift(task)
    showCreateDialog.value = false
    form.value = { name: '', brandName: '灵雀数据科技', industry: 'GEO优化和AI可见度提升' }
    keywordsInput.value = ''
    selectedTask.value = task
  } catch (e: unknown) {
    createError.value = e instanceof Error ? e.message : '创建失败'
  } finally {
    creating.value = false
  }
}

async function adoptSuggestion(suggestion: { id: number; status: string }) {
  try {
    await updateSuggestionStatus(suggestion.id, 'ADOPTED')
    suggestion.status = 'ADOPTED'
  } catch (e) {
    console.error(e)
  }
}

async function ignoreSuggestion(suggestion: { id: number; status: string }) {
  try {
    await updateSuggestionStatus(suggestion.id, 'IGNORED')
    suggestion.status = 'IGNORED'
  } catch (e) {
    console.error(e)
  }
}

function viewTask(task: OptimizerTask) {
  selectedTask.value = task
}

const avgScore = computed(() => {
  const valid = tasks.value.filter((t) => t.overallScore)
  if (valid.length === 0) return '-'
  const sum = valid.reduce((acc, t) => acc + (t.overallScore || 0), 0)
  return (sum / valid.length).toFixed(1)
})

const totalHighPriority = computed(() =>
  tasks.value.reduce((acc, t) => acc + (t.highPriorityCount || 0), 0)
)

const totalAdopted = computed(() =>
  tasks.value.reduce(
    (acc, t) => acc + (t.suggestions?.filter((s) => s.status === 'ADOPTED').length || 0),
    0
  )
)

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '执行中',
    COMPLETED: '已完成',
    FAILED: '失败'
  }
  return map[status] || status
}

function statusClass(status: string) {
  const map: Record<string, string> = {
    PENDING: 'pending',
    RUNNING: 'running',
    COMPLETED: 'completed',
    FAILED: 'failed'
  }
  return map[status] || ''
}

function scoreClass(score: number | null) {
  if (!score) return 'low'
  if (score >= 70) return 'high'
  if (score >= 40) return 'middle'
  return 'low'
}

function categoryLabel(category: string) {
  const map: Record<string, string> = {
    CONTENT: '内容',
    META: '元数据',
    TECHNICAL: '技术',
    COMPETITOR: '竞品',
    KEYWORD: '关键词'
  }
  return map[category] || category
}

function categoryClass(category: string) {
  return category.toLowerCase()
}

function priorityLabel(priority: string) {
  const map: Record<string, string> = {
    HIGH: '高优先级',
    MEDIUM: '中优先级',
    LOW: '低优先级'
  }
  return map[priority] || priority
}

function priorityClass(priority: string) {
  return priority.toLowerCase()
}

function suggestionStatusLabel(status: string) {
  const map: Record<string, string> = {
    OPEN: '待处理',
    ADOPTED: '已采纳',
    IGNORED: '已忽略'
  }
  return map[status] || status
}

function suggestionStatusClass(status: string) {
  const map: Record<string, string> = {
    OPEN: 'open',
    ADOPTED: 'adopted',
    IGNORED: 'ignored'
  }
  return map[status] || ''
}
</script>

<style scoped>
.global-error {
  margin-bottom: 16px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}

.metric {
  border: 1px solid #e7ebe7;
  border-radius: 14px;
  padding: 18px;
  background: #fff;
}

.metric-top {
  margin-bottom: 10px;
}

.metric-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: #e6f8f1;
  color: #29a78f;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.metric small {
  display: block;
  color: #6d7f7b;
  font-size: 12px;
  margin-bottom: 6px;
}

.metric strong {
  font-size: 22px;
  color: #073b36;
}

.status-tag {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-tag.pending { background: #fef9e6; color: #b7791f; }
.status-tag.running { background: #e6f0fe; color: #2563eb; }
.status-tag.completed { background: #e6f8f1; color: #1d8a75; }
.status-tag.failed { background: #fef2f2; color: #dc2626; }
.status-tag.open { background: #fef9e6; color: #b7791f; }
.status-tag.adopted { background: #e6f8f1; color: #1d8a75; }
.status-tag.ignored { background: #f0f2f0; color: #6d7f7b; }

.score-pill-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  height: 28px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 13px;
}

.score-pill-sm.high { background: #e6f8f1; color: #1d8a75; }
.score-pill-sm.middle { background: #fef9e6; color: #b7791f; }
.score-pill-sm.low { background: #fef2f2; color: #dc2626; }

.high-count {
  color: #dc2626;
  font-weight: 800;
}

.btn-link {
  border: none;
  background: transparent;
  color: #29a78f;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
}

.btn-sm {
  padding: 4px 12px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  border: 1px solid transparent;
}

.btn-soft {
  background: #e6f8f1;
  color: #1d8a75;
}

.btn-ghost {
  background: transparent;
  color: #6d7f7b;
  border-color: #e7ebe7;
}

.overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.3);
  z-index: 1000;
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
  padding: 0;
}

.drawer {
  width: min(640px, 100%);
  height: 100vh;
  background: #f7f8f4;
  overflow-y: auto;
  box-shadow: -10px 0 30px rgba(7, 59, 54, 0.1);
}

.drawer-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e7ebe7;
  background: #fff;
}

.drawer-head h3 {
  margin: 0;
  font-size: 18px;
}

.drawer-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #6d7f7b;
}

.btn-close {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #6d7f7b;
  line-height: 1;
}

.drawer-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding: 16px 24px;
  background: #fff;
  border-bottom: 1px solid #e7ebe7;
}

.drawer-metrics small {
  display: block;
  font-size: 11px;
  color: #6d7f7b;
  margin-bottom: 4px;
}

.drawer-metrics b {
  font-size: 16px;
  color: #073b36;
}

.suggestion-list {
  padding: 16px 24px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.suggestion-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
}

.suggestion-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.category-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  background: #f0f8f5;
  color: #1d8a75;
}

.priority-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
}

.priority-tag.high { background: #fef2f2; color: #dc2626; }
.priority-tag.medium { background: #fef9e6; color: #b7791f; }
.priority-tag.low { background: #f0f2f0; color: #6d7f7b; }

.impact-score {
  margin-left: auto;
  font-size: 12px;
  color: #6d7f7b;
}

.suggestion-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
  color: #073b36;
}

.suggestion-desc {
  margin: 0 0 10px;
  font-size: 13px;
  color: #6d7f7b;
  line-height: 1.7;
}

.suggestion-action {
  font-size: 13px;
  color: #073b36;
  background: #f7f8f4;
  border-radius: 8px;
  padding: 10px 12px;
  line-height: 1.6;
}

.suggestion-action b {
  color: #1d8a75;
}

.suggestion-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}

.suggestion-actions {
  display: flex;
  gap: 8px;
}

.dialog {
  width: min(520px, 92vw);
  background: #fff;
  border-radius: 16px;
  margin: auto;
  max-height: 90vh;
  overflow-y: auto;
}

.dialog-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e7ebe7;
}

.dialog-head h3 {
  margin: 0;
  font-size: 18px;
}

.dialog-body {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dialog-body label {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dialog-body label span {
  font-size: 13px;
  font-weight: 700;
  color: #073b36;
}

.dialog-body input,
.dialog-body textarea {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  font-size: 14px;
  color: #073b36;
  background: #fff;
  outline: none;
}

.dialog-body input:focus,
.dialog-body textarea:focus {
  border-color: #29a78f;
}

.dialog-body textarea {
  resize: vertical;
  line-height: 1.6;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid #e7ebe7;
}

.form-error {
  padding: 10px 12px;
  border-radius: 10px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
}

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}

@media (max-width: 900px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .drawer-metrics {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

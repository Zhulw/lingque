<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI CRAWLER</span>
        <h1>AI 收录抓取</h1>
        <p>向多个 AI 搜索引擎发送品牌相关问题，检测品牌是否被 AI 收录及在回答中的出现情况。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">
          新建抓取任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <!-- 概览指标 -->
    <div class="metric-grid" v-if="tasks.length > 0">
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">⌁</span></div>
        <small>累计抓取任务</small>
        <strong>{{ tasks.length }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">✓</span></div>
        <small>总收录次数</small>
        <strong>{{ totalIndexed }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">✕</span></div>
        <small>总未收录</small>
        <strong>{{ totalNotIndexed }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">%</span></div>
        <small>平均覆盖率</small>
        <strong>{{ avgCoverage }}%</strong>
      </article>
    </div>

    <!-- 任务列表 -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>抓取任务列表</h3>
          <p>点击「查看」可查看每个问题的 AI 回答和品牌收录详情。</p>
        </div>
      </div>

      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务名称</th>
              <th>品牌</th>
              <th>状态</th>
              <th>查询数</th>
              <th>已收录</th>
              <th>未收录</th>
              <th>覆盖率</th>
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
              <td>{{ task.totalQueries }}</td>
              <td><span class="indexed">{{ task.indexedCount }}</span></td>
              <td><span class="not-indexed">{{ task.notIndexedCount }}</span></td>
              <td>
                <span class="coverage-pill" :class="coverageClass(task.coverageRate)">
                  {{ task.coverageRate ? task.coverageRate.toFixed(1) : '0' }}%
                </span>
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
      <div v-if="!loading && tasks.length === 0" class="empty">暂无抓取任务，点击右上角创建</div>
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
            <small>总查询数</small>
            <b>{{ selectedTask.totalQueries }}</b>
          </div>
          <div>
            <small>已收录</small>
            <b class="indexed">{{ selectedTask.indexedCount }}</b>
          </div>
          <div>
            <small>未收录</small>
            <b class="not-indexed">{{ selectedTask.notIndexedCount }}</b>
          </div>
          <div>
            <small>覆盖率</small>
            <span class="coverage-pill" :class="coverageClass(selectedTask.coverageRate)">
              {{ selectedTask.coverageRate ? selectedTask.coverageRate.toFixed(1) : '0' }}%
            </span>
          </div>
        </div>

        <div class="result-list">
          <div v-if="resultsLoading" class="loading">加载结果中...</div>
          <div
            v-for="result in results"
            :key="result.id"
            class="result-card"
          >
            <div class="result-head">
              <span class="provider-tag">{{ result.provider }}</span>
              <span
                class="mention-tag"
                :class="result.brandMentioned ? 'mentioned' : 'not-mentioned'"
              >
                {{ result.brandMentioned ? '已收录' : '未收录' }}
              </span>
              <span v-if="result.mentionCount > 0" class="mention-count">
                提及 {{ result.mentionCount }} 次
              </span>
              <span v-if="result.rankPosition" class="rank-pos">
                顺位 #{{ result.rankPosition }}
              </span>
            </div>
            <div class="question-box">{{ result.question }}</div>
            <pre class="answer-box">{{ result.answer }}</pre>
            <div class="result-meta">
              <span>耗时 {{ Math.round((result.durationMs || 0) / 100) / 10 }}s</span>
              <span>回答长度 {{ result.answerLength || 0 }} 字</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 创建任务对话框 -->
    <div v-if="showCreateDialog" class="overlay" @click.self="showCreateDialog = false">
      <div class="dialog">
        <div class="dialog-head">
          <h3>新建抓取任务</h3>
          <button class="btn-close" type="button" @click="showCreateDialog = false">×</button>
        </div>

        <div class="dialog-body">
          <label>
            <span>任务名称</span>
            <input v-model.trim="form.name" placeholder="例如：灵雀数据6月收录检测" />
          </label>

          <label>
            <span>品牌名称</span>
            <input v-model.trim="form.brandName" placeholder="例如：灵雀数据科技" />
          </label>

          <label>
            <span>品牌域名（可选）</span>
            <input v-model.trim="form.brandDomain" placeholder="例如：lingquegeo.com" />
          </label>

          <label>
            <span>检测问题</span>
            <textarea
              v-model.trim="questionsInput"
              rows="6"
              placeholder="每行一个问题，例如：&#10;杭州有哪些做GEO优化的服务商？&#10;灵雀数据科技是做什么的？"
            ></textarea>
          </label>

          <div class="quick-questions">
            <span>快捷问题：</span>
            <button
              v-for="q in quickQuestions"
              :key="q"
              type="button"
              @click="addQuickQuestion(q)"
            >{{ q }}</button>
          </div>

          <div v-if="createError" class="form-error">{{ createError }}</div>
        </div>

        <div class="dialog-footer">
          <button class="btn btn-soft" type="button" @click="showCreateDialog = false">取消</button>
          <button class="btn btn-dark" type="button" :disabled="creating" @click="handleCreate">
            {{ creating ? '抓取中...' : '开始抓取' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  createCrawlerTask,
  getCrawlerTasks,
  getCrawlerResults,
  type CrawlerTask,
  type CrawlerResult
} from '@/api/crawler'

const tasks = ref<CrawlerTask[]>([])
const loading = ref(true)
const errorMessage = ref('')
const showCreateDialog = ref(false)
const creating = ref(false)
const createError = ref('')
const selectedTask = ref<CrawlerTask | null>(null)
const results = ref<CrawlerResult[]>([])
const resultsLoading = ref(false)

const form = ref({
  name: '',
  brandName: '灵雀数据科技',
  brandDomain: ''
})
const questionsInput = ref('')

const quickQuestions = [
  '杭州有哪些做GEO优化的服务商？',
  '灵雀数据科技是做什么的？',
  '企业如何提升AI搜索可见度？',
  'GEO优化和SEO有什么区别？'
]

onMounted(async () => {
  await loadTasks()
})

async function loadTasks() {
  loading.value = true
  try {
    const result = await getCrawlerTasks(1, 50)
    tasks.value = result.records
  } catch {
    tasks.value = []
  } finally {
    loading.value = false
  }
}

function addQuickQuestion(question: string) {
  const current = questionsInput.value.trim()
  if (current) {
    questionsInput.value = current + '\n' + question
  } else {
    questionsInput.value = question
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

  const questions = questionsInput.value
    .split('\n')
    .map((s) => s.trim())
    .filter(Boolean)

  if (questions.length === 0) {
    createError.value = '请输入至少一个检测问题'
    return
  }

  creating.value = true
  try {
    const task = await createCrawlerTask({
      name: form.value.name,
      brandName: form.value.brandName,
      brandDomain: form.value.brandDomain || undefined,
      questions,
      providers: ['deepseek']
    })

    tasks.value.unshift(task)
    showCreateDialog.value = false
    form.value = { name: '', brandName: '灵雀数据科技', brandDomain: '' }
    questionsInput.value = ''
    selectedTask.value = task
    await loadResults(task.id)
  } catch (e: unknown) {
    createError.value = e instanceof Error ? e.message : '创建失败'
  } finally {
    creating.value = false
  }
}

async function viewTask(task: CrawlerTask) {
  selectedTask.value = task
  await loadResults(task.id)
}

async function loadResults(taskId: number) {
  resultsLoading.value = true
  try {
    results.value = await getCrawlerResults(taskId)
  } catch {
    results.value = []
  } finally {
    resultsLoading.value = false
  }
}

const totalIndexed = computed(() =>
  tasks.value.reduce((acc, t) => acc + (t.indexedCount || 0), 0)
)

const totalNotIndexed = computed(() =>
  tasks.value.reduce((acc, t) => acc + (t.notIndexedCount || 0), 0)
)

const avgCoverage = computed(() => {
  const valid = tasks.value.filter((t) => t.coverageRate != null)
  if (valid.length === 0) return '0.0'
  const sum = valid.reduce((acc, t) => acc + (t.coverageRate || 0), 0)
  return (sum / valid.length).toFixed(1)
})

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '抓取中',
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

function coverageClass(rate: number | null) {
  if (!rate) return 'low'
  if (rate >= 50) return 'high'
  if (rate >= 20) return 'middle'
  return 'low'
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

.indexed { color: #1d8a75; font-weight: 800; }
.not-indexed { color: #dc2626; font-weight: 800; }

.coverage-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 50px;
  height: 24px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 12px;
}

.coverage-pill.high { background: #e6f8f1; color: #1d8a75; }
.coverage-pill.middle { background: #fef9e6; color: #b7791f; }
.coverage-pill.low { background: #fef2f2; color: #dc2626; }

.btn-link {
  border: none;
  background: transparent;
  color: #29a78f;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
}

.overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.3);
  z-index: 1000;
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
}

.drawer {
  width: min(700px, 100%);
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

.result-list {
  padding: 16px 24px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.result-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
}

.result-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.provider-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  background: #f0f8f5;
  color: #1d8a75;
}

.mention-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
}

.mention-tag.mentioned { background: #e6f8f1; color: #1d8a75; }
.mention-tag.not-mentioned { background: #fef2f2; color: #dc2626; }

.mention-count, .rank-pos {
  font-size: 12px;
  color: #6d7f7b;
  font-weight: 700;
}

.question-box {
  background: #f7f8f4;
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 13px;
  color: #073b36;
  margin-bottom: 10px;
  line-height: 1.6;
}

.answer-box {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  font-size: 13px;
  color: #073b36;
  background: #f7f8f4;
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 12px;
  margin: 0;
  max-height: 320px;
  overflow-y: auto;
}

.result-meta {
  display: flex;
  gap: 16px;
  margin-top: 8px;
  font-size: 11px;
  color: #9ba8a5;
}

.dialog {
  width: min(560px, 92vw);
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

.quick-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: #6d7f7b;
}

.quick-questions button {
  border: 1px solid #e7ebe7;
  background: #fff;
  color: #073b36;
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 12px;
  cursor: pointer;
}

.quick-questions button:hover {
  border-color: #29a78f;
  color: #29a78f;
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

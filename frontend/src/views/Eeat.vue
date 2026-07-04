<template>
  <div>
    <div class="page-head">
      <div>
        <span>E-E-A-T SCORE</span>
        <h1>E-E-A-T 评分</h1>
        <p>基于 Google E-E-A-T 框架，评估品牌在经验、专业、权威、可信四个维度的表现并生成改进建议。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">
          新建评估任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <!-- 概览指标 -->
    <div class="metric-grid" v-if="assessments.length > 0">
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">≋</span></div>
        <small>累计评估任务</small>
        <strong>{{ assessments.length }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">↗</span></div>
        <small>平均综合分</small>
        <strong>{{ avgOverallScore }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">★</span></div>
        <small>最高维度分</small>
        <strong>{{ maxDimensionScore }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top"><span class="metric-icon">!</span></div>
        <small>改进建议总数</small>
        <strong>{{ totalSuggestions }}</strong>
      </article>
    </div>

    <!-- 评估列表 -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>评估任务列表</h3>
          <p>点击「查看」可查看四维度评分详情和改进建议。</p>
        </div>
      </div>

      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务名称</th>
              <th>品牌</th>
              <th>状态</th>
              <th>综合分</th>
              <th>经验</th>
              <th>专业</th>
              <th>权威</th>
              <th>可信</th>
              <th>建议数</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in assessments" :key="item.id">
              <td><b>{{ item.name }}</b></td>
              <td>{{ item.brandName }}</td>
              <td>
                <span class="status-tag" :class="statusClass(item.status)">
                  {{ statusLabel(item.status) }}
                </span>
              </td>
              <td>
                <span class="score-pill-sm" :class="scoreClass(item.overallScore)">
                  {{ item.overallScore ? item.overallScore.toFixed(1) : '-' }}
                </span>
              </td>
              <td><span class="dim-sm" :class="scoreClass(item.experienceScore)">{{ item.experienceScore?.toFixed(0) || '-' }}</span></td>
              <td><span class="dim-sm" :class="scoreClass(item.expertiseScore)">{{ item.expertiseScore?.toFixed(0) || '-' }}</span></td>
              <td><span class="dim-sm" :class="scoreClass(item.authorityScore)">{{ item.authorityScore?.toFixed(0) || '-' }}</span></td>
              <td><span class="dim-sm" :class="scoreClass(item.trustScore)">{{ item.trustScore?.toFixed(0) || '-' }}</span></td>
              <td>{{ item.suggestionCount }}</td>
              <td>{{ formatDate(item.createdAt) }}</td>
              <td>
                <button class="btn-link" type="button" @click="viewAssessment(item)">查看</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && assessments.length === 0" class="empty">暂无评估任务，点击右上角创建</div>
    </section>

    <!-- 评估详情抽屉 -->
    <div v-if="selectedAssessment" class="overlay" @click.self="selectedAssessment = null">
      <div class="drawer">
        <div class="drawer-head">
          <div>
            <h3>{{ selectedAssessment.name }}</h3>
            <p>{{ selectedAssessment.brandName }} · {{ formatDate(selectedAssessment.createdAt) }}</p>
          </div>
          <button class="btn-close" type="button" @click="selectedAssessment = null">×</button>
        </div>

        <!-- 综合分 + 统计 -->
        <div class="drawer-metrics">
          <div>
            <small>综合评分</small>
            <span class="score-pill-sm" :class="scoreClass(selectedAssessment.overallScore)">
              {{ selectedAssessment.overallScore ? selectedAssessment.overallScore.toFixed(1) : '-' }}
            </span>
          </div>
          <div>
            <small>建议总数</small>
            <b>{{ selectedAssessment.suggestionCount }}</b>
          </div>
          <div>
            <small>高优先级</small>
            <b class="high-count">{{ selectedAssessment.highPriorityCount }}</b>
          </div>
          <div>
            <small>状态</small>
            <span class="status-tag" :class="statusClass(selectedAssessment.status)">
              {{ statusLabel(selectedAssessment.status) }}
            </span>
          </div>
        </div>

        <!-- 四维度评分卡片 -->
        <div class="dimension-grid">
          <div class="dim-card" v-for="dim in dimensions" :key="dim.key">
            <div class="dim-card-head">
              <span class="dim-icon" :style="{ background: dim.bg, color: dim.color }">{{ dim.icon }}</span>
              <small>{{ dim.label }}</small>
            </div>
            <div class="dim-score-bar">
              <div class="dim-bar-track">
                <div
                  class="dim-bar-fill"
                  :style="{ width: getDimScore(dim.key) + '%', background: dim.color }"
                ></div>
              </div>
              <b>{{ getDimScore(dim.key)?.toFixed(1) || '0' }}</b>
            </div>
          </div>
        </div>

        <!-- 维度详细分析 -->
        <div class="analysis-section" v-if="dimensionDetails">
          <h4>维度详细分析</h4>
          <div
            v-for="dim in dimensions"
            :key="'detail-' + dim.key"
            class="analysis-card"
          >
            <span class="dim-tag" :style="{ background: dim.bg, color: dim.color }">{{ dim.label }}</span>
            <p>{{ getDimensionDetail(dim.detailKey) }}</p>
          </div>
        </div>

        <!-- 改进建议列表 -->
        <div class="suggestion-section">
          <h4>改进建议（{{ selectedAssessment.suggestions?.length || 0 }}）</h4>
          <div
            v-for="suggestion in selectedAssessment.suggestions"
            :key="suggestion.id"
            class="suggestion-card"
          >
            <div class="suggestion-head">
              <span class="dim-tag" :style="dimStyle(suggestion.dimension)">{{ dimensionLabel(suggestion.dimension) }}</span>
              <span class="priority-tag" :class="priorityClass(suggestion.priority)">
                {{ priorityLabel(suggestion.priority) }}
              </span>
              <span class="impact-score">影响分: {{ suggestion.impactScore?.toFixed(0) || 0 }}</span>
            </div>
            <h5>{{ suggestion.title }}</h5>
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

    <!-- 创建对话框 -->
    <div v-if="showCreateDialog" class="overlay" @click.self="showCreateDialog = false">
      <div class="dialog">
        <div class="dialog-head">
          <h3>新建 E-E-A-T 评估</h3>
          <button class="btn-close" type="button" @click="showCreateDialog = false">×</button>
        </div>

        <div class="dialog-body">
          <label>
            <span>任务名称</span>
            <input v-model.trim="form.name" placeholder="例如：灵雀数据E-E-A-T评估" />
          </label>

          <label>
            <span>品牌名称</span>
            <input v-model.trim="form.brandName" placeholder="例如：灵雀数据科技" />
          </label>

          <label>
            <span>官网地址</span>
            <input v-model.trim="form.websiteUrl" placeholder="例如：https://www.lingquegeo.com" />
          </label>

          <label>
            <span>所属行业</span>
            <input v-model.trim="form.industry" placeholder="例如：GEO优化和AI搜索增长" />
          </label>

          <label>
            <span>内容摘要（可选）</span>
            <textarea
              v-model.trim="form.contentSummary"
              rows="4"
              placeholder="简要描述品牌的核心业务、产品服务、目标客户和竞争优势等信息..."
            ></textarea>
          </label>

          <div v-if="createError" class="form-error">{{ createError }}</div>
        </div>

        <div class="dialog-footer">
          <button class="btn btn-soft" type="button" @click="showCreateDialog = false">取消</button>
          <button class="btn btn-dark" type="button" :disabled="creating" @click="handleCreate">
            {{ creating ? '评估中...' : '开始评估' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  createEeatAssessment,
  getEeatAssessments,
  updateSuggestionStatus,
  type EeatAssessment,
  type EeatSuggestion
} from '@/api/eeat'

const assessments = ref<EeatAssessment[]>([])
const loading = ref(true)
const errorMessage = ref('')
const showCreateDialog = ref(false)
const creating = ref(false)
const createError = ref('')
const selectedAssessment = ref<EeatAssessment | null>(null)

const form = ref({
  name: '',
  brandName: '灵雀数据科技',
  websiteUrl: 'https://www.lingquegeo.com',
  industry: 'GEO优化和AI搜索增长',
  contentSummary: ''
})

const dimensions = [
  { key: 'experienceScore', detailKey: 'experience', label: '经验', icon: 'E', color: '#29a78f', bg: '#e6f8f1' },
  { key: 'expertiseScore', detailKey: 'expertise', label: '专业', icon: 'E', color: '#2563eb', bg: '#e6f0fe' },
  { key: 'authorityScore', detailKey: 'authority', label: '权威', icon: 'A', color: '#b7791f', bg: '#fef9e6' },
  { key: 'trustScore', detailKey: 'trust', label: '可信', icon: 'T', color: '#7c3aed', bg: '#f5f3ff' }
]

onMounted(async () => {
  await loadAssessments()
})

async function loadAssessments() {
  loading.value = true
  try {
    const result = await getEeatAssessments(1, 50)
    assessments.value = result.records
  } catch {
    assessments.value = []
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
    const assessment = await createEeatAssessment({
      name: form.value.name,
      brandName: form.value.brandName,
      websiteUrl: form.value.websiteUrl || undefined,
      industry: form.value.industry || undefined,
      contentSummary: form.value.contentSummary || undefined
    })

    assessments.value.unshift(assessment)
    showCreateDialog.value = false
    form.value = {
      name: '',
      brandName: '灵雀数据科技',
      websiteUrl: 'https://www.lingquegeo.com',
      industry: 'GEO优化和AI搜索增长',
      contentSummary: ''
    }
    selectedAssessment.value = assessment
  } catch (e: unknown) {
    createError.value = e instanceof Error ? e.message : '创建失败'
  } finally {
    creating.value = false
  }
}

async function adoptSuggestion(suggestion: EeatSuggestion) {
  try {
    await updateSuggestionStatus(suggestion.id, 'ADOPTED')
    suggestion.status = 'ADOPTED'
  } catch (e) {
    console.error(e)
  }
}

async function ignoreSuggestion(suggestion: EeatSuggestion) {
  try {
    await updateSuggestionStatus(suggestion.id, 'IGNORED')
    suggestion.status = 'IGNORED'
  } catch (e) {
    console.error(e)
  }
}

function viewAssessment(item: EeatAssessment) {
  selectedAssessment.value = item
}

const avgOverallScore = computed(() => {
  const valid = assessments.value.filter((t) => t.overallScore)
  if (valid.length === 0) return '-'
  const sum = valid.reduce((acc, t) => acc + (t.overallScore || 0), 0)
  return (sum / valid.length).toFixed(1)
})

const maxDimensionScore = computed(() => {
  let max = 0
  for (const t of assessments.value) {
    const scores = [t.experienceScore, t.expertiseScore, t.authorityScore, t.trustScore]
      .filter((s) => s != null) as number[]
    const taskMax = Math.max(...scores, 0)
    if (taskMax > max) max = taskMax
  }
  return max > 0 ? max.toFixed(0) : '-'
})

const totalSuggestions = computed(() =>
  assessments.value.reduce((acc, t) => acc + (t.suggestionCount || 0), 0)
)

const dimensionDetails = computed(() => {
  if (!selectedAssessment.value?.dimensionDetails) return null
  try {
    return JSON.parse(selectedAssessment.value.dimensionDetails)
  } catch {
    return null
  }
})

function getDimScore(key: string): number | null {
  if (!selectedAssessment.value) return null
  const map: Record<string, number | null> = {
    experienceScore: selectedAssessment.value.experienceScore,
    expertiseScore: selectedAssessment.value.expertiseScore,
    authorityScore: selectedAssessment.value.authorityScore,
    trustScore: selectedAssessment.value.trustScore
  }
  return map[key] ?? null
}

function getDimensionDetail(key: string): string {
  if (!dimensionDetails.value) return '-'
  return dimensionDetails.value[key] || '-'
}

function dimStyle(dimension: string) {
  const dim = dimensions.find((d) => d.key.replace('Score', '').toUpperCase() === dimension.toUpperCase())
  if (dim) {
    return { background: dim.bg, color: dim.color }
  }
  return {}
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '评估中',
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

function dimensionLabel(dimension: string) {
  const map: Record<string, string> = {
    EXPERIENCE: '经验',
    EXPERTISE: '专业',
    AUTHORITY: '权威',
    TRUST: '可信'
  }
  return map[dimension] || dimension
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
    OPEN: 'pending',
    ADOPTED: 'completed',
    IGNORED: 'failed'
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

.score-pill-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 48px;
  height: 24px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 12px;
}

.score-pill-sm.high { background: #e6f8f1; color: #1d8a75; }
.score-pill-sm.middle { background: #fef9e6; color: #b7791f; }
.score-pill-sm.low { background: #fef2f2; color: #dc2626; }

.dim-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 20px;
  border-radius: 6px;
  font-weight: 700;
  font-size: 11px;
}

.dim-sm.high { background: #e6f8f1; color: #1d8a75; }
.dim-sm.middle { background: #fef9e6; color: #b7791f; }
.dim-sm.low { background: #fef2f2; color: #dc2626; }

.high-count { color: #dc2626; font-weight: 800; }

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
  width: min(720px, 100%);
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

.dimension-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  padding: 16px 24px;
}

.dim-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 14px;
  background: #fff;
}

.dim-card-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.dim-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 13px;
}

.dim-card-head small {
  font-size: 13px;
  font-weight: 700;
  color: #073b36;
}

.dim-score-bar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dim-bar-track {
  flex: 1;
  height: 8px;
  border-radius: 4px;
  background: #f0f2ee;
  overflow: hidden;
}

.dim-bar-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.4s ease;
}

.dim-score-bar b {
  font-size: 16px;
  color: #073b36;
  min-width: 36px;
  text-align: right;
}

.analysis-section {
  padding: 0 24px 16px;
}

.analysis-section h4 {
  font-size: 14px;
  color: #073b36;
  margin: 0 0 12px;
}

.analysis-card {
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 12px 14px;
  background: #fff;
  margin-bottom: 8px;
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.dim-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
  flex-shrink: 0;
}

.analysis-card p {
  margin: 0;
  font-size: 13px;
  color: #073b36;
  line-height: 1.7;
}

.suggestion-section {
  padding: 0 24px 24px;
}

.suggestion-section h4 {
  font-size: 14px;
  color: #073b36;
  margin: 0 0 12px;
}

.suggestion-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
  margin-bottom: 12px;
}

.suggestion-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.priority-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
}

.priority-tag.high { background: #fef2f2; color: #dc2626; }
.priority-tag.medium { background: #fef9e6; color: #b7791f; }
.priority-tag.low { background: #f0f8f5; color: #1d8a75; }

.impact-score {
  font-size: 12px;
  color: #6d7f7b;
  font-weight: 700;
}

.suggestion-card h5 {
  margin: 0 0 8px;
  font-size: 14px;
  color: #073b36;
}

.suggestion-desc {
  margin: 0 0 10px;
  font-size: 13px;
  color: #6d7f7b;
  line-height: 1.6;
}

.suggestion-action {
  background: #f7f8f4;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 13px;
  color: #073b36;
  line-height: 1.6;
}

.suggestion-action b {
  color: #29a78f;
}

.suggestion-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.suggestion-actions {
  display: flex;
  gap: 8px;
}

.btn-sm {
  padding: 6px 14px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  border: none;
}

.btn-soft {
  background: #e6f8f1;
  color: #1d8a75;
}

.btn-soft:hover {
  background: #d0f0e5;
}

.btn-ghost {
  background: transparent;
  color: #6d7f7b;
  border: 1px solid #e7ebe7;
}

.btn-ghost:hover {
  border-color: #dc2626;
  color: #dc2626;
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
  .dimension-grid {
    grid-template-columns: 1fr;
  }
}
</style>

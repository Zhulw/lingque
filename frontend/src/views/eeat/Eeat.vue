<template>
  <div class="eeat-page">
    <div class="page-head workspace-jade-card">
      <div class="head-left">
        <div class="eyebrow">
          <span class="seal-mark">权</span>
          <span>E-E-A-T AUTHORITATIVE MATRIX · 经验/专业/权威/可信 评估</span>
        </div>
        <h1>E-E-A-T 证据库与权威评分</h1>
        <p>基于 Google E-E-A-T 框架与大模型信源白帽准则，评估品牌在经验（Experience）、专业（Expertise）、权威（Authoritativeness）、可信（Trustworthiness）四维度的表现并生成加固建议。</p>
      </div>
      <div class="head-actions">
        <button class="primary-btn" type="button" @click="showCreateDialog = true">
          + 新建 E-E-A-T 评估任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <EeatMetricCards
      v-if="assessments.length > 0"
      :total-assessments="assessments.length"
      :avg-overall-score="avgOverallScore"
      :max-dimension-score="maxDimensionScore"
      :total-suggestions="totalSuggestions"
    />

    <section class="workspace-jade-card panel-section">
      <div class="panel-head">
        <div class="ph-title">
          <span class="ph-dot"></span>
          <div>
            <h3>E-E-A-T 评估任务列表</h3>
            <p>点击「查看」可调取四维度深度评分、证据链与加固建议。</p>
          </div>
        </div>
      </div>

      <EeatAssessmentTable
        :assessments="assessments"
        @view="viewAssessment"
        @delete="handleDelete"
      />

      <div v-if="loading" class="loading-state">
        <span class="loading-spinner"></span>
        <span>正在加载评估任务...</span>
      </div>
      <div v-if="!loading && assessments.length === 0" class="empty-state">
        <div class="empty-icon">🛡️</div>
        <p>暂无评估任务，点击右上角「+ 新建 E-E-A-T 评估任务」开启深度质检！</p>
      </div>
    </section>

    <EeatAssessmentDrawer
      :assessment="selectedAssessment"
      :dimension-details="dimensionDetails"
      @close="closeAssessment"
      @adopt="adoptSuggestion"
      @ignore="ignoreSuggestion"
      @enhanced="handleEnhanced"
    />

    <CreateEeatAssessmentDialog
      v-model="showCreateDialog"
      :creating="creating"
      :error-message="createError"
      :reset-key="createResetKey"
      @submit="handleCreate"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { EeatAssessment, EeatAssessmentCreateRequest } from '@/api/eeat'
import { deleteEeatAssessment } from '@/api/eeat'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import CreateEeatAssessmentDialog from './components/CreateEeatAssessmentDialog.vue'
import EeatAssessmentDrawer from './components/EeatAssessmentDrawer.vue'
import EeatAssessmentTable from './components/EeatAssessmentTable.vue'
import EeatMetricCards from './components/EeatMetricCards.vue'
import { useEeatAssessments } from './composables/useEeatAssessments'

const showCreateDialog = ref(false)
const createResetKey = ref(0)
const {
  assessments,
  loading,
  errorMessage,
  creating,
  createError,
  selectedAssessment,
  avgOverallScore,
  maxDimensionScore,
  totalSuggestions,
  dimensionDetails,
  loadAssessments,
  createAssessment,
  adoptSuggestion,
  ignoreSuggestion,
  viewAssessment,
  closeAssessment
} = useEeatAssessments()

onMounted(loadAssessments)

async function handleCreate(payload: EeatAssessmentCreateRequest) {
  const assessment = await createAssessment(payload)
  if (!assessment) return

  showCreateDialog.value = false
  createResetKey.value += 1
  notifySuccess('E-E-A-T 评估任务已创建！')
}

async function handleDelete(assessment: EeatAssessment) {
  const confirmed = await confirmAction(
    `确定要删除评估任务「${assessment.name}」吗？删除后无法恢复。`,
    { title: '删除评估任务', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    await deleteEeatAssessment(assessment.id)
    await loadAssessments()
    notifySuccess('评估任务已删除')
  } catch (error) {
    notifyError(error, '删除评估任务失败，请稍后重试')
  }
}

function handleEnhanced(assessment: EeatAssessment) {
  selectedAssessment.value = assessment
  const index = assessments.value.findIndex(a => a.id === assessment.id)
  if (index >= 0) {
    assessments.value[index] = assessment
  }
}
</script>

<style scoped>
.eeat-page {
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

.panel-section {
  padding: 24px 28px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
}

.ph-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.ph-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00F2B6;
  margin-top: 6px;
  box-shadow: 0 0 8px #00F2B6;
}

.ph-title h3 {
  font-family: var(--lq-font-serif, serif);
  font-size: 17px;
  font-weight: 800;
  color: #0F172A !important;
  margin: 0;
}

.ph-title p {
  font-size: 12px;
  color: #64748B !important;
  margin: 4px 0 0;
}

.global-error { margin-bottom: 16px; }
.form-error {
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(239, 68, 68, 0.15);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #EF4444;
  font-size: 13px;
}

.loading-state, .empty-state {
  padding: 48px;
  text-align: center;
  color: #94A3B8;
}

.empty-icon { font-size: 32px; margin-bottom: 10px; }
</style>

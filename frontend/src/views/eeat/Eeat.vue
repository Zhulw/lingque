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

    <EeatMetricCards
      v-if="assessments.length > 0"
      :total-assessments="assessments.length"
      :avg-overall-score="avgOverallScore"
      :max-dimension-score="maxDimensionScore"
      :total-suggestions="totalSuggestions"
    />

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>评估任务列表</h3>
          <p>点击「查看」可查看四维度评分详情和改进建议。</p>
        </div>
      </div>

      <EeatAssessmentTable
        :assessments="assessments"
        @view="viewAssessment"
        @delete="handleDelete"
      />

      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && assessments.length === 0" class="empty">暂无评估任务，点击右上角创建</div>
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
    console.error('删除评估任务失败:', error)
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
.global-error {
  margin-bottom: 16px;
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
</style>

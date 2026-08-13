import { computed, ref } from 'vue'
import {
  createEeatAssessment,
  getEeatAssessments,
  updateSuggestionStatus,
  type EeatAssessment,
  type EeatAssessmentCreateRequest,
  type EeatSuggestion
} from '@/api/eeat'

export function useEeatAssessments() {
  const assessments = ref<EeatAssessment[]>([])
  const loading = ref(true)
  const errorMessage = ref('')
  const creating = ref(false)
  const createError = ref('')
  const selectedAssessment = ref<EeatAssessment | null>(null)

  const avgOverallScore = computed(() => {
    const valid = assessments.value.filter((assessment) => assessment.overallScore)
    if (valid.length === 0) return '-'

    const sum = valid.reduce((acc, assessment) => acc + (assessment.overallScore || 0), 0)
    return (sum / valid.length).toFixed(1)
  })

  const maxDimensionScore = computed(() => {
    let max = 0

    for (const assessment of assessments.value) {
      const scores = [
        assessment.experienceScore,
        assessment.expertiseScore,
        assessment.authorityScore,
        assessment.trustScore
      ].filter((score) => score != null) as number[]
      const taskMax = Math.max(...scores, 0)

      if (taskMax > max) max = taskMax
    }

    return max > 0 ? max.toFixed(0) : '-'
  })

  const totalSuggestions = computed(() =>
    assessments.value.reduce((acc, assessment) => acc + (assessment.suggestionCount || 0), 0)
  )

  const dimensionDetails = computed<Record<string, string> | null>(() => {
    if (!selectedAssessment.value?.dimensionDetails) return null

    try {
      return JSON.parse(selectedAssessment.value.dimensionDetails)
    } catch {
      return null
    }
  })

  async function loadAssessments() {
    loading.value = true
    errorMessage.value = ''

    try {
      const result = await getEeatAssessments(1, 50)
      assessments.value = result.records
    } catch (error) {
      assessments.value = []
      errorMessage.value = error instanceof Error ? error.message : 'E-E-A-T 评估加载失败'
    } finally {
      loading.value = false
    }
  }

  async function createAssessment(payload: EeatAssessmentCreateRequest) {
    createError.value = ''

    if (!payload.name.trim()) {
      createError.value = '请输入任务名称'
      return null
    }

    if (!payload.brandName.trim()) {
      createError.value = '请输入品牌名称'
      return null
    }

    creating.value = true

    try {
      const assessment = await createEeatAssessment(payload)
      assessments.value.unshift(assessment)
      selectedAssessment.value = assessment
      return assessment
    } catch (error) {
      createError.value = error instanceof Error ? error.message : '创建失败'
      return null
    } finally {
      creating.value = false
    }
  }

  async function adoptSuggestion(suggestion: EeatSuggestion) {
    try {
      await updateSuggestionStatus(suggestion.id, 'ADOPTED')
      suggestion.status = 'ADOPTED'
    } catch (error) {
      console.error(error)
    }
  }

  async function ignoreSuggestion(suggestion: EeatSuggestion) {
    try {
      await updateSuggestionStatus(suggestion.id, 'IGNORED')
      suggestion.status = 'IGNORED'
    } catch (error) {
      console.error(error)
    }
  }

  function viewAssessment(assessment: EeatAssessment) {
    selectedAssessment.value = assessment
  }

  function closeAssessment() {
    selectedAssessment.value = null
  }

  return {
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
  }
}

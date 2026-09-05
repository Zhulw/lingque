import { computed, ref } from 'vue'

export interface EstimateNotice {
  label: string
  estimatedSeconds: number
  hint: string
}

export interface EstimateInput {
  label: string
  /** 单位：题目/任务/品牌等 */
  unit?: string
  /** 每单位预估秒数（默认按场景填） */
  perUnitSeconds?: number
  /** 固定的额外耗时（建任务、调度等），单位秒 */
  fixedOverheadSeconds?: number
  hint?: string
}

const DEFAULTS: Record<string, { per: number; overhead: number; hint: string }> = {
  monitoring: { per: 12, overhead: 25, hint: '需要等待 AI 引擎返回答案' },
  crawler: { per: 8, overhead: 15, hint: '需要触发并抓取多家 AI 引擎结果' },
  keyword: { per: 4, overhead: 10, hint: '需要逐条在 AI 中检索问题' },
  eeat: { per: 15, overhead: 30, hint: '需要 AI 评估四维度证据' },
  optimizer: { per: 20, overhead: 30, hint: '需要 AI 分析并给出改进建议' },
  publish: { per: 6, overhead: 8, hint: '需要推送至目标渠道' }
}

function formatDuration(seconds: number): string {
  if (seconds < 60) return `约 ${Math.max(5, Math.round(seconds / 5) * 5)} 秒`
  const minutes = seconds / 60
  if (minutes < 2) return `约 1 分钟`
  if (minutes < 10) return `约 ${Math.round(minutes)} 分钟`
  return `约 ${Math.round(minutes / 5) * 5} 分钟`
}

export function useEstimate(input: () => EstimateInput) {
  const estimate = computed<EstimateNotice>(() => {
    const value = input()
    const preset = DEFAULTS[value.label] ?? { per: 10, overhead: 15, hint: '需要 AI 处理时间' }
    const per = value.perUnitSeconds ?? preset.per
    const overhead = value.fixedOverheadSeconds ?? preset.overhead
    const unit = value.unit ?? '1'
    const units = Math.max(1, Number(unit) || 1)
    const total = overhead + per * units
    return {
      label: value.label,
      estimatedSeconds: total,
      hint: value.hint || preset.hint
    }
  })

  const formatted = computed(() => formatDuration(estimate.value.estimatedSeconds))
  const isLong = computed(() => estimate.value.estimatedSeconds >= 60)

  return { estimate, formatted, isLong }
}

export function useEstimateVisible(thresholdSeconds = 30) {
  const visible = ref(false)
  return {
    visible,
    show: (seconds: number) => {
      visible.value = seconds >= thresholdSeconds
    },
    hide: () => {
      visible.value = false
    }
  }
}

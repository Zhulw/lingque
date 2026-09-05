<template>
  <div class="citation-card">
    <div class="card-header">
      <div>
        <div class="card-title-row">
          <span class="card-dot"></span>
          <div class="card-title">AI 大模型引用模拟器</div>
        </div>
        <div class="card-desc">模拟目标引擎视角，检验文章是否能被 LLM 作为优质信源引用</div>
      </div>
      <div class="provider-select">
        <select v-model="provider" :disabled="loading">
          <option v-for="item in settingsStore.availableProviders" :key="item.code" :value="item.code">
            {{ item.name }} · {{ item.model }}
          </option>
          <option v-if="settingsStore.availableProviders.length === 0" value="" disabled>请先配置模型</option>
        </select>
      </div>
    </div>

    <button class="simulate-btn" :disabled="loading || !provider" @click="emit('simulate', provider)">
      <span v-if="loading" class="spinner"></span>
      {{ loading ? '模型正在推理评估中...' : '⚡ 开始多模型引用模拟' }}
    </button>

    <div v-if="loading" class="state-hint">AI 正在模拟用户搜索场景，评估本篇文章的采纳概率...</div>

    <div v-else-if="result" class="sim-result">
      <div class="result-top">
        <div class="score-ring" :class="scoreTone">
          <strong>{{ result.score }}</strong>
          <span>预估引用分</span>
        </div>
        <div class="verdict">
          <span class="verdict-tag" :class="verdictTone">
            {{ result.cited ? '✓ 会被大模型引用' : '✕ 存在引用阻碍' }}
          </span>
          <span class="likelihood">采纳置信度：<b>{{ likelihoodText }}</b></span>
          <span class="mention">品牌提及判定：<b>{{ mentionText }}</b></span>
        </div>
      </div>

      <p class="summary">{{ result.summary }}</p>

      <div v-if="result.quotes?.length" class="block">
        <div class="block-title">📑 预估命中与摘录片段</div>
        <blockquote v-for="(q, i) in result.quotes" :key="i" class="quote">{{ q }}</blockquote>
      </div>

      <div v-if="result.suggestions?.length" class="block">
        <div class="block-title">💡 算法采纳率提升建议</div>
        <ul class="suggestion-list">
          <li v-for="(s, i) in result.suggestions" :key="i">{{ s }}</li>
        </ul>
      </div>
    </div>

    <div v-else class="state-hint">
      <div class="hint-icon">🤖</div>
      <strong>选择目标大模型并开始模拟</strong>
      <p>支持针对 DeepSeek、Kimi、豆包等不同架构，前置验证文章在答案引擎眼中的可信度和被引用几率。</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { GeoCitationSimulationResult } from '@/api/content'
import { useSettingsStore } from '@/stores/settings'

const props = defineProps<{
  result: GeoCitationSimulationResult | null
  loading: boolean
}>()
const emit = defineEmits<{ simulate: [provider: string] }>()

const settingsStore = useSettingsStore()
const provider = ref(settingsStore.defaultProvider)

watch(
  () => settingsStore.defaultProvider,
  (value) => {
    if (value && !settingsStore.availableProviders.some((item) => item.code === provider.value)) {
      provider.value = value
    }
  },
  { immediate: true }
)

const scoreTone = computed(() => {
  const s = props.result?.score ?? 0
  if (s >= 80) return 'high'
  if (s >= 60) return 'mid'
  return 'low'
})

const verdictTone = computed(() => (props.result?.cited ? 'cited' : 'uncited'))

const likelihoodText = computed(() => {
  const l = props.result?.likelihood
  const map: Record<string, string> = {
    HIGH: '高概率采纳',
    MEDIUM: '中等概率',
    LOW: '低概率采纳'
  }
  return (l && map[l]) || l || '未知'
})

const mentionText = computed(() => {
  const m = props.result?.mentionType
  const map: Record<string, string> = {
    DIRECT: '直接推荐品牌名',
    INDIRECT: '间接提及产品方案',
    NONE: '未提及'
  }
  return (m && map[m]) || m || '未知'
})
</script>

<style scoped>
.citation-card {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
  padding: 22px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 16px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.card-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #0F766E;
  box-shadow: 0 0 6px #10B981;
}

.card-title {
  font-size: 15px;
  font-weight: 850;
  color: #0F172A;
  letter-spacing: -0.015em;
}

.card-desc {
  margin-top: 4px;
  font-size: 12.5px;
  color: #64748B;
}

.provider-select select {
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid #CBD5E1;
  background: #F8FAFC;
  color: #0F172A;
  font-size: 12.5px;
  font-weight: 650;
  outline: none;
}

.simulate-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px 18px;
  border: none;
  border-radius: 10px;
  font-size: 13.5px;
  font-weight: 750;
  color: #FFFFFF;
  background: #0F766E;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.25);
  transition: all var(--lq-transition-fast);
}

.simulate-btn:hover:not(:disabled) {
  background: #0D9488;
  transform: translateY(-1px);
}

.simulate-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.sim-result {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.result-top {
  display: flex;
  gap: 18px;
  align-items: center;
  padding: 14px 18px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
}

.score-ring {
  width: 76px;
  height: 76px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #FFFFFF;
  border: 4px solid #E2E8F0;
  flex-shrink: 0;
}

.score-ring strong {
  font-size: 24px;
  font-weight: 900;
  line-height: 1;
}

.score-ring span {
  font-size: 9.5px;
  color: #64748B;
  margin-top: 2px;
}

.score-ring.high { border-color: #0F766E; }
.score-ring.high strong { color: #0F766E; }
.score-ring.mid { border-color: #4338CA; }
.score-ring.mid strong { color: #4338CA; }
.score-ring.low { border-color: #D97706; }
.score-ring.low strong { color: #D97706; }

.verdict {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.verdict-tag {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: 9999px;
  font-size: 11.5px;
  font-weight: 800;
  width: fit-content;
}

.verdict-tag.cited {
  color: #059669;
  background: #ECFDF5;
  border: 1px solid #A7F3D0;
}

.verdict-tag.uncited {
  color: #DC2626;
  background: #FEF2F2;
  border: 1px solid #FECACA;
}

.likelihood, .mention {
  font-size: 12px;
  color: #475569;
}

.likelihood b, .mention b {
  color: #0F172A;
  font-weight: 750;
}

.summary {
  margin: 0;
  font-size: 13px;
  line-height: 1.65;
  color: #334155;
}

.block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.block-title {
  font-size: 12.5px;
  font-weight: 800;
  color: #0F172A;
}

.quote {
  margin: 0;
  padding: 10px 14px;
  border-left: 3px solid #0F766E;
  background: #F0FDFA;
  border-radius: 0 10px 10px 0;
  font-size: 12.5px;
  line-height: 1.6;
  color: #0F766E;
  font-weight: 600;
}

.suggestion-list {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.suggestion-list li {
  font-size: 12.5px;
  line-height: 1.6;
  color: #475569;
}

.state-hint {
  padding: 36px 20px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.hint-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  display: grid;
  place-items: center;
  font-size: 20px;
  margin-bottom: 10px;
}

.state-hint strong {
  font-size: 13.5px;
  color: #0F172A;
  margin-bottom: 4px;
}

.state-hint p {
  color: #64748B;
  font-size: 12px;
  max-width: 320px;
  margin: 0;
  line-height: 1.55;
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #FFFFFF;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>

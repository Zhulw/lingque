<template>
  <div class="citation-card">
    <div class="card-header">
      <div>
        <div class="card-title">AI 引用模拟</div>
        <div class="card-desc">让大模型扮演答案引擎，模拟判断文章是否会被引用采纳</div>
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
      {{ loading ? '模拟中...' : '开始模拟引用' }}
    </button>

    <div v-if="loading" class="state-hint">AI 正在阅读文章并评估引用可能性...</div>

    <div v-else-if="result" class="sim-result">
      <div class="result-top">
        <div class="score-ring" :class="scoreTone">
          <strong>{{ result.score }}</strong>
          <span>引用分</span>
        </div>
        <div class="verdict">
          <span class="verdict-tag" :class="verdictTone">
            {{ result.cited ? '会被引用' : '未被引用' }}
          </span>
          <span class="likelihood">可能性：{{ likelihoodText }}</span>
          <span class="mention">{{ mentionText }}</span>
        </div>
      </div>

      <p class="summary">{{ result.summary }}</p>

      <div v-if="result.quotes?.length" class="block">
        <div class="block-title">可能的引用片段</div>
        <blockquote v-for="(q, i) in result.quotes" :key="i" class="quote">{{ q }}</blockquote>
      </div>

      <div v-if="result.suggestions?.length" class="block">
        <div class="block-title">提升建议</div>
        <ul class="suggestion-list">
          <li v-for="(s, i) in result.suggestions" :key="i">{{ s }}</li>
        </ul>
      </div>
    </div>

    <div v-else class="state-hint">选择模型后点击「开始模拟引用」，查看文章在该模型视角下的被引用概率。</div>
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
  return s >= 80 ? 'good' : s >= 60 ? 'mid' : 'low'
})

const verdictTone = computed(() => (props.result?.cited ? 'cited' : 'uncited'))

const likelihoodText = computed(() => {
  const map: Record<string, string> = { high: '高', medium: '中', low: '低' }
  return map[props.result?.likelihood ?? ''] ?? '未知'
})

const mentionText = computed(() => {
  const map: Record<string, string> = {
    direct: '直接引用',
    indirect: '间接提及',
    none: '不提及'
  }
  return `提及方式：${map[props.result?.mentionType ?? ''] ?? '未知'}`
})
</script>

<style scoped>
.citation-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  height: 100%;
  padding: 18px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 14px;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.card-title {
  font-size: 15px;
  font-weight: 700;
  color: #f1f5f9;
}

.card-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.provider-select select {
  padding: 7px 10px;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  background: #1e293b;
  color: #e2e8f0;
  font-size: 12px;
  outline: none;
}

.simulate-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px 16px;
  border: none;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 700;
  color: #0f172a;
  background: linear-gradient(135deg, #34d399, #38bdf8);
  cursor: pointer;
  transition: opacity 0.2s;
}

.simulate-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.state-hint {
  padding: 18px 4px;
  font-size: 12px;
  color: #64748b;
  text-align: center;
  border: 1px dashed rgba(255, 255, 255, 0.12);
  border-radius: 10px;
}

.sim-result {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.result-top {
  display: flex;
  align-items: center;
  gap: 16px;
}

.score-ring {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 76px;
  height: 76px;
  border-radius: 50%;
  border: 3px solid #38bdf8;
  background: rgba(56, 189, 248, 0.08);
  flex-shrink: 0;
}

.score-ring.good {
  border-color: #34d399;
  background: rgba(52, 211, 153, 0.1);
}

.score-ring.mid {
  border-color: #fbbf24;
  background: rgba(251, 191, 36, 0.1);
}

.score-ring.low {
  border-color: #f87171;
  background: rgba(248, 113, 113, 0.1);
}

.score-ring strong {
  font-size: 22px;
  color: #f8fafc;
  line-height: 1;
}

.score-ring span {
  margin-top: 4px;
  font-size: 10px;
  color: #94a3b8;
}

.verdict {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.verdict-tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 700;
  width: fit-content;
}

.verdict-tag.cited {
  color: #052e16;
  background: #34d399;
}

.verdict-tag.uncited {
  color: #450a0a;
  background: #f87171;
}

.likelihood {
  font-size: 12px;
  color: #cbd5e1;
}

.mention {
  font-size: 12px;
  color: #94a3b8;
}

.summary {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #e2e8f0;
}

.block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.block-title {
  font-size: 12px;
  font-weight: 700;
  color: #94a3b8;
  letter-spacing: 0.5px;
}

.quote {
  margin: 0;
  padding: 10px 12px;
  border-left: 3px solid #38bdf8;
  background: rgba(56, 189, 248, 0.08);
  border-radius: 0 8px 8px 0;
  font-size: 12px;
  line-height: 1.6;
  color: #cbd5e1;
}

.suggestion-list {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.suggestion-list li {
  font-size: 12px;
  line-height: 1.6;
  color: #cbd5e1;
}

.spinner {
  width: 13px;
  height: 13px;
  border: 2px solid rgba(15, 23, 42, 0.3);
  border-top-color: #0f172a;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>

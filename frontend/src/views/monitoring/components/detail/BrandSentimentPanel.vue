<template>
  <section class="panel sentiment-panel">
    <div class="panel-head">
      <div>
        <h3>品牌情绪分析</h3>
        <p>AI 回答提到品牌时的情绪倾向（正面 / 中性 / 负面），帮您发现口碑风险与正面亮点。</p>
      </div>
      <div class="panel-actions">
        <button
          class="btn btn-soft"
          type="button"
          :disabled="analyzing"
          @click="analyze"
        >
          {{ analyzing ? '分析中...' : overview?.analyzed ? '重新分析' : '开始分析' }}
        </button>
      </div>
    </div>

    <div v-if="!overview && !loading" class="sentiment-empty">
      暂无情绪分析数据，点击「开始分析」对本次检测中提及品牌的内容进行情绪标注。
    </div>

    <template v-if="overview && overview.total > 0">
      <div class="sentiment-metrics">
        <div class="sentiment-metric positive">
          <small>正面</small>
          <strong>{{ overview.positive }}</strong>
          <span>{{ overview.positiveRate }}%</span>
        </div>
        <div class="sentiment-metric neutral">
          <small>中性</small>
          <strong>{{ overview.neutral }}</strong>
          <span>{{ totalNeutralRate }}%</span>
        </div>
        <div class="sentiment-metric negative">
          <small>负面</small>
          <strong>{{ overview.negative }}</strong>
          <span>{{ overview.negativeRate }}%</span>
        </div>
      </div>

      <div class="sentiment-bars">
        <div class="sentiment-bar-track">
          <div class="sentiment-bar positive" :style="{ width: overview.positiveRate + '%' }" :title="'正面 ' + overview.positiveRate + '%'"></div>
          <div class="sentiment-bar neutral" :style="{ width: totalNeutralRate + '%' }" :title="'中性 ' + totalNeutralRate + '%'"></div>
          <div class="sentiment-bar negative" :style="{ width: overview.negativeRate + '%' }" :title="'负面 ' + overview.negativeRate + '%'"></div>
        </div>
      </div>

      <div class="sentiment-summary" :class="summaryClass">
        {{ summaryText }}
      </div>

      <ul v-if="overview.items.length > 0" class="sentiment-list">
        <li v-for="item in overview.items" :key="item.answerId" class="sentiment-item">
          <span class="sentiment-tag" :class="item.sentiment.toLowerCase()">
            {{ sentimentLabel(item.sentiment) }}
          </span>
          <span class="sentiment-score" :class="item.sentiment.toLowerCase()">{{ item.score }}</span>
          <div class="sentiment-content">
            <div class="sentiment-question">{{ item.question || '—' }}</div>
            <div class="sentiment-excerpt">{{ item.excerpt || '—' }}</div>
          </div>
        </li>
      </ul>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { analyzeSentiment, getSentimentOverview, type SentimentOverview } from '@/api/reportInsights'
import { notifyError } from '@/utils/feedback'

const props = defineProps<{
  runId?: string | number
}>()

const loading = ref(false)
const analyzing = ref(false)
const overview = ref<SentimentOverview | null>(null)

const totalNeutralRate = computed(() => {
  if (!overview.value || overview.value.total === 0) return 0
  return Number((100 - overview.value.positiveRate - overview.value.negativeRate).toFixed(1))
})

const summaryText = computed(() => {
  if (!overview.value || overview.value.total === 0) return ''
  if (overview.value.negativeRate >= 30) return '负面情绪占比较高，建议优先排查口碑风险点并补充正面事实素材。'
  if (overview.value.positiveRate >= 50) return '整体口碑正面，可将正面回答作为信任素材持续放大。'
  return '整体情绪中性，建议补充差异化优势内容，提升被推荐的概率。'
})

const summaryClass = computed(() => {
  if (!overview.value || overview.value.total === 0) return ''
  if (overview.value.negativeRate >= 30) return 'negative'
  if (overview.value.positiveRate >= 50) return 'positive'
  return 'neutral'
})

function sentimentLabel(sentiment: string) {
  if (sentiment === 'POSITIVE') return '正面'
  if (sentiment === 'NEGATIVE') return '负面'
  return '中性'
}

async function load() {
  loading.value = true
  try {
    overview.value = await getSentimentOverview(props.runId)
  } catch (error) {
    overview.value = null
  } finally {
    loading.value = false
  }
}

async function analyze() {
  analyzing.value = true
  try {
    overview.value = await analyzeSentiment(props.runId)
  } catch (error) {
    notifyError(error, '情绪分析失败，请稍后重试')
  } finally {
    analyzing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.panel-actions {
  flex-shrink: 0;
}

.sentiment-empty {
  padding: 26px;
  text-align: center;
  color: var(--lq-color-text-muted, #64748b);
  background: var(--lq-color-surface-soft, #fafbfc);
  border-radius: 10px;
  font-size: 13px;
}

.sentiment-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin: 16px 0;
}

.sentiment-metric {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 12px 14px;
  border: 1px solid var(--lq-color-border, #e8ecf3);
  border-radius: 12px;
}

.sentiment-metric small { color: var(--lq-color-text-muted, #64748b); font-size: 12px; }
.sentiment-metric strong { font-size: 22px; }
.sentiment-metric span { color: var(--lq-color-text-muted, #64748b); font-size: 12px; }

.sentiment-metric.positive strong { color: var(--lq-color-jade, #15803d); }
.sentiment-metric.neutral strong { color: var(--lq-color-text-muted, #64748b); }
.sentiment-metric.negative strong { color: var(--lq-color-danger, #dc2626); }

.sentiment-bars { margin-bottom: 14px; }

.sentiment-bar-track {
  display: flex;
  height: 10px;
  border-radius: 999px;
  overflow: hidden;
  background: var(--lq-color-surface-soft, #eef1f6);
}

.sentiment-bar { height: 100%; transition: width 0.4s ease; }
.sentiment-bar.positive { background: var(--lq-color-jade, #15803d); }
.sentiment-bar.neutral { background: var(--lq-color-text-muted, #94a3b8); }
.sentiment-bar.negative { background: var(--lq-color-danger, #dc2626); }

.sentiment-summary {
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 13px;
  margin-bottom: 14px;
  background: var(--lq-color-surface-soft, #f8fafc);
  color: var(--lq-color-text-muted, #64748b);
}

.sentiment-summary.positive { background: var(--lq-color-success-soft, #f0fdf4); color: var(--lq-color-success, #047857); }
.sentiment-summary.negative { background: var(--lq-color-danger-soft, #fef2f2); color: var(--lq-color-danger, #b91c1c); }

.sentiment-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sentiment-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid var(--lq-color-border, #e8ecf3);
  border-radius: 10px;
}

.sentiment-tag {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 999px;
}

.sentiment-tag.positive { color: var(--lq-color-success, #047857); background: var(--lq-color-success-soft, #f0fdf4); }
.sentiment-tag.neutral { color: var(--lq-color-text-muted, #475569); background: var(--lq-color-surface-soft, #f1f5f9); }
.sentiment-tag.negative { color: var(--lq-color-danger, #b91c1c); background: var(--lq-color-danger-soft, #fef2f2); }

.sentiment-score {
  flex-shrink: 0;
  width: 34px;
  text-align: center;
  font-weight: 700;
  font-size: 13px;
}

.sentiment-score.positive { color: var(--lq-color-jade, #15803d); }
.sentiment-score.neutral { color: var(--lq-color-text-muted, #64748b); }
.sentiment-score.negative { color: var(--lq-color-danger, #dc2626); }

.sentiment-content {
  flex: 1;
  min-width: 0;
}

.sentiment-question {
  font-size: 13px;
  font-weight: 600;
  color: var(--lq-color-text, #172033);
  margin-bottom: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sentiment-excerpt {
  font-size: 12px;
  color: var(--lq-color-text-muted, #64748b);
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

@media (max-width: 640px) {
  .sentiment-metrics { grid-template-columns: 1fr; }
}
</style>

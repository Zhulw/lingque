<template>
  <div class="recheck-page">
    <section class="hero-card">
      <div>
        <div class="eyebrow">AI VISIBILITY RECHECK</div>
        <h1>文章回测报告</h1>
        <p>基于关键词问题库模拟用户真实提问，检测 AI 回答中的品牌提及、关键词覆盖、主题命中和风险表达。</p>
      </div>
      <button class="secondary-btn" type="button" @click="loadReport">刷新报告</button>
    </section>

    <section v-if="run" class="summary-card">
      <div class="run-head">
        <div>
          <h2>{{ run.runName }}</h2>
          <p>
            状态：<strong>{{ statusLabel(run.status) }}</strong>
            <span> · </span>
            问题数：{{ run.questionCount }}
            <span> · </span>
            Provider：{{ run.providerScope || '-' }}
          </p>
        </div>
        <div class="score-main">
          <span>综合分</span>
          <strong>{{ showScore(run.overallScore) }}</strong>
        </div>
      </div>

      <div class="metrics">
        <div>
          <span>品牌提及率</span>
          <strong>{{ showPercent(run.brandMentionRate) }}</strong>
        </div>
        <div>
          <span>品牌准确性</span>
          <strong>{{ showScore(run.brandAccuracyScore) }}</strong>
        </div>
        <div>
          <span>问题覆盖</span>
          <strong>{{ showScore(run.questionCoverageScore) }}</strong>
        </div>
        <div>
          <span>GEO 可引用性</span>
          <strong>{{ showScore(run.geoCitationScore) }}</strong>
        </div>
        <div>
          <span>风险控制</span>
          <strong>{{ showScore(run.riskScore) }}</strong>
        </div>
      </div>

      <p v-if="run.status === 'running'" class="running-text">
        回测正在执行中，系统会自动刷新结果。
      </p>
      <p v-if="run.status === 'failed'" class="error-text">
        {{ run.errorMessage || '回测失败' }}
      </p>
    </section>

    <section class="result-card">
      <div class="card-head">
        <h2>问题级回测明细</h2>
        <p>每条记录对应一个问题在一个 AI 平台上的回答与评分。</p>
      </div>

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="results.length === 0" class="empty">暂无明细。回测任务可能仍在执行。</div>

      <div v-else class="result-list">
        <article v-for="item in results" :key="item.id" class="result-item">
          <div class="item-head">
            <div>
              <div class="item-top">
                <span>{{ item.provider }}</span>
                <span>{{ item.model || '-' }}</span>
                <span>评分 {{ showScore(item.score) }}</span>
                <span :class="item.brandMentioned ? 'ok-pill' : 'warn-pill'">
                  {{ item.brandMentioned ? '已提及品牌' : '未提及品牌' }}
                </span>
              </div>
              <h3>{{ item.questionText }}</h3>
            </div>
          </div>

          <div class="hit-row">
            <div>
              <strong>关键词命中</strong>
              <p>{{ item.keywordHits?.length ? item.keywordHits.join('、') : '无' }}</p>
            </div>
            <div>
              <strong>主题命中</strong>
              <p>{{ item.topicHits?.length ? item.topicHits.join('、') : '无' }}</p>
            </div>
            <div>
              <strong>风险信号</strong>
              <p>{{ item.riskFlags?.length ? item.riskFlags.join('、') : '无' }}</p>
            </div>
          </div>

          <div class="answer-box">
            <strong>AI 回答摘要</strong>
            <p>{{ item.summary || item.answer }}</p>
          </div>

          <div class="suggestion-box">
            <strong>优化建议</strong>
            <p>{{ item.suggestion || '-' }}</p>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  getArticleRecheckRun,
  getArticleRecheckResults,
  type ArticleRecheckRun,
  type ArticleRecheckResult
} from '@/api/content'

const route = useRoute()
const run = ref<ArticleRecheckRun | null>(null)
const results = ref<ArticleRecheckResult[]>([])
const loading = ref(false)
let timer: number | undefined

onMounted(() => {
  loadReport()
  timer = window.setInterval(() => {
    if (run.value?.status === 'running') {
      loadReport()
    }
  }, 8000)
})

onUnmounted(() => {
  if (timer) {
    window.clearInterval(timer)
  }
})

async function loadReport() {
  const runId = String(route.params.runId || '')
  if (!runId) return

  loading.value = true
  try {
    run.value = await getArticleRecheckRun(runId)
    results.value = await getArticleRecheckResults(runId)
  } finally {
    loading.value = false
  }
}

function statusLabel(value?: string) {
  const map: Record<string, string> = {
    running: '回测中',
    success: '已完成',
    failed: '失败'
  }
  return map[value || ''] || value || '-'
}

function showScore(value?: number) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(1)
}

function showPercent(value?: number) {
  if (value === null || value === undefined) return '-'
  return `${Number(value).toFixed(1)}%`
}
</script>

<style scoped>
.recheck-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}

.hero-card,
.summary-card,
.result-card,
.result-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 900;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
}

.hero-card p,
.card-head p,
.run-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  text-decoration: none;
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.summary-card,
.result-card {
  margin-top: 18px;
  padding: 24px;
}

.run-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
}

.score-main {
  min-width: 120px;
  padding: 16px;
  border-radius: 18px;
  background: #f8fafc;
  text-align: center;
}

.score-main span,
.metrics span {
  display: block;
  color: #64748b;
  font-size: 13px;
  font-weight: 800;
}

.score-main strong {
  display: block;
  margin-top: 6px;
  font-size: 34px;
}

.metrics {
  display: grid;
  grid-template-columns: repeat(5, minmax(130px, 1fr));
  gap: 12px;
  margin-top: 20px;
}

.metrics div {
  padding: 16px;
  border-radius: 16px;
  background: #f8fafc;
}

.metrics strong {
  display: block;
  margin-top: 8px;
  font-size: 22px;
}

.running-text {
  margin-top: 16px;
  color: #2563eb;
  font-weight: 900;
}

.error-text {
  margin-top: 16px;
  color: #dc2626;
  font-weight: 900;
}

.card-head {
  margin-bottom: 18px;
}

.empty {
  padding: 36px;
  text-align: center;
  color: #64748b;
}

.result-list {
  display: grid;
  gap: 14px;
}

.result-item {
  padding: 18px;
}

.item-top {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.item-top span,
.ok-pill,
.warn-pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 800;
}

.ok-pill {
  background: #dcfce7 !important;
  color: #166534 !important;
}

.warn-pill {
  background: #fef3c7 !important;
  color: #92400e !important;
}

.result-item h3 {
  margin-top: 12px;
  font-size: 18px;
  line-height: 1.5;
}

.hit-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 16px;
}

.hit-row div,
.answer-box,
.suggestion-box {
  padding: 14px;
  border-radius: 16px;
  background: #f8fafc;
}

.hit-row strong,
.answer-box strong,
.suggestion-box strong {
  display: block;
  margin-bottom: 8px;
  color: #0f172a;
}

.hit-row p,
.answer-box p,
.suggestion-box p {
  color: #475569;
  line-height: 1.7;
}

.answer-box,
.suggestion-box {
  margin-top: 12px;
}

@media (max-width: 1100px) {
  .metrics,
  .hit-row {
    grid-template-columns: 1fr;
  }

  .hero-card,
  .run-head {
    flex-direction: column;
  }
}
</style>

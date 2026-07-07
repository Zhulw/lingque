<template>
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
</template>

<script setup lang="ts">
import type { ArticleRecheckRun } from '@/api/content'
import { showPercent, showScore, statusLabel } from '../utils'

defineProps<{
  run: ArticleRecheckRun | null
}>()
</script>

<style scoped>
.summary-card {
  margin-top: 18px;
  padding: 24px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.run-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
}

h2,
p {
  margin: 0;
}

.run-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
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

@media (max-width: 1100px) {
  .metrics {
    grid-template-columns: 1fr;
  }

  .run-head {
    flex-direction: column;
  }
}
</style>

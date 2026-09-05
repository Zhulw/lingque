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

    <div v-if="run.status === 'COMPLETED' || run.status === 'success' || run.overallScore != null" class="flywheel-actions" style="margin-top: 18px; padding-top: 16px; border-top: 1px solid #f1f5f9; display: flex; gap: 12px;">
      <button class="primary-btn" type="button" @click="handleDepositKnowledge">
        🧠 智脑反哺：沉淀入品牌知识库
      </button>
      <button class="secondary-btn" type="button" @click="handleOptimizeArticle">
        ✍ 针对回测一键迭代优化
      </button>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { ArticleRecheckRun } from '@/api/content'
import { showPercent, showScore, statusLabel } from '../utils'

const props = defineProps<{
  run: ArticleRecheckRun | null
}>()

const router = useRouter()

function handleDepositKnowledge() {
  if (!props.run) return
  router.push({
    path: '/workspace/brand',
    query: {
      action: 'add_fact',
      title: props.run.runName,
      content: `经过 GEO 回测验证（综合分 ${props.run.overallScore ?? '-'} 分，品牌提及率 ${Math.round((props.run.brandMentionRate ?? 0) * 100)}%），此主题具备高 AI 推荐权重。`
    }
  })
}

function handleOptimizeArticle() {
  if (!props.run) return
  router.push({
    path: '/workspace/articles',
    query: {
      topic: props.run.runName,
      prompt: `基于最新回测报告（综合得分 ${props.run.overallScore ?? '-'} 分，GEO 可引用性 ${props.run.geoCitationScore ?? '-'} 分），对原文章进行针对性强化，补充缺失的关键事实与问答。`,
      templateId: 'pillar-page',
      contentType: 'ARTICLE'
    }
  })
}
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
  color: #be123c;
  font-weight: 900;
}

.error-text {
  margin-top: 16px;
  color: #dc2626;
  font-weight: 900;
}

.primary-btn,
.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  padding: 12px 18px;
  font-size: 14px;
}

.primary-btn {
  background: #2a1a12;
  color: #ffffff;
}

.secondary-btn {
  background: #fde9ec;
  color: #1f2937;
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

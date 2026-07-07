<template>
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
</template>

<script setup lang="ts">
import type { ArticleRecheckResult } from '@/api/content'
import { showScore } from '../utils'

defineProps<{
  results: ArticleRecheckResult[]
  loading: boolean
}>()
</script>

<style scoped>
.result-card,
.result-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.result-card {
  margin-top: 18px;
  padding: 24px;
}

.card-head {
  margin-bottom: 18px;
}

h2,
h3,
p {
  margin: 0;
}

.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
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
  .hit-row {
    grid-template-columns: 1fr;
  }
}
</style>

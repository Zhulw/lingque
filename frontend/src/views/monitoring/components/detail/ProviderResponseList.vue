<template>
  <div class="response-list">
    <article v-for="item in responses" :key="item.id" class="response-card">
      <header>
        <div>
          <b>{{ providerName(item.provider) }}</b>
          <small>{{ item.model }}</small>
        </div>

        <span class="badge" :class="item.brandMentioned ? 'success' : 'danger'">
          {{ item.brandMentioned ? '已提及品牌' : '未提及品牌' }}
        </span>
      </header>

      <h4>{{ item.question }}</h4>

      <p class="summary">{{ item.summary || '-' }}</p>

      <div class="response-meta">
        <span>推荐：{{ item.recommended ? '是' : '否' }}</span>
        <span>提及次数：{{ item.mentionCount || 0 }}</span>
        <span>顺位：{{ item.rankPosition || '-' }}</span>
        <span>分数：{{ scoreText(item.visibilityScore) }}</span>
        <span>耗时：{{ item.durationMs || 0 }}ms</span>
      </div>

      <details>
        <summary>查看原始回答</summary>
        <pre>{{ item.answer }}</pre>
      </details>
    </article>
  </div>
</template>

<script setup lang="ts">
import { providerName, type VisibilityRunReport } from '@/api/visibility'
import { scoreText } from '../../utils'

defineProps<{
  responses: VisibilityRunReport['responses']
}>()
</script>

<style scoped>
.response-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.response-card {
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 16px;
  background: #fff;
}

.response-card header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.response-card header b {
  display: block;
}

.response-card header small {
  color: var(--muted);
  font-size: 12px;
}

.response-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
}

.summary {
  margin: 0 0 12px;
  color: var(--muted);
  line-height: 1.7;
}

.response-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.response-meta span {
  border-radius: 999px;
  background: #f0f8f5;
  color: #48645f;
  padding: 5px 9px;
  font-size: 12px;
}

details {
  border-top: 1px solid var(--line);
  padding-top: 10px;
}

summary {
  cursor: pointer;
  color: var(--teal);
  font-size: 13px;
  font-weight: 700;
}

pre {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  background: #f7f8f4;
  border-radius: 12px;
  padding: 14px;
  max-height: 360px;
  overflow: auto;
}
</style>
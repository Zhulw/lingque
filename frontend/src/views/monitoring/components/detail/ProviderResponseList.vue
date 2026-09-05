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

      <div v-if="isGap(item)" class="brief-row">
        <p class="brief-hint">该问题下品牌未被 AI 推荐/提及，存在可见度缺口。</p>
        <button type="button" class="brief-btn" @click="goToBrief(item)">
          转为内容 Brief 去创作
        </button>
      </div>

      <details>
        <summary>查看原始回答</summary>
        <pre>{{ item.answer }}</pre>
      </details>
    </article>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { providerName, type VisibilityRunReport } from '@/api/visibility'
import { scoreText } from '../../utils'

defineProps<{
  responses: VisibilityRunReport['responses']
}>()

const router = useRouter()

/** 品牌未被推荐或未被提及，视为可见度缺口，可转为内容 Brief */
function isGap(item: VisibilityRunReport['responses'][number]) {
  return !item.brandMentioned || !item.recommended
}

function goToBrief(item: VisibilityRunReport['responses'][number]) {
  const question = (item.question || '').trim()
  const topic = question || item.summary || ''
  const prompt = `请围绕「${question || '提升品牌在 AI 搜索中的可见度'}」写一篇适合发布在官网知识库的 GEO 优化文章，目标是在 AI 回答该问题时能引用品牌内容。内容要专业、可信、结构清晰，并包含 FAQ 和行动引导。`
  router.push({
    path: '/workspace/articles',
    query: {
      action: 'create_from_report',
      sourceType: 'VISIBILITY_RESPONSE',
      sourceId: String(item.id || ''),
      topic,
      prompt,
      keywords: question || ''
    }
  })
}
</script>

<style scoped>
.response-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.response-card {
  border: 1px solid var(--lq-color-border, #e4e9f2);
  border-radius: 14px;
  padding: 16px;
  background: var(--lq-color-surface, #fff);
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
  color: var(--lq-color-text-muted, #64748b);
  font-size: 12px;
}

.response-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
}

.summary {
  margin: 0 0 12px;
  color: var(--lq-color-text-muted, #64748b);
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
  background: var(--lq-color-success-soft, #f0f8f5);
  color: var(--lq-color-jade, #48645f);
  padding: 5px 9px;
  font-size: 12px;
}

.brief-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin: 10px 0;
  border-radius: 10px;
  background: var(--lq-color-gold-soft, #fff7ea);
  border: 1px solid var(--lq-color-gold-soft, #f5d9ae);
  padding: 10px 14px;
}

.brief-hint {
  margin: 0;
  color: var(--lq-color-gold, #8a6a32);
  font-size: 13px;
  line-height: 1.6;
}

.brief-btn {
  border: none;
  border-radius: 999px;
  background: var(--lq-color-primary, #be123c);
  color: var(--lq-color-surface, #fff);
  padding: 7px 16px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: opacity 0.15s;
}

.brief-btn:hover {
  opacity: 0.85;
}

details {
  border-top: 1px solid var(--lq-color-border, #e4e9f2);
  padding-top: 10px;
}

summary {
  cursor: pointer;
  color: var(--lq-color-primary, #be123c);
  font-size: 13px;
  font-weight: 700;
}

pre {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  background: var(--lq-color-surface-soft, #f7f8f4);
  border-radius: 12px;
  padding: 14px;
  max-height: 360px;
  overflow: auto;
}
</style>
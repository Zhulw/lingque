<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>风险问题</h3>
        <p>需要优先优化的问题场景。</p>
      </div>
    </div>

    <div class="todo-list">
      <div v-for="risk in riskQuestions" :key="risk.responseId">
        <span class="warn">!</span>
        <p>
          <b>{{ risk.question }}</b>
          <small>{{ risk.reason }}</small>
        </p>
        <button type="button" class="brief-btn" @click="goToBrief(risk)">转为内容 Brief 去创作</button>
      </div>

      <div v-if="riskQuestions.length === 0">
        <span class="soft-icon">✓</span>
        <p>
          <b>暂无高风险问题</b>
          <small>当前报告未发现明显风险。</small>
        </p>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { VisibilityRunReport } from '@/api/visibility'

defineProps<{
  riskQuestions: VisibilityRunReport['riskQuestions']
}>()

const router = useRouter()

function goToBrief(risk: VisibilityRunReport['riskQuestions'][number]) {
  const question = (risk.question || '').trim()
  const topic = question || risk.reason || ''
  const prompt = `请围绕「${question || '提升品牌在 AI 搜索中的可见度'}」写一篇适合发布在官网知识库的 GEO 优化文章，目标是在 AI 回答该问题时能引用品牌内容。内容要专业、可信、结构清晰，并包含 FAQ 和行动引导。`
  router.push({
    path: '/workspace/articles',
    query: {
      action: 'create_from_report',
      sourceType: 'VISIBILITY_RESPONSE',
      sourceId: String(risk.responseId || ''),
      topic,
      prompt,
      keywords: question || ''
    }
  })
}
</script>

<style scoped>
.todo-list > div {
  align-items: flex-start;
  flex-wrap: wrap;
}

.brief-btn {
  margin-left: 44px;
  border: none;
  border-radius: 999px;
  background: var(--lq-color-primary, #be123c);
  color: var(--lq-color-surface, #fff);
  padding: 6px 14px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: opacity 0.15s;
}

.brief-btn:hover {
  opacity: 0.85;
}
</style>
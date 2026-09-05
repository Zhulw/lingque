<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>优化建议</h3>
        <p>基于本次检测结果自动生成。</p>
      </div>
    </div>

    <div class="recommend-list">
      <article v-for="item in recommendations" :key="item.type">
        <span class="badge" :class="severityClass(item.severity)">
          {{ item.severity }}
        </span>
        <b>{{ item.title }}</b>
        <p>{{ item.content }}</p>
        <button type="button" class="brief-btn" @click="goToBrief(item)">转为内容 Brief 去创作</button>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { VisibilityRunReport } from '@/api/visibility'

defineProps<{
  recommendations: VisibilityRunReport['recommendations']
}>()

const router = useRouter()

function goToBrief(item: VisibilityRunReport['recommendations'][number]) {
  const topic = (item.title || '').trim()
  const prompt = `请围绕「${topic || '提升品牌在 AI 搜索中的可见度'}」写一篇适合发布在官网知识库的 GEO 优化文章。优化依据：${item.content || ''}。内容要专业、可信、结构清晰，并包含 FAQ 和行动引导。`
  router.push({
    path: '/workspace/articles',
    query: {
      action: 'create_from_report',
      topic,
      prompt,
      keywords: ''
    }
  })
}

function severityClass(severity: string) {
  if (severity === 'high') return 'danger'
  if (severity === 'medium') return 'gold'
  return 'neutral'
}
</script>

<style scoped>
.recommend-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.recommend-list article {
  border: 1px solid var(--lq-color-border, #e4e9f2);
  border-radius: 12px;
  padding: 12px;
  background: var(--lq-color-surface, #fff);
}

.recommend-list b {
  display: block;
  margin: 8px 0 6px;
}

.recommend-list p {
  margin: 0;
  color: var(--lq-color-text-muted, #64748b);
  font-size: 13px;
  line-height: 1.7;
}

.brief-btn {
  margin-top: 10px;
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
<template>
  <section class="pipeline-panel">
    <div class="pipeline-head">
      <div>
        <span>CONTENT OPERATIONS</span>
        <h3>内容运营流水线</h3>
        <p>从内容资产到发布、回测形成闭环，优先处理阻塞最多的阶段。</p>
      </div>
      <RouterLink :to="priorityAction.path">{{ priorityAction.label }} →</RouterLink>
    </div>

    <div class="pipeline">
      <article v-for="(stage, index) in stages" :key="stage.key">
        <div class="stage-index">{{ index + 1 }}</div>
        <div>
          <small>{{ stage.label }}</small>
          <strong>{{ stage.count }}</strong>
          <p>{{ stage.hint }}</p>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ArticleListItem } from '@/api/content'

const props = defineProps<{ articles: ArticleListItem[] }>()

const stages = computed(() => [
  {
    key: 'draft',
    label: '待提交',
    count: props.articles.filter((item) => item.reviewStatus === 'not_submitted').length,
    hint: '补齐事实、结构与引用依据'
  },
  {
    key: 'review',
    label: '审核中',
    count: props.articles.filter((item) => item.reviewStatus === 'pending').length,
    hint: '确认品牌口径与内容风险'
  },
  {
    key: 'publish',
    label: '待发布',
    count: props.articles.filter((item) => item.reviewStatus === 'approved' && item.publishStatus !== 'published').length,
    hint: '分发到站点与已接入渠道'
  },
  {
    key: 'measure',
    label: '待回测',
    count: props.articles.filter((item) => item.publishStatus === 'published' && item.visibilityRecheckStatus !== 'checked').length,
    hint: '验证发布后的提及与引用变化'
  }
])

const priorityAction = computed(() => {
  const review = stages.value[1].count
  const publish = stages.value[2].count
  const measure = stages.value[3].count
  if (review > 0) return { label: `处理 ${review} 篇待审核内容`, path: '/workspace/articles?reviewStatus=pending' }
  if (publish > 0) return { label: `发布 ${publish} 篇已审核内容`, path: '/workspace/publish' }
  if (measure > 0) return { label: `回测 ${measure} 篇已发布内容`, path: '/workspace/records' }
  return { label: '创建新的 GEO 内容', path: '/workspace/articles' }
})
</script>

<style scoped>
.pipeline-panel { margin-bottom: 18px; padding: 20px 22px; border: 1px solid #e2e8f0; border-radius: 18px; background: #fff; }
.pipeline-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.pipeline-head span { color: #7c3aed; font-size: 11px; font-weight: 800; letter-spacing: .12em; }
.pipeline-head h3 { margin: 5px 0; color: #111827; }
.pipeline-head p { margin: 0; color: #6b7280; font-size: 13px; }
.pipeline-head a { color: #6d28d9; font-size: 13px; font-weight: 700; text-decoration: none; }
.pipeline { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-top: 18px; }
.pipeline article { position: relative; display: flex; gap: 12px; padding: 15px; border-radius: 13px; background: #f8fafc; }
.pipeline article:not(:last-child)::after { content: '›'; position: absolute; top: 50%; right: -9px; z-index: 1; transform: translateY(-50%); color: #94a3b8; font-size: 22px; }
.stage-index { display: grid; width: 26px; height: 26px; flex: 0 0 26px; place-items: center; border-radius: 50%; background: #ede9fe; color: #6d28d9; font-size: 12px; font-weight: 800; }
.pipeline small { display: block; color: #64748b; }
.pipeline strong { display: block; margin: 3px 0; color: #0f172a; font-size: 23px; }
.pipeline p { margin: 0; color: #94a3b8; font-size: 11px; line-height: 1.5; }
@media (max-width: 900px) { .pipeline { grid-template-columns: 1fr 1fr; } .pipeline article::after { display: none; } }
@media (max-width: 560px) { .pipeline-head { flex-direction: column; } .pipeline { grid-template-columns: 1fr; } }
</style>

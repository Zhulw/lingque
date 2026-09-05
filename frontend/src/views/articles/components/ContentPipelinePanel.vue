<template>
  <section class="pipeline-panel">
    <div class="pipeline-head">
      <div class="ph-title">
        <span class="ph-dot"></span>
        <div>
          <h3>内容运营流水线闭环</h3>
          <p>从内容资产到审核、发布与多模型回测形成闭环，点击任意阶段卡片可快速筛选表格。</p>
        </div>
      </div>
      <div class="pipeline-actions">
        <button
          v-if="activeFilter"
          type="button"
          class="clear-filter-btn"
          @click="$emit('select-stage', '')"
        >
          清除阶段筛选 ✕
        </button>
        <RouterLink :to="priorityAction.path" class="priority-btn">
          {{ priorityAction.label }} →
        </RouterLink>
      </div>
    </div>

    <div class="pipeline">
      <article
        v-for="(stage, index) in stages"
        :key="stage.key"
        class="stage-card"
        :class="{ 'is-active': activeFilter === stage.filterValue }"
        @click="$emit('select-stage', activeFilter === stage.filterValue ? '' : stage.filterValue)"
      >
        <div class="stage-index" :class="`idx-${index + 1}`">{{ index + 1 }}</div>
        <div class="stage-body">
          <div class="stage-label-row">
            <small>{{ stage.label }}</small>
            <span v-if="activeFilter === stage.filterValue" class="filter-tag">已筛选</span>
          </div>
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

const props = defineProps<{
  articles: ArticleListItem[]
  activeFilter?: string
}>()

defineEmits<{
  (event: 'select-stage', filterValue: string): void
}>()

const stages = computed(() => [
  {
    key: 'draft',
    label: '待提交',
    filterValue: 'not_submitted',
    count: props.articles.filter((item) => item.reviewStatus === 'not_submitted').length,
    hint: '补齐事实依据与因果逻辑'
  },
  {
    key: 'review',
    label: '审核中',
    filterValue: 'pending',
    count: props.articles.filter((item) => item.reviewStatus === 'pending').length,
    hint: 'E-E-A-T 门禁与口径复核'
  },
  {
    key: 'publish',
    label: '待发布',
    filterValue: 'approved',
    count: props.articles.filter((item) => item.reviewStatus === 'approved' && item.publishStatus !== 'published').length,
    hint: '央媒与垂媒信源投喂'
  },
  {
    key: 'measure',
    label: '已发布/回测',
    filterValue: 'published',
    count: props.articles.filter((item) => item.publishStatus === 'published').length,
    hint: '追踪多模型提及率跃升'
  }
])

const priorityAction = computed(() => {
  const review = stages.value[1].count
  const publish = stages.value[2].count
  if (review > 0) return { label: `处理 ${review} 篇待审核内容`, path: '/workspace/articles?reviewStatus=pending' }
  if (publish > 0) return { label: `发布 ${publish} 篇已审核内容`, path: '/workspace/publish' }
  return { label: 'AI 创作新的 GEO 结构化内容', path: '/workspace/articles' }
})
</script>

<style scoped>
.pipeline-panel {
  margin-bottom: 20px;
  padding: 24px 28px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 18px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.pipeline-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.ph-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.ph-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #0F766E;
  margin-top: 6px;
  box-shadow: 0 0 6px #10B981;
}

.ph-title h3 {
  font-size: 17px;
  font-weight: 850;
  color: #0F172A;
  margin: 0;
  letter-spacing: -0.015em;
}

.ph-title p {
  font-size: 13px;
  color: #64748B;
  margin: 4px 0 0;
}

.pipeline-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.clear-filter-btn {
  padding: 5px 12px;
  border-radius: 9999px;
  background: #F1F5F9;
  border: 1px solid #CBD5E1;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.clear-filter-btn:hover {
  background: #E2E8F0;
  color: #0F172A;
}

.priority-btn {
  color: #0F766E;
  font-size: 12.5px;
  font-weight: 750;
  text-decoration: none;
  padding: 6px 14px;
  border-radius: 9999px;
  background: #F0FDFA;
  border: 1px solid #CCFBF1;
  transition: all var(--lq-transition-fast);
}

.priority-btn:hover {
  background: #0F766E;
  color: #FFFFFF;
  border-color: #0F766E;
}

.pipeline {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.stage-card {
  display: flex;
  gap: 14px;
  padding: 16px 18px;
  border-radius: 14px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.stage-card:hover {
  border-color: #0F766E;
  background: #FFFFFF;
  transform: translateY(-2px);
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.1);
}

.stage-card.is-active {
  border-color: #0F766E;
  background: #F0FDFA;
  box-shadow: 0 0 0 2px rgba(15, 118, 110, 0.2);
}

.stage-index {
  display: grid;
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  place-items: center;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 800;
  background: #E2E8F0;
  color: #475569;
}

.stage-card.is-active .stage-index {
  background: #0F766E;
  color: #FFFFFF;
}

.stage-body {
  min-width: 0;
  flex: 1;
}

.stage-label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stage-card small {
  display: block;
  color: #64748B;
  font-size: 12px;
  font-weight: 650;
}

.filter-tag {
  font-size: 10px;
  font-weight: 800;
  color: #0F766E;
  background: #CCFBF1;
  padding: 1px 6px;
  border-radius: 9999px;
}

.stage-card strong {
  display: block;
  margin: 3px 0 5px;
  color: #0F172A;
  font-size: 24px;
  font-weight: 850;
}

.stage-card p {
  margin: 0;
  color: #64748B;
  font-size: 11.5px;
  line-height: 1.45;
}

@media (max-width: 900px) {
  .pipeline {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 560px) {
  .pipeline {
    grid-template-columns: 1fr;
  }
}
</style>

<template>
  <section class="knowledge-header">
    <div class="knowledge-header__title">
      <h1>企业知识库</h1>
      <p>统一管理企业事实、原始资料和权威证据。</p>
    </div>

    <div class="knowledge-header__health" aria-label="知识库概览">
      <div>
        <span>知识条目</span>
        <strong>{{ summary.total }}</strong>
      </div>
      <div>
        <span>完整度</span>
        <strong>{{ summary.completeness }}%</strong>
      </div>
      <div class="knowledge-header__progress" aria-hidden="true">
        <i :style="{ width: `${summary.completeness}%` }"></i>
      </div>
    </div>

    <div class="knowledge-header__actions">
      <button class="secondary-btn" type="button" @click="$emit('crawl')">网页采集</button>
      <button class="primary-btn" type="button" @click="$emit('create')">新增知识</button>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { BrandKnowledgeSummary } from '@/api/knowledge'

defineProps<{
  summary: BrandKnowledgeSummary
}>()

defineEmits<{
  (event: 'create'): void
  (event: 'crawl'): void
}>()
</script>

<style scoped>
.knowledge-header {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) auto auto;
  align-items: center;
  gap: 28px;
  padding: 24px 26px;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.045);
}

.knowledge-header__title h1,
.knowledge-header__title p {
  margin: 0;
}

.knowledge-header__title h1 {
  color: #0f172a;
  font-size: 25px;
  font-weight: 760;
  letter-spacing: -0.025em;
}

.knowledge-header__title p {
  margin-top: 6px;
  color: #64748b;
  font-size: 13px;
}

.knowledge-header__health {
  display: grid;
  grid-template-columns: repeat(2, auto);
  align-items: center;
  column-gap: 28px;
  min-width: 250px;
}

.knowledge-header__health > div:not(.knowledge-header__progress) {
  display: flex;
  align-items: baseline;
  gap: 8px;
  white-space: nowrap;
}

.knowledge-header__health span {
  color: #64748b;
  font-size: 12px;
}

.knowledge-header__health strong {
  color: #0f172a;
  font-size: 19px;
}

.knowledge-header__progress {
  grid-column: 1 / -1;
  height: 4px;
  margin-top: 8px;
  overflow: hidden;
  border-radius: 999px;
  background: #e8eef0;
}

.knowledge-header__progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #0f766e;
}

.knowledge-header__actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

@media (max-width: 1080px) {
  .knowledge-header {
    grid-template-columns: 1fr auto;
  }

  .knowledge-header__health {
    grid-column: 1 / -1;
    grid-row: 2;
    justify-self: stretch;
  }
}

@media (max-width: 680px) {
  .knowledge-header {
    grid-template-columns: 1fr;
    gap: 18px;
    padding: 20px;
  }

  .knowledge-header__health,
  .knowledge-header__actions {
    grid-column: auto;
    grid-row: auto;
  }

  .knowledge-header__actions > button {
    flex: 1;
  }
}
</style>

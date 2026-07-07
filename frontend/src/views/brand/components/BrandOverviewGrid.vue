<template>
  <section class="overview-grid">
    <div class="completeness-card">
      <div>
        <span>知识完整度</span>
        <strong>{{ summary.completeness }}%</strong>
      </div>
      <div class="progress">
        <i :style="{ width: `${summary.completeness}%` }"></i>
      </div>
      <p>{{ completenessText }}</p>
    </div>

    <button
      v-for="item in categoryCards"
      :key="item.value"
      type="button"
      class="category-card"
      :class="{ active: activeCategory === item.value }"
      @click="$emit('toggle-category', item.value)"
    >
      <span>{{ item.label }}</span>
      <strong>{{ item.count }}</strong>
      <small>{{ item.desc }}</small>
    </button>
  </section>
</template>

<script setup lang="ts">
import type { BrandKnowledgeSummary } from '@/api/knowledge'

defineProps<{
  summary: BrandKnowledgeSummary
  completenessText: string
  categoryCards: Array<{
    value: string
    label: string
    desc: string
    count: string
  }>
  activeCategory: string
}>()

defineEmits<{
  (event: 'toggle-category', category: string): void
}>()
</script>

<style scoped>
.overview-grid {
  display: grid;
  grid-template-columns: 1.4fr repeat(3, 1fr);
  gap: 16px;
  margin: 18px 0;
}

.completeness-card,
.category-card {
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.completeness-card span,
.category-card span {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.completeness-card strong,
.category-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

.progress {
  height: 8px;
  margin-top: 16px;
  border-radius: 999px;
  background: #e5e7eb;
  overflow: hidden;
}

.progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #0f766e;
}

.completeness-card p {
  margin: 10px 0 0;
  color: #64748b;
  line-height: 1.7;
}

.category-card {
  text-align: left;
  cursor: pointer;
}

.category-card.active {
  border-color: #0f766e;
  background: #ecfdf5;
}

.category-card small {
  display: block;
  margin-top: 8px;
  color: #64748b;
  line-height: 1.5;
}

@media (max-width: 1100px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }
}
</style>

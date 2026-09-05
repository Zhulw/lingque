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
  gap: 12px;
  margin: 0;
}

.completeness-card,
.category-card {
  padding: 18px;
  background: #ffffff;
  border: 1px solid #e2e6f2;
  border-radius: 16px;
  box-shadow: 0 10px 28px rgba(34, 45, 84, 0.04);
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
  background: linear-gradient(90deg, #be123c, #7665f5);
}

.completeness-card p {
  margin: 10px 0 0;
  color: #64748b;
  line-height: 1.7;
}

.category-card {
  text-align: left;
  cursor: pointer;
  transition:
    border-color 160ms ease,
    background 160ms ease,
    transform 160ms ease;
}

.category-card:hover {
  border-color: #cfd4fa;
  transform: translateY(-1px);
}

.category-card.active {
  border-color: #bfc5ff;
  background: #f1f3ff;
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

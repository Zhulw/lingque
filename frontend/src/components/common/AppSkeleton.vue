<template>
  <!-- 骨架屏行（用于表格列表占位） -->
  <div v-if="type === 'table-row'" class="skeleton-table-row" :style="{ height }">
    <div
      v-for="i in columns"
      :key="i"
      class="skeleton-cell"
      :style="{ width: colWidths?.[i - 1] || 'auto', animationDelay: `${(i - 1) * 0.1}s` }"
    />
  </div>

  <!-- 骨架屏卡片 -->
  <div v-else-if="type === 'card'" class="skeleton-card" :style="{ height, animationDelay }">
    <div class="skeleton-card-icon" />
    <div class="skeleton-card-title" />
    <div class="skeleton-card-sub" />
  </div>

  <!-- 骨架屏指标卡片 -->
  <div v-else-if="type === 'metric'" class="skeleton-metric">
    <div class="skeleton-metric-label" />
    <div class="skeleton-metric-value" />
    <div class="skeleton-metric-spark" />
  </div>

  <!-- 单个骨架单元（text / rect / circle） -->
  <span
    v-else
    class="lq-skeleton"
    :class="[`lq-skeleton-${variant}`, { block }]"
    :style="style"
  />
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** table-row=表格行 card=卡片 metric=指标卡 text|rect|circle=单元 */
    type?: 'text' | 'rect' | 'circle' | 'table-row' | 'card' | 'metric'
    width?: string
    height?: string
    radius?: string
    block?: boolean
    columns?: number
    colWidths?: string[]
    animationDelay?: string
  }>(),
  {
    type: 'text',
    width: '100%',
    height: '',
    radius: '',
    block: false,
    columns: 5,
    colWidths: undefined,
    animationDelay: '0s'
  }
)

const variant = computed(() => props.type === 'text' || props.type === 'table-row' ? 'text' : props.type as 'text' | 'rect' | 'circle')
const style = computed(() => ({
  width: props.width,
  height: props.height || undefined,
  borderRadius: props.radius || undefined
}))
</script>

<style scoped>
/* ── 核心骨架单元 ─────────────────────────────── */
.lq-skeleton {
  display: inline-block;
  flex: none;
  background: linear-gradient(90deg, #edf0f6 25%, #f7f9fc 37%, #edf0f6 63%);
  background-size: 400% 100%;
  animation: lq-skeleton-wave 1.4s ease infinite;
}

.lq-skeleton-text { height: 12px; border-radius: 6px; }
.lq-skeleton-rect { border-radius: 8px; }
.lq-skeleton-circle { border-radius: 50%; }
.block { display: block; }

/* ── 表格骨架行 ─────────────────────────────── */
.skeleton-table-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 12px;
  border-bottom: 1px solid var(--line, #e7ebe7);
}
.skeleton-cell {
  height: 12px;
  border-radius: 6px;
  background: linear-gradient(90deg, #edf0f6 25%, #f7f9fc 37%, #edf0f6 63%);
  background-size: 400% 100%;
  animation: lq-skeleton-wave 1.4s ease infinite;
  flex: 1;
}

/* ── 卡片骨架 ─────────────────────────────── */
.skeleton-card {
  background: #fff;
  border: 1px solid var(--line, #e7ebe7);
  border-radius: 14px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.skeleton-card-icon { width: 36px; height: 36px; border-radius: 8px; }
.skeleton-card-title { height: 14px; width: 60%; border-radius: 7px; }
.skeleton-card-sub { height: 10px; width: 80%; border-radius: 5px; }

/* ── 指标卡骨架 ─────────────────────────────── */
.skeleton-metric {
  background: #fff;
  border: 1px solid var(--line, #e7ebe7);
  border-radius: 14px;
  padding: 18px;
  min-height: 132px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.skeleton-metric-label { height: 10px; width: 50%; border-radius: 5px; }
.skeleton-metric-value { height: 28px; width: 40%; border-radius: 8px; }
.skeleton-metric-spark { height: 26px; width: 100%; border-radius: 6px; margin-top: 4px; }

/* 共享动画 */
@keyframes lq-skeleton-wave {
  0%   { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

@media (prefers-reduced-motion: reduce) {
  .lq-skeleton,
  .skeleton-cell,
  .skeleton-card > div,
  .skeleton-metric > div {
    animation: none;
  }
}
</style>

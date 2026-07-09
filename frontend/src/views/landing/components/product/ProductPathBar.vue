<template>
  <div class="product-path-bar" aria-label="灵雀 GEO 增长路径">
    <span v-for="(item, index) in productPath" :key="item" class="path-item">
      {{ item }}
      <i v-if="index < productPath.length - 1">→</i>
    </span>
  </div>
</template>

<script setup lang="ts">
import { productPath } from '../../data/productCapabilities'
</script>

<style scoped>
.product-path-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
  padding: 14px 16px;
  border: 1px solid rgba(15, 118, 110, 0.16);
  border-radius: 18px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.72), rgba(255, 255, 255, 0.48)),
    rgba(94, 234, 212, 0.08);
  color: var(--landing-primary-dark);
  font-size: 12px;
  font-weight: 900;
}

.path-item {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}

.path-item i {
  color: rgba(15, 118, 110, 0.42);
  font-style: normal;
}

@media (max-width: 520px) {
  .product-path-bar {
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
  }

  .path-item i {
    display: none;
  }
}
</style>

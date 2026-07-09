<template>
  <div class="product-intro">
    <div class="section-kicker">
      <span class="kicker-dot" />
      GEO SYSTEM MAP
    </div>

    <h2 class="product-title">
      <span>不只是内容工具，</span>
      <span>而是一套 GEO 增长系统</span>
    </h2>

    <p class="intro-text">
      灵雀 GEO 围绕企业知识、用户问题、内容资产和 AI 回答结果，帮助品牌完成从建档、诊断、内容生产到发布回测的完整路径，让 GEO 不再停留在一次性检测，而是成为可执行、可追踪、可复盘的增长系统。
    </p>

    <ProductMetrics />
    <ProductPathBar />
  </div>
</template>

<script setup lang="ts">
import ProductMetrics from './ProductMetrics.vue'
import ProductPathBar from './ProductPathBar.vue'
</script>

<style scoped>
.product-intro {
  max-width: 520px;
}

.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--landing-primary);
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.18em;
}

.kicker-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: var(--landing-primary-light);
  box-shadow: 0 0 0 7px rgba(94, 234, 212, 0.16);
}

.product-title {
  margin: 18px 0 18px;
  color: var(--landing-text-main);
  font-size: clamp(38px, 4vw, 56px);
  line-height: 1.08;
  letter-spacing: -0.065em;
}

.product-title span {
  display: block;
  white-space: nowrap;
}

.product-title span:last-child {
  max-width: 11em;
}

.intro-text {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 16px;
  line-height: 1.9;
  font-weight: 600;
}

@media (max-width: 1120px) {
  .product-intro {
    max-width: 760px;
    text-align: left;
  }
}

@media (max-width: 720px) {
  .product-title {
    font-size: clamp(31px, 10vw, 40px);
    line-height: 1.12;
    letter-spacing: -0.045em;
  }

  .product-title span {
    white-space: normal;
  }

  .intro-text {
    font-size: 15px;
    line-height: 1.8;
  }
}
</style>

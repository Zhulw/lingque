<template>
  <section class="hero-card">
    <div>
      <div class="eyebrow">AI VISIBILITY RECHECK</div>
      <h1>文章回测报告</h1>
      <p>基于关键词问题库模拟用户真实提问，检测 AI 回答中的品牌提及、关键词覆盖、主题命中和风险表达。</p>
    </div>
    <button class="secondary-btn" type="button" @click="$emit('refresh')">刷新报告</button>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'refresh'): void
}>()
</script>

<style scoped>
.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 900;
}

h1,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
}

p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  text-decoration: none;
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

@media (max-width: 1100px) {
  .hero-card {
    flex-direction: column;
  }
}
</style>

<template>
  <section class="hero-card">
    <div>
      <div class="eyebrow">QUESTION INTELLIGENCE</div>
      <h1>关键词与问题库</h1>
      <p>沉淀核心词、长尾词、用户问题和主题簇，为 AI 可见度诊断、内容生成和回测提供问题资产。</p>
    </div>
    <div class="hero-actions">
      <button class="secondary-btn" type="button" @click="$emit('open-template')">从行业模板导入</button>
      <button class="secondary-btn" type="button" @click="$emit('open-csv')">CSV 导入</button>
      <button class="secondary-btn" type="button" @click="$emit('open-expand')">智能扩词</button>
      <button class="primary-btn" type="button" @click="$emit('create')">新增问题 / 关键词</button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'open-template'): void
  (event: 'open-csv'): void
  (event: 'open-expand'): void
  (event: 'create'): void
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
  font-weight: 800;
}

h1,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
  line-height: 1.2;
}

p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.primary-btn,
.secondary-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

@media (max-width: 1100px) {
  .hero-card {
    flex-direction: column;
  }

  .hero-actions {
    flex-wrap: wrap;
  }
}
</style>

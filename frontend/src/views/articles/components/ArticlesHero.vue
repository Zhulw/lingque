<template>
  <section class="hero">
    <div>
      <div class="eyebrow">CONTENT STUDIO</div>
      <h1>内容工坊</h1>
      <p>统一管理 AI 创作、上传文章、审核与版本，沉淀可被 AI 引用的 GEO 内容资产。</p>
    </div>

    <div class="hero-actions">
      <button class="secondary-btn" type="button" @click="$emit('upload')">上传文章</button>
      <button class="primary-btn" type="button" @click="$emit('create')">AI 创作文章</button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'upload'): void
  (event: 'create'): void
}>()
</script>

<style scoped>
.hero {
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
  color: #6b7280;
  font-weight: 700;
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
  color: #6b7280;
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
  font-weight: 700;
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

@media (max-width: 900px) {
  .hero {
    flex-direction: column;
  }
}
</style>

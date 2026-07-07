<template>
  <section class="hero-card">
    <div>
      <div class="eyebrow">BRAND KNOWLEDGE</div>
      <h1>品牌知识库</h1>
      <p>沉淀企业事实、产品服务、客户案例、资质背书和 FAQ，作为 AI 创文、可见度诊断和官网知识站的可信信源。</p>
    </div>
    <div class="hero-actions">
      <button class="primary-btn" type="button" @click="$emit('create')">新增知识项</button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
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

.primary-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

@media (max-width: 1100px) {
  .hero-card {
    flex-direction: column;
  }
}
</style>

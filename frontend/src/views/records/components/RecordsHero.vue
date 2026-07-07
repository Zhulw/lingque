<template>
  <section class="hero-card">
    <div>
      <div class="eyebrow">PUBLISH RECORDS</div>
      <h1>发布记录</h1>
      <p>记录文章发布渠道、公开链接、发布时间和发布状态，为后续 AI 可见度回测提供依据。</p>
    </div>
    <button class="secondary-btn" type="button" @click="$emit('refresh')">刷新记录</button>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'refresh'): void
}>()
</script>

<style scoped>
.hero-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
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

.hero-card p {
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

@media (max-width: 900px) {
  .hero-card {
    flex-direction: column;
  }
}
</style>

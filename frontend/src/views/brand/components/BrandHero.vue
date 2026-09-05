<template>
  <section class="hero-card workspace-jade-card">
    <div class="hero-copy">
      <div class="eyebrow">
        <span class="seal-mark">实</span>
        <span>ENTERPRISE KNOWLEDGE HUB · 品牌事实库与知识信源</span>
      </div>
      <h1>企业品牌事实库</h1>
      <p>统一沉淀企业权威资质、核心产品参数、客群案例与官方白皮书，为 AI 可见度诊断、GEO 内容工坊与全网大模型提供无可辩驳的事实依据。</p>
      <div class="hero-tags">
        <span class="hero-tag">🎯 AI 搜索诊断事实源</span>
        <span class="hero-tag">✍ 内容工坊上下文注入</span>
        <span class="hero-tag">🛡️ 防竞品篡改事实锚点</span>
      </div>
    </div>
    <div class="hero-actions">
      <button class="secondary-btn" type="button" @click="$emit('crawl')">🌐 网页自动采集</button>
      <button class="primary-btn" type="button" @click="$emit('create')">+ 新增事实项</button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'create'): void
  (event: 'crawl'): void
}>()
</script>

<style scoped>
.hero-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  padding: 28px 32px;
  margin-bottom: 20px;
}

@media (max-width: 960px) {
  .hero-card { flex-direction: column; align-items: flex-start; }
}

.hero-copy {
  max-width: 780px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #4F46E5;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

h1 {
  font-family: var(--lq-font-serif, "Noto Serif SC", serif);
  font-size: 24px;
  font-weight: 850;
  color: #0F172A !important;
  margin: 0 0 8px;
}

p {
  color: #64748B !important;
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.hero-tag {
  padding: 4px 10px;
  border-radius: 6px;
  background: #EEF2FF;
  border: 1px solid rgba(0, 242, 182, 0.2);
  color: #4F46E5;
  font-size: 11.5px;
  font-weight: 700;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}
</style>

<template>
  <section class="hero-card">
    <div class="hero-copy">
      <div class="eyebrow">ENTERPRISE KNOWLEDGE BASE</div>
      <h1>企业知识库</h1>
      <p>统一沉淀品牌档案、企业事实、资料文件与网页内容，为 AI 可见度诊断、内容生成和品牌知识站提供可信依据。</p>
      <div class="hero-tags">
        <span>AI 诊断依据</span>
        <span>内容生成上下文</span>
        <span>企业知识信源</span>
      </div>
    </div>
    <div class="hero-actions">
      <button class="secondary-btn" type="button" @click="$emit('crawl')">网页采集</button>
      <button class="primary-btn" type="button" @click="$emit('create')">新增知识项</button>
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
  position: relative;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  padding: 30px 32px;
  overflow: hidden;
  background:
    radial-gradient(circle at 85% 20%, rgba(111, 93, 246, 0.13), transparent 27%),
    linear-gradient(135deg, #ffffff 0%, #f8f9ff 100%);
  border: 1px solid #e2e6f2;
  border-radius: 20px;
  box-shadow: 0 14px 38px rgba(34, 45, 84, 0.055);
}

.hero-card::after {
  content: "";
  position: absolute;
  right: 12%;
  bottom: -88px;
  width: 210px;
  height: 210px;
  border: 1px solid rgba(79, 91, 255, 0.09);
  border-radius: 50%;
}

.hero-copy {
  position: relative;
  z-index: 1;
  max-width: 760px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #6f5df6;
  font-weight: 800;
}

h1,
p {
  margin: 0;
}

h1 {
  color: #172033;
  font-size: 30px;
  line-height: 1.2;
  letter-spacing: -0.025em;
}

p {
  max-width: 720px;
  margin-top: 10px;
  color: #69748a;
  line-height: 1.7;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 17px;
}

.hero-tags span {
  padding: 6px 10px;
  border: 1px solid #e4e7f3;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  color: #5d687d;
  font-size: 12px;
  font-weight: 650;
}

.hero-actions {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.primary-btn,
.secondary-btn {
  min-height: 42px;
  padding: 0 17px;
  border-radius: 11px;
  cursor: pointer;
  font-weight: 700;
}

.primary-btn {
  border: 1px solid #4f5bff;
  background: #4f5bff;
  color: #ffffff;
  box-shadow: 0 9px 20px rgba(79, 91, 255, 0.19);
}

.secondary-btn {
  border: 1px solid #dfe3ef;
  background: rgba(255, 255, 255, 0.88);
  color: #4f5a70;
}

@media (max-width: 1100px) {
  .hero-card {
    flex-direction: column;
  }
}
</style>

<template>
  <section class="hero-card">
    <div class="hero-left">
      <div class="eyebrow">
        <span class="eyebrow-dot"></span>
        <span>ADAPTIVE GEO CONTENT STUDIO · 自适应大模型靶向内容工坊</span>
      </div>
      <h1>GEO 结构化内容工坊</h1>
      <p>
        深入适配 DeepSeek（慢思考与因果推理）、Kimi（全景长文综述）、豆包（场景化直接解答）与微信搜一搜的差异化算法偏好，一键生成符合 E-E-A-T 质检门禁的高公信力结构化语料。
      </p>

      <!-- 4 大模型靶向生成交互式预设 -->
      <div class="engine-target-bar">
        <span class="et-label">⚡ 一键装配主流大模型偏好策略：</span>
        <div class="preset-buttons">
          <button
            type="button"
            class="et-pill"
            title="装配 DeepSeek R1 深度因果推理模板"
            @click="$emit('select-preset', 'deepseek')"
          >
            <span class="pill-badge">DeepSeek</span>
            <span class="pill-text">🎯 深度因果推理模式</span>
          </button>
          <button
            type="button"
            class="et-pill"
            title="装配 Kimi 全景长文综述与参数矩阵模板"
            @click="$emit('select-preset', 'kimi')"
          >
            <span class="pill-badge">Kimi</span>
            <span class="pill-text">📑 全景长文矩阵模式</span>
          </button>
          <button
            type="button"
            class="et-pill"
            title="装配豆包场景化 FAQ 与 TL;DR 极速命中模板"
            @click="$emit('select-preset', 'doubao')"
          >
            <span class="pill-badge">豆包</span>
            <span class="pill-text">💬 场景问答直接解答</span>
          </button>
          <button
            type="button"
            class="et-pill"
            title="装配央媒白帽与微信搜一搜公信力图文规范"
            @click="$emit('select-preset', 'wechat')"
          >
            <span class="pill-badge">微信/央媒</span>
            <span class="pill-text">📱 白帽公信力叙事</span>
          </button>
        </div>
      </div>
    </div>

    <div class="hero-actions">
      <button class="secondary-btn" type="button" @click="$emit('upload')">
        📂 上传既有文章
      </button>
      <button class="primary-btn" type="button" @click="$emit('create')">
        ✨ AI 靶向创作文章
      </button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'upload'): void
  (event: 'create'): void
  (event: 'select-preset', preset: 'deepseek' | 'kimi' | 'doubao' | 'wechat'): void
}>()
</script>

<style scoped>
.hero-card {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 28px;
  padding: 26px 30px;
  margin-bottom: 20px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 18px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

@media (max-width: 960px) {
  .hero-card {
    flex-direction: column;
  }
}

.hero-left {
  flex: 1;
  max-width: 920px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #0F766E;
  font-size: 11.5px;
  font-weight: 850;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

.eyebrow-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10B981;
  box-shadow: 0 0 6px #10B981;
}

h1 {
  font-size: 24px;
  font-weight: 850;
  color: #0F172A;
  margin: 0 0 8px;
  letter-spacing: -0.02em;
}

p {
  color: #475569;
  font-size: 13.5px;
  line-height: 1.65;
  margin: 0 0 16px;
}

.engine-target-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding-top: 14px;
  border-top: 1px solid #F1F5F9;
}

.et-label {
  font-size: 12px;
  color: #0F766E;
  font-weight: 750;
}

.preset-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.et-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 8px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  color: #334155;
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.et-pill:hover {
  background: #EEF2FF;
  border-color: #4338CA;
  color: #4338CA;
  transform: translateY(-1px);
  box-shadow: 0 2px 6px rgba(67, 56, 202, 0.12);
}

.pill-badge {
  font-size: 10px;
  font-weight: 800;
  padding: 1px 5px;
  border-radius: 4px;
  background: #E2E8F0;
  color: #475569;
}

.et-pill:hover .pill-badge {
  background: #4338CA;
  color: #FFFFFF;
}

.pill-text {
  font-size: 12px;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.secondary-btn, .primary-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 10px 18px;
  border-radius: 9999px;
  font-size: 13.5px;
  font-weight: 750;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.secondary-btn {
  background: #F1F5F9;
  border: 1px solid #E2E8F0;
  color: #334155;
}

.secondary-btn:hover {
  background: #E2E8F0;
  color: #0F172A;
}

.primary-btn {
  background: #0F766E;
  border: 1px solid #0F766E;
  color: #FFFFFF;
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.25);
}

.primary-btn:hover {
  background: #0D9488;
  transform: translateY(-1px);
  box-shadow: 0 6px 18px rgba(15, 118, 110, 0.3);
}
</style>

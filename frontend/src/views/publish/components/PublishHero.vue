<template>
  <section class="hero-card workspace-jade-card">
    <div class="hero-left">
      <div class="eyebrow">
        <span class="seal-mark">发</span>
        <span>OMNICHANNEL DISTRIBUTION · 全渠道分发与投喂</span>
      </div>
      <h1>图文发布平台</h1>
      <p>绑定你自己的个人号，将 GEO 结构化内容发布至站内、抖音、小红书、快手与主流媒体，并记录每个平台的真实发布结果。</p>

      <!-- 4 大发布矩阵选项卡 -->
      <div class="channel-matrix-bar">
        <div class="cm-item">
          <span class="cm-icon">🌐</span>
          <div>
            <strong>站内公开知识库</strong>
            <small>llms.txt & Manifest 投喂</small>
          </div>
        </div>
        <div class="cm-item">
          <span class="cm-icon">📰</span>
          <div>
            <strong>权威媒体与央媒</strong>
            <small>Tier 1~2 权威度背书</small>
          </div>
        </div>
        <div class="cm-item">
          <span class="cm-icon">💬</span>
          <div>
            <strong>知乎 / 行业专栏</strong>
            <small>深度长文引用源</small>
          </div>
        </div>
        <div class="cm-item">
          <span class="cm-icon">📱</span>
          <div>
            <strong>公众号 / 百家号</strong>
            <small>微信元宝与百度生态</small>
          </div>
        </div>
      </div>
    </div>
    <div class="hero-actions">
      <button class="primary-btn" type="button" @click="$emit('refresh')">↻ 刷新文章列表</button>
    </div>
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
  align-items: flex-start;
  gap: 24px;
  padding: 28px 32px;
  margin-bottom: 20px;
}

@media (max-width: 960px) {
  .hero-card { flex-direction: column; }
}

.hero-left {
  flex: 1;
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
  margin: 0 0 16px;
}

.channel-matrix-bar {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

@media (max-width: 900px) {
  .channel-matrix-bar { grid-template-columns: repeat(2, 1fr); }
}

.cm-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 10px;
  background: #FFFFFF;
  border: 1px solid rgba(0, 242, 182, 0.15);
}

.cm-icon {
  font-size: 20px;
}

.cm-item strong {
  display: block;
  font-size: 12px;
  color: #0F172A;
}

.cm-item small {
  display: block;
  font-size: 10.5px;
  color: #4F46E5;
}

.hero-actions {
  display: flex;
}
</style>

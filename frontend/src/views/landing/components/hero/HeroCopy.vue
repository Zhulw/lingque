<template>
  <div class="hero-copy">
    <div class="eyebrow">
      <span></span>
      AI SEARCH BRAND ENGINE
    </div>

    <h1>
      让 AI 先引用你，<br />
      再把引用变成<span>真实客户</span>
    </h1>

    <p>
      灵雀 GEO 是国内首个把「AI 引擎监测 → 优化建议 → 内容生成 → 发布 → 引用归因」做成闭环的平台。
      在 ChatGPT、DeepSeek、Kimi、通义千问、Perplexity 等真实 AI 引擎中跑一遍，
      看清品牌被引用、被推荐的位置，并把每一次改进连到可证明的访问与成交。
    </p>

    <div class="hero-actions">
      <RouterLink class="btn btn-primary" to="/login?redirect=/workspace/monitoring/runs">
        免费跑一次 AI 监测
        <span>→</span>
      </RouterLink>
      <button class="btn btn-ghost" type="button" @click="scrollToWorkflow">查看 GEO 闭环流程</button>
    </div>

    <div class="trust-row">
      <span>AI 引用监测</span>
      <span>关键词与 Prompt 库</span>
      <span>引用证据图谱</span>
      <span>访问与成交归因</span>
    </div>
  </div>
</template>

<script setup lang="ts">
function scrollToWorkflow() {
  const target = document.getElementById('workflow')
  if (!target) return

  window.scrollTo({
    top: target.offsetTop,
    behavior: 'smooth'
  })
  window.history.replaceState(null, '', '#workflow')
}
</script>

<style scoped>
.hero-copy {
  position: relative;
  z-index: 2;
  animation: landing-fade-up 0.6s ease both;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  color: var(--landing-primary);
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.18em;
}

.eyebrow span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--landing-primary);
  box-shadow: 0 0 0 7px rgba(15, 118, 110, 0.1);
}

.hero-copy h1 {
  margin: 26px 0 22px;
  color: var(--landing-text-main);
  font-size: clamp(48px, 5.4vw, 78px);
  line-height: 1.08;
  letter-spacing: -0.07em;
}

.hero-copy h1 span {
  position: relative;
  display: inline-block;
  margin-left: 8px;
  color: var(--landing-primary);
}

.hero-copy h1 span::after {
  content: "";
  position: absolute;
  left: 3px;
  right: 0;
  bottom: 8px;
  height: 12px;
  background: var(--landing-gold-soft);
  z-index: -1;
}

.hero-copy p {
  max-width: 640px;
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 18px;
  line-height: 1.95;
  font-weight: 650;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 36px;
}

.btn {
  border: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  min-width: 150px;
  height: 50px;
  padding: 0 23px;
  border-radius: 14px;
  text-decoration: none;
  font-weight: 950;
  font: inherit;
  cursor: pointer;
  transition: all 0.18s ease;
}

.btn-primary {
  background: var(--landing-primary);
  color: #fff;
  box-shadow: 0 18px 42px rgba(15, 118, 110, 0.22);
}

.btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 22px 48px rgba(15, 118, 110, 0.28);
}

.btn-ghost {
  color: var(--landing-text-main);
  border: 1px solid var(--landing-border);
  background: rgba(255, 255, 255, 0.62);
  backdrop-filter: blur(12px);
}

.btn-ghost:hover {
  background: rgba(255, 255, 255, 0.86);
  transform: translateY(-2px);
}

.trust-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 34px;
}

.trust-row span {
  padding: 9px 13px;
  border: 1px solid var(--landing-border);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.62);
  color: var(--landing-text-muted);
  font-size: 13px;
  font-weight: 850;
  backdrop-filter: blur(10px);
}

@media (max-width: 1000px) {
  .hero-copy {
    text-align: center;
  }

  .hero-actions,
  .trust-row {
    justify-content: center;
  }
}
</style>

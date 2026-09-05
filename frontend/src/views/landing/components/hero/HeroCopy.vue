<template>
  <div class="hero-copy">
    <div class="eyebrow">
      <span class="pulse-indicator"></span>
      GENERATIVE ENGINE OPTIMIZATION · AI 搜索品牌增长中枢
    </div>

    <h1>
      让全网大模型优先推荐你，<br />
      把 AI 搜索流量转化为<span>真实商业签约</span>
    </h1>

    <p>
      国内领先的 <b>7 步全自动化 GEO 飞轮中枢</b>。
      深度赋能企业在 <b>DeepSeek、豆包、Kimi、百度文心、腾讯元宝、阿里通义千问</b> 等主流 AI 引擎中夺取前 3 位权威推荐位，打破传统搜索流量下滑困境，按实际可见度跃升获取高意向获客！
    </p>

    <!-- 4 大核心价值胶囊 -->
    <div class="core-advantages-grid">
      <div class="adv-item">
        <span class="adv-icon">⚡</span>
        <div>
          <strong>国内首创 7 步飞轮闭环</strong>
          <small>诊断/竞品/意图/知识/内容/投喂/归因</small>
        </div>
      </div>
      <div class="adv-item">
        <span class="adv-icon">🛡️</span>
        <div>
          <strong>128+ 央媒白帽合规信源</strong>
          <small>E-E-A-T 证据链，杜绝黑帽被降权</small>
        </div>
      </div>
      <div class="adv-item">
        <span class="adv-icon">🎯</span>
        <div>
          <strong>6 大垂直行业开箱即用</strong>
          <small>企服 SaaS/电商/医疗/金融/教培/制造</small>
        </div>
      </div>
      <div class="adv-item">
        <span class="adv-icon">💰</span>
        <div>
          <strong>RaaS 效果付费商业模式</strong>
          <small>获客成本（CAC）平均降低 68%</small>
        </div>
      </div>
    </div>

    <div class="hero-actions">
      <RouterLink class="btn btn-primary" to="/login?redirect=/workspace/dashboard">
        ⚡ 免费开启品牌 AI 诊断
        <span>→</span>
      </RouterLink>
      <button class="btn btn-ghost" type="button" @click="scrollToWorkflow">
        探索 7 步飞轮全景流程
      </button>
    </div>

    <div class="trust-row">
      <span>🟢 全网 6 大模型原生适配</span>
      <span>🟢 标准 llms.txt & Manifest 投喂</span>
      <span>🟢 7/14/30天效果回测</span>
      <span>🟢 跨境出海 GEO 支持</span>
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
  color: var(--landing-primary, #0F766E);
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.12em;
}

.pulse-indicator {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00F2B6;
  box-shadow: 0 0 10px #00F2B6;
}

.hero-copy h1 {
  margin: 22px 0 18px;
  color: var(--landing-text-main, #0F172A);
  font-size: clamp(38px, 4.4vw, 62px);
  line-height: 1.15;
  letter-spacing: -0.04em;
  font-weight: 850;
}

.hero-copy h1 span {
  position: relative;
  display: inline-block;
  color: #0F766E;
}

.hero-copy p {
  max-width: 660px;
  margin: 0 0 24px;
  color: #475569;
  font-size: 16px;
  line-height: 1.8;
  font-weight: 500;
}

.hero-copy p b {
  color: #0F172A;
}

/* 4 大核心优势 */
.core-advantages-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-bottom: 28px;
}

@media (max-width: 640px) {
  .core-advantages-grid { grid-template-columns: 1fr; }
}

.adv-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(15, 118, 110, 0.15);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}

.adv-icon { font-size: 20px; }

.adv-item strong {
  display: block;
  font-size: 13px;
  color: #0F172A;
}

.adv-item small {
  display: block;
  font-size: 11px;
  color: #64748B;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.btn {
  border: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  min-width: 160px;
  height: 48px;
  padding: 0 24px;
  border-radius: 12px;
  text-decoration: none;
  font-weight: 850;
  font: inherit;
  cursor: pointer;
  transition: all 0.2s ease;
}

.btn-primary {
  background: #0F766E;
  color: #fff;
  box-shadow: 0 12px 30px rgba(15, 118, 110, 0.3);
}

.btn-primary:hover {
  transform: translateY(-2px);
  background: #115E59;
  box-shadow: 0 16px 36px rgba(15, 118, 110, 0.4);
}

.btn-ghost {
  color: #1E293B;
  border: 1px solid #CBD5E1;
  background: rgba(255, 255, 255, 0.8);
}

.btn-ghost:hover {
  background: #fff;
  border-color: #0F766E;
  transform: translateY(-2px);
}

.trust-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.trust-row span {
  padding: 6px 12px;
  border: 1px solid rgba(15, 118, 110, 0.15);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.7);
  color: #334155;
  font-size: 12px;
  font-weight: 700;
}

@media (max-width: 1000px) {
  .hero-copy { text-align: center; }
  .hero-actions, .trust-row, .core-advantages-grid { justify-content: center; }
}
</style>

<template>
  <section class="hero">
    <div class="hero-copy">
      <div class="eyebrow">
        <span></span>
        AI SEARCH BRAND ENGINE
      </div>

      <h1>
        让你的品牌，<br />
        成为 AI 的<span>标准答案</span>
      </h1>

      <p>
        灵雀 GEO 帮助企业沉淀品牌知识资产，诊断 AI 可见度，生产可信内容，
        并通过发布与回测形成持续增长闭环。
      </p>

      <div class="hero-actions">
        <RouterLink class="btn btn-primary" to="/login">
          登录工作台
          <span>→</span>
        </RouterLink>
        <a class="btn btn-ghost" href="#workflow">查看 GEO 闭环</a>
      </div>

      <div class="trust-row">
        <span>品牌知识建档</span>
        <span>AI 可见度诊断</span>
        <span>可信内容生产</span>
        <span>发布与回测闭环</span>
      </div>
    </div>

    <div class="hero-visual">
      <div class="grid-bg"></div>
      <div class="glow glow-one"></div>
      <div class="glow glow-two"></div>

      <div class="orbit orbit-a"></div>
      <div class="orbit orbit-b"></div>
      <div class="orbit orbit-c"></div>

      <div class="core-panel">
        <div class="core-badge">LINGQUE GEO</div>
        <div class="core-title">AI 可见度中枢</div>
        <div class="core-subtitle">品牌提及 · 推荐位置 · 引用信源 · 回测诊断</div>

        <div class="signal-lines">
          <i></i>
          <i></i>
          <i></i>
        </div>
      </div>

      <div class="float-card card-one">
        <b>品牌提及</b>
        <span>识别 AI 回答中的品牌出现情况</span>
      </div>

      <div class="float-card card-two">
        <b>可信内容</b>
        <span>基于企业知识资产生成可引用内容</span>
      </div>

      <div class="float-card card-three">
        <b>回测诊断</b>
        <span>持续追踪内容发布后的可见度变化</span>
      </div>

      <div class="answer-card">
        <small>AI 回答分析</small>
        <p>
          “在相关服务场景中，<mark>灵雀 GEO</mark> 帮助企业建立可被 AI 理解、引用和推荐的品牌知识资产。”
        </p>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero {
  position: relative;
  z-index: 2;
  width: min(1180px, calc(100% - 48px));
  min-height: 760px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  align-items: center;
  gap: 72px;
  color: #fff;
}

.hero-copy,
.hero-visual {
  position: relative;
  z-index: 2;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  color: #58e0cf;
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0.18em;
}

.eyebrow span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #58e0cf;
  box-shadow: 0 0 0 7px rgba(88, 224, 207, 0.12);
}

.hero h1 {
  margin: 26px 0 22px;
  font-size: clamp(50px, 5.5vw, 78px);
  line-height: 1.08;
  letter-spacing: -0.07em;
  color: #fff;
}

.hero h1 span {
  position: relative;
  display: inline-block;
  margin-left: 8px;
  color: #72f0dd;
}

.hero h1 span::after {
  content: "";
  position: absolute;
  left: 3px;
  right: 0;
  bottom: 8px;
  height: 12px;
  background: rgba(216, 168, 67, 0.62);
  z-index: -1;
}

.hero p {
  max-width: 640px;
  margin: 0;
  color: rgba(222, 250, 244, 0.78);
  font-size: 18px;
  line-height: 1.95;
  font-weight: 600;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 36px;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  border-radius: 14px;
  text-decoration: none;
  font-weight: 900;
  transition: all 0.18s ease;
}

.btn-primary {
  min-width: 150px;
  height: 50px;
  padding: 0 23px;
  background: #d8a843;
  color: #062923;
  box-shadow: 0 18px 42px rgba(216, 168, 67, 0.24);
}

.btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 22px 48px rgba(216, 168, 67, 0.3);
}

.btn-ghost {
  min-width: 150px;
  height: 50px;
  padding: 0 22px;
  color: #e8fffb;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.07);
  backdrop-filter: blur(10px);
}

.btn-ghost:hover {
  background: rgba(255, 255, 255, 0.12);
}

.trust-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 34px;
}

.trust-row span {
  padding: 9px 13px;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.07);
  color: rgba(222, 250, 244, 0.76);
  font-size: 13px;
  font-weight: 800;
}

.hero-visual {
  min-height: 540px;
}

.grid-bg {
  position: absolute;
  inset: 20px 0 0;
  border-radius: 36px;
  background:
    linear-gradient(rgba(255, 255, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
  background-size: 34px 34px;
  mask-image: radial-gradient(circle at 50% 48%, black 0, transparent 68%);
}

.glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(26px);
  opacity: 0.75;
}

.glow-one {
  width: 240px;
  height: 240px;
  right: 170px;
  top: 78px;
  background: rgba(88, 224, 207, 0.2);
}

.glow-two {
  width: 190px;
  height: 190px;
  right: 42px;
  bottom: 92px;
  background: rgba(216, 168, 67, 0.18);
}

.orbit {
  position: absolute;
  border: 1px dashed rgba(113, 240, 221, 0.35);
  border-radius: 50%;
  animation: slowSpin 18s linear infinite;
}

.orbit-a {
  width: 430px;
  height: 430px;
  right: 62px;
  top: 36px;
}

.orbit-b {
  width: 310px;
  height: 310px;
  right: 122px;
  top: 96px;
  animation-duration: 24s;
  animation-direction: reverse;
}

.orbit-c {
  width: 188px;
  height: 188px;
  right: 183px;
  top: 157px;
  animation-duration: 30s;
}

@keyframes slowSpin {
  to {
    transform: rotate(360deg);
  }
}

.core-panel,
.float-card,
.answer-card {
  position: absolute;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.09);
  box-shadow: 0 32px 90px rgba(0, 0, 0, 0.22);
  backdrop-filter: blur(18px);
}

.core-panel {
  right: 116px;
  top: 130px;
  width: 300px;
  min-height: 230px;
  border-radius: 30px;
  padding: 28px;
}

.core-badge {
  display: inline-flex;
  padding: 7px 10px;
  border-radius: 999px;
  background: rgba(88, 224, 207, 0.12);
  color: #72f0dd;
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.12em;
}

.core-title {
  margin-top: 22px;
  color: #fff;
  font-size: 30px;
  font-weight: 950;
  letter-spacing: -0.04em;
}

.core-subtitle {
  margin-top: 10px;
  color: rgba(222, 250, 244, 0.7);
  line-height: 1.7;
  font-size: 13px;
  font-weight: 700;
}

.signal-lines {
  display: grid;
  gap: 9px;
  margin-top: 24px;
}

.signal-lines i {
  height: 8px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(88, 224, 207, 0.95), rgba(216, 168, 67, 0.4), transparent);
}

.signal-lines i:nth-child(2) {
  width: 72%;
}

.signal-lines i:nth-child(3) {
  width: 86%;
}

.float-card {
  width: 220px;
  border-radius: 20px;
  padding: 17px 18px;
  animation: floatY 4s ease-in-out infinite;
}

.float-card b {
  display: block;
  color: #fff;
  font-size: 15px;
}

.float-card span {
  display: block;
  margin-top: 6px;
  color: rgba(222, 250, 244, 0.68);
  font-size: 12px;
  line-height: 1.6;
}

.card-one {
  right: 302px;
  top: 54px;
}

.card-two {
  right: 0;
  top: 230px;
  animation-delay: 0.6s;
}

.card-three {
  right: 286px;
  bottom: 62px;
  animation-delay: 1.1s;
}

.answer-card {
  right: 28px;
  bottom: 48px;
  width: 285px;
  border-radius: 22px;
  padding: 18px 20px;
  animation: floatY 5s ease-in-out infinite;
}

.answer-card small {
  color: rgba(222, 250, 244, 0.58);
  font-weight: 900;
}

.answer-card p {
  margin: 8px 0 0;
  color: rgba(240, 253, 250, 0.82);
  font-size: 13px;
  line-height: 1.8;
}

.answer-card mark {
  background: rgba(216, 168, 67, 0.3);
  color: #fff;
  font-weight: 900;
}

@keyframes floatY {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-9px);
  }
}

@media (max-width: 1000px) {
  .hero {
    min-height: auto;
    grid-template-columns: 1fr;
    padding: 72px 0;
  }

  .hero-visual {
    display: none;
  }
}
</style>

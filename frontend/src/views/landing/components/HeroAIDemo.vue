<template>
  <div class="ai-demo" aria-label="AI 可见度检测演示">
    <div class="ambient ambient-a"></div>
    <div class="ambient ambient-b"></div>
    <div class="mesh"></div>

    <div class="demo-stage">
      <div class="stage-orbit orbit-one"></div>
      <div class="stage-orbit orbit-two"></div>

      <section class="main-console">
        <header class="console-head">
          <div>
            <span>AI VISIBILITY CHECK</span>
            <strong>正在检测品牌在 AI 回答中的可见度</strong>
          </div>
          <em>LIVE</em>
        </header>

        <div class="question-box">
          <small>用户提问</small>
          <p>“有哪些适合企业做 GEO 增长的服务商？”</p>
        </div>

        <div class="answer-box">
          <div class="scan-beam"></div>

          <div class="answer-head">
            <span class="pulse-dot"></span>
            <b>AI 正在生成回答并扫描品牌信号</b>
          </div>

          <div class="answer-lines">
            <p>
              根据公开内容和行业资料，以下服务商在
              <mark>AI 搜索优化</mark>、
              <mark>品牌可见度监测</mark>
              方面较为活跃……
            </p>

            <div class="mention-row">
              <span class="mention competitor">竞品 A</span>
              <span class="mention competitor">竞品 B</span>
              <span class="mention missing">你的品牌暂未出现</span>
            </div>
          </div>
        </div>

        <div class="workflow-strip">
          <div>
            <i>01</i>
            <span>诊断缺口</span>
          </div>
          <div>
            <i>02</i>
            <span>补齐知识</span>
          </div>
          <div>
            <i>03</i>
            <span>生成内容</span>
          </div>
          <div>
            <i>04</i>
            <span>发布回测</span>
          </div>
        </div>
      </section>

      <aside class="insight-card insight-brand">
        <small>品牌提及</small>
        <strong>未出现</strong>
        <span>AI 回答中缺少品牌事实</span>
      </aside>

      <aside class="insight-card insight-gap">
        <small>内容缺口</small>
        <strong>3 项</strong>
        <span>FAQ、产品知识、案例不足</span>
      </aside>

      <aside class="insight-card insight-result">
        <small>优化后回测</small>
        <strong>持续追踪</strong>
        <span>验证提及率与推荐顺位变化</span>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.ai-demo {
  position: relative;
  min-height: 560px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  isolation: isolate;
}

.mesh {
  position: absolute;
  inset: 10px -20px 0 0;
  border-radius: 42px;
  background:
    linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
  background-size: 38px 38px;
  mask-image: radial-gradient(circle at 50% 48%, black 0, transparent 68%);
  z-index: -4;
}

.ambient {
  position: absolute;
  border-radius: 999px;
  filter: blur(34px);
  opacity: 0.78;
  z-index: -3;
  pointer-events: none;
}

.ambient-a {
  width: 280px;
  height: 280px;
  right: 210px;
  top: 34px;
  background: rgba(82, 235, 215, 0.22);
}

.ambient-b {
  width: 250px;
  height: 250px;
  right: 0;
  bottom: 44px;
  background: rgba(221, 172, 70, 0.18);
}

.demo-stage {
  position: relative;
  width: min(560px, 100%);
  min-height: 500px;
}

.stage-orbit {
  position: absolute;
  border: 1px solid rgba(124, 255, 235, 0.13);
  border-radius: 50%;
  pointer-events: none;
}

.orbit-one {
  width: 420px;
  height: 420px;
  right: 54px;
  top: 40px;
  animation: orbitFloat 9s ease-in-out infinite;
}

.orbit-two {
  width: 310px;
  height: 310px;
  right: 110px;
  top: 96px;
  animation: orbitFloat 7s ease-in-out infinite reverse;
}

.main-console {
  position: absolute;
  right: 54px;
  top: 46px;
  width: 438px;
  padding: 18px;
  border: 1px solid rgba(219, 255, 248, 0.15);
  border-radius: 32px;
  background:
    radial-gradient(circle at 20% 8%, rgba(92, 245, 221, 0.13), transparent 32%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.13), rgba(255, 255, 255, 0.05)),
    rgba(7, 39, 34, 0.56);
  box-shadow:
    0 34px 100px rgba(0, 0, 0, 0.24),
    inset 0 1px 0 rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(22px);
  overflow: hidden;
  animation: consoleFloat 5.5s ease-in-out infinite;
}

.main-console::after {
  content: "";
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.12), transparent 34%, rgba(92, 245, 221, 0.08));
  pointer-events: none;
}

.console-head,
.question-box,
.answer-box,
.workflow-strip {
  position: relative;
  z-index: 1;
}

.console-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 4px 4px 16px;
}

.console-head span {
  display: block;
  color: rgba(219, 255, 248, 0.56);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.14em;
}

.console-head strong {
  display: block;
  margin-top: 6px;
  color: #f4fffc;
  font-size: 18px;
  letter-spacing: -0.035em;
}

.console-head em {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 10px;
  border-radius: 999px;
  color: #94fff1;
  background: rgba(82, 235, 215, 0.1);
  border: 1px solid rgba(82, 235, 215, 0.18);
  font-size: 10px;
  font-style: normal;
  font-weight: 900;
  letter-spacing: 0.08em;
}

.console-head em::before {
  content: "";
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #63f4dc;
  box-shadow: 0 0 0 6px rgba(99, 244, 220, 0.12);
}

.question-box {
  padding: 18px 18px 17px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.085);
  border: 1px solid rgba(255, 255, 255, 0.11);
}

.question-box small {
  display: block;
  color: rgba(219, 255, 248, 0.52);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.08em;
}

.question-box p {
  margin: 9px 0 0;
  color: rgba(247, 255, 253, 0.94);
  font-size: 17px;
  line-height: 1.65;
  font-weight: 850;
}

.answer-box {
  position: relative;
  margin-top: 14px;
  padding: 18px;
  min-height: 170px;
  border-radius: 24px;
  background: rgba(3, 30, 26, 0.34);
  border: 1px solid rgba(121, 255, 235, 0.14);
  overflow: hidden;
}

.answer-box::before {
  content: "";
  position: absolute;
  inset: 0;
  background:
    linear-gradient(90deg, rgba(121, 255, 235, 0.06) 1px, transparent 1px),
    linear-gradient(rgba(121, 255, 235, 0.05) 1px, transparent 1px);
  background-size: 28px 28px;
  opacity: 0.45;
}

.scan-beam {
  position: absolute;
  top: 0;
  left: -44%;
  width: 42%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(95, 255, 231, 0.2), transparent);
  animation: scanMove 3.2s ease-in-out infinite;
}

.answer-head {
  position: relative;
  display: flex;
  align-items: center;
  gap: 9px;
  color: rgba(239, 255, 252, 0.9);
  font-size: 13px;
  font-weight: 850;
}

.pulse-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #62f4dc;
  box-shadow: 0 0 0 7px rgba(98, 244, 220, 0.12);
  animation: dotPulse 1.6s ease-in-out infinite;
}

.answer-lines {
  position: relative;
  margin-top: 18px;
}

.answer-lines p {
  margin: 0;
  color: rgba(231, 255, 250, 0.76);
  font-size: 13px;
  line-height: 1.8;
  font-weight: 650;
}

.answer-lines mark {
  padding: 2px 6px;
  border-radius: 8px;
  color: #dffef9;
  background: rgba(92, 245, 221, 0.13);
}

.mention-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 15px;
}

.mention {
  display: inline-flex;
  align-items: center;
  height: 30px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 900;
}

.mention.competitor {
  color: #ffd98d;
  background: rgba(221, 172, 70, 0.12);
  border: 1px solid rgba(221, 172, 70, 0.2);
}

.mention.missing {
  color: #ffb7a9;
  background: rgba(255, 128, 109, 0.1);
  border: 1px solid rgba(255, 128, 109, 0.18);
}

.workflow-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-top: 14px;
}

.workflow-strip div {
  padding: 12px 8px;
  border-radius: 16px;
  text-align: center;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.09);
}

.workflow-strip i {
  display: block;
  color: rgba(94, 245, 222, 0.82);
  font-size: 10px;
  font-style: normal;
  font-weight: 950;
}

.workflow-strip span {
  display: block;
  margin-top: 5px;
  color: rgba(239, 255, 252, 0.74);
  font-size: 12px;
  font-weight: 800;
}

.insight-card {
  position: absolute;
  z-index: 3;
  width: 178px;
  padding: 15px;
  border-radius: 22px;
  background:
    linear-gradient(145deg, rgba(255, 255, 255, 0.15), rgba(255, 255, 255, 0.06)),
    rgba(5, 39, 34, 0.54);
  border: 1px solid rgba(225, 255, 250, 0.14);
  box-shadow: 0 22px 70px rgba(0, 0, 0, 0.22);
  backdrop-filter: blur(18px);
}

.insight-card small {
  display: block;
  color: rgba(220, 255, 249, 0.55);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.08em;
}

.insight-card strong {
  display: block;
  margin-top: 8px;
  color: #fff;
  font-size: 20px;
  letter-spacing: -0.04em;
}

.insight-card span {
  display: block;
  margin-top: 7px;
  color: rgba(228, 255, 250, 0.64);
  font-size: 12px;
  line-height: 1.55;
  font-weight: 650;
}

.insight-brand {
  right: 0;
  top: 146px;
  animation: cardFloatA 4.6s ease-in-out infinite;
}

.insight-brand strong {
  color: #ffb2a5;
}

.insight-gap {
  left: 0;
  top: 282px;
  animation: cardFloatB 5.2s ease-in-out infinite;
}

.insight-gap strong {
  color: #ffd98c;
}

.insight-result {
  right: 24px;
  bottom: 4px;
  width: 210px;
  animation: cardFloatC 5.6s ease-in-out infinite;
}

.insight-result strong {
  color: #86fff0;
}

@keyframes consoleFloat {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-7px);
  }
}

@keyframes scanMove {
  0% {
    transform: translateX(0);
    opacity: 0;
  }
  18% {
    opacity: 1;
  }
  72% {
    opacity: 1;
  }
  100% {
    transform: translateX(360%);
    opacity: 0;
  }
}

@keyframes dotPulse {
  0%, 100% {
    transform: scale(1);
    opacity: 0.9;
  }
  50% {
    transform: scale(1.25);
    opacity: 1;
  }
}

@keyframes orbitFloat {
  0%, 100% {
    transform: rotate(0deg) scale(1);
    opacity: 0.9;
  }
  50% {
    transform: rotate(5deg) scale(1.025);
    opacity: 0.55;
  }
}

@keyframes cardFloatA {
  0%, 100% {
    transform: translate(0, 0);
  }
  50% {
    transform: translate(6px, -8px);
  }
}

@keyframes cardFloatB {
  0%, 100% {
    transform: translate(0, 0);
  }
  50% {
    transform: translate(-7px, 7px);
  }
}

@keyframes cardFloatC {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-7px);
  }
}

@media (max-width: 1160px) {
  .demo-stage {
    transform: scale(0.94);
    transform-origin: right center;
  }
}

@media (max-width: 1000px) {
  .ai-demo {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .main-console,
  .scan-beam,
  .pulse-dot,
  .stage-orbit,
  .insight-card {
    animation: none;
  }
}
</style>
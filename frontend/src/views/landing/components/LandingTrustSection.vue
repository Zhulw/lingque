<template>
  <section class="trust-section">
    <div class="trust-background" aria-hidden="true">
      <span class="trust-glow trust-glow--left" />
      <span class="trust-glow trust-glow--right" />
    </div>

    <div class="trust-shell">
      <div class="trust-copy">
        <div class="section-kicker">
          <i />
          CONTACT & NEXT STEP
        </div>

        <h2>
          <span>让品牌 AI 可见度，</span>
          <span>进入可持续增长闭环</span>
        </h2>

        <p>
          从品牌知识库、AI 可见度诊断、可信内容生成到发布回测，灵雀 GEO
          帮助企业把内容投入沉淀为可追踪、可优化、可复盘的增长资产。
        </p>

        <div class="cta-actions">
          <a class="cta-button cta-button--primary" href="/workspace/dashboard">
            进入工作台
            <span>→</span>
          </a>

          <a class="cta-button cta-button--ghost" href="mailto:contact@lingquegeo.com">
            联系商务
          </a>
        </div>

        <div class="trust-signals" aria-label="GEO workflow signals">
          <span>品牌知识库</span>
          <i />
          <span>AI 诊断</span>
          <i />
          <span>内容发布</span>
          <i />
          <span>回测优化</span>
        </div>
      </div>

      <aside class="contact-card">
        <div class="contact-card__eyebrow">Business Contact</div>
        <h3>商务咨询</h3>

        <p>
          需要产品演示、企业试用或项目合作，可以先通过邮箱联系灵雀 GEO 项目团队。
        </p>

        <div class="contact-topics">
          <span>产品演示</span>
          <span>企业试用</span>
          <span>项目合作</span>
        </div>

        <div class="contact-lines">
          <a href="mailto:contact@lingquegeo.com">
            <span>邮箱</span>
            <strong>contact@lingquegeo.com</strong>
          </a>

          <div>
            <span>微信 / 电话</span>
            <strong>待补充</strong>
          </div>
        </div>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.trust-section {
  position: relative;
  width: min(1120px, calc(100% - 96px));
  margin: 0 auto;
  padding: 0;
}

.trust-background {
  position: absolute;
  inset: -90px -120px;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}

.trust-background::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(15, 118, 110, 0.024) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.02) 1px, transparent 1px);
  background-size: 42px 42px;
  mask-image: radial-gradient(circle at center, black 0%, transparent 78%);
}

.trust-glow {
  position: absolute;
  border-radius: 999px;
  filter: blur(30px);
  opacity: 0.46;
}

.trust-glow--left {
  left: 2%;
  top: 8%;
  width: 360px;
  height: 360px;
  background: rgba(94, 234, 212, 0.13);
}

.trust-glow--right {
  right: 8%;
  bottom: 0;
  width: 320px;
  height: 320px;
  background: rgba(216, 168, 67, 0.07);
}

.trust-shell {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(0, 620px) minmax(300px, 330px);
  justify-content: center;
  align-items: center;
  gap: clamp(42px, 5vw, 68px);
  min-height: clamp(520px, 58vh, 580px);
  padding: clamp(64px, 6.5vw, 84px);
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 34px;
  background:
    radial-gradient(circle at 12% 8%, rgba(94, 234, 212, 0.1), transparent 34%),
    radial-gradient(circle at 88% 86%, rgba(216, 168, 67, 0.055), transparent 32%),
    linear-gradient(145deg, rgba(248, 251, 248, 0.92), rgba(241, 246, 243, 0.74));
  box-shadow:
    0 22px 58px rgba(31, 78, 67, 0.07),
    inset 0 1px 0 rgba(255, 255, 255, 0.72);
  overflow: hidden;
}

.trust-shell::after {
  content: '';
  position: absolute;
  right: 32%;
  top: 72px;
  bottom: 72px;
  width: 1px;
  background: linear-gradient(
    180deg,
    transparent,
    rgba(15, 118, 110, 0.11),
    transparent
  );
  pointer-events: none;
}

.trust-copy {
  position: relative;
  z-index: 1;
}

.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  width: fit-content;
  color: #0f8b7b;
  font-size: 11px;
  font-weight: 950;
  letter-spacing: 0.18em;
}

.section-kicker i {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: #c28e20;
  box-shadow: 0 0 14px rgba(20, 184, 166, 0.34);
}

.trust-copy h2 {
  margin: 20px 0 16px;
  color: #2a1a12;
  font-size: clamp(38px, 4.1vw, 56px);
  line-height: 1.06;
  letter-spacing: -0.065em;
}

.trust-copy h2 span {
  display: block;
  white-space: nowrap;
}

.trust-copy p {
  max-width: 610px;
  margin: 0;
  color: #6b5c4a;
  font-size: 15px;
  line-height: 1.9;
  font-weight: 700;
}

.cta-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 28px;
}

.cta-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 44px;
  padding: 0 19px;
  border-radius: 999px;
  text-decoration: none;
  font-size: 13px;
  font-weight: 950;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease,
    background 0.2s ease;
}

.cta-button:hover {
  transform: translateY(-2px);
}

.cta-button--primary {
  background: #be123c;
  color: #ffffff;
  box-shadow: 0 16px 32px rgba(15, 118, 110, 0.18);
}

.cta-button--ghost {
  border: 1px solid rgba(15, 118, 110, 0.12);
  background: rgba(255, 255, 255, 0.58);
  color: #be123c;
}

.trust-signals {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-top: 30px;
  color: #6f817b;
  font-size: 12px;
  font-weight: 850;
}

.trust-signals i {
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.25);
}

.contact-card {
  position: relative;
  z-index: 1;
  align-self: center;
  padding: 36px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 32px;
  background:
    radial-gradient(circle at 0% 0%, rgba(94, 234, 212, 0.11), transparent 44%),
    rgba(255, 255, 255, 0.56);
  box-shadow:
    0 18px 40px rgba(31, 78, 67, 0.06),
    inset 0 1px 0 rgba(255, 255, 255, 0.74);
}

.contact-card::before {
  content: '';
  position: absolute;
  left: -1px;
  top: 26px;
  bottom: 26px;
  width: 3px;
  border-radius: 999px;
  background: linear-gradient(180deg, #c28e20, rgba(216, 168, 67, 0.36));
}

.contact-card__eyebrow,
.contact-lines span {
  display: block;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.contact-card h3 {
  margin: 8px 0 0;
  color: #10211d;
  font-size: 26px;
  line-height: 1.2;
  font-weight: 950;
  letter-spacing: -0.04em;
}

.contact-card p {
  margin: 18px 0 0;
  color: #6b5c4a;
  font-size: 13px;
  line-height: 1.75;
  font-weight: 700;
}

.contact-topics {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 20px;
}

.contact-topics span {
  display: inline-flex;
  align-items: center;
  min-height: 26px;
  padding: 0 10px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.38);
  color: #42645d;
  font-size: 11px;
  font-weight: 850;
}

.contact-lines {
  display: grid;
  gap: 14px;
  margin-top: 24px;
}

.contact-lines a,
.contact-lines div {
  padding-top: 14px;
  border-top: 1px solid rgba(15, 118, 110, 0.1);
  text-decoration: none;
}

.contact-lines strong {
  display: block;
  margin-top: 7px;
  color: #10211d;
  font-size: 14px;
  line-height: 1.45;
  font-weight: 950;
  word-break: break-all;
}

@media (max-width: 1100px) {
  .trust-section {
    width: min(100% - 56px, 1120px);
  }

  .trust-shell {
    grid-template-columns: minmax(0, 1fr) 320px;
    gap: 38px;
  }

  .trust-shell::after {
    display: none;
  }
}

@media (max-width: 900px) {
  .trust-shell {
    grid-template-columns: 1fr;
  }

  .contact-card {
    width: 100%;
  }
}

@media (max-width: 720px) {
  .trust-section {
    width: min(100% - 32px, 1120px);
  }

  .trust-shell {
    min-height: auto;
    padding: 30px 24px;
    border-radius: 28px;
  }

  .trust-copy h2 {
    font-size: 36px;
  }

  .trust-copy h2 span {
    white-space: normal;
  }

  .contact-card {
    padding: 24px;
    border-radius: 24px;
  }
}
</style>

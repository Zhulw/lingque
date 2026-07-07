<template>
  <section id="trust" class="trust-section">
    <div class="section-head">
      <div class="section-kicker">ENTERPRISE READY</div>
      <h2>面向企业使用场景设计</h2>
    </div>

    <div class="trust-cards">
      <article>
        <h3>账号认证</h3>
        <p>通过账号密码进入工作台，后台接口基于登录态进行访问控制。</p>
      </article>

      <article>
        <h3>租户隔离</h3>
        <p>企业知识库、内容资产、诊断记录和回测结果按租户归属管理。</p>
      </article>

      <article>
        <h3>流程可追溯</h3>
        <p>围绕建档、诊断、生产、发布、回测形成完整链路，便于运营复盘。</p>
      </article>
    </div>
  </section>
</template>

<style scoped>
.trust-section {
  width: min(1180px, calc(100% - 48px));
  margin: 0 auto;
  padding: 88px 0 80px;
}

.section-head {
  max-width: 760px;
}

.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  color: #18a895;
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0.18em;
}

.trust-section h2 {
  margin: 16px 0 18px;
  color: #073b36;
  font-size: clamp(34px, 4vw, 50px);
  line-height: 1.18;
  letter-spacing: -0.055em;
}

.trust-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.trust-cards article {
  padding: 27px;
  border: 1px solid rgba(6, 59, 54, 0.1);
  border-radius: 24px;
  background: #fff;
  box-shadow: 0 22px 58px rgba(6, 59, 54, 0.05);
}

.trust-cards h3 {
  margin: 0 0 12px;
  color: #073b36;
}

.trust-cards p {
  margin: 0;
  color: #617773;
  line-height: 1.8;
  font-weight: 600;
}

@media (max-width: 1000px) {
  .trust-cards {
    grid-template-columns: 1fr;
  }
}
</style>

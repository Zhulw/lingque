<template>
  <main class="landing-page">
    <nav class="landing-nav">
      <RouterLink class="brand" to="/">
        <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
        <span>灵雀 GEO</span>
      </RouterLink>

      <div class="nav-links">
        <a href="#product">产品能力</a>
        <a href="#workflow">增长闭环</a>
        <a href="#trust">企业级能力</a>
      </div>

      <RouterLink class="nav-cta" to="/login">
        登录工作台
        <span>→</span>
      </RouterLink>
    </nav>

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

    <section id="product" class="product-section">
      <div class="section-head">
        <div class="section-kicker">ONE SYSTEM · FULL LOOP</div>
        <h2>不是多一个工具，而是一套 GEO 增长系统</h2>
        <p>
          围绕企业知识、用户问题、内容资产和 AI 回答结果，形成可执行、可追踪、可复盘的增长路径。
        </p>
      </div>

      <div class="ability-grid">
        <article>
          <span>01</span>
          <div class="icon">◇</div>
          <h3>品牌知识建档</h3>
          <p>统一沉淀企业介绍、产品服务、案例资质和常见问答，形成可被 AI 理解的品牌知识资产。</p>
        </article>

        <article>
          <span>02</span>
          <div class="icon">◎</div>
          <h3>AI 可见度诊断</h3>
          <p>围绕品牌词、行业词和用户问题，检测 AI 回答中的品牌提及、准确性和推荐情况。</p>
        </article>

        <article>
          <span>03</span>
          <div class="icon">✦</div>
          <h3>可信内容生产</h3>
          <p>基于企业知识库生成面向真实用户问题的内容，减少空泛表达，强化品牌事实依据。</p>
        </article>

        <article>
          <span>04</span>
          <div class="icon">↻</div>
          <h3>发布与回测闭环</h3>
          <p>将内容沉淀到官网和知识页面，持续回测 AI 可见度变化，形成可追踪的增长反馈。</p>
        </article>
      </div>
    </section>

    <section id="workflow" class="workflow-section">
      <div class="workflow-inner">
        <div>
          <div class="section-kicker light">LINGQUE WORKFLOW</div>
          <h2>把每一次内容投入，变成可衡量的品牌资产</h2>
          <p>
            从企业知识库到 AI 回答结果，灵雀 GEO 将内容生产从单次动作升级为持续运营闭环。
          </p>
        </div>

        <ol>
          <li>
            <b>01</b>
            <span>建立品牌知识库</span>
            <em>统一沉淀品牌事实、产品能力、案例资质和常见问答。</em>
          </li>
          <li>
            <b>02</b>
            <span>发现高价值用户问题</span>
            <em>围绕行业词、品牌词和真实用户需求构建问题库。</em>
          </li>
          <li>
            <b>03</b>
            <span>生成并审核可信内容</span>
            <em>基于企业知识资产生成内容，并控制口径一致性。</em>
          </li>
          <li>
            <b>04</b>
            <span>发布到品牌知识页面</span>
            <em>将内容沉淀到企业可控阵地，形成长期内容资产。</em>
          </li>
          <li>
            <b>05</b>
            <span>回测 AI 回答变化</span>
            <em>持续观察品牌提及、推荐情况和回答准确性变化。</em>
          </li>
        </ol>
      </div>
    </section>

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

    <footer class="site-footer">
      <div class="footer-brand">
        <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
        <span>杭州灵雀数字智能科技有限公司</span>
      </div>
      <span>© 2026 Lingque Data Technology</span>
    </footer>
  </main>
</template>

<style scoped>
.landing-page {
  min-height: 100vh;
  background: #fbfaf6;
  color: #073b36;
  font-family: "Noto Sans SC", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  overflow-x: hidden;
}

.landing-nav,
.hero,
.product-section,
.workflow-inner,
.trust-section,
.site-footer {
  width: min(1180px, calc(100% - 48px));
  margin: 0 auto;
}

.landing-nav {
  position: relative;
  z-index: 20;
  height: 86px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: #fff;
  text-decoration: none;
  font-size: 17px;
  font-weight: 900;
}

.brand img {
  width: 48px;
  height: 48px;
  object-fit: contain;
  border-radius: 14px;
  background: #fff;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 42px;
}

.nav-links a {
  color: rgba(236, 253, 245, 0.76);
  text-decoration: none;
  font-size: 14px;
  font-weight: 800;
}

.nav-links a:hover {
  color: #fff;
}

.nav-cta,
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

.nav-cta {
  padding: 12px 20px;
  background: rgba(255, 255, 255, 0.11);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(10px);
}

.nav-cta:hover {
  background: rgba(255, 255, 255, 0.18);
  transform: translateY(-1px);
}

.hero {
  position: relative;
  min-height: 760px;
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  align-items: center;
  gap: 72px;
  color: #fff;
}

.landing-page::before {
  content: "";
  position: absolute;
  inset: 0 0 auto 0;
  height: 860px;
  background:
    radial-gradient(circle at 22% 18%, rgba(45, 212, 191, 0.22), transparent 32%),
    radial-gradient(circle at 82% 20%, rgba(216, 168, 67, 0.18), transparent 28%),
    linear-gradient(135deg, #052f2c 0%, #062923 48%, #031c1c 100%);
  z-index: 0;
}

.hero-copy,
.hero-visual {
  position: relative;
  z-index: 2;
}

.eyebrow,
.section-kicker {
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

.product-section {
  position: relative;
  z-index: 2;
  padding: 90px 0 100px;
}

.section-head {
  max-width: 760px;
}

.section-kicker {
  color: #18a895;
}

.product-section h2,
.workflow-section h2,
.trust-section h2 {
  margin: 16px 0 18px;
  color: #073b36;
  font-size: clamp(34px, 4vw, 50px);
  line-height: 1.18;
  letter-spacing: -0.055em;
}

.section-head p,
.workflow-section p {
  margin: 0 0 34px;
  color: #617773;
  font-size: 17px;
  line-height: 1.9;
  font-weight: 600;
}

.ability-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border: 1px solid rgba(6, 59, 54, 0.1);
  background: rgba(255, 255, 255, 0.5);
}

.ability-grid article {
  min-height: 270px;
  padding: 34px 28px;
  border-right: 1px solid rgba(6, 59, 54, 0.1);
  transition: all 0.18s ease;
}

.ability-grid article:last-child {
  border-right: 0;
}

.ability-grid article:hover {
  background: #fff;
  transform: translateY(-4px);
  box-shadow: 0 24px 60px rgba(6, 59, 54, 0.08);
}

.ability-grid span {
  display: block;
  text-align: right;
  color: rgba(6, 59, 54, 0.22);
  font-weight: 950;
}

.icon {
  margin: 24px 0 28px;
  color: #16a895;
  font-size: 31px;
  font-weight: 950;
}

.ability-grid h3 {
  margin: 0 0 15px;
  color: #073b36;
  font-size: 20px;
}

.ability-grid p {
  margin: 0;
  color: #617773;
  font-size: 14px;
  line-height: 1.85;
  font-weight: 600;
}

.workflow-section {
  background: #073b36;
  color: #fff;
}

.workflow-inner {
  display: grid;
  grid-template-columns: 0.92fr 1.08fr;
  gap: 80px;
  padding: 98px 0;
}

.section-kicker.light {
  color: #6ee7d8;
}

.workflow-section h2 {
  color: #fff;
}

.workflow-section p {
  color: rgba(222, 250, 244, 0.68);
}

.workflow-section ol {
  margin: 0;
  padding: 0;
  list-style: none;
}

.workflow-section li {
  display: grid;
  grid-template-columns: 54px 1fr;
  gap: 20px 24px;
  padding: 22px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.13);
}

.workflow-section b {
  color: #d8a843;
  font-size: 13px;
}

.workflow-section span {
  color: #fff;
  font-size: 18px;
  font-weight: 950;
}

.workflow-section em {
  grid-column: 2;
  color: rgba(222, 250, 244, 0.58);
  font-style: normal;
  font-size: 13px;
  line-height: 1.7;
}

.trust-section {
  padding: 88px 0 80px;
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

.site-footer {
  height: 104px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #7d908c;
  border-top: 1px solid rgba(6, 59, 54, 0.08);
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #073b36;
  font-weight: 900;
}

.footer-brand img {
  width: 48px;
  height: 48px;
  object-fit: contain;
}

@media (max-width: 1000px) {
  .brand {
    color: #073b36;
  }

  .nav-links {
    display: none;
  }

  .nav-cta {
    background: #073b36;
    color: #fff;
  }

  .landing-page::before {
    height: 650px;
  }

  .hero {
    min-height: auto;
    grid-template-columns: 1fr;
    padding: 72px 0;
  }

  .hero-visual {
    display: none;
  }

  .ability-grid,
  .workflow-inner,
  .trust-cards {
    grid-template-columns: 1fr;
  }

  .ability-grid article {
    border-right: 0;
    border-bottom: 1px solid rgba(6, 59, 54, 0.1);
  }
}
</style>

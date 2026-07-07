<template>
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
</template>

<style scoped>
.product-section {
  position: relative;
  z-index: 2;
  width: min(1180px, calc(100% - 48px));
  margin: 0 auto;
  padding: 90px 0 100px;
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

.product-section h2 {
  margin: 16px 0 18px;
  color: #073b36;
  font-size: clamp(34px, 4vw, 50px);
  line-height: 1.18;
  letter-spacing: -0.055em;
}

.section-head p {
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

@media (max-width: 1000px) {
  .ability-grid {
    grid-template-columns: 1fr;
  }

  .ability-grid article {
    border-right: 0;
    border-bottom: 1px solid rgba(6, 59, 54, 0.1);
  }
}
</style>

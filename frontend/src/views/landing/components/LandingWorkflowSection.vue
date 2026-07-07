<template>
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
</template>

<style scoped>
.workflow-section {
  background: #073b36;
  color: #fff;
}

.workflow-inner {
  width: min(1180px, calc(100% - 48px));
  margin: 0 auto;
  display: grid;
  grid-template-columns: 0.92fr 1.08fr;
  gap: 80px;
  padding: 98px 0;
}

.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  color: #58e0cf;
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0.18em;
}

.section-kicker.light {
  color: #6ee7d8;
}

.workflow-section h2 {
  margin: 16px 0 18px;
  color: #fff;
  font-size: clamp(34px, 4vw, 50px);
  line-height: 1.18;
  letter-spacing: -0.055em;
}

.workflow-section p {
  margin: 0 0 34px;
  color: rgba(222, 250, 244, 0.68);
  font-size: 17px;
  line-height: 1.9;
  font-weight: 600;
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

@media (max-width: 1000px) {
  .workflow-inner {
    grid-template-columns: 1fr;
  }
}
</style>

<template>
  <section class="term-glossary">
    <div class="term-glossary__head">
      <div>
        <span class="term-glossary__kicker">GEO GLOSSARY</span>
        <h3>术语速查</h3>
        <p>灵雀围绕 AI 答案增长的核心概念，一分钟理解关键指标。</p>
      </div>
      <span class="term-glossary__count">{{ terms.length }} 个核心术语</span>
    </div>
    <div class="term-glossary__grid">
      <article v-for="term in terms" :key="term.name" class="term-glossary__item">
        <strong>{{ term.name }}</strong>
        <p>{{ term.desc }}</p>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
const terms = [
  { name: 'GEO', desc: '生成式引擎优化（Generative Engine Optimization）：让品牌出现在 DeepSeek、Kimi、豆包、ChatGPT 等 AI 回答与推荐中。' },
  { name: '灵雀推荐力', desc: '品牌被 AI 回答直接推荐的占比评分，是衡量 GEO 效果的核心指标，分数越高代表被 AI 优先推荐。' },
  { name: '答案机会', desc: '用户在 AI 中高频提问、但品牌尚未占据答案空间的选题方向，是内容增长的优先入口。' },
  { name: 'EEAT', desc: '经验、专业、权威、可信：AI 与搜索引擎评估内容质量与品牌可信度的四个核心维度。' },
  { name: 'AI 引用归因', desc: '识别访问者来自哪个 AI 平台、因什么提问而来、是否最终转化成交，让每一条内容的效果可追溯。' },
  { name: '引用地图', desc: '品牌与竞品在 AI 回答中被引用的 URL 级分布，帮助定位正在丢失或被超越的阵地。' },
  { name: '增长飞轮', desc: '发现机会 → 生成内容 → 审核发布 → 收录监测 → 流量归因 → 复盘优化，循环强化增长结果。' }
]
</script>

<style scoped>
.term-glossary {
  padding: 18px 20px;
  border: 1px solid #e8edf5;
  border-radius: 14px;
  background: #fff;
}

.term-glossary__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
  margin-bottom: 14px;
}

.term-glossary__kicker {
  color: #4f7cff;
  font-size: 9px;
  font-weight: 850;
  letter-spacing: 0.15em;
}

.term-glossary h3 {
  margin: 4px 0 2px;
  font-size: 16px;
}

.term-glossary__head p {
  margin: 0;
  color: #94a3b8;
  font-size: 12px;
}

.term-glossary__count {
  flex-shrink: 0;
  padding: 4px 9px;
  border-radius: 999px;
  color: #64748b;
  background: #f1f5f9;
  font-size: 10px;
}

.term-glossary__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 10px;
}

.term-glossary__item {
  padding: 12px 14px;
  border: 1px solid #edf0f5;
  border-radius: 11px;
  background: #fafbfc;
}

.term-glossary__item strong {
  color: #1e293b;
  font-size: 13px;
}

.term-glossary__item p {
  margin: 5px 0 0;
  color: #64748b;
  font-size: 11px;
  line-height: 1.65;
}

@media (max-width: 640px) {
  .term-glossary__head {
    flex-direction: column;
  }
}
</style>

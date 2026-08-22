<template>
  <section class="brand-eeat-entry" aria-label="E-E-A-T 证据库入口">
    <div class="brand-eeat-entry__head">
      <div>
        <span class="brand-eeat-entry__eyebrow">E-E-A-T 证据</span>
        <h2>补全经验、专业、权威与可信证据</h2>
        <p>
          E-E-A-T 是 AI 引擎判断品牌是否值得引用的重要依据。把资质、奖项、媒体报道与团队履历沉淀下来，
          让品牌内容在 AI 答案中更可信、更值得被推荐。
        </p>
      </div>
      <button class="brand-eeat-entry__cta" type="button" @click="$emit('open')">
        打开 E-E-A-T 证据库
      </button>
    </div>

    <div class="brand-eeat-entry__stats">
      <article>
        <small>评估任务</small>
        <strong>{{ eeatSummary.total }}</strong>
        <span>{{ eeatSummary.total ? '累计已完成的评估数' : '尚未创建评估任务' }}</span>
      </article>
      <article>
        <small>平均综合分</small>
        <strong>{{ eeatSummary.avgScore !== null ? eeatSummary.avgScore.toFixed(1) : '--' }}</strong>
        <span>满分 100，建议 ≥ 70</span>
      </article>
      <article>
        <small>改进建议</small>
        <strong>{{ eeatSummary.suggestions }}</strong>
        <span>{{ eeatSummary.suggestions ? '项待处理的优化建议' : '完成评估后生成建议' }}</span>
      </article>
      <article>
        <small>最高维度</small>
        <strong>{{ eeatSummary.topDimension || '--' }}</strong>
        <span>{{ eeatSummary.topDimension ? '当前最值得宣传的优势' : '运行评估后展示' }}</span>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
export interface BrandEeatSummary {
  total: number
  avgScore: number | null
  suggestions: number
  topDimension: string | null
}

withDefaults(defineProps<{ eeatSummary: BrandEeatSummary; loading?: boolean }>(), {
  loading: false
})

defineEmits<{ (event: 'open'): void }>()
</script>

<style scoped>
.brand-eeat-entry {
  border: 1px solid rgba(15, 76, 80, 0.12);
  border-radius: 22px;
  padding: 22px 26px;
  background:
    linear-gradient(135deg, rgba(31, 175, 151, 0.05), rgba(8, 118, 108, 0.02)),
    var(--lq-color-surface, #fff);
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.brand-eeat-entry__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.brand-eeat-entry__eyebrow {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(31, 175, 151, 0.12);
  color: #0e6c5e;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.brand-eeat-entry__head h2 {
  margin: 10px 0 6px;
  font-size: 18px;
  letter-spacing: -0.01em;
}

.brand-eeat-entry__head p {
  margin: 0;
  color: #5d736f;
  font-size: 13px;
  line-height: 1.65;
  max-width: 580px;
}

.brand-eeat-entry__cta {
  flex-shrink: 0;
  padding: 10px 16px;
  border: 1px solid #0e6c5e;
  border-radius: 10px;
  background: #0e6c5e;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.16s ease, background 0.16s ease;
}

.brand-eeat-entry__cta:hover {
  transform: translateY(-2px);
  background: #0a5a4d;
}

.brand-eeat-entry__stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.brand-eeat-entry__stats article {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border: 1px solid rgba(15, 76, 80, 0.08);
  border-radius: 14px;
  background: #f8fbfa;
}

.brand-eeat-entry__stats small {
  color: #5d736f;
  font-size: 11px;
}

.brand-eeat-entry__stats strong {
  color: #0c3a36;
  font-size: 22px;
  font-weight: 700;
}

.brand-eeat-entry__stats span {
  color: #6b7e7b;
  font-size: 11px;
  line-height: 1.45;
}

@media (max-width: 980px) {
  .brand-eeat-entry__head {
    flex-direction: column;
  }

  .brand-eeat-entry__stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

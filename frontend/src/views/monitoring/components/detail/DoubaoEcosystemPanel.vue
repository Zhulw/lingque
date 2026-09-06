<template>
  <section class="panel doubao-panel">
    <div class="panel-head">
      <div>
        <h3 class="lq-gradient-text">豆包 · 字节系生态占位专项</h3>
        <p>豆包是国内 GEO 第一大入口（EEAT 权重约 30%），且深度绑定抖音 / 头条 / 抖音百科生态。要让品牌在豆包答案中被首选，必须把品牌「种」进字节系内容矩阵。</p>
      </div>
      <div class="panel-actions">
        <span class="doubao-badge">EEAT 30%</span>
      </div>
    </div>

    <!-- 当前豆包站位（仅当本次监测豆包时展示真实数据） -->
    <div v-if="doubaoMetric" class="standing">
      <div class="standing-item">
        <small>豆包提及率</small>
        <strong>{{ fmt(doubaoMetric.mentionRate) }}<i>%</i></strong>
      </div>
      <div class="standing-item">
        <small>豆包推荐率</small>
        <strong>{{ fmt(doubaoMetric.recommendRate) }}<i>%</i></strong>
      </div>
      <div class="standing-item">
        <small>豆包首位率</small>
        <strong>{{ fmt(doubaoMetric.firstPlaceRate) }}<i>%</i></strong>
      </div>
      <p class="standing-note">基于本次 {{ doubaoMetric.answerCount }} 条豆包真实问答</p>
    </div>
    <div v-else class="standing-empty">
      本次报告未覆盖豆包——建议将「豆包」加入监测引擎，获取专属占位基线。
    </div>

    <!-- 引导式占位五步 -->
    <ol class="steps">
      <li v-for="(step, i) in steps" :key="i" class="step">
        <div class="step-index">{{ i + 1 }}</div>
        <div class="step-body">
          <h4 class="step-title">{{ step.title }}</h4>
          <p class="step-desc">{{ step.desc }}</p>
          <p class="step-why"><span>为什么</span>{{ step.why }}</p>
          <router-link class="btn btn-soft step-cta" :to="step.to">{{ step.cta }}</router-link>
        </div>
      </li>
    </ol>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { VisibilityRunReport } from '@/api/visibility'

interface DoubaoMetric {
  mentionRate: number
  recommendRate: number
  firstPlaceRate: number
  answerCount: number
}

interface PlaybookStep {
  title: string
  desc: string
  why: string
  to: string
  cta: string
}

const steps: PlaybookStep[] = [
  {
    title: '在抖音百科建 / 认领品牌实体',
    desc: '创建或认领品牌抖音百科词条，填充名称、官网、资质等权威属性，作为字节系知识图谱的「根节点」。',
    why: '豆包从抖音百科抽取实体与关系，实体缺失则几乎不可能被引用。',
    to: '/workspace/brand',
    cta: '前往品牌事实库',
  },
  {
    title: '铺设抖音 / 头条企业号并完善 E-E-A-T',
    desc: '开通官方企业号，补全认证、专家署名声明、行业资质，建立经验 / 专业 / 权威 / 可信四维凭证。',
    why: '豆包 EEAT 权重约 30%，无权威凭证的内容会被显著降权。',
    to: '/workspace/brand',
    cta: '完善 E-E-A-T 凭证',
  },
  {
    title: '发布结构化 GEO 内容到头条 / 西瓜',
    desc: '围绕核心意图词，发布带 JSON-LD Schema、FAQ、对比、评测的结构化长文到头条号与西瓜视频。',
    why: '结构化内容更易被豆包抽取为答案片段，长文在头条 / 西瓜权重更高。',
    to: '/workspace/articles',
    cta: '创作 GEO 结构化内容',
  },
  {
    title: '同步至 128+ 权威信源矩阵',
    desc: '将内容分发到权威媒体与自媒体矩阵，形成多节点信源，提升被豆包引用的整体概率。',
    why: '信源越权威、越分散，豆包引用时的置信度越高。',
    to: '/workspace/publish',
    cta: '管理信源矩阵',
  },
  {
    title: '发起豆包专项回测',
    desc: '完成占位动作后，对豆包发起专项巡检，验证推荐率与首位率是否提升。',
    why: '用真实问答回测量化占位效果，形成「占位—验证」闭环。',
    to: '/workspace/monitoring/runs',
    cta: '发起豆包巡检',
  },
]

const props = defineProps<{
  report?: VisibilityRunReport
}>()

const doubaoMetric = computed<DoubaoMetric | null>(() => {
  const rb = props.report?.modelBreakdown
  if (rb && rb.length) {
    const item = rb.find(
      (b) => (b.label || '').includes('豆包') || (b.dimension || '').toLowerCase() === 'doubao',
    )
    if (item) {
      const total = item.answerCount || 0
      return {
        mentionRate: item.mentionRate || 0,
        recommendRate: item.recommendRate || 0,
        firstPlaceRate: total ? ((item.firstPlaceCount || 0) / total) * 100 : 0,
        answerCount: total,
      }
    }
  }
  const resp = (props.report?.responses || []).filter((r) => r.provider === 'doubao')
  if (resp.length) {
    const total = resp.length
    const mentioned = resp.filter((r) => r.brandMentioned).length
    const recommended = resp.filter((r) => r.recommended).length
    const first = resp.filter((r) => r.brandFirstPosition != null).length
    return {
      mentionRate: (mentioned / total) * 100,
      recommendRate: (recommended / total) * 100,
      firstPlaceRate: (first / total) * 100,
      answerCount: total,
    }
  }
  return null
})

function fmt(n: number): string {
  return n.toFixed(1)
}
</script>

<style scoped>
.doubao-panel {
  background: linear-gradient(180deg, #fffdf9 0%, #fff 100%);
  border: 1px solid var(--lq-color-border, #ece3d4);
  border-radius: 16px;
  padding: 22px 24px;
  box-shadow: 0 1px 2px rgba(33, 24, 12, 0.04);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 18px;
}

.panel-head h3 {
  font-size: 20px;
  font-weight: 800;
  margin: 0 0 6px;
}

.panel-head p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--lq-color-muted, #6b6358);
  max-width: 720px;
}

.doubao-badge {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 800;
  padding: 4px 10px;
  border-radius: 999px;
  color: var(--lq-chart-cinnabar, #be123c);
  background: rgba(190, 18, 60, 0.08);
}

.standing {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 18px;
  padding: 14px 16px;
  border: 1px solid var(--lq-color-border, #ece3d4);
  border-radius: 12px;
  background: #fff;
  margin-bottom: 18px;
}

.standing-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.standing-item small {
  font-size: 12px;
  color: var(--lq-color-muted, #6b6358);
}

.standing-item strong {
  font-size: 24px;
  font-weight: 800;
  color: var(--lq-color-text, #221b12);
  line-height: 1.1;
}

.standing-item strong i {
  font-style: normal;
  font-size: 14px;
  margin-left: 1px;
  color: var(--lq-color-muted, #6b6358);
}

.standing-note {
  margin: 0 0 0 auto;
  font-size: 11px;
  color: var(--lq-color-muted, #6b6358);
}

.standing-empty {
  padding: 14px 16px;
  border: 1px dashed var(--lq-color-border, #ece3d4);
  border-radius: 12px;
  font-size: 13px;
  color: var(--lq-color-muted, #6b6358);
  margin-bottom: 18px;
  background: #faf9f6;
}

.steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.step {
  display: flex;
  gap: 14px;
  padding: 14px 16px;
  border: 1px solid var(--lq-color-border, #ece3d4);
  border-radius: 12px;
  background: #fff;
}

.step-index {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 800;
  color: #fff;
  background: var(--lq-gradient-primary, linear-gradient(135deg, #be123c, #c28e20));
}

.step-body {
  flex: 1;
  min-width: 0;
}

.step-title {
  font-size: 14px;
  font-weight: 700;
  margin: 0 0 4px;
  color: var(--lq-color-text, #221b12);
}

.step-desc {
  font-size: 12px;
  line-height: 1.6;
  margin: 0 0 6px;
  color: var(--lq-color-muted, #6b6358);
}

.step-why {
  font-size: 12px;
  line-height: 1.6;
  margin: 0 0 10px;
  color: var(--lq-chart-jade, #15a06b);
}

.step-why span {
  display: inline-block;
  font-size: 10px;
  font-weight: 800;
  padding: 1px 6px;
  border-radius: 999px;
  margin-right: 6px;
  color: var(--lq-chart-jade, #15a06b);
  background: rgba(21, 160, 107, 0.1);
}

.step-cta {
  display: inline-block;
  font-size: 12px;
}

@media (max-width: 640px) {
  .standing-note {
    margin-left: 0;
    width: 100%;
  }
}
</style>

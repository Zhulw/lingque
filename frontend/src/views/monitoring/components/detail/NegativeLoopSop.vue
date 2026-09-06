<template>
  <section class="panel neg-panel">
    <div class="panel-head">
      <div>
        <h3 class="lq-gradient-text">负面应答六步闭环 SOP</h3>
        <p>占位只是进攻，防守同样关键。当品牌在 AI 答案中出现负面提及或风险问法，需要一套可编排的处置闭环：发现 → 评估 → 诊断 → 产出 → 分发 → 验证，形成"进攻 + 防守"的完整 GEO 叙事。</p>
      </div>
      <div class="panel-actions">
        <span class="neg-badge">闭环 SOP</span>
      </div>
    </div>

    <!-- 数据驱动的待处置提示 -->
    <div class="risk-banner" :class="riskCount > 0 ? 'has-risk' : 'no-risk'">
      <template v-if="riskCount > 0">
        本次报告检出 <strong>{{ riskCount }}</strong> 条风险问题，建议立即走闭环处置。
      </template>
      <template v-else>
        本次未检出风险问题，保持监测即可；下方 SOP 可作为负面来袭时的标准应对流程。
      </template>
    </div>

    <!-- 进度追踪（本机持久化） -->
    <div class="progress">
      <div class="progress-track">
        <div class="progress-bar" :style="{ width: progressPct + '%' }"></div>
      </div>
      <span class="progress-text">已完成 {{ doneCount }} / {{ steps.length }} 步</span>
    </div>

    <!-- 六步闭环 -->
    <ol class="steps">
      <li
        v-for="(step, i) in steps"
        :key="i"
        class="step"
        :class="{ 'is-done': isDone(i) }"
      >
        <button class="step-check" type="button" :aria-pressed="isDone(i)" @click="toggle(i)">
          <span v-if="isDone(i)">✓</span>
          <span v-else>{{ i + 1 }}</span>
        </button>
        <div class="step-body">
          <h4 class="step-title">{{ step.title }}</h4>
          <p class="step-desc">{{ step.desc }}</p>
          <p class="step-why"><span>要点</span>{{ step.why }}</p>
          <router-link class="btn btn-soft step-cta" :to="step.to">{{ step.cta }}</router-link>
        </div>
      </li>
    </ol>

    <p class="neg-note">
      勾选状态仅保存在本机浏览器，用于跟踪你的处置进度；真实告警与风险数据存放在对应模块中。完成第 6 步验证后若负面率仍未达标，可回到第 4 步补充内容、再次分发与回测，形成持续闭环。
    </p>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { VisibilityRunReport } from '@/api/visibility'

interface SopStep {
  title: string
  desc: string
  why: string
  to: string
  cta: string
}

const STORAGE_KEY = 'lingque-negative-sop-v1'

const steps: SopStep[] = [
  {
    title: '监测发现负面',
    desc: '通过 7×24 告警与风险问题面板，捕获 AI 答案中的负面提及与风险问法，第一时间进入处置队列。',
    why: '负面在 AI 答案中的半衰期极长，越早发现越可控。',
    to: '/workspace/alert',
    cta: '查看告警中心',
  },
  {
    title: '评估影响面',
    desc: '结合品牌情绪分析（正 / 中 / 负占比）与竞品压力，判断负面严重度、出现引擎与扩散风险。',
    why: '先分级再处置，避免把资源平均撒在低风险噪点上。',
    to: '/workspace/monitoring/runs',
    cta: '打开情绪分析',
  },
  {
    title: '根因诊断',
    desc: '在风险问题面板逐条定位根因：是事实缺失、竞品抹黑，还是信息误导 / 过时旧闻？',
    why: '只有找准根因，后续内容才能精准对冲，而非泛泛辟谣。',
    to: '/workspace/monitoring/runs',
    cta: '排查风险问题',
  },
  {
    title: '产出反驳 / 补齐内容',
    desc: '围绕根因，在 GEO 结构化内容工坊产出带 JSON-LD Schema 的权威反驳 / 事实补齐文章与 FAQ。',
    why: '结构化事实内容是扭转负面引用的核心弹药。',
    to: '/workspace/articles',
    cta: '创作反驳内容',
  },
  {
    title: '分发占位',
    desc: '将反驳 / 补齐内容同步至 128+ 权威信源矩阵与字节系 / 微信生态，抢占正面信源位。',
    why: '正面信源越密，负面在答案中的露出空间越小。',
    to: '/workspace/publish',
    cta: '管理信源矩阵',
  },
  {
    title: '回测验证',
    desc: '对出现负面的引擎发起专项回测，验证负面率与首位负面是否下降，未达标则回到第 4 步迭代。',
    why: '用真实问答回测量化处置效果，闭环才算真正关闭。',
    to: '/workspace/monitoring/runs',
    cta: '发起回测验证',
  },
]

const props = defineProps<{
  report?: VisibilityRunReport
}>()

const riskCount = computed(() => props.report?.riskQuestions?.length || 0)

function loadDone(): Record<number, boolean> {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) return JSON.parse(raw) as Record<number, boolean>
  } catch {
    /* ignore corrupt storage */
  }
  return {}
}

const doneMap = ref<Record<number, boolean>>(loadDone())

function save() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(doneMap.value))
  } catch {
    /* ignore quota / privacy mode */
  }
}

function isDone(i: number): boolean {
  return !!doneMap.value[i]
}

function toggle(i: number) {
  doneMap.value = { ...doneMap.value, [i]: !isDone(i) }
  save()
}

const doneCount = computed(() => Object.values(doneMap.value).filter(Boolean).length)
const progressPct = computed(() => (steps.length ? (doneCount.value / steps.length) * 100 : 0))
</script>

<style scoped>
.neg-panel {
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
  margin-bottom: 16px;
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

.neg-badge {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 800;
  padding: 4px 10px;
  border-radius: 999px;
  color: var(--lq-chart-cinnabar, #be123c);
  background: rgba(190, 18, 60, 0.08);
}

.risk-banner {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 13px;
  line-height: 1.6;
  margin-bottom: 16px;
}

.risk-banner.has-risk {
  color: var(--lq-chart-cinnabar, #be123c);
  background: rgba(190, 18, 60, 0.06);
  border: 1px solid rgba(190, 18, 60, 0.18);
}

.risk-banner.has-risk strong {
  font-size: 16px;
  font-weight: 800;
  margin: 0 2px;
}

.risk-banner.no-risk {
  color: var(--lq-chart-jade, #15a06b);
  background: rgba(21, 160, 107, 0.06);
  border: 1px solid rgba(21, 160, 107, 0.18);
}

.progress {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.progress-track {
  flex: 1;
  height: 8px;
  border-radius: 999px;
  background: #eef1f6;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  border-radius: 999px;
  background: var(--lq-gradient-primary, linear-gradient(135deg, #be123c, #c28e20));
  transition: width 0.35s ease;
}

.progress-text {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 700;
  color: var(--lq-color-muted, #6b6358);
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

.step.is-done {
  border-color: rgba(21, 160, 107, 0.35);
  background: #f6fcf9;
}

.step-check {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border-radius: 999px;
  border: 1px solid var(--lq-color-border, #ece3d4);
  background: #fff;
  color: var(--lq-color-muted, #6b6358);
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
}

.step-check:hover {
  border-color: var(--lq-chart-jade, #15a06b);
  color: var(--lq-chart-jade, #15a06b);
}

.step.is-done .step-check {
  background: var(--lq-chart-jade, #15a06b);
  border-color: var(--lq-chart-jade, #15a06b);
  color: #fff;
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

.neg-note {
  margin: 16px 0 0;
  font-size: 11px;
  line-height: 1.6;
  color: var(--lq-color-muted, #6b6358);
  border-top: 1px dashed var(--lq-color-border, #ece3d4);
  padding-top: 12px;
}

@media (max-width: 640px) {
  .progress {
    flex-wrap: wrap;
  }
}
</style>

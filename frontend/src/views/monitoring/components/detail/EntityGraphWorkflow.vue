<template>
  <section class="panel entity-panel">
    <div class="panel-head">
      <div>
        <h3 class="lq-gradient-text">实体知识图谱占位工作流</h3>
        <p>大模型以「实体—关系」图谱理解世界。把品牌建成可被识别、可被关联的实体节点，是 GEO 占位的底层工程——实体缺失或属性稀薄，再多的内容也难被引用。</p>
      </div>
      <div class="panel-actions">
        <span class="entity-badge">实体占位</span>
      </div>
    </div>

    <!-- 进度追踪（本机持久化） -->
    <div class="progress">
      <div class="progress-track">
        <div class="progress-bar" :style="{ width: progressPct + '%' }"></div>
      </div>
      <span class="progress-text">已完成 {{ doneCount }} / {{ steps.length }} 步</span>
    </div>

    <!-- 引导式工作流 -->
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
          <p class="step-why"><span>为什么</span>{{ step.why }}</p>
          <router-link class="btn btn-soft step-cta" :to="step.to">{{ step.cta }}</router-link>
        </div>
      </li>
    </ol>

    <p class="entity-note">勾选状态仅保存在本机浏览器，用于跟踪你的占位进度；真正的实体数据存放在对应模块中。</p>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

interface WorkflowStep {
  title: string
  desc: string
  why: string
  to: string
  cta: string
}

const STORAGE_KEY = 'lingque-entity-workflow-v1'

const steps: WorkflowStep[] = [
  {
    title: '创建核心品牌实体',
    desc: '在品牌知识库中立品牌主实体，定义名称、类型（如企业 / 产品 / 人物）与一句话定义，作为图谱的「根节点」。',
    why: '实体是知识图谱的节点，缺失则无法被引擎关联与引用。',
    to: '/workspace/brand',
    cta: '前往品牌事实库',
  },
  {
    title: '填充权威属性',
    desc: '补全实体的 E-E-A-T 属性：官网、成立时间、资质认证、专家署名、代表作等，让属性表足够「厚」。',
    why: '属性越完整，引擎抽取实体时的置信度越高，越不易被竞品覆盖。',
    to: '/workspace/brand',
    cta: '完善 E-E-A-T 凭证',
  },
  {
    title: '建立实体关联',
    desc: '把品牌实体与产品、创始人、行业、竞品、上下游建立关系边（如「隶属于」「生产」「对标」），织成关系网。',
    why: '关系网越密，品牌越易被作为答案的上下文实体被召回。',
    to: '/workspace/brand',
    cta: '编辑实体关系',
  },
  {
    title: '生成结构化实体标记',
    desc: '导出 JSON-LD Schema.org（Organization / Product 等），注入官网与 GEO 内容，让爬虫与大模型直接读取实体关系。',
    why: '结构化标记是实体被机器稳定识别的「身份证」，显著降低抽取歧义。',
    to: '/workspace/articles',
    cta: '生成 Schema 标记',
  },
  {
    title: '占位验证与迭代',
    desc: '发起监测回测，验证品牌实体在豆包 / DeepSeek 等答案中的识别率与引用率，持续补全缺失属性。',
    why: '用真实问答回测闭环验证占位效果，驱动实体图谱持续增厚。',
    to: '/workspace/monitoring/runs',
    cta: '发起实体巡检',
  },
]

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
.entity-panel {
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

.entity-badge {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 800;
  padding: 4px 10px;
  border-radius: 999px;
  color: var(--lq-chart-violet, #6d5ae6);
  background: rgba(109, 90, 230, 0.1);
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

.entity-note {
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

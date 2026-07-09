<template>
  <section class="workspace-preview">
    <header class="preview-header">
      <div>
        <span>{{ stage.preview.title }}</span>
        <strong>{{ stage.preview.caption }}</strong>
      </div>

      <b>{{ stage.statusText }}</b>
    </header>

    <div class="preview-toolbar">
      <div class="toolbar-search">
        <i />
        <span>{{ toolbar.search }}</span>
      </div>

      <button type="button">{{ toolbar.action }}</button>
      <strong>{{ toolbar.status }}</strong>
    </div>

    <div class="preview-body">
      <template v-if="stage.preview.type === 'knowledge'">
        <div class="knowledge-preview">
          <article
            v-for="(item, index) in stage.preview.items"
            :key="item"
            class="knowledge-card"
          >
            <div class="knowledge-card__head">
              <i />
              <b>{{ getKnowledgeProgress(index) }}%</b>
            </div>

            <strong>{{ item }}</strong>
            <span>Synced</span>

            <div class="sync-bar">
              <i :style="{ width: `${getKnowledgeProgress(index)}%` }" />
            </div>
          </article>
        </div>
      </template>

      <template v-else-if="stage.preview.type === 'question'">
        <div class="diagnosis-preview">
          <section class="diagnosis-left">
            <div class="panel-title">
              <span>AI QUERY SCAN</span>
              <strong>高价值问题扫描</strong>
            </div>

            <div class="query-list">
              <article
                v-for="(item, index) in stage.preview.items"
                :key="item"
                :class="{ 'is-active': index === 0 }"
              >
                <span>Q{{ index + 1 }}</span>
                <strong>{{ item }}</strong>
                <b>{{ getQuestionScore(index) }}</b>
              </article>
            </div>
          </section>

          <section class="diagnosis-right">
            <div class="visibility-card">
              <div class="visibility-ring">
                <span>68%</span>
                <small>AI 提及率</small>
              </div>

              <div class="visibility-info">
                <span>Visibility Diagnosis</span>
                <strong>品牌可见度中等偏上</strong>
                <p>推荐场景覆盖不足，部分高价值问题被竞品内容占位。</p>
              </div>
            </div>

            <div class="signal-list">
              <div v-for="signal in diagnosisSignals" :key="signal.label">
                <span>{{ signal.label }}</span>
                <i>
                  <b :style="{ width: `${signal.value}%` }" />
                </i>
                <strong>{{ signal.value }}%</strong>
              </div>
            </div>

            <div class="gap-card">
              <span>Content Gap</span>
              <strong>建议补齐“服务边界 + 客户案例 + FAQ”内容</strong>
            </div>
          </section>
        </div>
      </template>

      <template v-else-if="stage.preview.type === 'content'">
        <div class="content-studio">
          <section class="studio-editor">
            <div class="panel-title">
              <span>CONTENT STUDIO</span>
              <strong>可信内容生成工作台</strong>
            </div>

            <div class="prompt-card">
              <span>用户问题</span>
              <strong>企业如何提升在 AI 回答中的品牌提及率？</strong>
            </div>

            <div class="draft-blocks">
              <article v-for="block in contentBlocks" :key="block.title">
                <div>
                  <span>{{ block.title }}</span>
                  <b>{{ block.status }}</b>
                </div>
                <p>{{ block.text }}</p>
              </article>
            </div>
          </section>

          <section class="studio-check">
            <div class="review-card">
              <span>REVIEW</span>
              <strong>人工审核待确认</strong>
              <p>系统已引用品牌知识库内容，建议运营人员确认事实边界和案例表述。</p>
            </div>

            <div class="source-card">
              <span>Linked Sources</span>

              <article v-for="source in contentSources" :key="source.name">
                <i />
                <strong>{{ source.name }}</strong>
                <b>{{ source.status }}</b>
              </article>
            </div>

            <div class="quality-card">
              <div>
                <span>事实一致性</span>
                <strong>96%</strong>
              </div>

              <div>
                <span>可引用结构</span>
                <strong>Ready</strong>
              </div>
            </div>
          </section>
        </div>
      </template>

      <template v-else-if="stage.preview.type === 'publish'">
        <div class="publish-preview">
          <div class="page-card">
            <span>Brand Knowledge Page</span>
            <strong>灵雀 GEO 服务知识页</strong>
            <i />
            <i />
            <i />

            <button type="button">Preview Page</button>
          </div>

          <div class="publish-list">
            <span v-for="item in stage.preview.items" :key="item">
              <i />
              {{ item }}
            </span>
          </div>
        </div>
      </template>

      <template v-else>
        <div class="replay-dashboard">
          <section class="replay-trend-card">
            <div class="replay-card-head">
              <div>
                <span>Visibility Trend</span>
                <strong>发布后 AI 可见度变化</strong>
              </div>

              <b>+42%</b>
            </div>

            <div class="replay-chart">
              <div class="replay-bars">
                <span style="--bar-height: 38%">
                  <i>发布前</i>
                </span>
                <span style="--bar-height: 50%">
                  <i>第 1 周</i>
                </span>
                <span style="--bar-height: 68%">
                  <i>第 2 周</i>
                </span>
                <span style="--bar-height: 86%">
                  <i>回测后</i>
                </span>
              </div>

              <svg viewBox="0 0 320 120" preserveAspectRatio="none" aria-hidden="true">
                <path d="M18 88 C78 82 106 72 148 58 S238 34 302 22" />
                <circle cx="18" cy="88" r="4" />
                <circle cx="148" cy="58" r="4" />
                <circle cx="302" cy="22" r="4" />
              </svg>
            </div>
          </section>

          <section class="replay-side-card">
            <div class="mention-ring">
              <span>68%</span>
              <small>AI 提及率</small>
            </div>

            <div class="replay-side-metrics">
              <article>
                <span>推荐顺位</span>
                <strong>#5 → #2</strong>
              </article>

              <article>
                <span>缺口问题</span>
                <strong>18 → 7</strong>
              </article>
            </div>
          </section>

          <section class="replay-insight replay-insight--mention">
            <span>提及增长</span>
            <strong>+26%</strong>

            <div class="mini-bars">
              <i style="--h: 38%" />
              <i style="--h: 54%" />
              <i style="--h: 72%" />
              <i style="--h: 90%" />
            </div>
          </section>

          <section class="replay-insight replay-insight--rank">
            <span>推荐位提升</span>
            <strong>TOP 2</strong>

            <div class="rank-ladder">
              <i />
              <i />
              <i class="is-active" />
            </div>
          </section>

          <section class="replay-insight replay-insight--gap">
            <span>内容缺口收敛</span>
            <strong>-11</strong>

            <div class="gap-dots">
              <i />
              <i />
              <i />
              <i />
              <i class="is-muted" />
              <i class="is-muted" />
            </div>
          </section>
        </div>
      </template>
    </div>

    <footer
      v-if="showFooterMetrics"
      class="preview-metrics"
    >
      <div v-for="metric in stage.preview.metrics" :key="metric.label">
        <span>{{ metric.label }}</span>
        <strong>{{ metric.value }}</strong>
      </div>
    </footer>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { WorkflowPreviewType, WorkflowStage } from '../../data/workflowSteps'

const props = defineProps<{
  stage: WorkflowStage
}>()

const toolbarMap: Record<
  WorkflowPreviewType,
  {
    search: string
    action: string
    status: string
  }
> = {
  knowledge: {
    search: 'Search brand facts...',
    action: 'Auto Sync',
    status: 'Ready',
  },
  question: {
    search: 'Search AI questions...',
    action: 'Run Scan',
    status: 'Mining',
  },
  content: {
    search: 'Search content drafts...',
    action: 'Generate',
    status: 'Review',
  },
  publish: {
    search: 'Search knowledge pages...',
    action: 'Publish',
    status: 'Live',
  },
  replay: {
    search: 'Search replay reports...',
    action: 'Run Replay',
    status: 'Tracking',
  },
}

const toolbar = computed(() => {
  return toolbarMap[props.stage.preview.type]
})

const showFooterMetrics = computed(() => {
  return !['content', 'replay'].includes(props.stage.preview.type)
})

const knowledgeProgress = [100, 96, 92, 100]
const questionScores = [96, 89, 82, 75]

const diagnosisSignals = [
  { label: '推荐倾向', value: 76 },
  { label: '竞品压制', value: 48 },
  { label: '内容缺口', value: 62 },
]

const contentBlocks = [
  {
    title: 'FAQ 结构',
    status: 'Generated',
    text: '围绕用户问题拆解回答层级，形成适合 AI 引用的问答结构。',
  },
  {
    title: '可引用段落',
    status: 'Source linked',
    text: '引用企业介绍、产品能力与案例资质，减少空泛营销表达。',
  },
  {
    title: '审核建议',
    status: 'Pending',
    text: '建议补充服务边界、适用行业和客户案例，提高内容可信度。',
  },
]

const contentSources = [
  { name: '品牌知识库', status: 'Synced' },
  { name: '产品服务资料', status: 'Linked' },
  { name: '案例资质', status: 'Checked' },
]

const getKnowledgeProgress = (index: number) => {
  return knowledgeProgress[index] ?? 96
}

const getQuestionScore = (index: number) => {
  return questionScores[index] ?? 80
}
</script>

<style scoped>
.workspace-preview {
  min-height: 320px;
  padding: 20px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 24px;
  background:
    radial-gradient(circle at 82% 18%, rgba(216, 168, 67, 0.07), transparent 32%),
    linear-gradient(145deg, rgba(248, 251, 248, 0.9), rgba(241, 246, 243, 0.74));
  box-shadow:
    0 12px 28px rgba(31, 78, 67, 0.05),
    inset 0 1px 0 rgba(255, 255, 255, 0.72);
}

.preview-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.preview-header span {
  display: block;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.preview-header strong {
  display: block;
  margin-top: 6px;
  color: #10211d;
  font-size: 18px;
  font-weight: 950;
}

.preview-header b {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 10px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.5);
  color: #0f766e;
  font-size: 11px;
  font-weight: 900;
  white-space: nowrap;
}

.preview-toolbar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  gap: 8px;
  align-items: center;
  margin-top: 14px;
  padding: 8px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 16px;
  background: rgba(247, 250, 248, 0.78);
}

.toolbar-search {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  height: 30px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.78);
  color: #7a8c86;
  font-size: 11px;
  font-weight: 800;
}

.toolbar-search i {
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: #14b8a6;
  box-shadow: 0 0 12px rgba(20, 184, 166, 0.36);
}

.preview-toolbar button {
  height: 30px;
  padding: 0 11px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.56);
  color: #0f766e;
  font-size: 11px;
  font-weight: 900;
  cursor: default;
}

.preview-toolbar > strong {
  display: inline-flex;
  align-items: center;
  height: 30px;
  padding: 0 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.78);
  color: #30433e;
  font-size: 11px;
  font-weight: 900;
}

.preview-body {
  margin-top: 14px;
  min-height: 150px;
}

.knowledge-preview {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.knowledge-card {
  min-height: 86px;
  padding: 14px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 20px;
  background: rgba(247, 250, 248, 0.76);
  box-shadow: 0 8px 18px rgba(31, 78, 67, 0.04);
}

.knowledge-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.knowledge-card__head i {
  width: 12px;
  height: 12px;
  border-radius: 999px;
  background: #14b8a6;
  box-shadow: 0 0 16px rgba(20, 184, 166, 0.38);
}

.knowledge-card__head b {
  color: #0f766e;
  font-size: 11px;
  font-weight: 950;
}

.knowledge-card strong {
  display: block;
  margin-top: 0;
  color: #10211d;
  font-size: 14px;
  font-weight: 950;
}

.knowledge-card span {
  display: block;
  margin-top: 6px;
  color: #0f8b7b;
  font-size: 11px;
  font-weight: 850;
}

.sync-bar {
  height: 6px;
  margin-top: 10px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.08);
  overflow: hidden;
}

.sync-bar i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #14b8a6, rgba(94, 234, 212, 0.58));
  transition: width 0.28s ease;
}

.diagnosis-preview {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(240px, 0.95fr);
  gap: 12px;
}

.diagnosis-left,
.diagnosis-right,
.content-studio section,
.page-card,
.publish-list,
.replay-chart,
.preview-metrics div {
  border: 1px solid rgba(15, 118, 110, 0.1);
  background: rgba(247, 250, 248, 0.76);
  box-shadow: 0 8px 18px rgba(31, 78, 67, 0.04);
}

.diagnosis-left,
.diagnosis-right {
  min-height: 186px;
  padding: 14px;
  border-radius: 22px;
}

.panel-title span,
.prompt-card span,
.review-card span,
.source-card > span {
  display: block;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.panel-title strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 15px;
  font-weight: 950;
}

.query-list {
  display: grid;
  gap: 8px;
  margin-top: 0;
}

.query-list article {
  display: grid;
  grid-template-columns: 30px minmax(0, 1fr) 34px;
  align-items: center;
  gap: 8px;
  min-height: 36px;
  padding: 0 9px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.58);
}

.query-list article.is-active {
  border-color: rgba(15, 118, 110, 0.18);
  background: rgba(204, 251, 241, 0.42);
}

.query-list article span {
  color: #c58b23;
  font-size: 10px;
  font-weight: 950;
}

.query-list article strong {
  min-width: 0;
  overflow: hidden;
  color: #30433e;
  font-size: 11px;
  line-height: 1.35;
  font-weight: 850;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.query-list article b {
  color: #0f766e;
  font-size: 13px;
  font-weight: 950;
  text-align: right;
}

.visibility-card {
  display: grid;
  grid-template-columns: 78px minmax(0, 1fr);
  gap: 12px;
  align-items: center;
}

.visibility-ring {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 76px;
  height: 76px;
  border-radius: 999px;
  background:
    radial-gradient(circle at center, rgba(255, 255, 255, 0.92) 0 54%, transparent 55%),
    conic-gradient(#14b8a6 0 245deg, rgba(15, 118, 110, 0.1) 245deg 360deg);
  box-shadow: 0 10px 22px rgba(31, 78, 67, 0.06);
}

.visibility-ring span {
  color: #0f766e;
  font-size: 19px;
  line-height: 1;
  font-weight: 950;
}

.visibility-ring small {
  margin-top: 5px;
  color: #7a8c86;
  font-size: 9px;
  font-weight: 850;
}

.visibility-info span {
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.1em;
}

.visibility-info strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 13px;
  font-weight: 950;
}

.visibility-info p {
  margin: 5px 0 0;
  color: #62736d;
  font-size: 11px;
  line-height: 1.5;
  font-weight: 700;
}

.signal-list {
  display: grid;
  gap: 8px;
  margin-top: 13px;
}

.signal-list div {
  display: grid;
  grid-template-columns: 58px minmax(0, 1fr) 36px;
  align-items: center;
  gap: 8px;
}

.signal-list span {
  color: #7a8c86;
  font-size: 10px;
  font-weight: 900;
  white-space: nowrap;
}

.signal-list i {
  display: block;
  height: 8px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.08);
  overflow: hidden;
}

.signal-list i b {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #14b8a6, rgba(94, 234, 212, 0.62));
}

.signal-list strong {
  color: #0f766e;
  font-size: 10px;
  font-weight: 950;
  text-align: right;
}

.gap-card {
  margin-top: 0;
  padding: 9px 10px;
  border: 1px solid rgba(197, 139, 35, 0.14);
  border-radius: 16px;
  background: rgba(255, 250, 235, 0.62);
}

.gap-card span {
  display: block;
  color: #a76d16;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.gap-card strong {
  display: block;
  margin-top: 5px;
  color: #5c4a24;
  font-size: 12px;
  line-height: 1.45;
  font-weight: 900;
}

.content-studio {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(230px, 0.9fr);
  gap: 12px;
}

.content-studio section {
  min-height: 186px;
  padding: 14px;
  border-radius: 22px;
}

.prompt-card {
  margin-top: 0;
  padding: 10px 11px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.58);
}

.prompt-card strong {
  display: block;
  margin-top: 6px;
  color: #10211d;
  font-size: 13px;
  line-height: 1.45;
  font-weight: 950;
}

.draft-blocks {
  display: grid;
  gap: 8px;
  margin-top: 10px;
}

.draft-blocks article {
  padding: 9px 10px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.58);
}

.draft-blocks article div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.draft-blocks article span {
  color: #0f766e;
  font-size: 11px;
  font-weight: 950;
}

.draft-blocks article b {
  color: #7a8c86;
  font-size: 10px;
  font-weight: 850;
  white-space: nowrap;
}

.draft-blocks article p {
  margin: 5px 0 0;
  color: #62736d;
  font-size: 11px;
  line-height: 1.45;
  font-weight: 700;
}

.review-card {
  padding-bottom: 11px;
  border-bottom: 1px solid rgba(15, 118, 110, 0.08);
}

.review-card strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 15px;
  font-weight: 950;
}

.review-card p {
  margin: 6px 0 0;
  color: #62736d;
  font-size: 11px;
  line-height: 1.5;
  font-weight: 700;
}

.source-card {
  display: grid;
  gap: 8px;
  margin-top: 11px;
}

.source-card article {
  display: grid;
  grid-template-columns: 9px minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  min-height: 28px;
  padding: 0 9px;
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.36);
}

.source-card article i {
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: #14b8a6;
}

.source-card article strong {
  min-width: 0;
  overflow: hidden;
  color: #42645d;
  font-size: 11px;
  font-weight: 850;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-card article b {
  color: #0f766e;
  font-size: 10px;
  font-weight: 900;
}

.quality-card {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin-top: 11px;
}

.quality-card div {
  padding: 9px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.58);
}

.quality-card span {
  display: block;
  color: #7a8c86;
  font-size: 10px;
  font-weight: 850;
}

.quality-card strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 14px;
  font-weight: 950;
}

.publish-preview {
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 14px;
}

.page-card,
.publish-list {
  min-height: 150px;
  padding: 16px;
  border-radius: 22px;
}

.page-card span {
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.12em;
}

.page-card strong {
  display: block;
  margin: 14px 0;
  color: #10211d;
  font-size: 18px;
  line-height: 1.35;
  font-weight: 950;
}

.page-card i {
  display: block;
  height: 7px;
  margin-top: 9px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.14);
}

.page-card i:nth-child(4) {
  width: 72%;
}

.page-card i:nth-child(5) {
  width: 54%;
}

.page-card button {
  height: 28px;
  margin-top: 14px;
  padding: 0 10px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.5);
  color: #0f766e;
  font-size: 11px;
  font-weight: 900;
}

.publish-list {
  display: grid;
  gap: 9px;
}

.publish-list span {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 30px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.42);
  color: #42645d;
  font-size: 11px;
  font-weight: 850;
}

.publish-list span i {
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: #14b8a6;
}

.replay-chart {
  position: relative;
  height: 150px;
  padding: 16px 16px 22px;
  border-radius: 22px;
  background:
    linear-gradient(rgba(15, 118, 110, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.04) 1px, transparent 1px),
    rgba(247, 250, 248, 0.76);
  background-size: 28px 28px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  align-items: end;
  gap: 18px;
}

.replay-chart > span {
  display: block;
  height: var(--bar-height);
  min-height: 38px;
  border-radius: 999px 999px 10px 10px;
  background: linear-gradient(180deg, #14b8a6, rgba(20, 184, 166, 0.16));
}

.replay-chart svg {
  position: absolute;
  left: 18px;
  right: 18px;
  top: 22px;
  width: calc(100% - 36px);
  height: 118px;
}

.replay-chart path {
  fill: none;
  stroke: #0f766e;
  stroke-width: 5;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.replay-chart circle {
  fill: #ffffff;
  stroke: #0f766e;
  stroke-width: 3;
}

.replay-chart b {
  position: absolute;
  right: 18px;
  top: 18px;
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 10px;
  border: 1px solid rgba(15, 118, 110, 0.12);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.9);
  color: #0f766e;
  font-size: 13px;
  font-weight: 950;
}

.preview-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 14px;
}

.preview-metrics div {
  min-height: 54px;
  padding: 10px;
  border-radius: 16px;
}

.preview-metrics span {
  display: block;
  color: #7a8c86;
  font-size: 10px;
  font-weight: 850;
}

.preview-metrics strong {
  display: block;
  margin-top: 7px;
  color: #10211d;
  font-size: 16px;
  font-weight: 950;
}


/* 05 AI 回测：紧凑数据看板 */
.replay-dashboard {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(118px, 0.72fr) minmax(118px, 0.72fr);
  grid-template-areas:
    "trend side side"
    "mention rank gap";
  gap: 10px;
}

.replay-trend-card,
.replay-side-card,
.replay-insight {
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 20px;
  background: rgba(247, 250, 248, 0.76);
  box-shadow: 0 8px 18px rgba(31, 78, 67, 0.04);
}

.replay-trend-card {
  grid-area: trend;
  min-height: 166px;
  padding: 12px 13px 11px;
}

.replay-side-card {
  grid-area: side;
  min-height: 166px;
  padding: 12px;
  display: grid;
  grid-template-columns: 92px minmax(0, 1fr);
  align-items: center;
  gap: 12px;
}

.replay-insight--mention {
  grid-area: mention;
}

.replay-insight--rank {
  grid-area: rank;
}

.replay-insight--gap {
  grid-area: gap;
}

.replay-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.replay-card-head span,
.replay-insight span {
  display: block;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.replay-card-head strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 15px;
  font-weight: 950;
}

.replay-card-head b {
  display: inline-flex;
  align-items: center;
  height: 22px;
  padding: 0 10px;
  border: 1px solid rgba(15, 118, 110, 0.12);
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.5);
  color: #0f766e;
  font-size: 12px;
  font-weight: 950;
}

.replay-chart {
  position: relative;
  height: 108px;
  margin-top: 9px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 18px;
  background:
    linear-gradient(rgba(15, 118, 110, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.035) 1px, transparent 1px),
    rgba(255, 255, 255, 0.48);
  background-size: 26px 26px;
  overflow: hidden;
  display: block;
  padding: 0;
}

.replay-bars {
  position: absolute;
  inset: 14px 18px 22px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  align-items: end;
  gap: 16px;
}

.replay-bars span {
  position: relative;
  display: block;
  height: var(--bar-height);
  min-height: 32px;
  border-radius: 999px 999px 8px 8px;
  background: linear-gradient(180deg, rgba(20, 184, 166, 0.82), rgba(94, 234, 212, 0.18));
}

.replay-bars span i {
  position: absolute;
  left: 50%;
  bottom: -18px;
  width: max-content;
  color: #7a8c86;
  font-size: 9px;
  font-style: normal;
  font-weight: 850;
  transform: translateX(-50%);
}

.replay-chart svg {
  position: absolute;
  left: 18px;
  right: 18px;
  top: 16px;
  width: calc(100% - 36px);
  height: 80px;
}

.replay-chart path {
  fill: none;
  stroke: #0f766e;
  stroke-width: 5;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.replay-chart circle {
  fill: #ffffff;
  stroke: #0f766e;
  stroke-width: 3;
}

.mention-ring {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 92px;
  height: 92px;
  margin: 0 auto;
  border-radius: 999px;
  background:
    radial-gradient(circle at center, rgba(255, 255, 255, 0.94) 0 55%, transparent 56%),
    conic-gradient(#14b8a6 0 245deg, rgba(15, 118, 110, 0.1) 245deg 360deg);
  box-shadow: 0 10px 22px rgba(31, 78, 67, 0.06);
}

.mention-ring span {
  color: #0f766e;
  font-size: 22px;
  line-height: 1;
  font-weight: 950;
}

.mention-ring small {
  margin-top: 5px;
  color: #7a8c86;
  font-size: 10px;
  font-weight: 850;
}

.replay-side-metrics {
  display: grid;
  gap: 8px;
  margin-top: 0;
}

.replay-side-metrics article {
  padding: 8px 9px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.58);
}

.replay-side-metrics span {
  display: block;
  color: #7a8c86;
  font-size: 10px;
  font-weight: 850;
}

.replay-side-metrics strong {
  display: block;
  margin-top: 4px;
  color: #10211d;
  font-size: 14px;
  font-weight: 950;
}

.replay-insight {
  min-height: 64px;
  padding: 10px 11px;
}

.replay-insight strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 18px;
  font-weight: 950;
}

.mini-bars {
  display: flex;
  align-items: end;
  gap: 5px;
  height: 22px;
  margin-top: 7px;
}

.mini-bars i {
  width: 13px;
  height: var(--h);
  min-height: 8px;
  border-radius: 999px 999px 5px 5px;
  background: linear-gradient(180deg, #14b8a6, rgba(94, 234, 212, 0.24));
}

.rank-ladder {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
}

.rank-ladder i {
  display: block;
  width: 32px;
  height: 8px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.1);
}

.rank-ladder i.is-active {
  background: #14b8a6;
  box-shadow: 0 0 14px rgba(20, 184, 166, 0.32);
}

.gap-dots {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.gap-dots i {
  width: 9px;
  height: 9px;
  border-radius: 999px;
  background: #14b8a6;
}

.gap-dots i.is-muted {
  background: rgba(15, 118, 110, 0.16);
}

.knowledge-card,
.diagnosis-left,
.diagnosis-right,
.content-studio section,
.page-card,
.publish-list,
.preview-metrics div,
.replay-trend-card,
.replay-side-card,
.replay-insight {
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    background 0.2s ease;
}

.knowledge-card:hover,
.diagnosis-left:hover,
.diagnosis-right:hover,
.content-studio section:hover,
.page-card:hover,
.publish-list:hover,
.preview-metrics div:hover,
.replay-trend-card:hover,
.replay-side-card:hover,
.replay-insight:hover {
  transform: translateY(-2px);
  border-color: rgba(15, 118, 110, 0.18);
  background: rgba(250, 252, 250, 0.86);
  box-shadow: 0 12px 26px rgba(31, 78, 67, 0.07);
}

@media (max-width: 720px) {
  .preview-toolbar,
  .knowledge-preview,
  .diagnosis-preview,
  .content-studio,
  .publish-preview,
  .preview-metrics,
  .replay-dashboard {
    grid-template-columns: 1fr;
  }

  .replay-dashboard {
    grid-template-areas:
      "trend"
      "side"
      "mention"
      "rank"
      "gap";
  }

  .replay-side-card {
    grid-template-columns: 1fr;
  }

  .preview-header {
    display: grid;
  }

  .visibility-card {
    grid-template-columns: 1fr;
  }
}
</style>
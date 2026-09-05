<template>
  <aside class="stage-detail">
    <div class="detail-top">
      <div class="detail-index">
        <span>{{ stage.id }}</span>
        <strong>{{ stage.shortTitle }}</strong>
      </div>

      <b class="detail-badge">{{ stage.statusText }}</b>
    </div>

    <h3>{{ stage.title }}</h3>
    <p>{{ stage.description }}</p>

    <div class="detail-progress">
      <div class="progress-head">
        <span>Stage Progress</span>
        <strong>{{ progress }}%</strong>
      </div>
      <div class="progress-track">
        <i :style="{ width: `${progress}%` }" />
      </div>
    </div>

    <div class="detail-actions">
      <span>KEY ACTIONS</span>

      <ul>
        <li v-for="action in stage.actions" :key="action">
          <i>✓</i>
          <strong>{{ action }}</strong>
        </li>
      </ul>
    </div>

    <div class="detail-note">
      <span>System Note</span>
      <p>{{ systemNote }}</p>
    </div>

    <div class="detail-tags">
      <span v-for="tag in stage.tags" :key="tag">{{ tag }}</span>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { WorkflowStage } from '../../data/workflowSteps'

const props = defineProps<{
  stage: WorkflowStage
}>()

const progressMap: Record<string, number> = {
  '01': 100,
  '02': 76,
  '03': 64,
  '04': 88,
  '05': 68,
}

const systemNotes: Record<string, string> = {
  '01': '品牌知识库已完成结构化同步，可进入 AI 可见度诊断。',
  '02': '高价值问题已被识别，可进入内容生成与缺口补齐。',
  '03': '内容草稿正在生成，建议完成审核后再进入发布阶段。',
  '04': '知识页面已发布，内容资产开始进入可回测状态。',
  '05': '回测结果将反向驱动下一轮问题挖掘与内容优化。',
}

const progress = computed(() => {
  return progressMap[props.stage.id] ?? 72
})

const systemNote = computed(() => {
  return systemNotes[props.stage.id] ?? '当前阶段已进入 GEO 增长闭环。'
})
</script>

<style scoped>
.stage-detail {
  min-height: 320px;
  padding: 20px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 24px;
  background:
    radial-gradient(circle at 8% 0%, rgba(94, 234, 212, 0.08), transparent 34%),
    linear-gradient(145deg, rgba(248, 251, 248, 0.9), rgba(241, 246, 243, 0.76));
  box-shadow:
    0 12px 28px rgba(31, 78, 67, 0.05),
    inset 0 1px 0 rgba(255, 255, 255, 0.72);
}

.detail-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.detail-index {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.detail-index span {
  color: #c58b23;
  font-size: 13px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.detail-index strong {
  display: inline-flex;
  align-items: center;
  height: 23px;
  padding: 0 9px;
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.42);
  color: #be123c;
  font-size: 11px;
  font-weight: 900;
}

.detail-badge {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 10px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 999px;
  background: rgba(204, 251, 241, 0.5);
  color: #be123c;
  font-size: 11px;
  font-weight: 900;
  white-space: nowrap;
}

.stage-detail h3 {
  margin: 18px 0 9px;
  color: #10211d;
  font-size: 22px;
  line-height: 1.22;
  letter-spacing: -0.035em;
}

.stage-detail > p {
  margin: 0;
  color: #62736d;
  font-size: 13px;
  line-height: 1.68;
  font-weight: 700;
}

.detail-progress {
  margin-top: 18px;
  padding: 11px 12px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 16px;
  background: rgba(247, 250, 248, 0.78);
}

.progress-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.progress-head span {
  color: #7a8c86;
  font-size: 10px;
  font-weight: 900;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.progress-head strong {
  color: #be123c;
  font-size: 12px;
  font-weight: 950;
}

.progress-track {
  height: 7px;
  border-radius: 999px;
  background: rgba(15, 118, 110, 0.08);
  overflow: hidden;
}

.progress-track i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #c28e20, rgba(94, 234, 212, 0.64));
}

.detail-actions {
  margin-top: 16px;
}

.detail-actions > span {
  display: block;
  margin-bottom: 10px;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.detail-actions ul {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.detail-actions li {
  display: flex;
  align-items: center;
  gap: 9px;
  min-height: 30px;
  padding: 0 11px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 999px;
  background: rgba(247, 250, 248, 0.78);
}

.detail-actions li i {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 17px;
  height: 17px;
  border-radius: 999px;
  background: rgba(20, 184, 166, 0.12);
  color: #be123c;
  font-size: 11px;
  font-style: normal;
  font-weight: 950;
}

.detail-actions li strong {
  color: #30433e;
  font-size: 12px;
  font-weight: 850;
}

.detail-note {
  margin-top: 16px;
  padding: 12px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 18px;
  background:
    radial-gradient(circle at 0% 0%, rgba(94, 234, 212, 0.08), transparent 44%),
    rgba(239, 248, 244, 0.72);
}

.detail-note span {
  display: block;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.14em;
}

.detail-note p {
  margin: 7px 0 0;
  color: #50625c;
  font-size: 12px;
  line-height: 1.55;
  font-weight: 700;
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 16px;
}

.detail-tags span {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 9px;
  border: 1px solid rgba(15, 118, 110, 0.1);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.58);
  color: #42645d;
  font-size: 10px;
  font-weight: 850;
}
</style>
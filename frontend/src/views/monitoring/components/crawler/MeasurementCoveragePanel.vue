<template>
  <section class="coverage-panel">
    <div class="coverage-head">
      <div>
        <span>MEASUREMENT LOOP</span>
        <h3>效果检测闭环</h3>
        <p>区分“AI 是否收录、发布后是否提升、异常是否告警、内容是否健康”，避免用单一分数判断效果。</p>
      </div>
      <strong>{{ completedCount ? `${avgCoverage}%` : '待建立基线' }}</strong>
    </div>

    <div class="coverage-steps">
      <RouterLink to="/workspace/crawler" class="active">
        <small>01 · 收录</small><b>AI 回答覆盖</b><span>{{ completedCount }} 个已完成任务</span>
      </RouterLink>
      <RouterLink to="/workspace/records">
        <small>02 · 增量</small><b>发布后内容回测</b><span>对比提及、准确与引用变化</span>
      </RouterLink>
      <RouterLink to="/workspace/alert">
        <small>03 · 异常</small><b>实时预警</b><span>识别可见度下降与竞品替代</span>
      </RouterLink>
      <RouterLink to="/workspace/content-health">
        <small>04 · 归因</small><b>内容健康审计</b><span>定位结构、权威与时效问题</span>
      </RouterLink>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { CrawlerTask } from '@/api/crawler'

const props = defineProps<{ tasks: CrawlerTask[]; avgCoverage: string }>()
const completedCount = computed(() => props.tasks.filter((task) => task.status === 'COMPLETED').length)
</script>

<style scoped>
.coverage-panel { margin: 18px 0; padding: 20px 22px; border: 1px solid #ccfbf1; border-radius: 18px; background: linear-gradient(135deg, #f0fdfa, #f8fafc); }
.coverage-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.coverage-head span { color: #0f766e; font-size: 11px; font-weight: 800; letter-spacing: .12em; }
.coverage-head h3 { margin: 5px 0; color: #0f172a; }
.coverage-head p { margin: 0; color: #64748b; font-size: 13px; }
.coverage-head > strong { color: #0f766e; font-size: 22px; white-space: nowrap; }
.coverage-steps { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-top: 18px; }
.coverage-steps a { display: flex; flex-direction: column; gap: 5px; padding: 15px; border: 1px solid #e2e8f0; border-radius: 13px; background: #fff; color: inherit; text-decoration: none; transition: transform .2s, border-color .2s; }
.coverage-steps a:hover { transform: translateY(-2px); border-color: #5eead4; }
.coverage-steps a.active { border-color: #5eead4; background: #f0fdfa; }
.coverage-steps small { color: #0f766e; font-weight: 700; }
.coverage-steps b { color: #0f172a; }
.coverage-steps span { color: #64748b; font-size: 11px; line-height: 1.45; }
@media (max-width: 900px) { .coverage-steps { grid-template-columns: 1fr 1fr; } }
@media (max-width: 560px) { .coverage-head { flex-direction: column; } .coverage-steps { grid-template-columns: 1fr; } }
</style>

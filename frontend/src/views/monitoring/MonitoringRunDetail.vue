<template>
  <div>
    <div class="page-head">
      <div>
        <span>RUN REPORT</span>
        <h1>{{ report?.overview.name || '检测报告' }}</h1>
        <p>{{ report?.overview.brandName || '-' }} · {{ report?.overview.industry || '-' }}</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="router.push('/workspace/monitoring/runs')">返回列表</button>
        <button class="btn btn-dark" type="button" @click="loadReport">刷新报告</button>
      </div>
    </div>

    <div v-if="report" class="metric-grid">
      <article class="metric">
        <small>可见度总分</small>
        <strong>{{ scoreText(report.overview.visibilityScore) }}</strong>
      </article>
      <article class="metric">
        <small>品牌提及率</small>
        <strong>{{ formatRate(report.overview.brandMentionRate) }}%</strong>
      </article>
      <article class="metric">
        <small>推荐率</small>
        <strong>{{ formatRate(report.overview.recommendRate) }}%</strong>
      </article>
      <article class="metric">
        <small>任务进度</small>
        <strong>{{ report.overview.completedJobs }}/{{ report.overview.totalJobs }}</strong>
      </article>
    </div>

    <section v-if="report" class="dashboard-grid">
      <div class="panel">
        <div class="panel-head">
          <div>
            <h3>AI 回答明细</h3>
            <p>每个模型对每个问题的原始回答与可见度分析。</p>
          </div>
        </div>

        <div class="response-list">
          <article v-for="item in report.responses" :key="item.id" class="response-card">
            <header>
              <div>
                <b>{{ providerName(item.provider) }}</b>
                <small>{{ item.model }}</small>
              </div>
              <span class="badge" :class="item.brandMentioned ? 'success' : 'danger'">
                {{ item.brandMentioned ? '已提及品牌' : '未提及品牌' }}
              </span>
            </header>
            <h4>{{ item.question }}</h4>
            <p class="summary">{{ item.summary || '-' }}</p>
            <div class="response-meta">
              <span>推荐：{{ item.recommended ? '是' : '否' }}</span>
              <span>提及次数：{{ item.mentionCount || 0 }}</span>
              <span>顺位：{{ item.rankPosition || '-' }}</span>
              <span>分数：{{ scoreText(item.visibilityScore) }}</span>
              <span>耗时：{{ item.durationMs || 0 }}ms</span>
            </div>
            <details>
              <summary>查看原始回答</summary>
              <pre>{{ item.answer }}</pre>
            </details>
          </article>
        </div>
      </div>

      <aside class="side-stack">
        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>风险问题</h3>
              <p>需要优先优化的问题场景。</p>
            </div>
          </div>
          <div class="todo-list">
            <div v-for="risk in report.riskQuestions" :key="risk.responseId">
              <span class="warn">!</span>
              <p>
                <b>{{ risk.question }}</b>
                <small>{{ risk.reason }}</small>
              </p>
            </div>
            <div v-if="report.riskQuestions.length === 0">
              <span class="soft-icon">✓</span>
              <p><b>暂无高风险问题</b><small>当前报告未发现明显风险。</small></p>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>优化建议</h3>
              <p>基于本次检测结果自动生成。</p>
            </div>
          </div>
          <div class="recommend-list">
            <article v-for="item in report.recommendations" :key="item.type">
              <span class="badge" :class="severityClass(item.severity)">{{ item.severity }}</span>
              <b>{{ item.title }}</b>
              <p>{{ item.content }}</p>
            </article>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>竞品提及</h3>
              <p>本次回答中识别到的竞品。</p>
            </div>
          </div>
          <div class="platform-list">
            <div v-for="item in report.competitorMentions" :key="item.id">
              <span class="platform-icon">竞</span>
              <b>{{ item.competitorName }}</b>
              <strong>{{ item.mentionCount }}</strong>
              <small>{{ item.beforeBrand ? '早于品牌' : '正常' }}</small>
            </div>
            <div v-if="report.competitorMentions.length === 0">
              <span class="platform-icon">-</span>
              <b>暂无竞品提及</b>
              <small>本次未命中已配置竞品</small>
            </div>
          </div>
        </section>
      </aside>
    </section>

    <div v-if="loading" class="empty">加载中...</div>
    <div v-if="!loading && !report" class="empty">未找到报告</div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getVisibilityRunReport, providerName, type VisibilityRunReport } from '@/api/visibility'

const route = useRoute()
const router = useRouter()
const report = ref<VisibilityRunReport | null>(null)
const loading = ref(false)

onMounted(loadReport)

async function loadReport() {
  loading.value = true
  try {
    const id = String(route.params.id)
    report.value = await getVisibilityRunReport(id)
  } finally {
    loading.value = false
  }
}

function formatRate(value?: number) {
  if (value == null) return '0.00'
  return (Number(value) * 100).toFixed(2)
}

function scoreText(value?: number) {
  if (value == null) return '0'
  return Number(value).toFixed(0)
}

function severityClass(severity: string) {
  if (severity === 'high') return 'danger'
  if (severity === 'medium') return 'gold'
  return 'neutral'
}
</script>

<style scoped>
.side-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.response-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.response-card {
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 16px;
  background: #fff;
}

.response-card header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.response-card header b {
  display: block;
}

.response-card header small {
  color: var(--muted);
  font-size: 12px;
}

.response-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
}

.summary {
  margin: 0 0 12px;
  color: var(--muted);
  line-height: 1.7;
}

.response-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.response-meta span {
  border-radius: 999px;
  background: #f0f8f5;
  color: #48645f;
  padding: 5px 9px;
  font-size: 12px;
}

details {
  border-top: 1px solid var(--line);
  padding-top: 10px;
}

summary {
  cursor: pointer;
  color: var(--teal);
  font-size: 13px;
  font-weight: 700;
}

pre {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  background: #f7f8f4;
  border-radius: 12px;
  padding: 14px;
  max-height: 360px;
  overflow: auto;
}

.recommend-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.recommend-list article {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px;
  background: #fff;
}

.recommend-list b {
  display: block;
  margin: 8px 0 6px;
}

.recommend-list p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.7;
}

.empty {
  padding: 24px;
  text-align: center;
  color: var(--muted);
}

@media (max-width: 1100px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>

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

    <ReportSummaryCards v-if="report" :overview="report.overview" />

    <section v-if="report" class="dashboard-grid">
      <div class="panel">
        <div class="panel-head">
          <div>
            <h3>AI 回答明细</h3>
            <p>每个模型对每个问题的原始回答与可见度分析。</p>
          </div>
        </div>

        <ProviderResponseList :responses="report.responses" />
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
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { providerName } from '@/api/visibility'
import { useVisibilityRunDetail } from './composables/useVisibilityRunDetail'
import ReportSummaryCards from './components/detail/ReportSummaryCards.vue'
import ProviderResponseList from './components/detail/ProviderResponseList.vue'

const route = useRoute()
const router = useRouter()

const {
  report,
  loading,
  loadReport: fetchReport
} = useVisibilityRunDetail()

onMounted(loadReport)

function loadReport() {
  const id = String(route.params.id)
  fetchReport(id)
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

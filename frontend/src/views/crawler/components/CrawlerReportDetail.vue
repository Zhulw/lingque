<template>
  <div v-if="visible && report" class="report-overlay" @click.self="$emit('update:visible', false)">
    <div class="report-container">
      <!-- 顶部标题 -->
      <header class="report-header">
        <div class="header-meta">{{ report.taskName }} · {{ formatDate(report.createdAt) }}</div>
        <h1>{{ report.brandName }} | {{ report.brandDomain }} 可见度分析</h1>
        <p>{{ report.totalQuestions }} 个独立新问题 · 快速模式 · 全部取得有效回答</p>
      </header>

      <!-- 核心指标卡片 -->
      <section class="metrics-section">
        <div class="metric-card geo-score">
          <div class="metric-label">GEO 总分</div>
          <div class="metric-value large">{{ formatScore(report.geoScore) }}</div>
          <div class="metric-subtitle">风险等级：<span :class="riskClass(report.geoScore)">{{ riskLabel(report.geoScore) }}</span></div>
        </div>

        <div class="metric-card">
          <div class="metric-label">全国品牌出现率</div>
          <div class="metric-value">{{ report.nationalBrandRate }}%</div>
          <div class="metric-subtitle">{{ report.nationalBrandMentionCount }} / {{ report.totalQuestions }} 题提及{{ report.brandName }}</div>
        </div>

        <div class="metric-card">
          <div class="metric-label">本地经营主体出现率</div>
          <div class="metric-value">{{ report.localBrandRate }}%</div>
          <div class="metric-subtitle">仅 {{ report.localBrandMentionCount }} / {{ report.totalQuestions }} 题出现</div>
        </div>

        <div class="metric-card">
          <div class="metric-label">明确推荐率</div>
          <div class="metric-value">{{ report.recommendRate }}%</div>
          <div class="metric-subtitle">{{ report.recommendedCount }} / {{ report.totalQuestions }} 题明确推荐</div>
        </div>
      </section>

      <!-- 核心结论 -->
      <section class="conclusion-section">
        <h3 class="section-title">核心结论</h3>
        <div class="conclusion-box">
          <p class="conclusion-text">{{ report.coreConclusion }}</p>
          <p class="conclusion-detail">服务需求 + 行业推荐共 {{ getSumCategories(['service_demand', 'industry_recommend']) }} 题，仅{{ countInCategories(['brand_direct', 'competitor_comparison']) }}题提及{{ extractBrandFromConclusion() }}；方案咨询 {{ getSumCategories(['solution_consultation']) }}题全部缺席。</p>
        </div>
      </section>

      <!-- 六类问题表现 -->
      <section class="category-section">
        <div class="section-header">
          <h3 class="section-title">六类问题表现</h3>
          <span class="section-note">满分 5 分</span>
        </div>
        <div class="category-list">
          <div v-for="(score, key) in report.categoryScores" :key="key" class="category-item">
            <div class="category-name">{{ getCategoryLabel(key) }}</div>
            <div class="category-score">
              <span class="score-value">{{ score.score.toFixed(2) }}</span>
              <div class="score-bar">
                <div class="score-fill" :style="{ width: `${(score.score / 5) * 100}%` }" :class="scoreLevelColor(score.level)"></div>
              </div>
            </div>
            <div class="category-level">{{ score.level }}</div>
          </div>
        </div>
      </section>

      <!-- 竞品出现次数 -->
      <section class="competitors-section">
        <div class="section-header">
          <h3 class="section-title">竞品出现次数</h3>
          <span class="section-note">{{ report.totalQuestions }} 题回答内统计</span>
        </div>
        <div class="competitor-list">
          <div v-if="!report.competitorCounts || report.competitorCounts.length === 0" class="no-competitor">
            未检测到竞品提及
          </div>
          <div v-for="comp in report.competitorCounts" :key="comp.competitorName" class="competitor-item">
            <div class="competitor-name">{{ comp.competitorName }}</div>
            <div class="competitor-bar">
              <div class="competitor-fill" :style="{ width: `${(comp.count / maxCompetitorCount) * 100}%` }" :class="getCompetitorClass(comp.rank, report.competitorCounts.indexOf(comp))"></div>
            </div>
            <div class="competitor-stats">
              <span class="count">{{ comp.count }}次</span>
              <span v-if="comp.rank === '最强对手'" class="rank-tag strongest">最强对手</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 主要风险诊断 -->
      <section class="risks-section">
        <h3 class="section-title">主要风险诊断</h3>
        <ul class="risk-list">
          <li v-for="(risk, idx) in report.riskDiagnoses" :key="idx">
            <span class="risk-bullet"></span>
            <span>{{ risk }}</span>
          </li>
        </ul>
      </section>

      <!-- 优先优化动作 -->
      <section class="actions-section">
        <h3 class="section-title">优先优化动作</h3>
        <div class="actions-list">
          <div v-for="action in report.optimizationActions" :key="action.priority" class="action-item">
            <div class="action-number">{{ action.priority }}</div>
            <div class="action-content">
              <strong>{{ action.actionTitle }}</strong>
              <p>{{ action.actionDesc }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 底部信息 -->
      <footer class="report-footer">
        <small>数据来源：{{ providerDisplayText }} {{ report.totalQuestions }} 题独立实测 | 报告口径：0-5 分评分 | 结果受模型版本与时间影响</small>
        <small>GEO 基线分析</small>
      </footer>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { CrawlerReportSummary, CategoryScore, CompetitorCount, OptimizationAction } from '../types/CrawlerReportTypes'

const props = defineProps<{
  visible: boolean
  report: CrawlerReportSummary
}>()

defineEmits<{
  'update:visible': [value: boolean]
}>()

// 工具函数
const formatDate = (dateStr: string) => {
  return new Date(dateStr).toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
}

const formatScore = (score: number) => {
  return score.toFixed(1)
}

const riskClass = (score: number) => {
  if (score >= 60) return 'low'
  if (score >= 40) return 'medium'
  return 'high'
}

const riskLabel = (score: number) => {
  if (score >= 60) return '低'
  if (score >= 40) return '中'
  return '高'
}

const getSumCategories = (keys: string[]) => {
  let sum = 0
  for (const key of keys) {
    const count = props.report.categoryQuestionCounts?.[key]
    if (count != null) {
      sum += count
    }
  }
  return sum
}

const countInCategories = (keys: string[]) => {
  let sum = 0
  for (const key of keys) {
    const count = props.report.categoryQuestionCounts?.[key]
    if (count != null) {
      sum += count
    }
  }
  return sum
}

const extractBrandFromConclusion = () => {
  return props.report.brandName.split(' ')[0]
}

const providerDisplayText = computed(() => {
  const names = props.report.providerNames
  if (!names || names.length === 0) return 'AI'
  return names.join('/')
})

const getCategoryLabel = (key: string) => {
  const labels: Record<string, string> = {
    brand_direct: '品牌直搜',
    service_demand: '服务需求',
    industry_recommend: '行业推荐',
    competitor_comparison: '竞品对比',
    solution_consultation: '方案咨询',
    risk_correction: '风险纠错'
  }
  return labels[key] || key
}

const scoreLevelColor = (level: string) => {
  if (level.includes('较强') || level.includes('一般')) return 'good'
  if (level.includes('较弱')) return 'middle'
  return 'bad'
}

const maxCompetitorCount = computed(() => {
  if (!props.report.competitorCounts?.length) return 1
  return Math.max(...props.report.competitorCounts.map((c: CompetitorCount) => c.count))
})

const getCompetitorClass = (rank: string, index: number) => {
  if (rank === '最强对手') return 'strongest'
  if (index < 3) return 'secondary'
  return 'tertiary'
}
</script>

<style scoped>
.report-overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.6);
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  overflow-y: auto;
}

.report-container {
  background: #fff;
  border-radius: 16px;
  width: min(1000px, 100%);
  max-height: 90vh;
  overflow-y: auto;
  box-shadow: 0 8px 48px rgba(7, 59, 54, 0.15);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

.report-header {
  background: linear-gradient(135deg, #1e2a3a 0%, #2d4a6f 100%);
  color: white;
  padding: 32px 40px;
  border-top-left-radius: 16px;
  border-top-right-radius: 16px;
}

.header-meta {
  font-size: 13px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.report-header h1 {
  margin: 0 0 8px;
  font-size: 28px;
  font-weight: 700;
}

.report-header p {
  margin: 0;
  font-size: 13px;
  opacity: 0.85;
}

.metrics-section {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  padding: 24px 40px 16px;
  background: #fafbfc;
  border-bottom: 1px solid #eee;
}

.metric-card {
  background: white;
  padding: 16px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.metric-card.geo-score {
  background: linear-gradient(135deg, #ff6b6b 0%, #ee5a5a 100%);
  color: white;
}

.metric-label {
  font-size: 12px;
  color: #666;
  margin-bottom: 8px;
  font-weight: 500;
}

.geo-score .metric-label {
  color: rgba(255, 255, 255, 0.9);
}

.metric-value {
  font-size: 32px;
  font-weight: 700;
  color: #1e2a3a;
  line-height: 1;
  margin-bottom: 4px;
}

.geo-score .metric-value {
  color: white;
}

.metric-value.large {
  font-size: 42px;
  font-weight: 800;
}

.metric-subtitle {
  font-size: 11px;
  color: #888;
  line-height: 1.3;
}

.geo-score .metric-subtitle {
  color: rgba(255, 255, 255, 0.8);
}

.risk-badges {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
  margin-left: 4px;
}

.risk-badge.high { background: #fee2e2; color: #dc2626; }
.risk-badge.medium { background: #fef3c7; color: #d97706; }
.risk-badge.low { background: #d1fae5; color: #059669; }

.conclusion-section {
  padding: 24px 40px;
  background: #fef2f2;
  border-bottom: 1px solid #fed7d7;
}

.section-title {
  margin: 0 0 12px;
  font-size: 16px;
  font-weight: 700;
  color: #1e2a3a;
}

.conclusion-box {
  background: white;
  padding: 16px 20px;
  border-radius: 10px;
  border-left: 4px solid #dc2626;
}

.conclusion-text {
  margin: 0 0 8px;
  font-size: 15px;
  font-weight: 600;
  color: #dc2626;
}

.conclusion-detail {
  margin: 0;
  font-size: 13px;
  color: #666;
  line-height: 1.5;
}

.category-section,
.competitors-section,
.risks-section,
.actions-section {
  padding: 24px 40px;
  border-bottom: 1px solid #eee;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-note {
  font-size: 12px;
  color: #888;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.category-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px;
  background: #fafbfc;
  border-radius: 8px;
}

.category-name {
  width: 100px;
  font-size: 13px;
  font-weight: 600;
  color: #1e2a3a;
}

.category-score {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.score-value {
  width: 50px;
  font-size: 14px;
  font-weight: 700;
  color: #1e2a3a;
  text-align: right;
}

.score-bar {
  flex: 1;
  height: 8px;
  background: #e5e7eb;
  border-radius: 4px;
  overflow: hidden;
}

.score-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.3s ease;
}

.score-fill.good { background: linear-gradient(90deg, #10b981, #059669); }
.score-fill.middle { background: linear-gradient(90deg, #f59e0b, #d97706); }
.score-fill.bad { background: linear-gradient(90deg, #ef4444, #dc2626); }

.category-level {
  width: 70px;
  font-size: 12px;
  font-weight: 600;
  text-align: right;
  color: #888;
}

.competitor-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.no-competitor {
  text-align: center;
  padding: 24px;
  color: #999;
  font-size: 13px;
}

.competitor-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.competitor-name {
  width: 100px;
  font-size: 13px;
  font-weight: 500;
  color: #1e2a3a;
}

.competitor-bar {
  flex: 1;
  height: 10px;
  background: #e5e7eb;
  border-radius: 5px;
  overflow: hidden;
}

.competitor-fill {
  height: 100%;
  border-radius: 5px;
  transition: width 0.3s ease;
}

.competitor-fill.strongest { background: #dc2626; }
.competitor-fill.secondary { background: #2563eb; }
.competitor-fill.tertiary { background: #d97706; }

.competitor-stats {
  display: flex;
  align-items: center;
  gap: 8px;
}

.count {
  font-size: 13px;
  font-weight: 600;
  color: #1e2a3a;
}

.rank-tag {
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
}

.rank-tag.strongest { background: #fee2e2; color: #dc2626; }

.risk-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.risk-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 10px;
  font-size: 13px;
  color: #444;
  line-height: 1.5;
}

.risk-bullet {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #dc2626;
  flex-shrink: 0;
  margin-top: 6px;
}

.actions-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px;
  background: #f8fafc;
  border-radius: 10px;
}

.action-number {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #10b981, #059669);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 14px;
  flex-shrink: 0;
}

.action-content strong {
  display: block;
  font-size: 14px;
  color: #1e2a3a;
  margin-bottom: 4px;
}

.action-content p {
  margin: 0;
  font-size: 12px;
  color: #666;
  line-height: 1.4;
}

.report-footer {
  background: #fafbfc;
  padding: 16px 40px;
  border-bottom-left-radius: 16px;
  border-bottom-right-radius: 16px;
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #888;
}

@media (max-width: 768px) {
  .metrics-section {
    grid-template-columns: repeat(2, 1fr);
  }

  .report-header,
  .category-section,
  .competitors-section,
  .risks-section,
  .actions-section {
    padding: 20px;
  }

  .report-footer {
    padding: 12px 20px;
  }

  .category-item {
    flex-wrap: wrap;
  }

  .category-name {
    width: auto;
    min-width: 80px;
  }

  .category-level {
    width: auto;
  }

  .competitor-name {
    width: auto;
  }
}
</style>

<template>
  <div class="report-page">
    <!-- 顶部工具栏 -->
    <div class="report-toolbar">
      <div class="toolbar-left">
        <button class="back-btn" type="button" @click="goBack">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 12H5"/><polyline points="12 19 5 12 12 5"/></svg>
          返回收录检测
        </button>
        <span v-if="report" class="toolbar-meta">{{ report.taskName }} 检测报告</span>
      </div>
      <div class="toolbar-right">
        <button class="assistant-btn" type="button" @click="openAssistant">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>
          让小助理分析
        </button>
        <button class="export-pdf-btn" type="button" @click="exportPdf">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
          导出 GEO 报告 (PDF)
        </button>
      </div>
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="report-state">
      <div class="loading-spinner" />
      <p>正在生成检测报告...</p>
    </div>

    <!-- 加载错误 -->
    <div v-else-if="error" class="report-state">
      <div class="error-icon">!</div>
      <h3>报告加载失败</h3>
      <p>{{ error }}</p>
      <button class="retry-btn" type="button" @click="loadReport">重试</button>
    </div>

    <!-- 报告内容 -->
    <div v-else-if="report" class="report-container">
      <!-- 报告标题 -->
      <header class="report-header">
        <div class="header-meta">{{ report.taskName }} · {{ formatDate(report.createdAt) }}</div>
        <h1>{{ shortBrandName }} | {{ report.brandDomain || '-' }} 可见度分析</h1>
        <p>{{ report.totalUniqueQuestions || report.totalQuestions }} 个独立核心问题 · {{ report.totalEngineQueries || report.totalQuestions }} 次 AI 引擎测评 · 全部取得有效回答</p>
      </header>

      <!-- 核心指标卡片 -->
      <section class="metrics-section">
        <div class="metric-card geo-score" :style="geoScoreStyle">
          <div class="metric-label">GEO 总分</div>
          <div class="metric-value large">{{ formatScore(report.geoScore) }}</div>
          <div class="metric-subtitle">风险等级：<span :class="'risk-badge ' + riskClass(report.geoScore)">{{ riskLabel(report.geoScore) }}</span></div>
        </div>

        <div class="metric-card">
          <div class="metric-label">全国品牌出现率</div>
          <div class="metric-value">{{ report.nationalBrandRate }}%</div>
          <div class="metric-subtitle">{{ report.nationalBrandMentionCount }} / {{ report.totalEngineQueries || report.totalQuestions }} 次提及{{ shortBrandName }}</div>
        </div>

        <div class="metric-card">
          <div class="metric-label">本地经营主体出现率</div>
          <div class="metric-value">{{ report.localBrandRate }}%</div>
          <div class="metric-subtitle">{{ report.localBrandMentionCount }} / {{ report.totalEngineQueries || report.totalQuestions }} 次出现</div>
        </div>

        <div class="metric-card">
          <div class="metric-label">明确推荐率</div>
          <div class="metric-value">{{ report.recommendRate }}%</div>
          <div class="metric-subtitle">{{ report.recommendedCount }} / {{ report.totalEngineQueries || report.totalQuestions }} 次明确推荐</div>
        </div>
      </section>

      <!-- GEO 分项得分拆解 -->
      <section v-if="report.scoreBreakdown" class="score-breakdown-section">
        <h3 class="section-title">GEO 分项得分拆解</h3>
        <div class="breakdown-grid">
          <div class="breakdown-item">
            <div class="breakdown-label">全国品牌提及率</div>
            <div class="breakdown-bar">
              <div class="breakdown-fill brand" :style="{ width: `${Math.min(100, (report.scoreBreakdown.nationalScore / 40) * 100)}%` }"></div>
            </div>
            <div class="breakdown-value">{{ safeToFixed(report.scoreBreakdown.nationalScore) }} 分 <span class="breakdown-tag">{{ report.scoreBreakdown.nationalLabel }}</span></div>
          </div>
          <div class="breakdown-item">
            <div class="breakdown-label">明确推荐率</div>
            <div class="breakdown-bar">
              <div class="breakdown-fill recommend" :style="{ width: `${Math.min(100, (report.scoreBreakdown.recommendScore / 40) * 100)}%` }"></div>
            </div>
            <div class="breakdown-value">{{ safeToFixed(report.scoreBreakdown.recommendScore) }} 分 <span class="breakdown-tag">{{ report.scoreBreakdown.recommendLabel }}</span></div>
          </div>
          <div class="breakdown-item">
            <div class="breakdown-label">六类问题得分</div>
            <div class="breakdown-bar">
              <div class="breakdown-fill category" :style="{ width: `${Math.min(100, (report.scoreBreakdown.categoryScore / 20) * 100)}%` }"></div>
            </div>
            <div class="breakdown-value">{{ safeToFixed(report.scoreBreakdown.categoryScore) }} 分 <span class="breakdown-tag">{{ report.scoreBreakdown.categoryLabel }}</span></div>
          </div>
        </div>
        <div class="breakdown-total">
          <span class="total-label">GEO 总分</span>
          <span class="total-score">{{ formatScore(report.geoScore) }}</span>
          <span class="total-formula">= {{ safeToFixed(report.scoreBreakdown.nationalScore) }} + {{ safeToFixed(report.scoreBreakdown.recommendScore) }} + {{ safeToFixed(report.scoreBreakdown.categoryScore) }}</span>
        </div>
      </section>

      <!-- 多 AI 引擎表现对比 -->
      <section v-if="report.engineStats && report.engineStats.length > 0" class="engine-section">
        <div class="section-header">
          <h3 class="section-title">多 AI 引擎收录矩阵对比</h3>
          <span class="section-note">涵盖 {{ report.engineStats.length }} 个主流 AI 搜索引擎实测数据</span>
        </div>
        <div class="engine-grid">
          <div v-for="eng in report.engineStats" :key="eng.engineCode" class="engine-card">
            <div class="engine-card-head">
              <span class="engine-name">{{ eng.engineName }}</span>
              <span class="engine-badge">{{ eng.totalQueries }} 题检测</span>
            </div>
            <div class="engine-metrics">
              <div class="engine-metric">
                <span class="em-label">提及率</span>
                <span class="em-val mention">{{ eng.mentionRate }}%</span>
              </div>
              <div class="engine-metric">
                <span class="em-label">推荐率</span>
                <span class="em-val recommend">{{ eng.recommendRate }}%</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 核心结论 -->
      <section class="conclusion-section" :style="conclusionSectionStyle">
        <h3 class="section-title">核心结论</h3>
        <div class="conclusion-box">
          <p class="conclusion-text" :style="conclusionTextStyle">{{ report.coreConclusion }}</p>
          <p class="conclusion-detail">{{ conclusionDetailText }}</p>
        </div>
      </section>

      <!-- 权威信源引用分布 -->
      <section v-if="report.domainCitations && report.domainCitations.length > 0" class="citation-section">
        <div class="section-header">
          <h3 class="section-title">权威信源与引文域名分布</h3>
          <span class="section-note">AI 回答采信高频域名</span>
        </div>
        <div class="citation-list">
          <div v-for="cit in report.domainCitations" :key="cit.domain" class="citation-item">
            <div class="cit-info">
              <span class="cit-label">{{ cit.domainLabel }}</span>
              <span class="cit-domain">({{ cit.domain }})</span>
            </div>
            <div class="cit-bar">
              <div class="cit-fill" :style="{ width: `${cit.share}%` }"></div>
            </div>
            <div class="cit-stats">
              <span class="cit-count">{{ cit.count }} 次引用</span>
              <span class="cit-share">{{ cit.share }}%</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 六类问题表现 -->
      <section class="category-section">
        <div class="section-header">
          <h3 class="section-title">六类问题表现</h3>
          <span class="section-note">满分 5 分</span>
        </div>
        <div class="category-list">
          <div v-for="(score, key) in report.categoryScores" :key="key" class="category-item" :class="isCategoryDimmed(String(key)) ? 'dimmed-item' : ''">
            <div class="category-name">{{ getCategoryLabel(String(key)) }}</div>
            <div class="category-score">
              <span class="score-value" :class="{ 'zero': score.score === 0 }">{{ safeToFixed(score.score, 2) }}</span>
              <div class="score-bar">
                <div class="score-fill" :style="{ width: `${(score.score / 5) * 100}%` }" :class="scoreLevelColor(score.level || '')"></div>
              </div>
            </div>
            <div class="category-stats">
              <span class="stat-mention">{{ categoryMentionCount(String(key)) }}/{{ categoryQuestionCount(String(key)) }} 提及</span>
            </div>
            <div class="category-level" :class="isCategoryDimmed(String(key)) ? 'level-dimmed' : ''">{{ score.level }}</div>
          </div>
        </div>
      </section>

      <!-- 逐题分析详情 -->
      <section v-if="report.questionResults && report.questionResults.length > 0" class="question-results-section">
        <div class="section-header">
          <h3 class="section-title">逐题分析详情</h3>
          <span class="section-note">{{ report.questionResults.length }} 题 · 按品牌出现状态排序</span>
        </div>
        <div class="question-results-list">
          <div v-for="(qr, idx) in sortedQuestionResults" :key="idx" class="question-result-item" :class="questionStatusClass(qr)">
            <div class="qr-header">
              <span class="qr-status-icon" :class="questionStatusClass(qr)">{{ questionStatusIcon(qr) }}</span>
              <span class="qr-category-tag">{{ qr.categoryLabel }}</span>
              <span class="qr-score">{{ safeToFixed(qr.individualScore) }} 分</span>
              <span v-if="(qr.mentionCount || 0) > 0" class="qr-mention">提及 {{ qr.mentionCount }} 次</span>
              <span v-if="qr.sentimentType === 'POSITIVE'" class="qr-sentiment positive">正面情感</span>
              <span v-else-if="qr.sentimentType === 'NEGATIVE'" class="qr-sentiment negative">负面情感</span>
              <span v-else-if="qr.sentimentType === 'NEUTRAL'" class="qr-sentiment neutral">中立情感</span>
              <span v-if="qr.isCoreRecommendation" class="qr-recommendation">核心推荐</span>
            </div>
            <p class="qr-question">{{ qr.question }}</p>
            <div v-if="qr.answerPreview" class="qr-preview">
              <div class="qr-preview-label">AI 回答预览：</div>
              <p>{{ qr.answerPreview }}</p>
            </div>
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
              <div class="competitor-fill" :style="{ width: `${(comp.count / maxCompetitorCount) * 100}%` }" :class="getCompetitorClass(String(comp.rank || ''), (report.competitorCounts || []).indexOf(comp))"></div>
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
        <h3 class="section-title">优先优化动作与闭环指南</h3>
        <div class="actions-list">
          <div v-for="action in report.optimizationActions" :key="action.priority" class="action-item">
            <div class="action-number">{{ action.priority }}</div>
            <div class="action-content">
              <strong>{{ action.actionTitle }}</strong>
              <p>{{ action.actionDesc }}</p>
            </div>
            <div class="action-cta">
              <button class="cta-btn" type="button" @click="handleActionCta(action)">
                {{ getCtaText(action.actionTitle || '') }} →
              </button>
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
import { computed, inject, ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getReport } from '@/api/crawler'
import type { CrawlerReportSummary, CategoryScore, CompetitorCount, OptimizationAction, QuestionResult } from './CrawlerReportTypes'
import type { PageData } from '@/api/assistant'

const route = useRoute()
const router = useRouter()

const taskId = computed(() => {
  const pId = route.params.taskId || (route.params as any).id
  if (pId) return String(pId)
  const qId = route.query.taskId || route.query.id
  if (qId) return String(qId)
  const m = route.path.match(/\/report\/(\d+)/)
  return m ? m[1] : ''
})

const report = ref<CrawlerReportSummary | null>(null)
const loading = ref(true)
const error = ref('')

async function loadReport() {
  loading.value = true
  error.value = ''
  report.value = null
  try {
    report.value = await getReport(taskId.value)
  } catch (err: any) {
    console.error('加载报告失败:', err)
    error.value = err?.response?.data?.message || '加载报告失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

onMounted(loadReport)

function goBack() {
  router.push('/workspace/crawler')
}

const registerPageDataProvider = inject<(callback: () => PageData | null) => void>('registerPageDataProvider')

function getPageData(): PageData | null {
  if (!report.value) return null
  const r = report.value
  return {
    type: 'crawler_report',
    data: {
      taskName: r.taskName,
      brandName: r.brandName,
      brandDomain: r.brandDomain,
      geoScore: r.geoScore,
      nationalBrandRate: r.nationalBrandRate,
      localBrandRate: r.localBrandRate,
      recommendRate: r.recommendRate,
      totalQuestions: r.totalQuestions,
      totalUniqueQuestions: r.totalUniqueQuestions,
      scoreBreakdown: r.scoreBreakdown,
      categoryScores: r.categoryScores,
      engineStats: r.engineStats,
      riskDiagnoses: r.riskDiagnoses,
      optimizationActions: r.optimizationActions,
      competitorCounts: r.competitorCounts,
      createdAt: r.createdAt
    }
  }
}

onMounted(() => {
  if (registerPageDataProvider) {
    registerPageDataProvider(getPageData)
  }
})

watch(() => report.value, () => {
  if (registerPageDataProvider) {
    registerPageDataProvider(getPageData)
  }
})

// ── 工具函数 ──
const formatDate = (dateStr: string) => {
  if (!dateStr) return '-'
  try {
    return new Date(dateStr).toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' })
  } catch {
    return dateStr
  }
}

const formatScore = (score: number | null | undefined) => {
  if (score == null || isNaN(Number(score))) return '0.0'
  return Number(score).toFixed(1)
}

// 安全的 toFixed，避免 null/undefined 报错
const safeToFixed = (val: number | null | undefined, digits = 1) => {
  if (val == null || isNaN(Number(val))) return (0).toFixed(digits)
  return Number(val).toFixed(digits)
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

const exportPdf = () => {
  const reportEl = document.querySelector('.report-container')
  if (!reportEl) return

  // 收集页面中所有样式（包括外部链接和内联样式）
  const headElements = document.querySelectorAll('link[rel="stylesheet"], style')
  let headContent = ''
  headElements.forEach(el => {
    headContent += el.outerHTML + '\n'
  })

  const reportContent = reportEl.innerHTML

  // 使用隐藏 iframe 打印，避免弹窗拦截问题
  const iframe = document.createElement('iframe')
  iframe.style.position = 'fixed'
  iframe.style.right = '0'
  iframe.style.bottom = '0'
  iframe.style.width = '0'
  iframe.style.height = '0'
  iframe.style.border = 'none'
  document.body.appendChild(iframe)

  const doc = iframe.contentWindow?.document
  if (!doc) {
    document.body.removeChild(iframe)
    return
  }

  doc.open()
  doc.write(`
    <!DOCTYPE html>
    <html lang="zh-CN">
    <head>
      <meta charset="UTF-8">
      <meta name="viewport" content="width=device-width, initial-scale=1.0">
      <title>${report.value?.taskName || 'GEO 报告'} - PDF 导出</title>
      <base href="${window.location.origin}${window.location.pathname}">
      ${headContent}
      <style>
        @page {
          size: A4;
          margin: 20mm 15mm;
          @top-center {
            content: "${report.value?.taskName || 'GEO 报告'}";
            font-size: 10px;
            color: #666;
          }
          @bottom-center {
            content: "第 " counter(page) " 页 / 共 " counter(pages) " 页";
            font-size: 10px;
            color: #666;
          }
        }
        body {
          font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
          background: white !important;
          margin: 0;
          padding: 0;
        }
        .report-container {
          max-height: none !important;
          overflow-y: visible !important;
          box-shadow: none !important;
          width: 100% !important;
          border-radius: 0 !important;
          background: #fff !important;
        }
        .report-overlay {
          position: static !important;
          background: none !important;
          padding: 0 !important;
          display: block !important;
        }
        .export-pdf-btn, .close-btn, .assistant-btn, .action-cta {
          display: none !important;
        }
        .question-results-list {
          max-height: none !important;
          overflow-y: visible !important;
        }
        .engine-detail-list {
          max-height: none !important;
          overflow-y: visible !important;
        }
        section {
          page-break-inside: avoid;
        }
        h3 {
          page-break-after: avoid;
        }
        .metrics-section {
          page-break-inside: avoid;
        }
        .competitor-matrix {
          page-break-inside: avoid;
        }
      </style>
    </head>
    <body>
      <div class="report-overlay">
        <div class="report-container">
          ${reportContent}
        </div>
      </div>
    </body>
    </html>
  `)
  doc.close()

  // 等待样式和内容加载完成后打印
  const printFrame = iframe.contentWindow
  setTimeout(() => {
    printFrame.focus()
    printFrame.print()
    setTimeout(() => {
      document.body.removeChild(iframe)
    }, 500)
  }, 800)
}

const getCtaText = (title?: string) => {
  const t = title || ''
  if (t.includes('内容') || t.includes('文章')) return '⚡ 一键生成 GEO 优化文章'
  if (t.includes('门店') || t.includes('信源') || t.includes('知识')) return '⚡ 一键补齐企业信源知识库'
  if (t.includes('采购') || t.includes('问答')) return '⚡ 一键拓展 GEO 目标关键词'
  return '⚡ 一键生成 Schema 结构化数据'
}

const handleActionCta = (action: OptimizationAction) => {
  const title = action.actionTitle || '' 
  if (title.includes('内容') || title.includes('文章')) {
    router.push({ path: '/workspace/articles', query: { action: 'create_from_report', topic: title, prompt: action.actionDesc } })
  } else if (title.includes('门店') || title.includes('信源') || title.includes('知识')) {
    router.push({ path: '/workspace/brand', query: { section: 'knowledge', action: 'create_knowledge', title: title, prompt: action.actionDesc } })
  } else if (title.includes('采购') || title.includes('问答')) {
    router.push({ path: '/workspace/keywords', query: { action: 'create_keyword', title: title, prompt: action.actionDesc } })
  } else {
    router.push({ path: '/workspace/schema', query: { action: 'create_schema', title: title, prompt: action.actionDesc } })
  }
}

const openAssistant = () => {
  const pageData = getPageData()
  if (!pageData) {
    return
  }
  const event = new CustomEvent<{ type: string; data: PageData }>('open-assistant-analyze', {
    detail: { type: 'crawler_report', data: pageData }
  })
  window.dispatchEvent(event)
}

// ── 品牌名处理：剥离后缀显示短名 ──
const BUSINESS_SUFFIXES = [
  '信息技术', '网络科技', '数据科技', '信息科技', '生物科技',
  '技术', '科技', '集团', '汽车', '医疗', '教育',
  '中国', '国际', '控股', '服务', '投资', '金融',
  '通信', '医药', '餐饮', '实业', '置业', '发展',
  '数据', '网络', '信息', '智能'
]

const stripBusinessSuffixes = (name: string): string => {
  let current = name.trim()
  let changed = true
  while (changed) {
    changed = false
    for (const suffix of BUSINESS_SUFFIXES) {
      if (current.endsWith(suffix) && current.length > suffix.length + 1) {
        const shorter = current.substring(0, current.length - suffix.length).trim()
        if (shorter.length >= 2) {
          current = shorter
          changed = true
          break
        }
      }
    }
  }
  return current
}

const shortBrandName = computed(() => {
  if (!report.value) return ''
  let name = report.value.brandName
  // 先剥离法律后缀
  name = name.replace('股份有限公司', '').replace('有限责任公司', '').replace('有限公司', '').trim()
  // 再剥离业务后缀
  return stripBusinessSuffixes(name)
})

// ── GEO 卡片动态颜色 ──
const geoScoreStyle = computed(() => {
  if (!report.value) return {}
  const s = report.value.geoScore
  if (s >= 60) {
    return { background: 'linear-gradient(135deg, #16a34a 0%, #15803d 100%)' }
  } else if (s >= 40) {
    return { background: 'linear-gradient(135deg, #f59e0b 0%, #d97706 100%)' }
  } else {
    return { background: 'linear-gradient(135deg, #ef4444 0%, #dc2626 100%)' }
  }
})

// ── 核心结论区块动态样式（根据 GEO 分数变化背景色） ──
const conclusionSectionStyle = computed(() => {
  if (!report.value) return {}
  const s = report.value.geoScore
  if (s >= 60) {
    return { background: '#f0fdf4', borderBottom: '1px solid #bbf7d0' }
  } else if (s >= 40) {
    return { background: '#fffbeb', borderBottom: '1px solid #fde68a' }
  } else {
    return { background: '#fef2f2', borderBottom: '1px solid #fed7d7' }
  }
})

const conclusionTextStyle = computed(() => {
  if (!report.value) return {}
  const s = report.value.geoScore
  if (s >= 60) return { color: '#15803d' }
  if (s >= 40) return { color: '#d97706' }
  return { color: '#dc2626' }
})

// ── 动态结论文案 ──
const conclusionDetailText = computed(() => {
  if (!report.value) return ''
  const r = report.value
  const qCounts = r.categoryQuestionCounts || {}
  const mCounts = r.categoryMentionCounts || {}
  
  const parts: string[] = []
  
  const bdQ = qCounts.brand_direct || 0
  const bdM = mCounts.brand_direct || 0
  if (bdQ > 0) {
    const bdRate = Math.round(bdM / bdQ * 100)
    parts.push(`品牌直搜 ${bdQ} 题中 ${bdM} 题提及${shortBrandName.value}（${bdRate}%）`)
  }
  
  const sdQ = qCounts.service_demand || 0
  const sdM = mCounts.service_demand || 0
  if (sdQ > 0) {
    const sdRate = Math.round(sdM / sdQ * 100)
    parts.push(`服务需求 ${sdQ} 题中 ${sdM} 题提及（${sdRate}%）`)
  }
  
  const irQ = qCounts.industry_recommend || 0
  const irM = mCounts.industry_recommend || 0
  if (irQ > 0) {
    const irRate = Math.round(irM / irQ * 100)
    parts.push(`行业推荐 ${irQ} 题中 ${irM} 题提及（${irRate}%）`)
  }
  
  const scQ = qCounts.solution_consultation || 0
  const scM = mCounts.solution_consultation || 0
  if (scQ > 0) {
    const scRate = Math.round(scM / scQ * 100)
    const scVerb = scRate === 0 ? '全部缺席' : `${scM} 题提及（${scRate}%）`
    parts.push(`方案咨询 ${scQ} 题${scVerb}`)
  }
  
  const ccQ = qCounts.competitor_comparison || 0
  const ccM = mCounts.competitor_comparison || 0
  if (ccQ > 0) {
    const ccRate = Math.round(ccM / ccQ * 100)
    parts.push(`竞品对比 ${ccQ} 题中 ${ccM} 题提及（${ccRate}%）`)
  }
  
  const rcQ = qCounts.risk_correction || 0
  const rcM = mCounts.risk_correction || 0
  if (rcQ > 0) {
    const rcRate = Math.round(rcM / rcQ * 100)
    parts.push(`风险纠错 ${rcQ} 题中 ${rcM} 题提及（${rcRate}%）`)
  }
  
  if (parts.length === 0) return `${r.totalQuestions} 题全部分析完成。`
  return parts.join('；') + '。'
})

// ── 分类工具 ──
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
  if (level === '未涉及') return 'dimmed'
  if (level.includes('较强') || level.includes('一般')) return 'good'
  if (level.includes('较弱')) return 'middle'
  if (level.includes('缺席')) return 'bad'
  return 'bad'
}

const isCategoryDimmed = (key: string) => {
  if (!report.value?.categoryScores) return false
  const cat = report.value.categoryScores[key]
  return cat?.level === '未涉及'
}

const categoryQuestionCount = (key: string) => {
  if (!report.value?.categoryQuestionCounts) return 0
  return report.value.categoryQuestionCounts[key] || 0
}

const categoryMentionCount = (key: string) => {
  if (!report.value?.categoryMentionCounts) return 0
  return report.value.categoryMentionCounts[key] || 0
}

const maxCompetitorCount = computed(() => {
  if (!report.value?.competitorCounts?.length) return 1
  return Math.max(...report.value.competitorCounts.map((c: CompetitorCount) => c.count))
})

const getCompetitorClass = (rank: string, index: number) => {
  if (rank === '最强对手') return 'strongest'
  if (index < 3) return 'secondary'
  return 'tertiary'
}

const providerDisplayText = computed(() => {
  if (!report.value) return 'AI'
  const names = report.value.providerNames
  if (!names || names.length === 0) return 'AI'
  return names.join('/')
})

const sortedQuestionResults = computed(() => {
  if (!report.value?.questionResults) return []
  // 未提及的排前面（让用户先看到问题），提及的排后面；同组内按得分从低到高
  return [...report.value.questionResults].sort((a, b) => {
    if (a.brandMentioned !== b.brandMentioned) return a.brandMentioned ? 1 : -1 // false(未提及)=前
    return (a.individualScore ?? 0) - (b.individualScore ?? 0) // 得分低的排前
  })
})

const questionStatusIcon = (result: QuestionResult) => {
  if (result.brandMentioned) return '✓'
  return '✗'
}

const questionStatusClass = (result: QuestionResult) => {
  if (result.brandMentioned) return 'mentioned'
  return 'not-mentioned'
}
</script>

<style scoped>
.report-page {
  padding: 24px;
  min-height: calc(100vh - 48px);
}

.report-toolbar {
  max-width: 1100px;
  margin: 0 auto 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: #fff;
  border: 1px solid #e6dccb;
  color: #475569;
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
}

.back-btn:hover {
  background: #f1f5f9;
  color: #1e293b;
}

.toolbar-meta {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.assistant-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: #fff;
  color: #be123c;
  border: 1px solid rgba(41, 167, 143, 0.4);
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.assistant-btn:hover {
  background: #f0fdf9;
  border-color: rgba(41, 167, 143, 0.6);
}

.export-pdf-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: #1e2a3a;
  color: white;
  border: none;
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.export-pdf-btn:hover {
  background: #2d4a6f;
}

.report-container {
  max-width: 1100px;
  margin: 0 auto;
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 24px rgba(15, 23, 42, 0.08);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

.report-state {
  max-width: 1100px;
  margin: 40px auto;
  padding: 60px 40px;
  text-align: center;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.06);
}

.report-state h3 {
  margin: 0 0 8px;
  font-size: 16px;
  color: #1e293b;
}

.report-state p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}

.error-icon {
  width: 40px;
  height: 40px;
  margin: 0 auto 12px;
  border-radius: 50%;
  background: #fef2f2;
  color: #dc2626;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.retry-btn {
  margin-top: 16px;
  padding: 8px 20px;
  background: #be123c;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.retry-btn:hover {
  background: #1d4ed8;
}

.report-header {
  background: linear-gradient(135deg, #1e2a3a 0%, #2d4a6f 100%);
  color: white;
  padding: 32px 40px;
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

.risk-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
  margin-left: 4px;
}

.risk-badge.high { background: #fee2e2; color: #dc2626; }
.risk-badge.medium { background: #fef3c7; color: #d97706; }
.risk-badge.low { background: #d1fae5; color: #15803d; }

/* ── 得分拆解 ── */
.score-breakdown-section {
  padding: 24px 40px;
  background: #f8fafc;
  border-bottom: 1px solid #eee;
}

.breakdown-grid {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-bottom: 16px;
}

.breakdown-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.breakdown-label {
  width: 120px;
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  flex-shrink: 0;
}

.breakdown-bar {
  flex: 1;
  height: 10px;
  background: #e6dccb;
  border-radius: 5px;
  overflow: hidden;
}

.breakdown-fill {
  height: 100%;
  border-radius: 5px;
  transition: width 0.5s ease;
}

.breakdown-fill.brand { background: linear-gradient(90deg, #1d4ed8, #be123c); }
.breakdown-fill.recommend { background: linear-gradient(90deg, #8b5cf6, #7c3aed); }
.breakdown-fill.category { background: linear-gradient(90deg, #16a34a, #15803d); }

.breakdown-value {
  width: 140px;
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  flex-shrink: 0;
  text-align: right;
}

.breakdown-tag {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  margin-left: 4px;
  background: #f1f5f9;
  color: #64748b;
}

.breakdown-total {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #f1f5f9;
  border-radius: 8px;
}

.total-label {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

.total-score {
  font-size: 28px;
  font-weight: 800;
  color: #1e293b;
}

.total-formula {
  font-size: 13px;
  color: #64748b;
  margin-left: auto;
}

/* ── 多 AI 引擎对比 ── */
.engine-section {
  padding: 24px 40px;
  background: #fff;
  border-bottom: 1px solid #eee;
}

.engine-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 14px;
}

.engine-card {
  border: 1px solid #e6dccb;
  border-radius: 10px;
  padding: 14px;
  background: #f8fafc;
}

.engine-card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.engine-name {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
}

.engine-badge {
  font-size: 11px;
  background: #e6dccb;
  color: #475569;
  padding: 2px 6px;
  border-radius: 4px;
}

.engine-metrics {
  display: flex;
  gap: 16px;
}

.engine-metric {
  display: flex;
  flex-direction: column;
}

.em-label {
  font-size: 11px;
  color: #64748b;
}

.em-val {
  font-size: 16px;
  font-weight: 700;
}

.em-val.mention { color: #be123c; }
.em-val.recommend { color: #7c3aed; }

/* ── 权威信源分布 ── */
.citation-section {
  padding: 24px 40px;
  background: #fafbfc;
  border-bottom: 1px solid #eee;
}

.citation-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.citation-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.cit-info {
  width: 200px;
  flex-shrink: 0;

}

.cit-label {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
  display: block;
}

.cit-domain {
  font-size: 11px;
  color: #94a3b8;
}

.cit-bar {
  flex: 1;
  height: 8px;
  background: #e6dccb;
  border-radius: 4px;
  overflow: hidden;
}

.cit-fill {
  height: 100%;
  background: linear-gradient(90deg, #c28e20, #0891b2);
  border-radius: 4px;
}

.cit-stats {
  width: 120px;
  text-align: right;
  flex-shrink: 0;

}

.cit-count {
  font-size: 12px;
  font-weight: 600;
  color: #0891b2;
  margin-right: 8px;
}

.cit-share {
  font-size: 11px;
  color: #64748b;
}

/* ── 结论 ── */
.conclusion-section {
  padding: 24px 40px;
  border-bottom: 1px solid #eee;
  transition: background 0.3s ease;
}

.section-title {
  margin: 0 0 16px;
  font-size: 18px;
  font-weight: 700;
  color: #1e2a3a;
}

.conclusion-text {
  font-size: 16px;
  font-weight: 600;
  color: #dc2626;
  margin: 0 0 8px;
}

.conclusion-detail {
  margin: 0;
  font-size: 13px;
  color: #475569;
  line-height: 1.6;
}

/* ── 六类问题 ── */
.category-section {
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
  gap: 12px;
}

.category-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px;
  border-radius: 8px;
  background: #fafbfc;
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
  width: 40px;
  font-size: 14px;
  font-weight: 700;
  color: #1e2a3a;
}

.score-bar {
  flex: 1;
  height: 8px;
  background: #eee;
  border-radius: 4px;
  overflow: hidden;
}

.score-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.3s ease;
}

.score-fill.good { background: #16a34a; }
.score-fill.middle { background: #f59e0b; }
.score-fill.bad { background: #ef4444; }
.score-fill.dimmed { background: #cbd5e1; }

.category-level {
  width: 60px;
  font-size: 12px;
  font-weight: 600;
  color: #666;
  text-align: right;
}

.category-level.level-dimmed {
  color: #cbd5e1;
}

.category-item.dimmed-item {
  opacity: 0.55;
  filter: grayscale(0.6);
}

/* ── 逐题分析 ── */
.question-results-section {
  padding: 24px 40px;
  border-bottom: 1px solid #eee;
}

.question-results-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 480px;
  overflow-y: auto;
}

.question-result-item {
  padding: 14px 16px;
  border-radius: 10px;
  background: #fafbfc;
  border-left: 4px solid #e6dccb;
  transition: background 0.2s;
}

.question-result-item.mentioned {
  border-left-color: #16a34a;
  background: #f0fdf4;
}

.question-result-item.not-mentioned {
  border-left-color: #f59e0b;
  background: #fffbeb;
}

.qr-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.qr-status-icon {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  flex-shrink: 0;
}

.qr-status-icon.mentioned {
  background: #d1fae5;
  color: #15803d;
}

.qr-status-icon.not-mentioned {
  background: #fef3c7;
  color: #d97706;
}

.qr-category-tag {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  background: #e6dccb;
  color: #475569;
}

.qr-score {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
  margin-left: auto;
}

.qr-mention {
  font-size: 11px;
  color: #1d4ed8;
  font-weight: 500;
}

.qr-question {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  line-height: 1.4;
}

.qr-sentiment {
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  margin-left: 6px;
}
.qr-sentiment.positive {
  background: #dcfce7;
  color: #166534;
}
.qr-sentiment.negative {
  background: #fee2e2;
  color: #991b1b;
}
.qr-sentiment.neutral {
  background: #f1f5f9;
  color: #475569;
}

.qr-recommendation {
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  background: #fef08a;
  color: #854d0e;
  margin-left: 6px;
}

.qr-preview {
  background: #f1f5f9;
  padding: 10px 12px;
  border-radius: 6px;
}

.qr-preview-label {
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 4px;
}

.qr-preview p {
  margin: 0;
  font-size: 12px;
  color: #475569;
  line-height: 1.5;
  word-break: break-word;
}

/* ── 竞品 ── */
.competitors-section {
  padding: 24px 40px;
  border-bottom: 1px solid #eee;
}

.competitor-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.competitor-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.competitor-name {
  width: 120px;
  font-size: 13px;
  font-weight: 600;
  color: #1e2a3a;
}

.competitor-bar {
  flex: 1;
  height: 8px;
  background: #eee;
  border-radius: 4px;
  overflow: hidden;
}

.competitor-fill {
  height: 100%;
  border-radius: 4px;
}

.competitor-fill.strongest { background: #ef4444; }
.competitor-fill.secondary { background: #f59e0b; }
.competitor-fill.tertiary { background: #94a3b8; }

.competitor-stats {
  width: 100px;
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: flex-end;
}

.rank-tag {
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 10px;
  font-weight: 600;
}

.rank-tag.strongest {
  background: #fee2e2;
  color: #dc2626;
}

/* ── 风险 ── */
.risks-section {
  padding: 24px 40px;
  border-bottom: 1px solid #eee;
}

.risk-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.risk-list li {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 13px;
  color: #475569;
}

.risk-bullet {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ef4444;
  margin-top: 6px;
  flex-shrink: 0;
}

/* ── 优化动作 ── */
.actions-section {
  padding: 24px 40px;
}

.actions-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 16px;
  background: #f8fafc;
  border: 1px solid #e6dccb;
  border-radius: 10px;
}

.action-number {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #be123c;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  flex-shrink: 0;
}

.action-content {
  flex: 1;
}

.action-content strong {
  display: block;
  font-size: 14px;
  color: #1e293b;
  margin-bottom: 2px;
}

.action-content p {
  margin: 0;
  font-size: 12px;
  color: #64748b;
}

.action-cta {
  flex-shrink: 0;
}

.cta-btn {
  background: #fde9ec;
  color: #be123c;
  border: 1px solid #bfdbfe;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.cta-btn:hover {
  background: #be123c;
  color: white;
  border-color: #be123c;
}

.report-footer {
  padding: 16px 40px;
  background: #f1f5f9;
  border-bottom-left-radius: 16px;
  border-bottom-right-radius: 16px;
  display: flex;
  justify-content: space-between;
  color: #64748b;
}

.loading-spinner {
  width: 36px;
  height: 36px;
  border: 3px solid #e6dccb;
  border-top-color: #be123c;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin: 0 auto 16px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

@media print {
  .report-page {
    padding: 0;
    min-height: auto;
  }
  .report-toolbar {
    display: none !important;
  }
  .report-container {
    max-height: none;
    box-shadow: none;
    width: 100%;
    max-width: none;
  }
  .export-pdf-btn, .assistant-btn, .back-btn, .action-cta {
    display: none !important;
  }
}
</style>

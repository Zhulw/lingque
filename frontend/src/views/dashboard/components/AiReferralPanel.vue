<template>
  <section class="panel referral-panel">
    <div class="panel-head">
      <div>
        <h3>AI Referral 引流</h3>
        <p>统计 AI 回答引用带来的落地页访问、会话与转化，与可见度指标分开衡量。</p>
      </div>

      <div class="panel-actions">
        <span v-if="loaded" class="referral-badge">
          近 {{ days }} 天 · {{ totals.aiSessions }} 个 AI 会话
        </span>
        <button class="text-btn" type="button" :disabled="loading" @click="load">
          刷新
        </button>
      </div>
    </div>

    <StateView
      v-if="errorMessage"
      state="error"
      title="AI Referral 数据加载失败"
      :description="errorMessage"
      action-text="重试"
      @action="load"
    />

    <div v-if="loading" class="referral-skeleton" aria-busy="true">
      <div class="referral-skeleton-metrics">
        <AppSkeleton v-for="i in 4" :key="i" variant="rect" height="64px" radius="12px" />
      </div>
      <div class="referral-skeleton-two">
        <AppSkeleton variant="rect" height="150px" radius="12px" />
        <AppSkeleton variant="rect" height="150px" radius="12px" />
      </div>
    </div>

    <template v-else-if="overview">
      <div class="referral-metrics">
        <div class="referral-metric">
          <small>AI 会话</small>
          <strong>{{ totals.aiSessions }}</strong>
          <span>总会话 {{ totals.sessions }}</span>
        </div>
        <div class="referral-metric">
          <small>页面浏览</small>
          <strong>{{ totals.pageviews }}</strong>
          <span>来自 AI 引用</span>
        </div>
        <div class="referral-metric">
          <small>转化</small>
          <strong>{{ totals.conversions }}</strong>
          <span>CTA 与咨询意向</span>
        </div>
        <div class="referral-metric">
          <small>转化率</small>
          <strong>{{ totals.conversionRate }}%</strong>
          <span>按会话口径</span>
        </div>
      </div>

      <div class="referral-grid">
        <div class="referral-block">
          <h4>来源平台</h4>
          <div v-if="platforms.length === 0" class="referral-empty">
            暂无来源数据，AI 引用落地页访问后即可在此查看。
          </div>
          <ul v-else class="referral-platforms">
            <li v-for="item in platforms.slice(0, 8)" :key="item.code">
              <div class="platform-line">
                <span class="platform-name">
                  {{ item.name }}
                  <em v-if="item.ai" class="ai-tag">AI</em>
                </span>
                <span class="platform-count">{{ item.sessions }} 会话</span>
              </div>
              <div class="platform-bar">
                <div
                  class="platform-bar-fill"
                  :class="{ ai: item.ai }"
                  :style="{ width: Math.min(item.share, 100) + '%' }"
                ></div>
              </div>
              <div class="platform-sub">
                <span>浏览 {{ item.pageviews }}</span>
                <span>转化 {{ item.conversions }} · {{ item.conversionRate }}%</span>
              </div>
            </li>
          </ul>
        </div>

        <div class="referral-block">
          <h4>近 7 天趋势</h4>
          <div v-if="trendDays.every((t) => t.pageviews === 0 && t.sessions === 0)" class="referral-empty">
            近 7 天暂无 AI 引流流量。
          </div>
          <div v-else class="referral-trend">
            <div
              v-for="(t, i) in trendDays"
              :key="t.date"
              class="trend-col"
              :title="`${t.date}：浏览 ${t.pageviews} · 会话 ${t.sessions}`"
            >
              <div class="trend-bar-wrap">
                <div
                  class="trend-bar"
                  :class="{ active: i === trendDays.length - 1 }"
                  :style="{ height: barHeight(t.pageviews) + '%' }"
                ></div>
              </div>
              <span class="trend-label">{{ shortDate(t.date) }}</span>
            </div>
          </div>
        </div>
      </div>

      <div v-if="topArticles.length > 0" class="referral-block referral-articles">
        <h4>引流落地页 TOP</h4>
        <ol>
          <li v-for="article in topArticles" :key="article.articleId">
            <div class="article-info">
              <span class="article-title" :title="article.title">{{ article.title }}</span>
              <span class="article-meta">
                {{ article.sessions }} 会话 · {{ article.pageviews }} 浏览
                <em v-if="article.conversions > 0">{{ article.conversions }} 转化</em>
              </span>
            </div>
          </li>
        </ol>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  getReferralOverview,
  type ReferralArticleItem,
  type ReferralOverview,
  type ReferralPlatformItem,
  type ReferralTrendPoint
} from '@/api/referral'
import AppSkeleton from '@/components/common/AppSkeleton.vue'
import StateView from '@/components/common/StateView.vue'

const days = 30
const loading = ref(true)
const loaded = ref(false)
const errorMessage = ref('')
const overview = ref<ReferralOverview | null>(null)

const totals = computed(() => overview.value?.totals ?? {
  sessions: 0,
  aiSessions: 0,
  pageviews: 0,
  conversions: 0,
  conversionRate: 0
})
const platforms = computed<ReferralPlatformItem[]>(() => overview.value?.platforms ?? [])
const trend = computed<ReferralTrendPoint[]>(() => overview.value?.trend ?? [])
const topArticles = computed<ReferralArticleItem[]>(() => overview.value?.topArticles ?? [])

const trendDays = computed(() => trend.value.slice(-7))

const maxPageviews = computed(() =>
  Math.max(1, ...trendDays.value.map((t) => t.pageviews))
)

function barHeight(pageviews: number) {
  return Math.max(4, Math.round((pageviews / maxPageviews.value) * 100))
}

function shortDate(date: string) {
  return date.slice(5).replace('-', '/')
}

async function load() {
  loading.value = true
  errorMessage.value = ''

  try {
    overview.value = await getReferralOverview(days)
    loaded.value = true
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : 'AI Referral 数据加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.referral-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.referral-badge {
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--lq-color-primary-soft, #eef0ff);
  color: var(--lq-color-primary, #4f5bff);
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.referral-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.referral-metric {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 14px 16px;
  border: 1px solid var(--lq-color-border, #e8ecf3);
  border-radius: 12px;
  background: var(--lq-color-surface, #fff);
}

.referral-metric small {
  color: var(--muted);
  font-size: 12px;
}

.referral-metric strong {
  font-size: 24px;
  line-height: 1.2;
}

.referral-metric span {
  color: var(--muted);
  font-size: 12px;
}

.referral-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.referral-block {
  border: 1px solid var(--lq-color-border, #e8ecf3);
  border-radius: 12px;
  padding: 14px 16px;
}

.referral-block h4 {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--lq-color-text, #172033);
}

.referral-empty {
  padding: 22px 8px;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
}

.referral-platforms {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.platform-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
}

.platform-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 700;
}

.ai-tag {
  font-style: normal;
  padding: 1px 6px;
  border-radius: 6px;
  background: #e0e7ff;
  color: #4f46e5;
  font-size: 10px;
  font-weight: 800;
}

.platform-count {
  color: var(--muted);
}

.platform-bar {
  height: 6px;
  margin: 6px 0 4px;
  border-radius: 4px;
  background: #eef1f6;
  overflow: hidden;
}

.platform-bar-fill {
  height: 100%;
  border-radius: 4px;
  background: #c7cbe0;
  transition: width 0.4s ease;
}

.platform-bar-fill.ai {
  background: linear-gradient(90deg, var(--lq-color-primary, #4f5bff), #8b5cf6);
}

.platform-sub {
  display: flex;
  justify-content: space-between;
  color: var(--muted);
  font-size: 12px;
}

.referral-trend {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 120px;
}

.trend-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  height: 100%;
}

.trend-bar-wrap {
  flex: 1;
  width: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.trend-bar {
  width: 60%;
  min-height: 4px;
  border-radius: 4px 4px 0 0;
  background: #c7cbe0;
  transition: height 0.4s ease;
}

.trend-bar.active {
  background: linear-gradient(180deg, var(--lq-color-primary, #4f5bff), #8b5cf6);
}

.trend-label {
  color: var(--muted);
  font-size: 11px;
}

.referral-articles ol {
  margin: 0;
  padding: 0 0 0 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.referral-articles li {
  font-size: 13px;
}

.article-info {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.article-title {
  max-width: 60%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
}

.article-meta {
  color: var(--muted);
  white-space: nowrap;
}

.article-meta em {
  font-style: normal;
  color: var(--lq-color-primary, #4f5bff);
  font-weight: 700;
  margin-left: 6px;
}

.referral-skeleton {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.referral-skeleton-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.referral-skeleton-two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

@media (max-width: 1024px) {
  .referral-metrics,
  .referral-skeleton-metrics {
    grid-template-columns: 1fr 1fr;
  }

  .referral-grid,
  .referral-skeleton-two {
    grid-template-columns: 1fr;
  }
}
</style>

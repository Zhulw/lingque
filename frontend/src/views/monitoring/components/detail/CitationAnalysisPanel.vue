<template>
  <section class="panel citation-panel">
    <div class="panel-head citation-head">
      <div>
        <h3>引用来源分析</h3>
        <p>区分“品牌被提及”和“品牌内容被引用”，定位 AI 更信任哪些域名与页面。</p>
      </div>
      <div class="citation-kpis">
        <span><strong>{{ citations.totalCitations }}</strong> 次引用</span>
        <span><strong>{{ citations.uniqueDomains }}</strong> 个域名</span>
        <span><strong>{{ formatRate(citations.ownedCitationRate) }}%</strong> 自有引用份额</span>
        <span><strong>{{ formatRate(citations.responseCitationRate) }}%</strong> 回答含引用</span>
      </div>
    </div>

    <div class="citation-tabs" role="tablist" aria-label="引用分析维度">
      <button v-for="item in tabs" :key="item.key" type="button"
        :class="{ active: activeTab === item.key }" @click="activeTab = item.key">
        {{ item.label }}
      </button>
    </div>

    <div v-if="activeTab === 'domains'" class="citation-table-wrap">
      <table class="citation-table">
        <thead><tr><th>来源域名</th><th>类型</th><th>引用次数</th><th>覆盖回答</th><th>引用份额</th></tr></thead>
        <tbody>
          <tr v-for="item in citations.domains" :key="item.domain">
            <td class="source-name">{{ item.domain }}</td>
            <td><span :class="['source-type', { owned: item.owned }]">{{ item.owned ? '自有域名' : '第三方' }}</span></td>
            <td>{{ item.citationCount }}</td><td>{{ item.responseCount }}</td>
            <td><div class="share-cell"><span :style="{ width: `${Math.min(item.citationShare, 100)}%` }"></span></div>{{ formatRate(item.citationShare) }}%</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-else-if="activeTab === 'urls'" class="citation-table-wrap">
      <table class="citation-table">
        <thead><tr><th>被引用页面</th><th>域名</th><th>类型</th><th>引用次数</th></tr></thead>
        <tbody>
          <tr v-for="item in citations.urls" :key="item.url">
            <td><a :href="item.url" target="_blank" rel="noopener noreferrer" class="source-url">{{ item.url }}</a></td>
            <td>{{ item.domain }}</td>
            <td><span :class="['source-type', { owned: item.owned }]">{{ item.owned ? '自有域名' : '第三方' }}</span></td>
            <td>{{ item.citationCount }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-else class="platform-grid">
      <article v-for="item in citations.platforms" :key="item.provider" class="platform-card">
        <div><strong>{{ providerName(item.provider) }}</strong><span>{{ item.citationCount }} 条来源</span></div>
        <b>{{ formatRate(item.citationRate) }}%</b>
        <small>{{ item.citedAnswerCount }}/{{ item.answerCount }} 个回答包含引用 · {{ item.ownedCitedAnswerCount }} 个引用自有域名</small>
      </article>
    </div>

    <div v-if="citations.totalCitations === 0" class="citation-empty">
      本批次回答未提取到可审计 URL。部分模型可能未启用联网搜索，建议优先使用支持来源引用的模型并检查回答原文。
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { providerName, type CitationAnalysis } from '@/api/visibility'

defineProps<{ citations: CitationAnalysis }>()
const activeTab = ref<'domains' | 'urls' | 'platforms'>('domains')
const tabs = [
  { key: 'domains' as const, label: '域名' },
  { key: 'urls' as const, label: '页面 URL' },
  { key: 'platforms' as const, label: '模型平台' }
]

function formatRate(value?: number) {
  return Number(value || 0).toFixed(2)
}
</script>

<style scoped>
.citation-panel { margin: 18px 0; }
.citation-head { gap: 20px; align-items: flex-start; }
.citation-kpis { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 8px; }
.citation-kpis span { padding: 8px 10px; border-radius: 9px; background: var(--lq-color-surface-soft, #f5f7fb); color: var(--lq-color-text-muted, #657087); font-size: 12px; }
.citation-kpis strong { color: var(--lq-color-text, #1e293b); font-size: 15px; margin-right: 3px; }
.citation-tabs { display: flex; gap: 6px; margin-bottom: 14px; }
.citation-tabs button { border: 1px solid var(--lq-color-border, #e4e9f2); background: var(--lq-color-surface, #fff); color: var(--lq-color-text-muted, #657087); border-radius: 8px; padding: 7px 13px; cursor: pointer; }
.citation-tabs button.active { color: var(--lq-color-primary, #be123c); border-color: var(--lq-color-primary-soft, #bfdbfe); background: var(--lq-color-primary-soft, #fde9ec); }
.citation-table-wrap { overflow-x: auto; }
.citation-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.citation-table th, .citation-table td { padding: 11px 12px; border-bottom: 1px solid var(--lq-color-border-subtle, #f0e9dd); text-align: left; }
.citation-table th { color: var(--lq-color-text-muted, #8490a4); font-weight: 500; background: var(--lq-color-surface-soft, #fafbfc); }
.source-name { color: var(--lq-color-text, #1e293b); font-weight: 600; }
.source-type { display: inline-block; padding: 3px 8px; border-radius: 999px; color: var(--lq-color-text-muted, #64748b); background: var(--lq-color-surface-soft, #f1f5f9); font-size: 11px; }
.source-type.owned { color: var(--lq-color-success, #047857); background: var(--lq-color-success-soft, #f0fdf4); }
.source-url { display: block; max-width: 520px; color: var(--lq-color-primary, #be123c); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.share-cell { display: inline-block; width: 70px; height: 5px; margin-right: 8px; border-radius: 5px; background: var(--lq-color-border-subtle, #e8edf5); vertical-align: middle; overflow: hidden; }
.share-cell span { display: block; height: 100%; background: var(--lq-chart-sky, #4f7cff); }
.platform-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 10px; }
.platform-card { padding: 14px; border: 1px solid var(--lq-color-border-subtle, #e8edf5); border-radius: 10px; }
.platform-card div { display: flex; justify-content: space-between; color: var(--lq-color-text-muted, #8490a4); }
.platform-card div strong { color: var(--lq-color-text, #1e293b); }
.platform-card b { display: block; margin: 12px 0 4px; font-size: 24px; color: var(--lq-color-primary, #be123c); }
.platform-card small { color: var(--lq-color-text-muted, #8490a4); }
.citation-empty { padding: 18px; text-align: center; color: var(--lq-color-text-muted, #8490a4); background: var(--lq-color-surface-soft, #fafbfc); border-radius: 8px; }
@media (max-width: 760px) { .citation-head { display: block; } .citation-kpis { justify-content: flex-start; margin-top: 12px; } }
</style>

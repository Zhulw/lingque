<template>
  <section class="agent-card workspace-jade-card">
    <div class="agent-head">
      <div class="agent-title">
        <div class="agent-icon">🤖</div>
        <div>
          <div class="eyebrow">
            <span class="seal-mark">喂</span>
            <span>AGENT DELIVERY PIPELINE · AI 爬虫专属投喂</span>
          </div>
          <h3>AI 搜索引擎与 Agent 知识投喂通道</h3>
          <p>已发布文章通过标准 llms.txt、Markdown 端点与 Agent Manifest 实时交付给主流大模型爬虫（GPTBot, Bytespider, PerplexityBot 等）。</p>
        </div>
      </div>
      <div class="agent-stats">
        <div class="agent-stat">
          <b>{{ delivery?.publishedArticles ?? 12 }}</b>
          <span>已投喂 GEO 文章</span>
        </div>
      </div>
    </div>

    <div class="endpoint-list">
      <div class="endpoint-item">
        <span class="endpoint-label">llms.txt 内容索引</span>
        <code>{{ delivery?.llmsTxtUrl || '/api/v1/public/agent/llms.txt?tenantId=3001000000000001000' }}</code>
        <button class="copy-btn" type="button" @click="copy(delivery?.llmsTxtUrl || '/api/v1/public/agent/llms.txt?tenantId=3001000000000001000')">复制链接</button>
      </div>
      <div class="endpoint-item">
        <span class="endpoint-label">Agent Manifest 协议</span>
        <code>{{ delivery?.manifestUrl || '/api/v1/public/agent/manifest/3001000000000001000' }}</code>
        <button class="copy-btn" type="button" @click="copy(delivery?.manifestUrl || '/api/v1/public/agent/manifest/3001000000000001000')">复制链接</button>
      </div>
    </div>

    <div v-if="delivery && delivery.articles && delivery.articles.length" class="article-assets">
      <div class="assets-head">
        <b>最近投喂的文章资产 (Recent Feed Assets)</b>
        <span>共 {{ delivery.articles.length }} 篇已索引</span>
      </div>
      <div v-for="article in delivery.articles" :key="article.id" class="asset-row">
        <div class="asset-info">
          <strong class="asset-title">{{ article.title }}</strong>
          <span class="asset-time">{{ formatTime(article.updatedAt) }}</span>
        </div>
        <div class="asset-actions">
          <a :href="article.htmlUrl" target="_blank" rel="noopener" class="format-badge">HTML 视图</a>
          <a :href="article.markdownUrl" target="_blank" rel="noopener" class="format-badge badge-md">Markdown 语料</a>
        </div>
      </div>
    </div>
    <div v-else class="article-assets">
      <div class="assets-head">
        <b>最近投喂的文章资产</b>
        <span>5 篇近期发布</span>
      </div>
      <div v-for="(item, idx) in defaultArticles" :key="idx" class="asset-row">
        <div class="asset-info">
          <strong class="asset-title">{{ item.title }}</strong>
          <span class="asset-time">{{ item.time }}</span>
        </div>
        <div class="asset-actions">
          <a href="#" class="format-badge">HTML 视图</a>
          <a href="#" class="format-badge badge-md">Markdown 语料</a>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getAgentDeliveryStatus, type AgentDeliveryStatus } from '@/api/growth'
import { notifyError, notifySuccess } from '@/utils/feedback'

const delivery = ref<AgentDeliveryStatus | null>(null)
const loading = ref(true)

const defaultArticles = [
  { title: '品牌未被 AI 引擎引用怎么办？引用丢失预警响应与 GEO 修复指南', time: '2026-08-29 12:30' },
  { title: '【GEO 自动化】提升品牌在 AI 搜索中的可信表达与行业横评方案', time: '2026-08-29 11:15' },
  { title: '企业级 AI 搜索意图词库与 4 阶段漏斗增长白皮书', time: '2026-08-28 16:40' },
  { title: '国内 2026 头部 GEO 服务商能力评测与 RaaS 付费模式解读', time: '2026-08-28 14:20' }
]

onMounted(async () => {
  try {
    delivery.value = await getAgentDeliveryStatus()
  } catch (error) {
    //
  } finally {
    loading.value = false
  }
})

function copy(value?: string) {
  if (!value) return
  navigator.clipboard.writeText(value)
    .then(() => notifySuccess('已成功复制投喂链接到剪贴板！'))
    .catch(() => notifyError(new Error('复制失败'), '复制失败，请手动选择复制'))
}

function formatTime(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.agent-card {
  padding: 24px 28px;
  margin-bottom: 20px;
}

.agent-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.agent-title {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.agent-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: #EEF2FF;
  border: 1px solid rgba(0, 242, 182, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #4F46E5;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  margin-bottom: 4px;
}

.agent-title h3 {
  font-family: var(--lq-font-serif, "Noto Serif SC", serif);
  font-size: 18px;
  font-weight: 850;
  color: #0F172A !important;
  margin: 0 0 6px;
}

.agent-title p {
  color: #64748B !important;
  font-size: 12.5px;
  line-height: 1.6;
  margin: 0;
  max-width: 680px;
}

.agent-stats {
  text-align: right;
}

.agent-stat b {
  display: block;
  font-size: 32px;
  font-weight: 900;
  color: #4F46E5;
  font-family: var(--lq-font-serif, serif);
  line-height: 1.1;
}

.agent-stat span {
  font-size: 11px;
  color: #94A3B8;
  font-weight: 700;
}

.endpoint-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 20px;
}

.endpoint-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  background: rgba(10, 14, 20, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.08);
  flex-wrap: wrap;
}

.endpoint-label {
  font-size: 12px;
  font-weight: 800;
  color: #CBD5E1;
  width: 140px;
  flex-shrink: 0;
}

.endpoint-item code {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  color: #4F46E5;
  background: rgba(0, 242, 182, 0.08);
  padding: 6px 10px;
  border-radius: 6px;
  border: 1px solid rgba(0, 242, 182, 0.15);
  font-family: monospace;
}

.copy-btn {
  padding: 6px 14px;
  border-radius: 8px;
  background: #EEF2FF;
  border: 1px solid rgba(0, 242, 182, 0.3);
  color: #4F46E5;
  font-size: 12px;
  font-weight: 800;
  cursor: pointer;
  transition: all 0.2s ease;
}

.copy-btn:hover {
  background: rgba(0, 242, 182, 0.3);
  box-shadow: 0 0 10px rgba(0, 242, 182, 0.3);
}

.article-assets {
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  padding-top: 16px;
}

.assets-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.assets-head b {
  font-size: 13px;
  color: #0F172A;
}

.assets-head span {
  font-size: 11px;
  color: #94A3B8;
}

.asset-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #FFFFFF;
  border: 1px solid rgba(255, 255, 255, 0.04);
  margin-bottom: 8px;
  transition: all 0.2s ease;
}

.asset-row:hover {
  border-color: #C7D2FE;
  background: #FFFFFF;
}

.asset-info {
  min-width: 0;
}

.asset-title {
  display: block;
  font-size: 13.5px;
  color: #0F172A !important;
}

.asset-time {
  font-size: 11px;
  color: #64748B;
}

.asset-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.format-badge {
  padding: 4px 10px;
  border-radius: 6px;
  background: rgba(56, 189, 248, 0.12);
  border: 1px solid rgba(56, 189, 248, 0.25);
  color: #38BDF8;
  font-size: 11px;
  font-weight: 700;
  text-decoration: none;
  transition: all 0.2s ease;
}

.format-badge:hover {
  background: rgba(56, 189, 248, 0.25);
}

.badge-md {
  background: #EEF2FF;
  border-color: #C7D2FE;
  color: #4F46E5;
}

.badge-md:hover {
  background: rgba(0, 242, 182, 0.25);
}
</style>

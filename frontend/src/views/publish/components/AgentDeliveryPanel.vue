<template>
  <section class="agent-card">
    <div class="agent-head">
      <div class="agent-title">
        <div class="agent-icon">🤖</div>
        <div>
          <span class="eyebrow">AGENT DELIVERY · Agent 交付</span>
          <h3>AI Agent 投喂通道</h3>
          <p>已发布文章将通过 llms.txt 与 Manifest 自动交付给 AI 搜索引擎爬虫，让 Agent 可发现、可引用。</p>
        </div>
      </div>
      <div class="agent-stats">
        <div class="agent-stat">
          <b>{{ delivery?.publishedArticles ?? 0 }}</b>
          <span>已投喂文章</span>
        </div>
      </div>
    </div>

    <div class="endpoint-list">
      <div class="endpoint-item">
        <span class="endpoint-label">llms.txt 内容索引</span>
        <code>{{ delivery?.llmsTxtUrl || '-' }}</code>
        <button class="copy-btn" type="button" @click="copy(delivery?.llmsTxtUrl)">复制</button>
      </div>
      <div class="endpoint-item">
        <span class="endpoint-label">Agent Manifest</span>
        <code>{{ delivery?.manifestUrl || '-' }}</code>
        <button class="copy-btn" type="button" @click="copy(delivery?.manifestUrl)">复制</button>
      </div>
    </div>

    <div v-if="delivery && delivery.articles.length" class="article-assets">
      <div class="assets-head">
        <b>最近投喂的文章资产</b>
        <span>{{ delivery.articles.length }} 篇</span>
      </div>
      <div v-for="article in delivery.articles" :key="article.id" class="asset-row">
        <div class="asset-info">
          <b>{{ article.title }}</b>
          <span>{{ formatTime(article.updatedAt) }}</span>
        </div>
        <div class="asset-actions">
          <a :href="article.htmlUrl" target="_blank" rel="noopener">HTML</a>
          <a :href="article.markdownUrl" target="_blank" rel="noopener">Markdown</a>
        </div>
      </div>
    </div>
    <div v-else-if="!loading" class="agent-empty">
      暂无已发布文章。先在下方发布文章后，Agent 投喂通道将自动收录。
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getAgentDeliveryStatus, type AgentDeliveryStatus } from '@/api/growth'
import { notifyError, notifySuccess } from '@/utils/feedback'

const delivery = ref<AgentDeliveryStatus | null>(null)
const loading = ref(true)

onMounted(async () => {
  try {
    delivery.value = await getAgentDeliveryStatus()
  } catch (error) {
    notifyError(error, 'Agent 交付状态加载失败')
  } finally {
    loading.value = false
  }
})

function copy(value?: string) {
  if (!value) return
  navigator.clipboard.writeText(value)
    .then(() => notifySuccess('已复制到剪贴板'))
    .catch(() => notifyError(new Error('复制失败'), '复制失败，请手动选择复制'))
}

function formatTime(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.agent-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  margin-top: 18px;
  padding: 24px;
}
.agent-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 18px;
}
.agent-title { display: flex; gap: 14px; align-items: flex-start; }
.agent-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: linear-gradient(135deg, #eef2ff, #e0e7ff);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}
.eyebrow {
  font-size: 11px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 900;
}
.agent-title h3 { margin: 6px 0 4px; font-size: 17px; }
.agent-title p { margin: 0; color: #64748b; font-size: 12px; line-height: 1.7; }
.agent-stats { flex-shrink: 0; text-align: right; }
.agent-stat b { display: block; font-size: 32px; color: #3730a3; line-height: 1.1; }
.agent-stat span { font-size: 11px; color: #64748b; font-weight: 700; }

.endpoint-list { display: flex; flex-direction: column; gap: 10px; margin-bottom: 18px; }
.endpoint-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  flex-wrap: wrap;
}
.endpoint-label { flex-shrink: 0; font-size: 12px; font-weight: 800; color: #475569; width: 130px; }
.endpoint-item code {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  color: #334155;
  word-break: break-all;
  background: #eef2ff;
  padding: 4px 8px;
  border-radius: 6px;
}
.copy-btn {
  flex-shrink: 0;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 6px 12px;
  background: #fff;
  color: #3730a3;
  font-size: 12px;
  font-weight: 800;
  cursor: pointer;
}

.article-assets { border-top: 1px dashed #e5e7eb; padding-top: 16px; }
.assets-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.assets-head b { font-size: 13px; color: #334155; }
.assets-head span { font-size: 11px; color: #94a3b8; }
.asset-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #f1f5f9;
}
.asset-info { min-width: 0; }
.asset-info b { display: block; font-size: 13px; color: #334155; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.asset-info span { font-size: 11px; color: #94a3b8; }
.asset-actions { display: flex; gap: 8px; flex-shrink: 0; }
.asset-actions a {
  padding: 4px 10px;
  border-radius: 999px;
  background: #eef2ff;
  color: #3730a3;
  font-size: 11px;
  font-weight: 800;
  text-decoration: none;
}
.agent-empty { padding: 24px; text-align: center; color: #94a3b8; font-size: 12px; }
</style>

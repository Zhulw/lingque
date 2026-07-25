<template>
  <div class="shopping-tracking-page">
    <div class="page-header">
      <h1>AI 购物搜索追踪</h1>
      <p>追踪品牌在AI购物场景（如ChatGPT Shopping、Amazon Rufus）中的出现情况</p>
    </div>

    <div class="search-form">
      <div class="form-group">
        <label>选择平台</label>
        <div class="platform-chips">
          <label v-for="platform in availablePlatforms" :key="platform.value" class="platform-chip">
            <input type="checkbox" v-model="selectedPlatforms" :value="platform.value" />
            <span>{{ platform.label }}</span>
          </label>
        </div>
      </div>

      <div class="form-group">
        <label>搜索关键词</label>
        <input type="text" v-model="keywordsInput" placeholder="输入关键词，用逗号分隔" />
      </div>

      <div class="form-group">
        <label>品牌名称</label>
        <input type="text" v-model="brandName" placeholder="输入要追踪的品牌名称" />
      </div>

      <button class="btn btn-dark" @click="handleTrack" :disabled="loading || !canTrack">
        {{ loading ? '追踪中...' : '开始追踪' }}
      </button>
    </div>

    <div v-if="insights" class="insights-cards">
      <div class="insight-card">
        <span class="insight-icon">🔍</span>
        <div class="insight-content">
          <p>总追踪次数</p>
          <strong>{{ insights.totalTracked }}</strong>
        </div>
      </div>
      <div class="insight-card">
        <span class="insight-icon">✅</span>
        <div class="insight-content">
          <p>品牌出现次数</p>
          <strong>{{ insights.appearedCount }}</strong>
        </div>
      </div>
      <div class="insight-card">
        <span class="insight-icon">📊</span>
        <div class="insight-content">
          <p>可见度</p>
          <strong>{{ insights.visibilityRate.toFixed(1) }}%</strong>
        </div>
      </div>
    </div>

    <div v-if="trackingResults.length > 0" class="results-section">
      <h3>追踪结果</h3>
      <div class="results-grid">
        <div v-for="(item, index) in trackingResults" :key="index" class="result-card">
          <div class="result-header">
            <span class="platform-tag">{{ getPlatformLabel(item.platform) }}</span>
            <span class="status-tag" :class="item.appeared ? 'success' : 'fail'">
              {{ item.appeared ? '✓ 出现' : '✗ 未出现' }}
            </span>
          </div>
          <div class="result-keyword">{{ item.keyword }}</div>
          <div v-if="item.appeared" class="result-details">
            <div class="detail-row">
              <span>排名位置:</span>
              <span class="value">{{ item.position > 0 ? '第' + item.position + '位' : '未知' }}</span>
            </div>
            <div class="detail-row">
              <span>提及类型:</span>
              <span class="value">{{ getMentionTypeLabel(item.mentionType) }}</span>
            </div>
          </div>
          <div v-else-if="item.error" class="result-error">
            错误: {{ item.error }}
          </div>
        </div>
      </div>
    </div>

    <div v-if="history.length > 0" class="history-section">
      <h3>追踪历史</h3>
      <table class="history-table">
        <thead>
          <tr>
            <th>平台</th>
            <th>关键词</th>
            <th>品牌</th>
            <th>出现</th>
            <th>位置</th>
            <th>类型</th>
            <th>时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(item, index) in history" :key="index">
            <td>{{ getPlatformLabel(item.platform) }}</td>
            <td>{{ item.keyword }}</td>
            <td>{{ item.brandName }}</td>
            <td>{{ item.appeared ? '✓' : '✗' }}</td>
            <td>{{ item.position || '-' }}</td>
            <td>{{ getMentionTypeLabel(item.mentionType) }}</td>
            <td>{{ formatDate(item.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import {
  trackShoppingSearch, getTrackingHistory, getShoppingInsights,
  type TrackingItem, type TrackingHistoryResponse, type ShoppingInsights, type ShoppingTrackingRequest
} from '@/api/shoppingTracking'
import { getCurrentBrand } from '@/api/brand'

const availablePlatforms = [
  { value: 'chatgpt_shopping', label: 'ChatGPT Shopping' },
  { value: 'amazon_rufus', label: 'Amazon Rufus' },
  { value: 'bing_chat_shopping', label: 'Bing Chat Shopping' },
  { value: 'google_shopping', label: 'Google Shopping' }
]

const selectedPlatforms = ref<string[]>([])
const keywordsInput = ref('')
const brandName = ref('')
const loading = ref(false)
const trackingResults = ref<TrackingItem[]>([])
const history = ref<TrackingHistoryResponse[]>([])
const insights = ref<ShoppingInsights | null>(null)

const canTrack = computed(() => {
  return selectedPlatforms.value.length > 0 && keywordsInput.value.trim() && brandName.value.trim()
})

function getPlatformLabel(platform: string) {
  return availablePlatforms.find(p => p.value === platform)?.label || platform
}

function getMentionTypeLabel(type: string) {
  const labels: Record<string, string> = {
    'recommended': '推荐',
    'best': '最佳',
    'compared': '比较',
    'reviewed': '评测',
    'mentioned': '提及',
    'none': '无',
    'error': '错误',
    'no_provider': '无引擎'
  }
  return labels[type] || type
}

function formatDate(dateStr: string) {
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

async function handleTrack() {
  if (!canTrack.value) return

  loading.value = true
  trackingResults.value = []

  try {
    const keywords = keywordsInput.value.split(',').map(k => k.trim()).filter(k => k)
    const request: ShoppingTrackingRequest = {
      platforms: selectedPlatforms.value,
      keywords,
      brandName: brandName.value
    }

    const result = await trackShoppingSearch(request)
    trackingResults.value = result.results
    await loadInsights()
    await loadHistory()
  } catch (e) {
    console.warn('追踪失败:', e)
  } finally {
    loading.value = false
  }
}

async function loadInsights() {
  try {
    insights.value = await getShoppingInsights()
  } catch (e) {
    console.warn('加载洞察数据失败:', e)
  }
}

async function loadHistory() {
  try {
    history.value = await getTrackingHistory(undefined, 20)
  } catch (e) {
    console.warn('加载历史记录失败:', e)
  }
}

onMounted(async () => {
  try {
    const brand = await getCurrentBrand()
    if (brand?.brandName) {
      brandName.value = brand.brandName
    }
  } catch { /* ignore */ }
  loadInsights()
  loadHistory()
})
</script>

<style scoped>
.shopping-tracking-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
}

.page-header {
  margin-bottom: 24px;
}

.page-header h1 {
  margin: 0;
  font-size: 24px;
  color: #0f172a;
}

.page-header p {
  margin: 4px 0 0;
  color: #64748b;
}

.search-form {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  padding: 24px;
  border-radius: 16px;
  background: #fff;
  margin-bottom: 24px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-group label {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.form-group input {
  padding: 10px 14px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.form-group input:focus {
  border-color: #0f766e;
}

.platform-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.platform-chip {
  display: flex;
  align-items: center;
  padding: 6px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 999px;
  font-size: 12px;
  cursor: pointer;
  background: #fff;
  transition: all 0.2s;
}

.platform-chip:hover {
  border-color: #0f766e;
}

.platform-chip input[type="checkbox"] {
  margin-right: 6px;
  accent-color: #0f766e;
}

.search-form button {
  align-self: flex-end;
  padding: 10px 24px;
}

.insights-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-bottom: 24px;
}

.insight-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-radius: 14px;
  background: #fff;
}

.insight-icon {
  font-size: 24px;
}

.insight-content p {
  margin: 0;
  font-size: 12px;
  color: #64748b;
}

.insight-content strong {
  font-size: 22px;
  color: #0f172a;
}

.results-section, .history-section {
  margin-bottom: 24px;
}

.results-section h3, .history-section h3 {
  margin: 0 0 16px;
  font-size: 16px;
  color: #0f172a;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.result-card {
  padding: 16px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.platform-tag {
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #64748b;
}

.status-tag {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 999px;
}

.status-tag.success {
  background: #d1fae5;
  color: #047857;
}

.status-tag.fail {
  background: #fee2e2;
  color: #dc2626;
}

.result-keyword {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  margin-bottom: 10px;
}

.result-details {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #64748b;
}

.detail-row .value {
  color: #0f172a;
  font-weight: 500;
}

.result-error {
  font-size: 12px;
  color: #ef4444;
}

.history-table {
  width: 100%;
  border-collapse: collapse;
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
}

.history-table th, .history-table td {
  padding: 12px 16px;
  text-align: left;
  border-bottom: 1px solid #f1f5f9;
}

.history-table th {
  background: #f8fafc;
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
}

.history-table td {
  font-size: 13px;
  color: #334155;
}

@media (max-width: 1024px) {
  .search-form {
    grid-template-columns: repeat(2, 1fr);
  }

  .results-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .search-form {
    grid-template-columns: 1fr;
  }

  .insights-cards {
    grid-template-columns: 1fr;
  }

  .results-grid {
    grid-template-columns: 1fr;
  }

  .history-table {
    overflow-x: auto;
  }
}
</style>
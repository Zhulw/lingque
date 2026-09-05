<template>
  <div class="publish-page">
    <PublishHero @refresh="loadArticles" />

    <AgentDeliveryPanel />

    <MultiChannelPublishPanel :article="matrixArticle" @close="matrixArticle = null" />

    <section class="publish-card">
      <div class="card-head">
        <div>
          <h2>待发布文章</h2>
          <p>优先发布知识增强生成、质量评分较高、已人工检查过的文章。</p>
        </div>
        <div class="card-actions">
          <router-link class="platform-link" to="/workspace/publish/platforms">管理平台账号</router-link>
          <label class="select-all-label" v-if="selectableArticles.length > 0">
            <input
              type="checkbox"
              :checked="allSelected"
              @change="toggleSelectAll"
            />
            全选 {{ selectableArticles.length }} 篇
          </label>
          <button
            v-if="selectedIds.size > 0"
            class="batch-btn"
            type="button"
            :disabled="batchPublishing"
            @click="batchPublish"
          >
            {{ batchPublishing ? '批量发布中...' : `批量发布 (${selectedIds.size})` }}
          </button>
        </div>
      </div>

      <PublishFilterBar
        v-model="keyword"
        v-model:publish-status="publishStatus"
        @search="loadArticles"
      />

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="filteredArticles.length === 0" class="empty">暂无文章。请先在内容工坊生成并保存文章草稿。</div>

      <PublishArticleList
        v-else
        :articles="filteredArticles"
        :publishing-id="publishingId"
        :selected-ids="selectedIds"
        @publish="publishArticle"
        @matrix-publish="matrixArticle = $event"
        @predict="predict"
        @toggle-select="toggleSelect"
      />

      <p v-if="message" class="success-text">{{ message }}</p>
      <p v-if="errorText" class="error-text">{{ errorText }}</p>
    </section>

    <section v-if="prediction" class="publish-card predict-panel">
      <div class="predict-head">
        <div>
          <span>PRE-PUBLISH PREDICTION · 发布前效果预测</span>
          <h3>{{ prediction.article.title }}</h3>
        </div>
        <button class="close-btn" type="button" @click="closePrediction">关闭</button>
      </div>
      <div class="predict-score">
        <strong>{{ prediction.result.score }}</strong>
        <span>/ 100 引用潜力评分 · AI 引用概率约 {{ prediction.result.estimatedCitationProbability }}%（{{ levelLabel(prediction.result.level) }}）</span>
      </div>
      <p class="predict-methodology">{{ prediction.result.methodology }}</p>
      <ul class="predict-checks">
        <li v-for="check in prediction.result.checks" :key="check.key" :class="{ passed: check.passed }">
          <b>{{ check.label }}</b>
          <span>{{ check.evidence }}</span>
          <em>{{ check.score }}/{{ check.maxScore }}</em>
        </li>
      </ul>
      <div v-if="prediction.result.matchedPrompts.length" class="predict-block">
        <b>命中的真实用户问题</b>
        <span v-for="q in prediction.result.matchedPrompts" :key="q">{{ q }}</span>
      </div>
      <div v-if="prediction.result.recommendations.length" class="predict-block">
        <b>发布前建议</b>
        <p v-for="(rec, i) in prediction.result.recommendations" :key="i">{{ i + 1 }}. {{ rec }}</p>
      </div>
      <p v-if="predicting" class="predict-loading">正在分析结构与证据...</p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { ArticleListItem } from '@/api/content'

import PublishArticleList from './components/PublishArticleList.vue'
import PublishFilterBar from './components/PublishFilterBar.vue'
import PublishHero from './components/PublishHero.vue'
import AgentDeliveryPanel from './components/AgentDeliveryPanel.vue'
import MultiChannelPublishPanel from './components/MultiChannelPublishPanel.vue'
import { usePublishPage } from './composables/usePublishPage'

const {
  filteredArticles,
  keyword,
  publishStatus,
  loading,
  publishingId,
  batchPublishing,
  selectedIds,
  allSelected,
  selectableArticles,
  message,
  errorText,
  predicting,
  prediction,
  loadArticles,
  publishArticle,
  predict,
  closePrediction,
  toggleSelect,
  toggleSelectAll,
  batchPublish
} = usePublishPage()

const matrixArticle = ref<ArticleListItem | null>(null)
const route = useRoute()
const router = useRouter()

function levelLabel(level: string) {
  return level === 'high' ? '高' : level === 'medium' ? '中' : '低'
}

onMounted(async () => {
  await loadArticles()
  const oauthResult = String(route.query.oauth || '')
  if (oauthResult === 'success') {
    ElMessage.success(`${String(route.query.platform || '平台')} 授权成功，请打开矩阵发布选择账号`)
    if (window.opener && window.opener !== window) {
      window.opener.postMessage({ source: 'lingque-oauth', result: 'success', platform: String(route.query.platform || '') }, window.location.origin)
      window.close()
      return
    }
    router.replace({ query: {} })
  } else if (oauthResult === 'error') {
    ElMessage.error(String(route.query.message || '平台授权失败，请重试'))
    if (window.opener && window.opener !== window) {
      window.opener.postMessage({ source: 'lingque-oauth', result: 'error', platform: String(route.query.platform || ''), message: String(route.query.message || '') }, window.location.origin)
      window.close()
      return
    }
    router.replace({ query: {} })
  }
})
</script>

<style scoped>
.publish-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}

.publish-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  margin-top: 18px;
  padding: 24px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 18px;
  gap: 16px;
}

.card-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}

.platform-link {
  display: inline-flex;
  align-items: center;
  min-height: 38px;
  padding: 0 14px;
  border: 1px solid #dfe4f1;
  border-radius: 11px;
  background: #f7f8ff;
  color: #5148c7;
  font-size: 13px;
  font-weight: 850;
  text-decoration: none;
  transition: border-color .2s ease, background .2s ease, transform .2s ease;
}

.platform-link:hover {
  border-color: #b8b4f2;
  background: #f0efff;
  transform: translateY(-1px);
}

.select-all-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 800;
  color: #475569;
  cursor: pointer;
}

.select-all-label input[type="checkbox"] {
  width: 18px;
  height: 18px;
  cursor: pointer;
  accent-color: #2a1a12;
}

.batch-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  padding: 12px 18px;
  background: #2a1a12;
  color: #ffffff;
}

.batch-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

h2,
p {
  margin: 0;
}

.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.empty {
  padding: 36px;
  text-align: center;
  color: #64748b;
}

.success-text {
  margin-top: 16px;
  color: #047857;
  font-weight: 900;
}

.error-text {
  margin-top: 16px;
  color: #dc2626;
  font-weight: 900;
}

.predict-panel {
  margin-top: 18px;
}

.predict-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 14px;
}

.predict-head span {
  color: #64748b;
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.1em;
}

.predict-head h3 {
  margin: 8px 0 0;
  font-size: 18px;
  line-height: 1.5;
}

.close-btn {
  flex-shrink: 0;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 8px 14px;
  background: #ffffff;
  color: #475569;
  font-weight: 800;
  cursor: pointer;
}

.predict-score {
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding: 16px;
  border-radius: 14px;
  background: linear-gradient(135deg, #fde9ec, #f8fafc);
}

.predict-score strong {
  font-size: 40px;
  color: #2a1a12;
}

.predict-score span {
  color: #475569;
  font-size: 13px;
  font-weight: 800;
}

.predict-methodology {
  margin: 12px 0 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.7;
}

.predict-checks {
  list-style: none;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin: 16px 0 0;
  padding: 0;
}

.predict-checks li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid #f3d0ca;
  border-radius: 12px;
  background: #fff5f3;
  font-size: 12px;
}

.predict-checks li.passed {
  border-color: #d1fae5;
  background: #f0fdf4;
}

.predict-checks li b {
  flex-shrink: 0;
}

.predict-checks li span {
  flex: 1;
  min-width: 0;
  color: #64748b;
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.predict-checks li em {
  flex-shrink: 0;
  font-style: normal;
  font-weight: 900;
  color: #b45309;
}

.predict-checks li.passed em {
  color: #047857;
}

.predict-block {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-top: 16px;
}

.predict-block b {
  width: 100%;
  color: #334155;
  font-size: 13px;
}

.predict-block span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #fde9ec;
  color: #3730a3;
  font-size: 12px;
  font-weight: 800;
}

.predict-block p {
  width: 100%;
  color: #475569;
  font-size: 12px;
  line-height: 1.7;
}

.predict-loading {
  margin-top: 14px;
  color: #64748b;
  font-size: 12px;
  font-weight: 800;
}

@media (max-width: 900px) {
  .predict-checks {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .card-head {
    flex-direction: column;
  }

  .card-actions {
    flex-wrap: wrap;
  }
}
</style>

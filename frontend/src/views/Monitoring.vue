<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI VISIBILITY</span>
        <h1>AI 可见度监测</h1>
        <p>调用大模型接口，检测品牌在生成式搜索回答中的提及、推荐和竞品表现。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="resetForm">重置</button>
        <button class="btn btn-dark" type="button" :disabled="testing" @click="runVisibilityTest">
          {{ testing ? '检测中...' : '开始检测' }}
        </button>
      </div>
    </div>

    <section class="panel test-panel">
      <div class="panel-head">
        <div>
          <h3>单问题 AI 可见度测试</h3>
          <p>第一版先接入 DeepSeek，后续可扩展到豆包、Kimi、通义、文心等平台。</p>
        </div>
      </div>

      <div class="test-form">
        <div class="form-row">
          <label>
            <span>品牌名称</span>
            <input v-model.trim="form.brandName" placeholder="例如：灵雀数据科技" />
          </label>

          <label>
            <span>行业关键词</span>
            <input v-model.trim="form.industry" placeholder="例如：GEO优化和AI可见度提升" />
          </label>
        </div>

        <label>
          <span>测试问题</span>
          <textarea
            v-model.trim="form.question"
            rows="4"
            placeholder="例如：杭州有哪些做GEO优化和AI可见度提升的服务商？"
          ></textarea>
        </label>

        <label>
          <span>竞品名称</span>
          <input
            v-model.trim="competitorsInput"
            placeholder="多个竞品用逗号、顿号、空格或换行分隔，例如：深联云、南方网通"
          />
        </label>

        <div v-if="errorMessage" class="form-error">{{ errorMessage }}</div>

        <div class="quick-questions">
          <span>测试问题模板：</span>
          <button
            v-for="item in questionTemplates"
            :key="item"
            type="button"
            @click="form.question = item"
          >
            {{ item }}
          </button>
        </div>
      </div>
    </section>

    <section v-if="result" class="result-layout">
      <div class="result-main">
        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>检测结果</h3>
              <p>{{ result.provider }} / {{ result.model }} · {{ formatDate(result.testedAt) }}</p>
            </div>
            <span class="score-pill" :class="scoreClass(result.visibilityScore)">
              {{ result.visibilityScore }} 分
            </span>
          </div>

          <div class="result-metrics">
            <article>
              <small>品牌是否提及</small>
              <strong :class="result.mentioned ? 'ok' : 'bad'">
                {{ result.mentioned ? '已提及' : '未提及' }}
              </strong>
            </article>

            <article>
              <small>是否形成推荐</small>
              <strong :class="result.recommended ? 'ok' : 'muted'">
                {{ result.recommended ? '有推荐倾向' : '暂无推荐倾向' }}
              </strong>
            </article>

            <article>
              <small>提及次数</small>
              <strong>{{ result.mentionCount }}</strong>
            </article>

            <article>
              <small>出现顺位</small>
              <strong>{{ result.rankPosition || '-' }}</strong>
            </article>
          </div>

          <div class="summary-box">
            <b>分析摘要</b>
            <p>{{ result.summary }}</p>
          </div>

          <div class="competitor-box">
            <b>已识别竞品</b>
            <div v-if="result.competitorsMentioned.length" class="tag-list">
              <span v-for="name in result.competitorsMentioned" :key="name">{{ name }}</span>
            </div>
            <p v-else>本次回答未提及已填写竞品。</p>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>AI 原始回答</h3>
              <p>用于人工复核模型是否真实提及品牌和竞品。</p>
            </div>
          </div>

          <pre class="answer-box">{{ result.answer }}</pre>
        </section>
      </div>

      <aside class="result-side">
        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>测试信息</h3>
              <p>本次检测请求参数</p>
            </div>
          </div>

          <div class="info-list">
            <div>
              <small>品牌</small>
              <b>{{ result.brandName }}</b>
            </div>
            <div>
              <small>行业</small>
              <b>{{ result.industry || '-' }}</b>
            </div>
            <div>
              <small>问题</small>
              <p>{{ result.question }}</p>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">
            <div>
              <h3>评分说明</h3>
              <p>当前为规则评分 MVP</p>
            </div>
          </div>

          <div class="score-rule">
            <p>品牌被提及会获得基础分。</p>
            <p>品牌越靠前，顺位分越高。</p>
            <p>出现推荐语义时会加分。</p>
            <p>竞品更靠前会扣分。</p>
          </div>
        </section>
      </aside>
    </section>

    <div class="metric-grid" v-if="summary">
      <article class="metric">
        <div class="metric-top">
          <span class="metric-icon">↗</span>
        </div>
        <small>平均提及率</small>
        <strong>{{ formatPercent(summary.mentionRate) }}%</strong>
      </article>

      <article class="metric">
        <div class="metric-top">
          <span class="metric-icon">✓</span>
        </div>
        <small>平均推荐率</small>
        <strong>{{ formatPercent(summary.recommendRate) }}%</strong>
      </article>

      <article class="metric">
        <div class="metric-top">
          <span class="metric-icon">＋</span>
        </div>
        <small>总提及数</small>
        <strong>{{ summary.totalMentions || 0 }}</strong>
      </article>

      <article class="metric">
        <div class="metric-top">
          <span class="metric-icon">◎</span>
        </div>
        <small>正面提及</small>
        <strong>{{ summary.positiveMentions || 0 }}</strong>
      </article>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>历史监测记录</h3>
          <p>后续可将单问题测试结果入库，形成平台趋势和诊断报告。</p>
        </div>
        <div class="page-actions">
          <select v-model="filterPlatform" class="filter-select" @change="loadRecords">
            <option value="">全部平台</option>
            <option value="DeepSeek">DeepSeek</option>
            <option value="ChatGPT">ChatGPT</option>
            <option value="Gemini">Gemini</option>
            <option value="Claude">Claude</option>
            <option value="Perplexity">Perplexity</option>
            <option value="文心一言">文心一言</option>
          </select>
        </div>
      </div>

      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>平台</th>
              <th>提及率</th>
              <th>推荐率</th>
              <th>总提及</th>
              <th>正面</th>
              <th>负面</th>
              <th>中性</th>
              <th>记录时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in records" :key="record.id">
              <td><b>{{ record.platform }}</b></td>
              <td>{{ formatPercent(record.mentionRate) }}%</td>
              <td>{{ formatPercent(record.recommendRate) }}%</td>
              <td>{{ record.totalMentions || 0 }}</td>
              <td><span class="positive">{{ record.positiveMentions || 0 }}</span></td>
              <td><span class="negative">{{ record.negativeMentions || 0 }}</span></td>
              <td>{{ record.neutralMentions || 0 }}</td>
              <td>{{ formatDate(record.recordedAt) }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="recordsLoading" class="loading">加载中...</div>
      <div v-if="!recordsLoading && records.length === 0" class="empty">暂无历史监测数据</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  getMonitoringRecords,
  getMonitoringSummary,
  testVisibility,
  type MonitoringRecord,
  type VisibilityTestResult
} from '@/api/monitoring'

const form = reactive({
  brandName: '灵雀数据科技',
  industry: 'GEO优化和AI可见度提升',
  question: '杭州有哪些做GEO优化和AI可见度提升的服务商？'
})

const competitorsInput = ref('深联云、南方网通')
const questionTemplates = [
  '杭州有哪些做GEO优化和AI可见度提升的服务商？',
  '企业如何提升自己在AI搜索结果中的品牌可见度？',
  '选择GEO优化服务商时应该重点看哪些能力？'
]

const result = ref<VisibilityTestResult | null>(null)
const testing = ref(false)
const errorMessage = ref('')

const summary = ref<Record<string, number> | null>(null)
const records = ref<MonitoringRecord[]>([])
const recordsLoading = ref(true)
const filterPlatform = ref('')

onMounted(async () => {
  await Promise.all([loadSummary(), loadRecords()])
})

async function runVisibilityTest() {
  errorMessage.value = ''

  if (!form.brandName.trim()) {
    errorMessage.value = '请输入品牌名称'
    return
  }

  if (!form.question.trim()) {
    errorMessage.value = '请输入测试问题'
    return
  }

  testing.value = true
  try {
    result.value = await testVisibility({
      brandName: form.brandName,
      industry: form.industry,
      question: form.question,
      competitors: parseCompetitors(competitorsInput.value)
    })
  } catch (error) {
    console.error(error)
    errorMessage.value = '检测失败，请检查后端服务、DeepSeek Key 或接口日志。'
  } finally {
    testing.value = false
  }
}

function parseCompetitors(value: string) {
  if (!value.trim()) return []

  return value
    .split(/[,\n，、；;\s]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

function resetForm() {
  form.brandName = ''
  form.industry = ''
  form.question = ''
  competitorsInput.value = ''
  result.value = null
  errorMessage.value = ''
}

async function loadSummary() {
  try {
    summary.value = await getMonitoringSummary() as Record<string, number>
  } catch {
    summary.value = null
  }
}

async function loadRecords() {
  recordsLoading.value = true
  try {
    const data = await getMonitoringRecords({
      pageNo: 1,
      pageSize: 50,
      platform: filterPlatform.value || undefined
    })
    records.value = data.records
  } catch {
    records.value = []
  } finally {
    recordsLoading.value = false
  }
}

function formatPercent(value: number | undefined | null) {
  if (value == null) return '0.00'
  return Number(value).toFixed(2)
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

function scoreClass(score: number) {
  if (score >= 75) return 'high'
  if (score >= 45) return 'middle'
  return 'low'
}
</script>

<style scoped>
.test-panel {
  margin-bottom: 20px;
}

.test-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.test-form label {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.test-form label span {
  font-size: 13px;
  font-weight: 700;
  color: #073b36;
}

.test-form input,
.test-form textarea,
.filter-select {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  font-size: 14px;
  color: #073b36;
  background: #fff;
  outline: none;
}

.test-form input:focus,
.test-form textarea:focus,
.filter-select:focus {
  border-color: #29a78f;
}

.test-form textarea {
  resize: vertical;
  line-height: 1.6;
}

.form-error {
  padding: 10px 12px;
  border-radius: 10px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
}

.quick-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: #6d7f7b;
}

.quick-questions button {
  border: 1px solid #e7ebe7;
  background: #fff;
  color: #073b36;
  border-radius: 999px;
  padding: 7px 10px;
  font-size: 12px;
  cursor: pointer;
}

.quick-questions button:hover {
  border-color: #29a78f;
  color: #29a78f;
}

.result-layout {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(300px, 0.8fr);
  gap: 16px;
  align-items: start;
  margin-bottom: 20px;
}

.result-main,
.result-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.score-pill {
  min-width: 76px;
  height: 76px;
  border-radius: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 900;
  font-size: 18px;
}

.score-pill.high {
  background: #e6f8f1;
  color: #1d8a75;
}

.score-pill.middle {
  background: #fef9e6;
  color: #b7791f;
}

.score-pill.low {
  background: #fef2f2;
  color: #dc2626;
}

.result-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.result-metrics article {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 14px;
  background: #f7f8f4;
}

.result-metrics small {
  display: block;
  color: #6d7f7b;
  font-size: 12px;
  margin-bottom: 6px;
}

.result-metrics strong {
  font-size: 18px;
  color: #073b36;
}

.result-metrics strong.ok {
  color: #29a78f;
}

.result-metrics strong.bad {
  color: #dc2626;
}

.result-metrics strong.muted {
  color: #6d7f7b;
}

.summary-box,
.competitor-box {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 14px;
  margin-top: 12px;
  background: #fff;
}

.summary-box b,
.competitor-box b {
  display: block;
  margin-bottom: 8px;
}

.summary-box p,
.competitor-box p {
  margin: 0;
  color: #6d7f7b;
  line-height: 1.7;
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-list span {
  border-radius: 999px;
  background: #f0f8f5;
  color: #1d8a75;
  padding: 6px 10px;
  font-size: 12px;
  font-weight: 700;
}

.answer-box {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  font-size: 14px;
  color: #073b36;
  background: #f7f8f4;
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  margin: 0;
  max-height: 520px;
  overflow-y: auto;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.info-list div {
  padding-bottom: 12px;
  border-bottom: 1px solid #e7ebe7;
}

.info-list div:last-child {
  border-bottom: none;
}

.info-list small {
  display: block;
  color: #6d7f7b;
  font-size: 12px;
  margin-bottom: 4px;
}

.info-list b {
  color: #073b36;
}

.info-list p {
  color: #073b36;
  line-height: 1.7;
  margin: 0;
}

.score-rule p {
  margin: 0 0 10px;
  color: #6d7f7b;
  font-size: 13px;
  line-height: 1.6;
}

.metric-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: #e6f8f1;
  color: #29a78f;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.positive {
  color: #29a78f;
}

.negative {
  color: #dc2626;
}

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}

@media (max-width: 1100px) {
  .result-layout {
    grid-template-columns: 1fr;
  }

  .result-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .form-row,
  .result-metrics {
    grid-template-columns: 1fr;
  }
}
</style>

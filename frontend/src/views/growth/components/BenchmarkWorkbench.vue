<template>
  <section id="benchmark" class="panel benchmark-panel">
    <div class="section-heading">
      <div>
        <span class="section-kicker">CONTENT BENCHMARK</span>
        <h2>内容对标改写</h2>
      </div>
      <span class="hint-text">找出 AI 回答中品牌缺席的问题，对比现有文章并一键应用改写建议</span>
    </div>

    <el-alert
      v-if="errorMessage"
      type="error"
      :title="errorMessage"
      show-icon
      :closable="true"
      @close="errorMessage = ''"
    />

    <div v-if="loading" class="panel-loading" v-loading="true" />

    <template v-else-if="opportunities.length">
      <div class="benchmark-list">
        <article v-for="item in opportunities" :key="item.question" class="benchmark-item">
          <div class="item-top">
            <span :class="['type-badge', item.type]">{{ item.type === 'CONTENT_GAP' ? '有内容未引用' : '缺对位内容' }}</span>
            <span class="missing-info">缺席 {{ item.missingCount }}/{{ item.answerCount }} 次</span>
            <span class="intent-tag">{{ intentLabel(item.intent) }}</span>
          </div>
          <h3>{{ item.question }}</h3>
          <p class="coverage">
            <template v-if="item.type === 'CONTENT_GAP'">
              关联文章：<b>{{ item.articleTitle }}</b>
              <em :class="['status', item.articleStatus]">{{ statusLabel(item.articleStatus ?? '') }}</em>
            </template>
            <template v-else>暂无可覆盖文章，建议新建对位内容</template>
          </p>
          <details v-if="item.aiAnswerSample" class="ai-sample">
            <summary>查看 AI 当前回答（节选）</summary>
            <p>{{ item.aiAnswerSample }}</p>
          </details>

          <div v-if="analyses[item.question]" class="analysis-box">
            <div class="analysis-gaps">
              <div v-for="gap in analyses[item.question].gaps" :key="gap.title" class="gap-item">
                <b>{{ gap.title }}</b>
                <p>{{ gap.detail }}</p>
              </div>
            </div>
            <div class="analysis-suggestion">
              <span>改写策略</span>
              <p>{{ analyses[item.question].suggestion }}</p>
            </div>
            <div class="rewrite-form">
              <div class="rewrite-row">
                <label>建议标题</label>
                <el-input v-model="edits[item.question].title" size="small" />
              </div>
              <div class="rewrite-row">
                <label>建议摘要</label>
                <el-input v-model="edits[item.question].summary" size="small" type="textarea" :rows="2" />
              </div>
              <div class="rewrite-row">
                <label>建议关键词</label>
                <el-select
                  v-model="edits[item.question].keywords"
                  multiple
                  filterable
                  allow-create
                  default-first-option
                  size="small"
                  style="width: 100%"
                >
                  <el-option
                    v-for="kw in analyses[item.question].keywords"
                    :key="kw"
                    :label="kw"
                    :value="kw"
                  />
                </el-select>
              </div>
            </div>
            <div class="analysis-actions">
              <el-button
                v-if="item.articleId"
                type="primary"
                size="small"
                :loading="applying === item.question"
                @click="handleApply(item)"
              >一键应用到文章</el-button>
              <el-button
                v-else
                link
                type="primary"
                size="small"
                @click="go('/workspace/articles')"
              >前往创建对位文章 →</el-button>
              <span v-if="analyses[item.question].fallback" class="fallback-hint">当前为规则建议，可配置 AI 引擎获取更精确分析</span>
            </div>
          </div>

          <div class="item-actions">
            <el-button
              type="primary"
              plain
              size="small"
              :loading="analyzing === item.question"
              @click="handleAnalyze(item)"
            >
              {{ analyses[item.question] ? '重新分析' : 'AI 分析改写' }}
            </el-button>
          </div>
        </article>
      </div>
    </template>

    <el-empty
      v-else-if="!loading"
      description="暂无品牌缺席问题。完成一次可见度检测后，这里会生成内容对标机会"
      :image-size="80"
    />
  </section>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getBenchmarkOpportunities,
  analyzeBenchmark,
  applyBenchmarkRewrite,
  type BenchmarkOpportunity,
  type BenchmarkAnalysis
} from '@/api/benchmark'

const router = useRouter()
const loading = ref(false)
const analyzing = ref('')
const applying = ref('')
const errorMessage = ref('')
const opportunities = ref<BenchmarkOpportunity[]>([])
const analyses = reactive<Record<string, BenchmarkAnalysis>>({})
const edits = reactive<Record<string, { title: string; summary: string; keywords: string[] }>>({})

const intentLabel = (i: string) =>
  ({
    comparison: '对比',
    howto: '方法',
    definition: '定义',
    recommendation: '推荐',
    pricing: '价格',
    review: '口碑',
    general: '通用'
  })[i] || i

const statusLabel = (s: string) =>
  ({ DRAFT: '草稿', PUBLISHED: '已发布', ARCHIVED: '已归档' })[s] || s || ''

function go(url: string) {
  if (url.startsWith('/')) router.push(url)
  else window.open(url, '_blank')
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    opportunities.value = await getBenchmarkOpportunities(20)
    for (const item of opportunities.value) {
      if (!edits[item.question]) {
        edits[item.question] = { title: '', summary: '', keywords: [] }
      }
    }
  } catch (e: any) {
    errorMessage.value = e?.message || '对标数据加载失败'
  } finally {
    loading.value = false
  }
}

async function handleAnalyze(item: BenchmarkOpportunity) {
  analyzing.value = item.question
  try {
    const result = await analyzeBenchmark(item.question, item.articleId ?? undefined)
    analyses[item.question] = result
    edits[item.question] = {
      title: result.recommendedTitle,
      summary: result.recommendedSummary,
      keywords: result.keywords
    }
  } catch (e: any) {
    ElMessage.error(e?.message || 'AI 分析失败')
  } finally {
    analyzing.value = ''
  }
}

async function handleApply(item: BenchmarkOpportunity) {
  if (!item.articleId) return
  const edit = edits[item.question]
  if (!edit || (!edit.title && !edit.summary && !edit.keywords.length)) {
    ElMessage.warning('请先填写要应用的标题、摘要或关键词')
    return
  }
  applying.value = item.question
  try {
    const result = await applyBenchmarkRewrite({
      articleId: item.articleId,
      title: edit.title || undefined,
      summary: edit.summary || undefined,
      keywords: edit.keywords.length ? edit.keywords : undefined
    })
    ElMessage.success(`已应用到文章「${result.title}」`)
    await load()
  } catch (e: any) {
    ElMessage.error(e?.message || '应用失败')
  } finally {
    applying.value = ''
  }
}

onMounted(load)
</script>

<style scoped>
.benchmark-panel { scroll-margin-top: 90px; }
.hint-text { color: #7a899b; font-size: 12px; }
.panel-loading { min-height: 120px; }

.benchmark-list { display: grid; gap: 14px; }
.benchmark-item { padding: 18px; border: 1px solid rgba(27, 64, 92, .09); border-radius: 16px; background: #fff; box-shadow: 0 6px 22px rgba(28, 55, 77, .05); }
.item-top { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 8px; }
.type-badge { padding: 3px 9px; border-radius: 99px; font-size: 11px; font-weight: 700; }
.type-badge.CONTENT_GAP { background: #fff3d6; color: #b7791f; }
.type-badge.CONTENT_MISSING { background: #fee2e2; color: #c53030; }
.missing-info { color: #7a899b; font-size: 12px; }
.intent-tag { margin-left: auto; padding: 3px 8px; border-radius: 99px; background: #eef0f3; color: #52606f; font-size: 11px; }
.benchmark-item h3 { margin: 0 0 8px; font-size: 15px; color: #17233c; }
.coverage { margin: 0 0 8px; color: #637083; font-size: 13px; }
.coverage b { color: #176b87; }
.coverage .status { margin-left: 6px; padding: 2px 7px; border-radius: 99px; font-size: 11px; font-style: normal; }
.coverage .status.PUBLISHED { background: #e7f7f3; color: #0b806c; }
.coverage .status.DRAFT { background: #fff3d6; color: #b7791f; }

.ai-sample { margin: 8px 0 10px; border: 1px dashed #d5e2ea; border-radius: 10px; background: #fafcfe; }
.ai-sample summary { padding: 8px 12px; color: #5a6b7c; font-size: 12px; cursor: pointer; }
.ai-sample p { margin: 0; padding: 0 12px 10px; color: #4a5a6b; font-size: 13px; line-height: 1.7; }

.analysis-box { margin-top: 12px; padding: 14px; border-radius: 12px; background: #f4f9f8; }
.analysis-gaps { display: grid; gap: 8px; margin-bottom: 10px; }
.gap-item { padding: 9px 11px; border-radius: 10px; background: #fff; }
.gap-item b { font-size: 13px; color: #c53030; }
.gap-item p { margin: 4px 0 0; color: #637083; font-size: 12px; line-height: 1.6; }
.analysis-suggestion { margin-bottom: 12px; padding: 9px 11px; border-radius: 10px; background: #e7f7f3; }
.analysis-suggestion span { font-size: 12px; font-weight: 700; color: #0b806c; }
.analysis-suggestion p { margin: 4px 0 0; color: #26594f; font-size: 13px; line-height: 1.6; }
.rewrite-form { display: grid; gap: 8px; margin-bottom: 10px; }
.rewrite-row { display: grid; gap: 4px; }
.rewrite-row label { font-size: 11px; color: #718096; }
.analysis-actions { display: flex; align-items: center; gap: 10px; }
.fallback-hint { color: #9aa6b2; font-size: 11px; }
.item-actions { margin-top: 10px; }
</style>

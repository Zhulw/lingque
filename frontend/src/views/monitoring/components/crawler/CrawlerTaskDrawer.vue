<template>
  <div v-if="task" class="overlay" @click.self="$emit('close')">
    <div class="drawer">
      <div class="drawer-head">
        <div>
          <h3>{{ task.name }}</h3>
          <p>{{ task.brandName }} · {{ formatDate(task.createdAt) }}</p>
        </div>
        <div class="drawer-actions">
          <button
            v-if="task.status === 'COMPLETED'"
            class="btn-export"
            type="button"
            @click="$emit('export', task.id)"
          >
            导出 CSV
          </button>
          <button class="btn-close" type="button" @click="$emit('close')">×</button>
        </div>
      </div>

      <div class="drawer-metrics">
        <div>
          <small>总查询数</small>
          <b>{{ task.totalQueries }}</b>
        </div>
        <div>
          <small>已收录</small>
          <b class="indexed">{{ task.indexedCount }}</b>
        </div>
        <div>
          <small>未收录</small>
          <b class="not-indexed">{{ task.notIndexedCount }}</b>
        </div>
        <div>
          <small>覆盖率</small>
          <span class="coverage-pill" :class="coverageClass(task.coverageRate)">
            {{ formatCoverage(task.coverageRate) }}%
          </span>
        </div>
      </div>

      <div class="result-list">
        <div v-if="loading" class="loading">加载结果中...</div>
        <div
          v-for="result in results"
          :key="result.id"
          class="result-card"
        >
          <div class="result-head">
            <span class="provider-tag">{{ result.provider }}</span>
            <span
              v-if="result.status === 'FAILED'"
              class="mention-tag failed"
              :title="result.errorMessage || undefined"
            >
              抓取失败
            </span>
            <span
              v-else
              class="mention-tag"
              :class="result.brandMentioned ? 'mentioned' : 'not-mentioned'"
            >
              {{ result.brandMentioned ? '已收录' : '未收录' }}
            </span>
            <span v-if="result.mentionCount > 0" class="mention-count">
              提及 {{ result.mentionCount }} 次
            </span>
            <span v-if="result.rankPosition" class="rank-pos">
              顺位 #{{ result.rankPosition }}
            </span>
          </div>
          <div class="question-box">{{ result.question }}</div>
          <div v-if="result.status === 'FAILED'" class="error-box">
            {{ result.errorMessage || 'AI 引擎接口调用失败' }}
          </div>
          <pre v-else class="answer-box">{{ result.answer }}</pre>
          <div class="result-meta">
            <span>耗时 {{ formatDurationSeconds(result.durationMs) }}s</span>
            <span>回答长度 {{ result.answerLength || 0 }} 字</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { CrawlerResult, CrawlerTask } from '@/api/crawler'
import { coverageClass, formatCoverage, formatDate, formatDurationSeconds } from '../utils'

defineProps<{
  task: CrawlerTask | null
  results: CrawlerResult[]
  loading: boolean
}>()

defineEmits<{
  (event: 'close'): void
  (event: 'export', taskId: number): void
}>()
</script>

<style scoped>
.overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.3);
  z-index: 1000;
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
}

.drawer {
  width: min(700px, 100%);
  height: 100vh;
  background: #f7f8f4;
  overflow-y: auto;
  box-shadow: -10px 0 30px rgba(7, 59, 54, 0.1);
}

.drawer-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e7ebe7;
  background: #fff;
}

.drawer-head h3 {
  margin: 0;
  font-size: 18px;
}

.drawer-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #6d7f7b;
}

.drawer-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.btn-export {
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid #e7ebe7;
  background: #fff;
  color: #073b36;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.2s;
}

.btn-export:hover {
  background: #f0f8f5;
}

.btn-close {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #6d7f7b;
  line-height: 1;
}

.drawer-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding: 16px 24px;
  background: #fff;
  border-bottom: 1px solid #e7ebe7;
}

.drawer-metrics small {
  display: block;
  font-size: 11px;
  color: #6d7f7b;
  margin-bottom: 4px;
}

.drawer-metrics b {
  font-size: 16px;
  color: #073b36;
}

.indexed { color: #1d8a75; font-weight: 800; }
.not-indexed { color: #dc2626; font-weight: 800; }

.coverage-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 50px;
  height: 24px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 12px;
}

.coverage-pill.high { background: #e6f8f1; color: #1d8a75; }
.coverage-pill.middle { background: #fef9e6; color: #b7791f; }
.coverage-pill.low { background: #fef2f2; color: #dc2626; }

.result-list {
  padding: 16px 24px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.result-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
}

.result-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.provider-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  background: #f0f8f5;
  color: #1d8a75;
}

.mention-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
}

.mention-tag.mentioned { background: #e6f8f1; color: #1d8a75; }
.mention-tag.not-mentioned { background: #f3f4f6; color: #6b7280; }
.mention-tag.failed { background: #fef2f2; color: #dc2626; }

.error-box {
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 13px;
  color: #dc2626;
  margin-bottom: 10px;
  line-height: 1.6;
}

.mention-count, .rank-pos {
  font-size: 12px;
  color: #6d7f7b;
  font-weight: 700;
}

.question-box {
  background: #f7f8f4;
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 13px;
  color: #073b36;
  margin-bottom: 10px;
  line-height: 1.6;
}

.answer-box {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  font-size: 13px;
  color: #073b36;
  background: #f7f8f4;
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 12px;
  margin: 0;
  max-height: 320px;
  overflow-y: auto;
}

.result-meta {
  display: flex;
  gap: 16px;
  margin-top: 8px;
  font-size: 11px;
  color: #9ba8a5;
}

.loading {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}

@media (max-width: 900px) {
  .drawer-metrics {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

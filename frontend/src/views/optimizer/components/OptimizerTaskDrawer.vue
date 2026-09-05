<template>
  <div v-if="task" class="overlay" @click.self="$emit('close')">
    <div class="drawer">
      <div class="drawer-head">
        <div>
          <h3>{{ task.name }}</h3>
          <p>{{ task.brandName }} · {{ formatDate(task.createdAt) }}</p>
        </div>
        <button class="btn-close" type="button" @click="$emit('close')">×</button>
      </div>

      <div class="drawer-metrics">
        <div>
          <small>优化分</small>
          <span class="score-pill-sm" :class="scoreClass(task.overallScore)">
            {{ formatScore(task.overallScore) }}
          </span>
        </div>
        <div>
          <small>建议总数</small>
          <b>{{ task.suggestionCount }}</b>
        </div>
        <div>
          <small>高优先级</small>
          <b class="high-count">{{ task.highPriorityCount }}</b>
        </div>
        <div>
          <small>状态</small>
          <span class="status-tag" :class="statusClass(task.status)">
            {{ statusLabel(task.status) }}
          </span>
        </div>
      </div>

      <div class="suggestion-list">
        <div
          v-for="suggestion in task.suggestions"
          :key="suggestion.id"
          class="suggestion-card"
        >
          <div class="suggestion-head">
            <span class="category-tag" :class="categoryClass(suggestion.category)">
              {{ categoryLabel(suggestion.category) }}
            </span>
            <span class="priority-tag" :class="priorityClass(suggestion.priority)">
              {{ priorityLabel(suggestion.priority) }}
            </span>
            <span class="impact-score">影响分: {{ suggestion.impactScore?.toFixed(0) || 0 }}</span>
          </div>
          <h4>{{ suggestion.title }}</h4>
          <p class="suggestion-desc">{{ suggestion.description }}</p>
          <div class="suggestion-action">
            <b>行动建议：</b>
            <span>{{ suggestion.action }}</span>
          </div>
          <div class="suggestion-footer">
            <span class="status-tag" :class="suggestionStatusClass(suggestion.status)">
              {{ suggestionStatusLabel(suggestion.status) }}
            </span>
            <div class="suggestion-actions">
              <button
                v-if="suggestion.status === 'OPEN'"
                class="btn-sm btn-soft"
                type="button"
                @click="$emit('adopt', suggestion)"
              >采纳</button>
              <button
                v-if="suggestion.status === 'OPEN'"
                class="btn-sm btn-task"
                type="button"
                @click="$emit('to-task', suggestion)"
              >转为任务</button>
              <button
                v-if="suggestion.status !== 'IGNORED'"
                class="btn-sm btn-ghost"
                type="button"
                @click="$emit('ignore', suggestion)"
              >忽略</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { OptimizerSuggestion, OptimizerTask } from '@/api/optimizer'
import {
  categoryClass,
  categoryLabel,
  formatDate,
  formatScore,
  priorityClass,
  priorityLabel,
  scoreClass,
  statusClass,
  statusLabel,
  suggestionStatusClass,
  suggestionStatusLabel
} from '../utils'

defineProps<{
  task: OptimizerTask | null
}>()

defineEmits<{
  (event: 'close'): void
  (event: 'adopt', suggestion: OptimizerSuggestion): void
  (event: 'ignore', suggestion: OptimizerSuggestion): void
  (event: 'to-task', suggestion: OptimizerSuggestion): void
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
  padding: 0;
}

.drawer {
  width: min(640px, 100%);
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
  color: #6b5c4a;
}

.btn-close {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #6b5c4a;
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
  color: #6b5c4a;
  margin-bottom: 4px;
}

.drawer-metrics b {
  font-size: 16px;
  color: #2a1a12;
}

.status-tag {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-tag.pending { background: #fef9e6; color: #b7791f; }
.status-tag.running { background: #e6f0fe; color: #be123c; }
.status-tag.completed { background: #e9f7ee; color: #1d8a75; }
.status-tag.failed { background: #fef2f2; color: #dc2626; }
.status-tag.open { background: #fef9e6; color: #b7791f; }
.status-tag.adopted { background: #e9f7ee; color: #1d8a75; }
.status-tag.ignored { background: #f0f2f0; color: #6b5c4a; }

.score-pill-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  height: 28px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 13px;
}

.score-pill-sm.high { background: #e9f7ee; color: #1d8a75; }
.score-pill-sm.middle { background: #fef9e6; color: #b7791f; }
.score-pill-sm.low { background: #fef2f2; color: #dc2626; }

.high-count {
  color: #dc2626;
  font-weight: 800;
}

.suggestion-list {
  padding: 16px 24px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.suggestion-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
}

.suggestion-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.category-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  background: #f0f8f5;
  color: #1d8a75;
}

.priority-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
}

.priority-tag.high { background: #fef2f2; color: #dc2626; }
.priority-tag.medium { background: #fef9e6; color: #b7791f; }
.priority-tag.low { background: #f0f2f0; color: #6b5c4a; }

.impact-score {
  margin-left: auto;
  font-size: 12px;
  color: #6b5c4a;
}

.suggestion-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
  color: #2a1a12;
}

.suggestion-desc {
  margin: 0 0 10px;
  font-size: 13px;
  color: #6b5c4a;
  line-height: 1.7;
}

.suggestion-action {
  font-size: 13px;
  color: #2a1a12;
  background: #f7f8f4;
  border-radius: 8px;
  padding: 10px 12px;
  line-height: 1.6;
}

.suggestion-action b {
  color: #1d8a75;
}

.suggestion-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}

.suggestion-actions {
  display: flex;
  gap: 8px;
}

.btn-sm {
  padding: 4px 12px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  border: 1px solid transparent;
}

.btn-soft {
  background: #e9f7ee;
  color: #1d8a75;
}

.btn-task {
  background: #e6f0fe;
  color: #be123c;
}

.btn-ghost {
  background: transparent;
  color: #6b5c4a;
  border-color: #e7ebe7;
}

@media (max-width: 900px) {
  .drawer-metrics {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>

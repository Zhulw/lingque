<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>风险问题</h3>
        <p>需要优先优化的问题场景。</p>
      </div>
    </div>

    <div class="todo-list">
      <div v-for="risk in riskQuestions" :key="risk.responseId">
        <span class="warn">!</span>
        <p>
          <b>{{ risk.question }}</b>
          <small>{{ risk.reason }}</small>
        </p>
      </div>

      <div v-if="riskQuestions.length === 0">
        <span class="soft-icon">✓</span>
        <p>
          <b>暂无高风险问题</b>
          <small>当前报告未发现明显风险。</small>
        </p>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { VisibilityRunReport } from '@/api/visibility'

defineProps<{
  riskQuestions: VisibilityRunReport['riskQuestions']
}>()
</script>
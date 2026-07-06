<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>竞品提及</h3>
        <p>本次回答中识别到的竞品。</p>
      </div>
    </div>

    <div class="platform-list">
      <div v-for="item in competitorMentions" :key="item.id">
        <span class="platform-icon">竞</span>
        <b>{{ item.competitorName }}</b>
        <strong>{{ item.mentionCount }}</strong>
        <small>{{ item.beforeBrand ? '早于品牌' : '正常' }}</small>
      </div>

      <div v-if="competitorMentions.length === 0">
        <span class="platform-icon">-</span>
        <b>暂无竞品提及</b>
        <small>本次未命中已配置竞品</small>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { VisibilityRunReport } from '@/api/visibility'

defineProps<{
  competitorMentions: VisibilityRunReport['competitorMentions']
}>()
</script>
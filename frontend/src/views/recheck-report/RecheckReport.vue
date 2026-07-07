<template>
  <div class="recheck-page">
    <RecheckHero @refresh="loadReport" />
    <RecheckSummaryCard :run="run" />
    <RecheckResultList :results="results" :loading="loading" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import RecheckHero from './components/RecheckHero.vue'
import RecheckResultList from './components/RecheckResultList.vue'
import RecheckSummaryCard from './components/RecheckSummaryCard.vue'
import { useRecheckReport } from './composables/useRecheckReport'

const route = useRoute()
const {
  run,
  results,
  loading,
  loadReport,
  startPolling,
  stopPolling
} = useRecheckReport(String(route.params.runId || ''))

onMounted(startPolling)
onUnmounted(stopPolling)
</script>

<style scoped>
.recheck-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}
</style>

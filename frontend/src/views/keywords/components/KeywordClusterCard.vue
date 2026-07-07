<template>
  <section class="cluster-card">
    <div class="card-head">
      <div>
        <h2>问题主题簇</h2>
        <p>将用户问题聚合到同一主题下，后续可直接驱动文章选题和诊断问题集。</p>
      </div>
    </div>

    <div v-if="clusters.length === 0" class="cluster-empty">
      暂无主题簇。新增问题时填写“主题簇”，即可在这里聚合展示。
    </div>

    <div v-else class="cluster-list">
      <button
        v-for="cluster in clusters"
        :key="cluster"
        type="button"
        :class="{ active: activeKeyword === cluster }"
        @click="$emit('filter', cluster)"
      >
        {{ cluster }}
      </button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  clusters: string[]
  activeKeyword: string
}>()

defineEmits<{
  (event: 'filter', cluster: string): void
}>()
</script>

<style scoped>
.cluster-card {
  padding: 24px;
  margin-top: 18px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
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

.cluster-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.cluster-list button {
  border: 1px solid #d1d5db;
  border-radius: 999px;
  background: #f9fafb;
  padding: 9px 13px;
  cursor: pointer;
  font-weight: 700;
  color: #334155;
}

.cluster-list button.active {
  background: #ecfdf5;
  color: #047857;
  border-color: #0f766e;
}

.cluster-empty {
  padding: 28px;
  text-align: center;
  color: #64748b;
}
</style>

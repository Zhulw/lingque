<template>
  <section class="panel panel-large">
    <div class="section-head">
      <div>
        <span class="eyebrow">RECENT ACTIVITY</span>
        <h2>最近发布动态</h2>
        <p>发布记录与回测任务是 GEO 闭环是否成立的关键证据。</p>
      </div>
      <button class="text-btn" type="button" @click="$emit('navigate', '/workspace/records')">
        查看全部 →
      </button>
    </div>

    <div class="activity-list">
      <div v-for="item in items" :key="item.id" class="activity-item">
        <div>
          <strong>{{ item.title }}</strong>
          <small>{{ item.platform }} · {{ item.time }}</small>
        </div>
        <span :class="['badge', item.statusClass || 'neutral']">{{ item.status }}</span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
type ActivityItem = {
  id: string | number
  title: string
  platform: string
  time: string
  status: string
  statusClass?: string
}

defineProps<{
  items: ActivityItem[]
}>()

defineEmits<{
  (event: 'navigate', path: string): void
}>()
</script>

<style scoped>
.panel {
  padding: 22px;
  border-radius: 26px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
}

.panel-large {
  min-height: 320px;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.section-head h2 {
  margin: 5px 0 0;
  color: #0f172a;
  font-size: 20px;
}

.section-head p {
  margin: 8px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #0f766e;
}

.text-btn {
  border: 0;
  background: transparent;
  color: #0f766e;
  font-weight: 800;
  cursor: pointer;
}

.activity-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.activity-item {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;
}

.activity-item:last-child {
  border-bottom: 0;
}

.activity-item strong {
  display: block;
  color: #0f172a;
}

.activity-item small {
  display: block;
  margin-top: 5px;
  color: #94a3b8;
}

.badge {
  align-self: flex-start;
  padding: 5px 9px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.badge.success {
  color: #047857;
  background: #d1fae5;
}

.badge.warning {
  color: #b45309;
  background: #fef3c7;
}

.badge.neutral {
  color: #475569;
  background: #f1f5f9;
}
</style>

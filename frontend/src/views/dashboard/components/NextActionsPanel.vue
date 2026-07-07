<template>
  <section class="panel">
    <div class="section-head compact">
      <div>
        <span class="eyebrow">NEXT ACTIONS</span>
        <h2>下一步建议</h2>
      </div>
    </div>

    <div class="action-list">
      <button
        v-for="item in actions"
        :key="item.title"
        type="button"
        @click="$emit('navigate', item.route)"
      >
        <span :class="['action-dot', item.level]"></span>
        <div>
          <strong>{{ item.title }}</strong>
          <small>{{ item.desc }}</small>
        </div>
        <i>→</i>
      </button>
    </div>
  </section>
</template>

<script setup lang="ts">
type NextAction = {
  title: string
  desc: string
  level: string
  route: string
}

defineProps<{
  actions: NextAction[]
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

.section-head.compact {
  margin-bottom: 14px;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #0f766e;
}

.action-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-list button {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  background: #ffffff;
  cursor: pointer;
  text-align: left;
}

.action-list strong {
  display: block;
  color: #0f172a;
}

.action-list small {
  display: block;
  margin-top: 4px;
  color: #64748b;
  line-height: 1.5;
}

.action-list i {
  margin-left: auto;
  color: #0f766e;
  font-style: normal;
  font-weight: 900;
}

.action-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.action-dot.primary {
  background: #0f766e;
}

.action-dot.success {
  background: #22c55e;
}

.action-dot.warning {
  background: #f59e0b;
}

.action-dot.danger {
  background: #ef4444;
}
</style>

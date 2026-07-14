<template>
  <section class="workflow-card">
    <div class="section-head">
      <div>
        <span class="eyebrow">GEO CLOSED LOOP</span>
        <h2>核心增长闭环</h2>
      </div>
      <button class="text-btn" type="button" @click="$emit('navigate', '/workspace/records')">
        查看发布与回测 →
      </button>
    </div>

    <div class="workflow">
      <div
        v-for="(step, index) in steps"
        :key="step.title"
        class="workflow-step"
        @click="$emit('navigate', step.route)"
      >
        <div class="step-index">{{ index + 1 }}</div>
        <div>
          <h3>{{ step.title }}</h3>
          <p>{{ step.desc }}</p>
          <strong>{{ step.value }}</strong>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
type WorkflowStep = {
  title: string
  desc: string
  value: string
  route: string
}

defineProps<{
  steps: WorkflowStep[]
}>()

defineEmits<{
  (event: 'navigate', path: string): void
}>()
</script>

<style scoped>
.workflow-card {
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

.workflow {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 14px;
}

.workflow-step {
  position: relative;
  padding: 18px;
  min-height: 150px;
  border-radius: 22px;
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 100%);
  border: 1px solid #e2e8f0;
  cursor: pointer;
}

.step-index {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #0f766e;
  color: #ffffff;
  display: grid;
  place-items: center;
  font-weight: 900;
}

.workflow-step h3 {
  margin: 14px 0 8px;
  color: #0f172a;
}

.workflow-step p {
  min-height: 44px;
  margin: 0;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.workflow-step strong {
  display: block;
  margin-top: 14px;
  color: #0f766e;
}

@media (max-width: 1280px) {
  .workflow {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 960px) {
  .workflow {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .workflow {
    grid-template-columns: 1fr;
  }
}
</style>

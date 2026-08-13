<template>
  <section v-if="visible && overview && !overview.completed" class="onboarding-card">
    <div class="onboarding-head">
      <div>
        <h3>🚀 上线向导 · {{ overview.completionPercentage }}%</h3>
        <p>按顺序完成以下任务，约 30 分钟跑通「发现 → 内容 → 监测 → 归因」完整闭环</p>
      </div>
      <button type="button" class="onboarding-dismiss" title="稍后再说" @click="dismiss">
        <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
          <path d="M18.3 5.71a.996.996 0 00-1.41 0L12 10.59 7.11 5.7A.996.996 0 105.7 7.11L10.59 12 5.7 16.89a.996.996 0 101.41 1.41L12 13.41l4.89 4.89a.996.996 0 101.41-1.41L13.41 12l4.89-4.89a.996.996 0 000-1.4z" fill="currentColor" />
        </svg>
      </button>
    </div>

    <div class="onboarding-progress">
      <div class="progress-track">
        <div class="progress-fill" :style="{ width: overview.completionPercentage + '%' }"></div>
      </div>
      <span class="progress-text">{{ overview.completedCount }}/{{ overview.totalCount }} 已完成</span>
    </div>

    <div v-if="overview.nextAction" class="onboarding-next" @click="go(overview.nextAction)">
      <span class="next-label">接下来建议</span>
      <span class="next-title">{{ overview.nextAction.title }}</span>
      <span class="next-desc">{{ overview.nextAction.description }}</span>
      <span class="next-go">立即完成 →</span>
    </div>

    <div v-for="category in categories" :key="category" class="onboarding-group">
      <div class="group-label">{{ category }}</div>
      <div class="onboarding-steps">
        <button
          v-for="step in stepsByCategory(category)"
          :key="step.key"
          type="button"
          class="onboarding-step"
          :class="{ done: step.done, highlight: overview.nextAction?.key === step.key }"
          @click="go(step)"
        >
          <span class="step-index" :class="{ checked: step.done }">
            <svg v-if="step.done" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M20 6L9 17l-5-5" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <template v-else>•</template>
          </span>
          <span class="step-body">
            <span class="step-title">{{ step.title }}</span>
            <span class="step-desc">{{ step.description }}</span>
          </span>
          <span class="step-arrow">→</span>
        </button>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getOnboardingSteps, type OnboardingOverview, type OnboardingStep, type NextAction } from '@/api/onboarding'

const DISMISS_KEY = 'lingque_onboarding_dismissed'

const router = useRouter()
const overview = ref<OnboardingOverview | null>(null)
const visible = ref(true)

const categories = computed<string[]>(() => {
  const set = new Set<string>()
  for (const step of overview.value?.steps ?? []) set.add(step.category)
  return [...set]
})

function stepsByCategory(category: string): OnboardingStep[] {
  return (overview.value?.steps ?? []).filter((s) => s.category === category)
}

onMounted(async () => {
  visible.value = !localStorage.getItem(DISMISS_KEY)
  if (!visible.value) return
  try {
    overview.value = await getOnboardingSteps()
  } catch (e) {
    visible.value = false
  }
})

function go(step: OnboardingStep | NextAction) {
  router.push(step.path)
}

function dismiss() {
  visible.value = false
  localStorage.setItem(DISMISS_KEY, '1')
}
</script>

<style scoped>
.onboarding-card {
  border: 1px solid rgba(41, 167, 143, 0.25);
  border-radius: var(--lq-radius-lg, 16px);
  background: linear-gradient(135deg, rgba(41, 167, 143, 0.08), rgba(41, 167, 143, 0.03));
  padding: 18px 20px;
}

.onboarding-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.onboarding-head h3 {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 700;
  color: #073b36;
}

.onboarding-head p {
  margin: 0;
  font-size: 12px;
  color: #6d7f7b;
}

.onboarding-dismiss {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.05);
  color: #6d7f7b;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s ease;
  flex-shrink: 0;
}

.onboarding-dismiss:hover {
  background: rgba(0, 0, 0, 0.1);
}

.onboarding-dismiss svg {
  width: 15px;
  height: 15px;
}

.onboarding-progress {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 14px 0;
}

.progress-track {
  flex: 1;
  height: 8px;
  border-radius: 999px;
  background: rgba(41, 167, 143, 0.12);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #29a78f, #1d8a75);
  transition: width 0.4s ease;
}

.progress-text {
  font-size: 12px;
  color: #29a78f;
  font-weight: 600;
  white-space: nowrap;
}

.onboarding-next {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 0 14px;
  padding: 10px 14px;
  border: 1px solid rgba(41, 167, 143, 0.4);
  border-radius: 12px;
  background: linear-gradient(90deg, rgba(41, 167, 143, 0.15), rgba(41, 167, 143, 0.06));
  cursor: pointer;
  transition: all 0.2s ease;
}

.onboarding-next:hover {
  box-shadow: 0 4px 12px rgba(29, 138, 117, 0.15);
}

.next-label {
  flex-shrink: 0;
  padding: 3px 8px;
  border-radius: 999px;
  background: #29a78f;
  color: #fff;
  font-size: 11px;
  font-weight: 600;
}

.next-title {
  font-size: 13px;
  font-weight: 700;
  color: #073b36;
  white-space: nowrap;
}

.next-desc {
  flex: 1;
  min-width: 0;
  font-size: 11px;
  color: #6d7f7b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.next-go {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  color: #29a78f;
}

.onboarding-group {
  margin-bottom: 12px;
}

.onboarding-group:last-child {
  margin-bottom: 0;
}

.group-label {
  margin: 0 0 6px;
  font-size: 11px;
  font-weight: 700;
  color: #9aa9a6;
  letter-spacing: 0.06em;
}

.onboarding-steps {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 10px;
}

.onboarding-step {
  display: flex;
  align-items: center;
  gap: 10px;
  text-align: left;
  padding: 10px 12px;
  border: 1px solid rgba(41, 167, 143, 0.2);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.7);
  cursor: pointer;
  transition: all 0.2s ease;
  font-family: inherit;
}

.onboarding-step:hover {
  border-color: rgba(41, 167, 143, 0.5);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(29, 138, 117, 0.1);
}

.onboarding-step.done {
  opacity: 0.75;
}

.onboarding-step.highlight {
  border-color: rgba(41, 167, 143, 0.7);
  background: rgba(41, 167, 143, 0.06);
}

.step-index {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: rgba(41, 167, 143, 0.12);
  color: #29a78f;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.step-index.checked {
  background: #29a78f;
  color: #fff;
}

.step-index svg {
  width: 14px;
  height: 14px;
}

.step-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.step-title {
  font-size: 13px;
  font-weight: 600;
  color: #073b36;
}

.step-desc {
  font-size: 11px;
  color: #6d7f7b;
  line-height: 1.5;
}

.step-arrow {
  color: rgba(41, 167, 143, 0.5);
  font-size: 14px;
  transition: transform 0.2s ease;
}

.onboarding-step:hover .step-arrow {
  transform: translateX(3px);
}
</style>

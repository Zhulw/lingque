<template>
  <div class="empty-state-steps" :class="`tone-${tone}`">
    <header class="empty-state-steps__head">
      <span class="empty-state-steps__eyebrow">{{ eyebrow }}</span>
      <h2>{{ title }}</h2>
      <p>{{ description }}</p>
    </header>

    <ol class="empty-state-steps__steps">
      <li v-for="(step, index) in steps" :key="step.title">
        <span class="empty-state-steps__step-index">{{ index + 1 }}</span>
        <div>
          <strong>{{ step.title }}</strong>
          <small>{{ step.description }}</small>
          <router-link
            v-if="step.to"
            :to="step.to"
            class="empty-state-steps__step-link"
          >
            {{ step.actionLabel || '去操作' }} →
          </router-link>
        </div>
      </li>
    </ol>

    <footer v-if="primary" class="empty-state-steps__footer">
      <button class="empty-state-steps__cta" type="button" @click="emit('primary')">
        {{ primaryLabel }}
      </button>
      <small>{{ footerHint }}</small>
    </footer>
  </div>
</template>

<script setup lang="ts">
export interface EmptyStateStep {
  title: string
  description: string
  to?: string
  actionLabel?: string
}

withDefaults(defineProps<{
  eyebrow?: string
  title: string
  description: string
  steps: EmptyStateStep[]
  primary?: boolean
  primaryLabel?: string
  footerHint?: string
  tone?: 'primary' | 'warning' | 'success'
}>(), {
  eyebrow: '首次使用指引',
  primary: false,
  primaryLabel: '开始操作',
  footerHint: '通常 1-3 分钟完成',
  tone: 'primary'
})

const emit = defineEmits<{
  (event: 'primary'): void
}>()
</script>

<style scoped>
.empty-state-steps {
  border: 1px dashed rgba(31, 175, 151, 0.25);
  border-radius: 22px;
  padding: 28px 28px 24px;
  background:
    linear-gradient(135deg, rgba(31, 175, 151, 0.04), rgba(8, 118, 108, 0.02)),
    var(--lq-color-surface, #fff);
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.empty-state-steps__eyebrow {
  display: inline-block;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(31, 175, 151, 0.12);
  color: #0e6c5e;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.empty-state-steps__head h2 {
  margin: 10px 0 6px;
  font-size: 20px;
  letter-spacing: -0.01em;
  color: #0c3a36;
}

.empty-state-steps__head p {
  margin: 0;
  color: #5d736f;
  font-size: 13px;
  line-height: 1.7;
  max-width: 620px;
}

.empty-state-steps__steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.empty-state-steps__steps li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px;
  border: 1px solid rgba(15, 76, 80, 0.08);
  border-radius: 14px;
  background: #f8fbfa;
}

.empty-state-steps__step-index {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #0e6c5e;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
}

.empty-state-steps__steps strong {
  display: block;
  margin-bottom: 4px;
  color: #0c3a36;
  font-size: 14px;
}

.empty-state-steps__steps small {
  display: block;
  color: #5d736f;
  font-size: 12px;
  line-height: 1.55;
}

.empty-state-steps__step-link {
  display: inline-block;
  margin-top: 8px;
  font-size: 12px;
  font-weight: 600;
  color: #0e6c5e;
  text-decoration: none;
}

.empty-state-steps__step-link:hover {
  text-decoration: underline;
}

.empty-state-steps__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px dashed rgba(15, 76, 80, 0.12);
}

.empty-state-steps__cta {
  padding: 10px 18px;
  border: 1px solid #0e6c5e;
  border-radius: 10px;
  background: #0e6c5e;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.16s ease, background 0.16s ease;
}

.empty-state-steps__cta:hover {
  transform: translateY(-2px);
  background: #0a5a4d;
}

.empty-state-steps__footer small {
  color: #6b7e7b;
  font-size: 11px;
}

.empty-state-steps.tone-warning .empty-state-steps__eyebrow {
  background: rgba(217, 119, 6, 0.12);
  color: #b45309;
}

.empty-state-steps.tone-warning .empty-state-steps__step-index {
  background: #b45309;
}

.empty-state-steps.tone-success .empty-state-steps__eyebrow {
  background: rgba(34, 197, 94, 0.12);
  color: #15803d;
}

.empty-state-steps.tone-success .empty-state-steps__step-index {
  background: #15803d;
}

@media (max-width: 880px) {
  .empty-state-steps__steps {
    grid-template-columns: 1fr;
  }

  .empty-state-steps__footer {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>

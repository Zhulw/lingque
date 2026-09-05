<template>
  <div class="empty-state" :class="[`empty-state--${variant}`, { 'empty-state--centered': centered }]">
    <div class="empty-state-icon">
      <svg v-if="variant === 'empty'" xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <circle cx="12" cy="12" r="10"/>
        <path d="M8 12h8M12 8v8"/>
      </svg>
      <svg v-else-if="variant === 'error'" xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <circle cx="12" cy="12" r="10"/>
        <line x1="12" y1="8" x2="12" y2="12"/>
        <line x1="12" y1="16" x2="12.01" y2="16"/>
      </svg>
      <svg v-else-if="variant === 'search'" xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <circle cx="11" cy="11" r="8"/>
        <line x1="21" y1="21" x2="16.65" y2="16.65"/>
        <line x1="8" y1="11" x2="14" y2="11"/>
      </svg>
      <svg v-else-if="variant === 'network'" xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <line x1="1" y1="1" x2="23" y2="23"/>
        <path d="M16.72 11.06A10.94 10.94 0 0 1 19 12.55"/>
        <path d="M5 12.55a10.94 10.94 0 0 1 5.17-2.39"/>
        <path d="M10.71 5.05A16 16 0 0 1 22.56 9"/>
        <path d="M1.42 9a15.91 15.91 0 0 1 4.7-2.88"/>
        <path d="M8.53 16.11a6 6 0 0 1 6.95 0"/>
        <line x1="12" y1="20" x2="12.01" y2="20"/>
      </svg>
      <slot v-else name="icon" />
    </div>

    <h3 class="empty-state-title">{{ title }}</h3>

    <p v-if="description" class="empty-state-desc">{{ description }}</p>

    <div v-if="actionText || $slots.action" class="empty-state-actions">
      <slot name="action">
        <button v-if="actionText" class="btn btn-primary" type="button" @click="emit('action')">
          <svg v-if="actionIcon" xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 5v14M5 12h14"/>
          </svg>
          {{ actionText }}
        </button>
        <button v-if="secondaryActionText" class="btn btn-soft" type="button" @click="emit('secondary-action')">
          {{ secondaryActionText }}
        </button>
      </slot>
    </div>
  </div>
</template>

<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    variant?: 'empty' | 'error' | 'search' | 'network'
    title: string
    description?: string
    actionText?: string
    secondaryActionText?: string
    actionIcon?: boolean
    centered?: boolean
  }>(),
  {
    variant: 'empty',
    description: '',
    actionText: '',
    secondaryActionText: '',
    actionIcon: false,
    centered: true
  }
)

const emit = defineEmits<{
  (e: 'action'): void
  (e: 'secondary-action'): void
}>()
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
  padding: 40px 24px;
  text-align: left;
}

.empty-state--centered {
  align-items: center;
  text-align: center;
}

.empty-state-icon {
  width: 64px;
  height: 64px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 4px;
}

.empty-state--empty .empty-state-icon {
  background: #eef9f7;
  color: var(--teal, #be123c);
}

.empty-state--error .empty-state-icon {
  background: #fff0f2;
  color: #df4d5a;
}

.empty-state--search .empty-state-icon {
  background: #f0f0ff;
  color: #6f6aff;
}

.empty-state--network .empty-state-icon {
  background: #fff7e6;
  color: #e08a00;
}

.empty-state-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink, #2a1a12);
  margin: 0;
  letter-spacing: -0.2px;
}

.empty-state-desc {
  font-size: 13px;
  color: var(--muted, #6b5c4a);
  margin: 0;
  max-width: 420px;
  line-height: 1.6;
}

.empty-state-actions {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 4px;
  flex-wrap: wrap;
}
</style>

<template>
  <div class="state-view" :class="`state-${state}`">
    <div class="state-icon" aria-hidden="true">{{ icon }}</div>
    <div class="state-title">{{ title }}</div>
    <div v-if="description" class="state-desc">{{ description }}</div>
    <div v-if="showAction" class="state-actions">
      <button class="btn btn-dark btn-sm" type="button" @click="emit('action')">
        {{ actionText }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    /** error=加载失败 empty=暂无数据 */
    state: 'error' | 'empty'
    title: string
    description?: string
    actionText?: string
    icon?: string
  }>(),
  {
    description: '',
    actionText: '',
    icon: ''
  }
)

const emit = defineEmits<{
  (e: 'action'): void
}>()

const ICONS: Record<string, string> = {
  error: '!',
  empty: '∅'
}

const icon = props.icon || ICONS[props.state]
const showAction = !!props.actionText
</script>

<style scoped>
.state-view {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 36px 20px;
  text-align: center;
}

.state-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  font-size: 18px;
  font-weight: 800;
  margin-bottom: 4px;
}

.state-error .state-icon {
  background: var(--lq-color-danger-soft, #fff0f2);
  color: var(--lq-color-danger, #df4d5a);
}

.state-empty .state-icon {
  background: var(--lq-color-primary-soft, #eef0ff);
  color: var(--lq-color-primary, #4f5bff);
}

.state-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--lq-color-text, #172033);
}

.state-desc {
  max-width: 420px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--lq-color-text-muted, #8b94a7);
}

.state-actions {
  margin-top: 8px;
}
</style>

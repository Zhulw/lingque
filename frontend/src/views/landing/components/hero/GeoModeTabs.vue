<template>
  <div class="mode-tabs" aria-label="GEO 演示模式">
    <button
      v-for="mode in modes"
      :key="mode.key"
      type="button"
      :class="{ active: mode.key === activeMode }"
      @click="$emit('change', mode.key)"
    >
      {{ mode.label }}
    </button>
  </div>
</template>

<script setup lang="ts">
import type { HeroMode, HeroModeKey } from '../../data/heroModes'

defineProps<{
  modes: HeroMode[]
  activeMode: HeroModeKey
}>()

defineEmits<{
  change: [mode: HeroModeKey]
}>()
</script>

<style scoped>
.mode-tabs {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px;
  border: 1px solid var(--landing-border);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow: var(--landing-shadow-soft);
  backdrop-filter: blur(18px);
}

.mode-tabs button {
  height: 36px;
  padding: 0 15px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: var(--landing-text-muted);
  font-size: 13px;
  font-weight: 900;
  cursor: pointer;
  transition: all 0.18s ease;
}

.mode-tabs button:hover {
  color: var(--landing-text-main);
  background: rgba(15, 118, 110, 0.06);
}

.mode-tabs button.active {
  color: #fff;
  background: var(--landing-primary);
  box-shadow: 0 10px 24px rgba(15, 118, 110, 0.18);
}
</style>
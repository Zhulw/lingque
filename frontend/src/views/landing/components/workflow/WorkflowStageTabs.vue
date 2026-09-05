<template>
  <nav class="stage-tabs" aria-label="Workflow stages">
    <template v-for="(stage, index) in stages" :key="stage.id">
      <button
        type="button"
        class="stage-chip"
        :class="{
          'is-active': stage.id === activeId,
          'is-done': index < activeIndex,
          'is-pending': index > activeIndex,
        }"
        @click="emit('update:activeId', stage.id)"
      >
        <i class="stage-dot" />
        <span class="stage-id">{{ stage.id }}</span>
        <strong>{{ stage.shortTitle }}</strong>
      </button>

      <span
        v-if="index < stages.length - 1"
        class="stage-arrow"
        aria-hidden="true"
      >
        →
      </span>
    </template>
  </nav>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { WorkflowStage } from '../../data/workflowSteps'

const props = defineProps<{
  stages: WorkflowStage[]
  activeId: string
}>()

const emit = defineEmits<{
  (event: 'update:activeId', value: string): void
}>()

const activeIndex = computed(() => {
  const index = props.stages.findIndex((stage) => stage.id === props.activeId)
  return index >= 0 ? index : 0
})
</script>

<style scoped>
.stage-tabs {
  position: relative;
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 9px 10px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 18px;
  background:
    radial-gradient(circle at 50% 0%, rgba(94, 234, 212, 0.08), transparent 58%),
    rgba(244, 249, 246, 0.82);
  overflow: hidden;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.56);
}

.stage-chip {
  position: relative;
  z-index: 1;
  flex: 1;
  min-width: 0;
  height: 38px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  border: 1px solid rgba(15, 118, 110, 0.07);
  border-radius: 13px;
  background:
    linear-gradient(145deg, rgba(247, 250, 248, 0.9), rgba(239, 245, 242, 0.78)),
    rgba(255, 255, 255, 0.64);
  color: #6f7f79;
  cursor: pointer;
  box-shadow: 0 6px 14px rgba(31, 78, 67, 0.035);
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    background 0.2s ease,
    color 0.2s ease,
    box-shadow 0.2s ease;
}

.stage-chip:hover {
  transform: translateY(-1px);
  border-color: rgba(15, 118, 110, 0.2);
  color: #10211d;
}

.stage-chip.is-active {
  border-color: rgba(15, 118, 110, 0.24);
  background:
    radial-gradient(circle at 50% 0%, rgba(94, 234, 212, 0.16), transparent 64%),
    linear-gradient(145deg, rgba(239, 249, 245, 0.94), rgba(222, 243, 236, 0.72));
  color: #10211d;
  box-shadow:
    0 10px 20px rgba(15, 118, 110, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.72);
}

.stage-chip.is-done {
  color: #355e56;
  background:
    linear-gradient(145deg, rgba(242, 249, 246, 0.88), rgba(237, 244, 240, 0.72)),
    rgba(236, 246, 241, 0.74);
}

.stage-chip.is-pending {
  opacity: 0.72;
}

.stage-dot {
  width: 8px;
  height: 8px;
  flex: 0 0 auto;
  border-radius: 999px;
  background: rgba(98, 115, 109, 0.24);
}

.stage-chip.is-done .stage-dot,
.stage-chip.is-active .stage-dot {
  background: #c28e20;
  box-shadow: 0 0 14px rgba(20, 184, 166, 0.46);
}

.stage-chip.is-active .stage-dot {
  box-shadow:
    0 0 14px rgba(20, 184, 166, 0.58),
    0 0 0 5px rgba(94, 234, 212, 0.18);
}

.stage-id {
  color: #c58b23;
  font-size: 11px;
  font-weight: 950;
  letter-spacing: 0.08em;
}

.stage-chip strong {
  min-width: 0;
  color: inherit;
  font-size: 12px;
  line-height: 1;
  font-weight: 950;
  white-space: nowrap;
}

.stage-arrow {
  flex: 0 0 auto;
  color: rgba(15, 118, 110, 0.46);
  font-size: 14px;
  font-weight: 950;
  line-height: 1;
}

@media (max-width: 720px) {
  .stage-tabs {
    overflow-x: auto;
    justify-content: flex-start;
  }

  .stage-chip {
    flex: 0 0 auto;
    min-width: 112px;
  }

  .stage-arrow {
    flex: 0 0 auto;
  }
}
</style>
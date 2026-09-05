<template>
  <section class="workflow-console">
    <header class="console-header">
      <div class="console-title">
        <span>LINGQUE GEO WORKSPACE</span>
        <strong>模拟增长运营工作台</strong>
      </div>

      <div class="console-right">
        <div class="console-status">
          <div
            v-for="item in workflowConsoleStatus"
            :key="item.label"
            class="status-item"
          >
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
          </div>
        </div>

        <b class="running-badge">
          <i />
          Running
        </b>
      </div>
    </header>

    <WorkflowStageTabs
      :stages="workflowStages"
      :active-id="activeId"
      @update:active-id="activeId = $event"
    />

    <div class="console-main">
      <Transition name="stage-fade" mode="out-in">
        <WorkflowStageDetail
          :key="`detail-${activeStage.id}`"
          :stage="activeStage"
        />
      </Transition>

      <Transition name="stage-fade" mode="out-in">
        <WorkflowWorkspacePreview
          :key="`preview-${activeStage.id}`"
          :stage="activeStage"
        />
      </Transition>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { workflowConsoleStatus, workflowStages } from '../../data/workflowSteps'
import WorkflowStageDetail from './WorkflowStageDetail.vue'
import WorkflowStageTabs from './WorkflowStageTabs.vue'
import WorkflowWorkspacePreview from './WorkflowWorkspacePreview.vue'

const activeId = ref(workflowStages[0]?.id ?? '01')

const activeStage = computed(() => {
  return workflowStages.find((stage) => stage.id === activeId.value) ?? workflowStages[0]
})
</script>

<style scoped>
.workflow-console {
  position: relative;
  max-width: 1080px;
  width: 100%;
  margin: 0 auto;
  padding: 14px;
  border: 1px solid rgba(15, 118, 110, 0.12);
  border-radius: 26px;
  background:
    radial-gradient(circle at 16% 10%, rgba(94, 234, 212, 0.1), transparent 34%),
    radial-gradient(circle at 86% 78%, rgba(216, 168, 67, 0.06), transparent 32%),
    linear-gradient(145deg, rgba(249, 251, 249, 0.86), rgba(241, 246, 243, 0.76));
  box-shadow:
    0 20px 44px rgba(31, 78, 67, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.68);
  backdrop-filter: blur(18px);
  overflow: hidden;
}

.workflow-console::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(15, 118, 110, 0.026) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.022) 1px, transparent 1px);
  background-size: 34px 34px;
  opacity: 0.42;
  pointer-events: none;
}

.console-header,
.console-main {
  position: relative;
  z-index: 1;
}

.console-header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 18px;
  padding-bottom: 12px;
  margin-bottom: 10px;
  border-bottom: 1px solid rgba(15, 118, 110, 0.1);
}

.console-title span {
  display: block;
  color: #0f8b7b;
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.console-title strong {
  display: block;
  margin-top: 5px;
  color: #10211d;
  font-size: 17px;
  line-height: 1.2;
  font-weight: 950;
}

.console-right {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.console-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 999px;
  background: rgba(247, 250, 248, 0.72);
}

.status-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 28px;
  padding: 0 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.68);
  white-space: nowrap;
}

.status-item span {
  color: #7a8c86;
  font-size: 10px;
  font-weight: 850;
}

.status-item strong {
  color: #10211d;
  font-size: 11px;
  font-weight: 950;
}

.running-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 34px;
  padding: 0 12px;
  border: 1px solid rgba(15, 118, 110, 0.08);
  border-radius: 999px;
  background: rgba(236, 248, 245, 0.82);
  color: #be123c;
  font-size: 12px;
  font-weight: 900;
  box-shadow: 0 8px 18px rgba(15, 118, 110, 0.05);
}

.running-badge i {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: #c28e20;
  box-shadow: 0 0 14px rgba(20, 184, 166, 0.42);
}

.console-main {
  display: grid;
  grid-template-columns: minmax(300px, 0.36fr) minmax(0, 0.64fr);
  gap: 12px;
  margin-top: 10px;
  align-items: stretch;
}

@media (max-width: 920px) {
  .console-header {
    grid-template-columns: 1fr;
    align-items: start;
  }

  .console-right {
    width: 100%;
    justify-content: space-between;
  }

  .console-status {
    overflow-x: auto;
  }

  .console-main {
    grid-template-columns: 1fr;
  }

  .workflow-console {
    padding: 16px;
    border-radius: 24px;
  }
}

@media (max-width: 720px) {
  .console-right {
    display: grid;
    gap: 8px;
  }

  .console-status {
    width: 100%;
    border-radius: 18px;
  }

  .status-item {
    flex: 1;
    justify-content: center;
  }

  .running-badge {
    width: fit-content;
  }
}

.stage-fade-enter-active,
.stage-fade-leave-active {
  transition:
    opacity 0.22s ease,
    transform 0.22s ease;
}

.stage-fade-enter-from {
  opacity: 0;
  transform: translateY(8px) scale(0.992);
}

.stage-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.996);
}

</style>
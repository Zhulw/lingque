<template>
  <section class="workflow-section">
    <WorkflowBackground />

    <div class="workflow-container">
      <WorkflowHeader />
      <WorkflowConsole />
    </div>
  </section>
</template>

<script setup lang="ts">
import WorkflowBackground from './workflow/WorkflowBackground.vue'
import WorkflowConsole from './workflow/WorkflowConsole.vue'
import WorkflowHeader from './workflow/WorkflowHeader.vue'
</script>

<style scoped>
.workflow-section {
  position: relative;
  width: 100%;
  overflow: hidden;
  color: #ffffff;
}

.workflow-container {
  position: relative;
  z-index: 2;
  width: min(1220px, calc(100% - 96px));
  min-height: 640px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  gap: 14px;
  padding: 24px 0 24px;
}

@media (max-width: 920px) {
  .workflow-container {
    width: min(100% - 56px, 1080px);
    min-height: auto;
    padding: 48px 0 36px;
  }
}

@media (max-width: 720px) {
  .workflow-container {
    width: min(100% - 32px, 1080px);
    gap: 20px;
    padding: 40px 0 30px;
  }
}

</style>
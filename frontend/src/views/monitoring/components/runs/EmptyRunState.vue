<template>
  <div class="empty-run-state">
    <div class="empty-icon">📊</div>
    <h3>暂无检测任务</h3>
    <p>创建一个 AI 可见度检测任务，查看品牌在不同 AI 模型回答中的提及、推荐和风险情况。</p>

    <button type="button" class="btn btn-dark" @click="emit('create')">
      新建检测任务
    </button>
  </div>
</template>

<script setup lang="ts">
const emit = defineEmits<{
  (event: 'create'): void
}>()
</script>

<style scoped>
.empty-run-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 260px;
  padding: 40px 24px;
  border: 1px dashed #cbd5e1;
  border-radius: 18px;
  background: #f8fafc;
  text-align: center;
}

.empty-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-bottom: 16px;
  border-radius: 18px;
  background: #e6dccb;
  font-size: 28px;
}

.empty-run-state h3 {
  margin: 0;
  color: #0f172a;
  font-size: 18px;
  font-weight: 800;
}

.empty-run-state p {
  max-width: 520px;
  margin: 10px 0 20px;
  color: #64748b;
  font-size: 14px;
  line-height: 1.7;
}
</style>
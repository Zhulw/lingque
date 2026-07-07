<template>
  <div class="hero-card">
    <div class="hero-main">
      <span class="eyebrow">LINGQUE GEO WORKSPACE</span>
      <h1>灵雀 GEO 增长工作台</h1>
      <p>
        围绕“企业知识资产 → AI 可见度诊断 → GEO 内容生成 → 站内发布 → 回测诊断”
        建立可追踪、可优化的 AI 搜索增长闭环。
      </p>

      <div class="hero-tags">
        <span>当前团队：{{ userName }}</span>
        <span>数据周期：近 30 天</span>
        <span>最近更新：{{ currentDate }}</span>
      </div>
    </div>

    <div class="hero-actions">
      <button class="btn btn-primary" type="button" @click="$emit('navigate', '/workspace/monitoring')">
        开始 AI 诊断
      </button>
      <button class="btn btn-ghost" type="button" @click="$emit('navigate', '/workspace/articles')">
        生成 GEO 内容
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  userName: string
  currentDate: string
}>()

defineEmits<{
  (event: 'navigate', path: string): void
}>()
</script>

<style scoped>
.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 28px;
  padding: 28px;
  border-radius: 28px;
  background:
    radial-gradient(circle at top right, rgba(20, 184, 166, 0.22), transparent 34%),
    linear-gradient(135deg, #063f3a 0%, #0f766e 48%, #111827 100%);
  color: #ffffff;
  box-shadow: 0 22px 50px rgba(15, 118, 110, 0.18);
}

.hero-main h1 {
  margin: 8px 0 12px;
  font-size: 34px;
  line-height: 1.15;
  letter-spacing: -0.04em;
}

.hero-main p {
  max-width: 780px;
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  line-height: 1.8;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #99f6e4;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 20px;
}

.hero-tags span {
  padding: 8px 12px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.86);
  background: rgba(255, 255, 255, 0.08);
}

.hero-actions {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  flex-shrink: 0;
}

.btn {
  height: 40px;
  padding: 0 18px;
  border: 0;
  border-radius: 999px;
  font-weight: 800;
  cursor: pointer;
}

.btn-primary {
  color: #064e3b;
  background: #ccfbf1;
}

.btn-ghost {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.13);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

@media (max-width: 760px) {
  .hero-card {
    flex-direction: column;
  }

  .hero-actions {
    flex-wrap: wrap;
  }
}
</style>

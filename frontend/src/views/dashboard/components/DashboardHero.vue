<template>
  <section class="dashboard-hero">
    <div class="dashboard-hero__content">
      <span class="dashboard-hero__eyebrow"><i></i> LINGQUE GEO · 监测→优化→验证</span>
      <h1>让 AI 先引用你，<em>再把引用变成增长</em></h1>
      <p>
        灵雀 GEO 是国内首个把「AI 引用监测 → 优化建议 → 内容生成 → 发布 → 引用归因」做成完整闭环的平台。
        今天发的内容，7 天后能看到 AI 答案里的位置变化。
      </p>
      <div class="dashboard-hero__meta">
        <span>真实 AI 引擎监测数据</span>
        <span>更新于 {{ currentDate }}</span>
        <span class="is-live">多模型同时运行</span>
      </div>
      <div class="dashboard-hero__actions">
        <button class="hero-button hero-button--primary" type="button" @click="$emit('navigate', '/workspace/monitoring')">
          查看 AI 可见度
        </button>
        <button class="hero-button hero-button--secondary" type="button" @click="$emit('navigate', '/workspace/keywords')">
          关键词与 Prompt 库
        </button>
        <button class="hero-button hero-button--secondary" type="button" @click="$emit('navigate', '/workspace/articles')">
          生成 GEO 文章
        </button>
      </div>
    </div>

    <div class="dashboard-hero__loop" aria-label="GEO 闭环">
      <span><i>01</i>AI 监测</span><b>→</b>
      <span><i>02</i>优化建议</span><b>→</b>
      <span><i>03</i>内容生成</span><b>→</b>
      <span><i>04</i>发布与回测</span><b>→</b>
      <span><i>05</i>引用归因</span>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{ currentDate: string }>()
defineEmits<{ (event: 'navigate', path: string): void }>()
</script>

<style scoped>
.dashboard-hero {
  position: relative;
  min-height: 260px;
  display: flex;
  flex-direction: column;
  gap: 22px;
  padding: 30px 36px 22px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 24px;
  background:
    radial-gradient(circle at 84% 15%, rgba(89, 231, 199, 0.26), transparent 24%),
    radial-gradient(circle at 55% 125%, rgba(27, 137, 164, 0.28), transparent 38%),
    linear-gradient(125deg, #071f2c 0%, #0a4248 53%, #08766c 100%);
  box-shadow: 0 26px 58px -32px rgba(4, 57, 63, 0.82);
  color: #fff;
}

.dashboard-hero::before {
  content: '';
  position: absolute;
  right: -90px;
  top: -150px;
  width: 420px;
  height: 420px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 50%;
  box-shadow: 0 0 0 52px rgba(255, 255, 255, 0.025), 0 0 0 104px rgba(255, 255, 255, 0.016);
}

.dashboard-hero__content,
.dashboard-hero__loop {
  position: relative;
  z-index: 1;
}

.dashboard-hero__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #91f0da;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.12em;
}

.dashboard-hero__eyebrow i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #59e7c7;
  box-shadow: 0 0 0 5px rgba(89, 231, 199, 0.12);
}

.dashboard-hero h1 {
  max-width: 820px;
  margin: 12px 0 10px;
  font-size: clamp(28px, 2.8vw, 42px);
  line-height: 1.1;
  letter-spacing: -0.02em;
}

.dashboard-hero h1 em {
  color: #77efd3;
  font-style: normal;
}

.dashboard-hero p {
  max-width: 760px;
  margin: 0;
  color: rgba(238, 255, 251, 0.75);
  font-size: 13px;
  line-height: 1.7;
}

.dashboard-hero__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.dashboard-hero__meta span {
  padding: 5px 9px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.055);
  color: rgba(239, 255, 251, 0.72);
  font-size: 11px;
}

.dashboard-hero__meta .is-live {
  color: #84efd5;
}

.dashboard-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.hero-button {
  min-height: 40px;
  padding: 0 14px;
  border-radius: 11px;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: transform 0.16s ease, background 0.16s ease;
}

.hero-button:hover {
  transform: translateY(-2px);
}

.hero-button--primary {
  border: 1px solid #91f5de;
  color: #086159;
  background: #e0fff8;
}

.hero-button--secondary {
  border: 1px solid rgba(255, 255, 255, 0.18);
  color: #fff;
  background: rgba(255, 255, 255, 0.075);
}

.dashboard-hero__loop {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.dashboard-hero__loop span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: rgba(244, 255, 252, 0.85);
  font-size: 12px;
  font-weight: 600;
}

.dashboard-hero__loop i {
  color: #66dfc3;
  font-size: 10px;
  font-style: normal;
  font-weight: 800;
}

.dashboard-hero__loop b {
  color: rgba(255, 255, 255, 0.28);
  font-weight: 400;
}

@media (max-width: 760px) {
  .dashboard-hero {
    padding: 24px 22px 18px;
  }

  .dashboard-hero__actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
  }

  .hero-button:first-child {
    grid-column: 1 / -1;
  }

  .dashboard-hero__loop {
    justify-content: space-between;
    gap: 6px;
    flex-wrap: wrap;
  }

  .dashboard-hero__loop b {
    display: none;
  }
}
</style>

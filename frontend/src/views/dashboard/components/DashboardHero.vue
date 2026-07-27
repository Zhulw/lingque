<template>
  <section class="dashboard-hero">
    <div class="dashboard-hero__content">
      <span class="dashboard-hero__eyebrow">LINGQUE GEO WORKSPACE</span>
      <h1>灵雀 GEO 增长工作台</h1>

      <div class="dashboard-hero__meta">
        <span>
          <i class="meta-dot"></i>
          数据周期：近 30 天
        </span>
        <span>更新于 {{ currentDate }}</span>
      </div>
    </div>

    <div class="dashboard-hero__actions">
      <button
        class="hero-button hero-button--primary"
        type="button"
        @click="$emit('navigate', '/workspace/monitoring/runs')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 15.5A8 8 0 1 1 19.2 9" />
          <path d="M12 12l5-4" />
          <path d="M12 20v-2" />
        </svg>
        开始 AI 诊断
      </button>
      <button
        class="hero-button hero-button--secondary"
        type="button"
        @click="$emit('navigate', '/workspace/articles')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 3l1.2 3.4L17 7.6l-3.1 2.1.1 3.8-3-2.3-3 2.3.1-3.8L5 7.6l3.8-1.2L10 3z" />
          <path d="M18.5 14.5l.7 2 2 .7-2 .7-.7 2-.7-2-2-.7 2-.7z" />
        </svg>
        生成 GEO 内容
      </button>
    </div>

    <div class="dashboard-hero__visual" aria-hidden="true">
      <i class="visual-orbit visual-orbit--one"></i>
      <i class="visual-orbit visual-orbit--two"></i>
      <i class="visual-core"></i>
      <span v-for="index in 10" :key="index" :class="`visual-pixel visual-pixel--${index}`"></span>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  currentDate: string
}>()

defineEmits<{
  (event: 'navigate', path: string): void
}>()
</script>

<style scoped>
.dashboard-hero {
  position: relative;
  min-height: 154px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  padding: 24px 28px;
  overflow: hidden;
  border: 1px solid #dfe4ff;
  border-radius: var(--lq-radius-xl);
  background:
    radial-gradient(circle at 78% 26%, rgba(124, 92, 255, 0.13), transparent 22%),
    linear-gradient(118deg, #ffffff 0%, #f7f8ff 58%, #f1efff 100%);
  box-shadow: var(--lq-shadow-xs);
}

.dashboard-hero::after {
  content: "";
  position: absolute;
  inset: auto 0 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(79, 91, 255, 0.22), transparent);
}

.dashboard-hero__content,
.dashboard-hero__actions {
  position: relative;
  z-index: 2;
}

.dashboard-hero__eyebrow {
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 760;
  letter-spacing: 0.16em;
}

.dashboard-hero h1 {
  margin: 7px 0 15px;
  color: var(--lq-color-text);
  font-size: clamp(27px, 2.25vw, 34px);
  line-height: 1.15;
  letter-spacing: -0.035em;
}

.dashboard-hero__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.dashboard-hero__meta span {
  min-height: 28px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 0 10px;
  border: 1px solid rgba(79, 91, 255, 0.11);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.74);
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.meta-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--lq-color-success);
  box-shadow: 0 0 0 4px rgba(16, 167, 123, 0.1);
}

.dashboard-hero__actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
}

.hero-button {
  min-height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 0 15px;
  border-radius: var(--lq-radius-md);
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform var(--lq-transition-fast),
    border-color var(--lq-transition-fast),
    background var(--lq-transition-fast),
    box-shadow var(--lq-transition-fast);
}

.hero-button:hover {
  transform: translateY(-1px);
}

.hero-button svg {
  width: 17px;
  height: 17px;
}

.hero-button--primary {
  border: 1px solid var(--lq-color-primary);
  background: var(--lq-color-primary);
  color: #fff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.2);
}

.hero-button--primary:hover {
  background: var(--lq-color-primary-hover);
  box-shadow: 0 10px 22px rgba(79, 91, 255, 0.25);
}

.hero-button--secondary {
  border: 1px solid var(--lq-color-border-strong);
  background: rgba(255, 255, 255, 0.82);
  color: var(--lq-color-text);
}

.hero-button--secondary:hover {
  border-color: #bdc5ff;
  background: #fff;
}

.dashboard-hero__visual {
  position: absolute;
  z-index: 1;
  top: 50%;
  right: 240px;
  width: 180px;
  height: 180px;
  transform: translateY(-50%);
  opacity: 0.72;
}

.visual-orbit,
.visual-core,
.visual-pixel {
  position: absolute;
  display: block;
}

.visual-orbit {
  inset: 26px;
  border: 1px solid rgba(79, 91, 255, 0.13);
  border-radius: 50%;
}

.visual-orbit--two {
  inset: 48px;
  border-color: rgba(22, 184, 212, 0.2);
}

.visual-core {
  inset: 73px;
  border-radius: 13px 13px 13px 3px;
  background: linear-gradient(135deg, var(--lq-color-primary), var(--lq-color-cyan));
  transform: rotate(45deg);
  box-shadow: 0 10px 28px rgba(79, 91, 255, 0.28);
}

.visual-pixel {
  width: 5px;
  height: 5px;
  border-radius: 2px;
  background: var(--lq-color-primary);
  opacity: 0.42;
}

.visual-pixel--1 { top: 28px; right: 43px; }
.visual-pixel--2 { top: 42px; right: 26px; }
.visual-pixel--3 { top: 58px; right: 49px; }
.visual-pixel--4 { top: 76px; right: 18px; }
.visual-pixel--5 { top: 96px; right: 38px; }
.visual-pixel--6 { top: 118px; right: 23px; }
.visual-pixel--7 { bottom: 31px; left: 38px; background: var(--lq-color-cyan); }
.visual-pixel--8 { bottom: 47px; left: 21px; background: var(--lq-color-cyan); }
.visual-pixel--9 { top: 44px; left: 30px; background: var(--lq-color-violet); }
.visual-pixel--10 { top: 67px; left: 15px; background: var(--lq-color-violet); }

@media (max-width: 1080px) {
  .dashboard-hero__visual {
    display: none;
  }
}

@media (max-width: 760px) {
  .dashboard-hero {
    align-items: flex-start;
    flex-direction: column;
    padding: 22px;
  }

  .dashboard-hero__actions {
    width: 100%;
    margin-left: 0;
  }

  .hero-button {
    flex: 1;
  }
}
</style>

<template>
  <main class="landing-page">
    <LandingNav />

    <section id="hero" class="landing-panel landing-panel-hero">
      <LandingHero />
    </section>

    <section id="product" class="landing-panel landing-panel-light">
      <LandingProductSection />
    </section>

    <section id="workflow" class="landing-panel landing-panel-dark">
      <LandingWorkflowSection />
    </section>

    <section id="trust" class="landing-panel landing-panel-light">
      <LandingTrustSection />
    </section>

    <LandingFooter />
  </main>
</template>

<script setup lang="ts">
import LandingFooter from './components/LandingFooter.vue'
import LandingHero from './components/hero/LandingHero.vue'
import LandingNav from './components/LandingNav.vue'
import LandingProductSection from './components/LandingProductSection.vue'
import LandingTrustSection from './components/LandingTrustSection.vue'
import LandingWorkflowSection from './components/LandingWorkflowSection.vue'

import './styles/landing-tokens.css'
import './styles/landing-animations.css'
</script>

<style scoped>
.landing-page {
  min-height: 100vh;
  position: relative;
  background: var(--landing-bg-soft);
  color: var(--landing-text-main);
  font-family:
    "Noto Sans SC",
    system-ui,
    -apple-system,
    BlinkMacSystemFont,
    "Segoe UI",
    sans-serif;
  overflow-x: hidden;
}

.landing-panel {
  position: relative;
  min-height: 100svh;
  width: 100%;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  padding: clamp(96px, 11vh, 128px) 0 clamp(72px, 8vh, 96px);
}

.landing-panel-hero {
  background: var(--landing-bg-soft);
  align-items: stretch;
  padding: 0;
}

.landing-panel-light {
  background: var(--landing-bg-soft);
}

.landing-panel-dark {
  background: #06453f;
  color: #fff;
}

/*
  Workflow 区是大型模拟工作台，内部组件本身已经有完整的上下留白。
  单独降低外层 panel 的上/下 padding，避免锚点跳转后上方空白过大、下方控制台被裁切。
*/
#workflow.landing-panel {
  align-items: flex-start;
  padding: clamp(60px, 7vh, 72px) 0 clamp(20px, 3vh, 30px);
  scroll-margin-top: 0;
}

.landing-panel > * {
  width: 100%;
}

.landing-panel-hero :deep(.landing-hero) {
  min-height: 100svh;
}

@media (max-width: 1000px) {
  .landing-panel {
    min-height: 100svh;
    padding: 88px 0 72px;
  }

  #workflow.landing-panel {
    padding: 58px 0 28px;
  }
}

@media (max-height: 820px) and (min-width: 1001px) {
  #workflow.landing-panel {
    padding: 52px 0 20px;
  }
}
</style>

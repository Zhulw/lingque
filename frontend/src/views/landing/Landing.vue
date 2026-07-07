<template>
  <main class="landing-page">
    <LandingNav />
    <LandingHero />
    <LandingProductSection />
    <LandingWorkflowSection />
    <LandingTrustSection />
    <LandingFooter />
  </main>
</template>

<script setup lang="ts">
import LandingFooter from './components/LandingFooter.vue'
import LandingHero from './components/LandingHero.vue'
import LandingNav from './components/LandingNav.vue'
import LandingProductSection from './components/LandingProductSection.vue'
import LandingTrustSection from './components/LandingTrustSection.vue'
import LandingWorkflowSection from './components/LandingWorkflowSection.vue'
</script>

<style scoped>
.landing-page {
  min-height: 100vh;
  background: #fbfaf6;
  color: #073b36;
  font-family: "Noto Sans SC", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  overflow-x: hidden;
}

.landing-page::before {
  content: "";
  position: absolute;
  inset: 0 0 auto 0;
  height: 860px;
  background:
    radial-gradient(circle at 22% 18%, rgba(45, 212, 191, 0.22), transparent 32%),
    radial-gradient(circle at 82% 20%, rgba(216, 168, 67, 0.18), transparent 28%),
    linear-gradient(135deg, #052f2c 0%, #062923 48%, #031c1c 100%);
  z-index: 0;
}

@media (max-width: 1000px) {
  .landing-page::before {
    height: 650px;
  }
}
</style>

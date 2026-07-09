<template>
  <section class="landing-hero">
    <HeroBackground />

    <div class="hero-container">
      <HeroCopy />
      <HeroVisualStage />
    </div>
  </section>
</template>

<script setup lang="ts">
import HeroBackground from './HeroBackground.vue'
import HeroCopy from './HeroCopy.vue'
import HeroVisualStage from './HeroVisualStage.vue'
</script>

<style scoped>
.landing-hero {
  position: relative;
  min-height: 820px;
  padding-top: 104px;
  overflow: hidden;
}

@media (max-width: 1000px) {
  .landing-hero {
    min-height: 650px;
    padding-top: 86px;
  }

  .hero-container {
    min-height: 560px;
    grid-template-columns: 1fr;
    text-align: center;
  }
}

.hero-container {
  position: relative;
  z-index: 2;
  width: var(--landing-container);
  min-height: 690px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 0.98fr 1.02fr;
  align-items: center;
  gap: 68px;
}

@media (max-width: 1000px) {
  .landing-hero {
    min-height: 650px;
  }

  .hero-container {
    min-height: 560px;
    grid-template-columns: 1fr;
    text-align: center;
  }
}
</style>
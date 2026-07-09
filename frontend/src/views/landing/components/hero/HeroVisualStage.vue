<template>
  <div class="visual-stage">
    <GeoModeTabs
      :modes="heroModes"
      :active-mode="activeMode"
      @change="activeMode = $event"
    />

    <section class="visual-shell">
      <div class="chart-card chart-main">
        <div class="card-head">
          <div>
            <span>Brand Mentions</span>
            <strong>品牌提及率</strong>
          </div>
          <b>{{ activeModeData.mentionRate }}%</b>
        </div>

        <div class="chart-placeholder">
          <i
            v-for="(point, index) in activeModeData.lineData"
            :key="index"
            :style="{ height: `${point}%` }"
          ></i>
        </div>
      </div>

      <div class="chart-card score-card">
        <span>Overall GEO Score</span>
        <strong>{{ activeModeData.geoScore }}%</strong>

        <div class="metric-line">
          <small>推荐率</small>
          <em>{{ activeModeData.recommendationRate }}%</em>
        </div>

        <div class="progress">
          <i :style="{ width: `${activeModeData.geoScore}%` }"></i>
        </div>

        <div class="metric-line">
          <small>内容缺口</small>
          <em>{{ activeModeData.contentGaps }} 项</em>
        </div>
      </div>

      <div class="chart-card share-card">
        <div class="share-ring"></div>
        <div>
          <span>AI Brand Share</span>
          <strong>{{ ownShare }}%</strong>
          <p>{{ activeModeData.title }}</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import GeoModeTabs from './GeoModeTabs.vue'
import { heroModes, type HeroModeKey } from '../../data/heroModes'

const activeMode = ref<HeroModeKey>('diagnosis')

const activeModeData = computed(() => {
  return heroModes.find((item) => item.key === activeMode.value) || heroModes[0]
})

const ownShare = computed(() => {
  return activeModeData.value.shareData[0]?.value || 0
})
</script>

<style scoped>
.visual-stage {
  position: relative;
  z-index: 2;
  display: grid;
  gap: 18px;
  justify-items: start;
  animation: landing-fade-up 0.7s ease 0.08s both;
}

.visual-shell {
  position: relative;
  width: min(560px, 100%);
  min-height: 420px;
}

.chart-card {
  position: absolute;
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 28px;
  background: var(--landing-surface);
  box-shadow: var(--landing-shadow);
  backdrop-filter: blur(22px);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.chart-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 30px 90px rgba(18, 36, 32, 0.16);
}

.chart-main {
  left: 18px;
  top: 18px;
  width: 360px;
  padding: 24px;
  animation: landing-float-soft 5s ease-in-out infinite;
}

.score-card {
  right: 0;
  top: 112px;
  width: 300px;
  padding: 24px;
  animation: landing-float-soft 5.4s ease-in-out infinite;
  animation-delay: 0.35s;
}

.share-card {
  left: 0;
  bottom: 0;
  width: 430px;
  min-height: 150px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 22px;
  animation: landing-float-soft 5.8s ease-in-out infinite;
  animation-delay: 0.7s;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.chart-card span {
  display: block;
  color: var(--landing-text-muted);
  font-size: 12px;
  font-weight: 850;
}

.chart-card strong,
.card-head b {
  display: block;
  margin-top: 7px;
  color: var(--landing-text-main);
  font-size: 28px;
  line-height: 1;
  letter-spacing: -0.05em;
}

.card-head strong {
  font-size: 15px;
  letter-spacing: 0;
}

.chart-placeholder {
  height: 150px;
  margin-top: 28px;
  display: flex;
  align-items: flex-end;
  gap: 14px;
  border-top: 1px solid rgba(16, 32, 29, 0.08);
  border-bottom: 1px solid rgba(16, 32, 29, 0.08);
  padding: 16px 0;
}

.chart-placeholder i {
  flex: 1;
  min-height: 24px;
  border-radius: 999px 999px 6px 6px;
  background: linear-gradient(180deg, var(--landing-purple), var(--landing-primary-light));
  transition: height 0.32s ease;
}

.metric-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18px;
  color: var(--landing-text-muted);
}

.metric-line small,
.metric-line em {
  font-style: normal;
  font-size: 13px;
  font-weight: 850;
}

.progress {
  height: 14px;
  margin-top: 14px;
  border-radius: 999px;
  background: rgba(79, 70, 229, 0.1);
  overflow: hidden;
}

.progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--landing-purple), var(--landing-primary));
  transition: width 0.32s ease;
}

.share-ring {
  width: 106px;
  height: 106px;
  flex: 0 0 auto;
  border-radius: 50%;
  background:
    radial-gradient(circle, rgba(255, 255, 255, 0.95) 0 48%, transparent 49%),
    conic-gradient(
      var(--landing-primary) 0 44%,
      var(--landing-purple) 44% 67%,
      var(--landing-gold) 67% 84%,
      rgba(16, 32, 29, 0.14) 84% 100%
    );
}

.share-card p {
  margin: 10px 0 0;
  color: var(--landing-text-muted);
  font-size: 13px;
  line-height: 1.7;
  font-weight: 650;
}

@media (max-width: 1000px) {
  .visual-stage {
    display: none;
  }
}
</style>
<template>
  <div class="capability-map" aria-label="GEO 系统能力地图">
    <div class="map-header">
      <span>Capability Loop</span>
      <strong>建档 → 诊断 → 生产 → 回测</strong>
    </div>

    <div class="map-frame">
      <div class="flow-ring" aria-hidden="true">
        <span class="flow-line flow-line--top" />
        <span class="flow-line flow-line--right" />
        <span class="flow-line flow-line--bottom" />
        <span class="flow-line flow-line--left" />

        <span class="flow-arrow flow-arrow--top">→</span>
        <span class="flow-arrow flow-arrow--right">↓</span>
        <span class="flow-arrow flow-arrow--bottom">←</span>
        <span class="flow-arrow flow-arrow--left">↑</span>
      </div>

      <ProductCapabilityCard
        v-for="(capability, index) in productCapabilities"
        :key="capability.id"
        :capability="capability"
        :class="`map-card map-card--${index + 1}`"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { productCapabilities } from '../../data/productCapabilities'
import ProductCapabilityCard from './ProductCapabilityCard.vue'
</script>

<style scoped>
.capability-map {
  position: relative;
}

.map-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  padding: 0 4px;
}

.map-header span {
  color: var(--landing-text-soft);
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.map-header strong {
  color: var(--landing-primary-dark);
  font-size: 13px;
  font-weight: 950;
}

.map-frame {
  position: relative;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-template-rows: repeat(2, minmax(222px, auto));
  gap: 26px 28px;
  padding: 14px;
}

.map-frame::before {
  content: '';
  position: absolute;
  inset: 0;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 32px;
  background: rgba(255, 255, 255, 0.34);
  box-shadow: 0 22px 70px rgba(18, 36, 32, 0.06);
}

.map-card--1 {
  grid-column: 1;
  grid-row: 1;
}

.map-card--2 {
  grid-column: 2;
  grid-row: 1;
}

.map-card--3 {
  grid-column: 2;
  grid-row: 2;
}

.map-card--4 {
  grid-column: 1;
  grid-row: 2;
}

.flow-ring {
  position: absolute;
  z-index: 1;
  inset: 104px 124px;
  pointer-events: none;
}

.flow-ring::before {
  content: '';
  position: absolute;
  inset: 18px;
  border-radius: 32px;
  background:
    radial-gradient(circle at 18% 20%, rgba(94, 234, 212, 0.22), transparent 34%),
    radial-gradient(circle at 82% 78%, rgba(99, 102, 241, 0.14), transparent 38%);
  filter: blur(8px);
  opacity: 0.75;
}

.flow-line {
  position: absolute;
  display: block;
  background: linear-gradient(90deg, rgba(15, 118, 110, 0), rgba(15, 118, 110, 0.24), rgba(15, 118, 110, 0));
}

.flow-line--top,
.flow-line--bottom {
  left: 18%;
  right: 18%;
  height: 1px;
}

.flow-line--top {
  top: 0;
}

.flow-line--bottom {
  bottom: 0;
}

.flow-line--right,
.flow-line--left {
  top: 18%;
  bottom: 18%;
  width: 1px;
  background: linear-gradient(180deg, rgba(15, 118, 110, 0), rgba(15, 118, 110, 0.22), rgba(15, 118, 110, 0));
}

.flow-line--right {
  right: 0;
}

.flow-line--left {
  left: 0;
}

.flow-arrow {
  position: absolute;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border: 1px solid rgba(15, 118, 110, 0.12);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  color: var(--landing-primary);
  font-size: 13px;
  font-weight: 950;
  box-shadow: 0 10px 24px rgba(18, 36, 32, 0.08);
  backdrop-filter: blur(12px);
}

.flow-arrow--top {
  top: -13px;
  left: 50%;
  transform: translateX(-50%);
}

.flow-arrow--right {
  right: -13px;
  top: 50%;
  transform: translateY(-50%);
}

.flow-arrow--bottom {
  bottom: -13px;
  left: 50%;
  transform: translateX(-50%);
}

.flow-arrow--left {
  left: -13px;
  top: 50%;
  transform: translateY(-50%);
}

@media (max-width: 1120px) {
  .map-frame {
    grid-template-rows: repeat(2, minmax(210px, auto));
  }
}

@media (max-width: 720px) {
  .map-header {
    align-items: flex-start;
    flex-direction: column;
    gap: 6px;
  }

  .map-frame {
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding: 12px;
  }

  .flow-ring {
    display: none;
  }

  .map-card {
    grid-column: auto;
    grid-row: auto;
  }


}
</style>

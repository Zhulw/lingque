<template>
  <div class="guofeng-particles-root" aria-hidden="true">
    <span
      v-for="i in 20"
      :key="i"
      class="stardust-node"
      :style="getNodeStyle(i)"
    ></span>
  </div>
</template>

<script setup lang="ts">
function getNodeStyle(i: number) {
  const left = (i * 5.1 + (i % 3) * 7.3) % 98
  const top = (i * 6.3 + (i % 4) * 8.1) % 95
  const isGold = i % 3 === 0
  const color = isGold ? '#B8860B' : '#C28E20'
  const glow = isGold ? 'rgba(194, 142, 32, 0.55)' : 'rgba(194, 142, 32, 0.55)'
  const size = i % 4 === 0 ? 3.5 : (i % 2 === 0 ? 2.5 : 2)
  const duration = 12 + (i % 5) * 3
  const delay = (i % 6) * 1.1
  return {
    left: `${left}%`,
    top: `${top}%`,
    width: `${size}px`,
    height: `${size}px`,
    backgroundColor: color,
    boxShadow: `0 0 8px ${glow}`,
    animationDuration: `${duration}s`,
    animationDelay: `${delay}s`
  }
}
</script>

<style scoped>
.guofeng-particles-root {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}

.stardust-node {
  position: absolute;
  border-radius: 50%;
  opacity: 0.5;
  animation: floatGentle ease-in-out infinite alternate;
}
</style>

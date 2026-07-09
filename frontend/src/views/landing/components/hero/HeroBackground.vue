<template>
  <div class="hero-background" aria-hidden="true">
    <div class="glow glow-purple"></div>
    <div class="glow glow-teal"></div>
    <div class="glow glow-gold"></div>
    <div class="grid-layer"></div>
    <div class="dot dot-one"></div>
    <div class="dot dot-two"></div>
  </div>
</template>

<style scoped>
.hero-background {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.hero-background::before {
  content: "";
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 18% 74%, rgba(79, 70, 229, 0.15), transparent 34%),
    radial-gradient(circle at 78% 76%, rgba(94, 234, 212, 0.26), transparent 32%),
    radial-gradient(circle at 78% 18%, rgba(216, 168, 67, 0.22), transparent 30%),
    linear-gradient(180deg, #fbfaf6 0%, #f7f8f4 100%);
}

.grid-layer {
  position: absolute;
  inset: 80px 0 auto;
  height: 620px;
  background:
    linear-gradient(rgba(16, 32, 29, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(16, 32, 29, 0.035) 1px, transparent 1px);
  background-size: 42px 42px;
  mask-image: radial-gradient(circle at 58% 45%, black 0, transparent 70%);
}

.glow {
  position: absolute;
  border-radius: 999px;
  filter: blur(34px);
  opacity: 0.82;
  animation: landing-glow-drift 8s ease-in-out infinite;
}

.glow-purple {
  width: 360px;
  height: 360px;
  left: 10%;
  bottom: 10%;
  background: rgba(79, 70, 229, 0.22);
}

.glow-teal {
  width: 390px;
  height: 390px;
  right: 12%;
  bottom: 8%;
  background: rgba(94, 234, 212, 0.34);
  animation-delay: 1.2s;
}

.glow-gold {
  width: 320px;
  height: 320px;
  right: 10%;
  top: 10%;
  background: rgba(216, 168, 67, 0.23);
  animation-delay: 2s;
}

.dot {
  position: absolute;
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: var(--landing-primary);
  box-shadow: 0 0 0 8px rgba(15, 118, 110, 0.1);
  animation: landing-pulse-soft 2.6s ease-in-out infinite;
}

.dot-one {
  left: 18%;
  top: 26%;
}

.dot-two {
  right: 22%;
  top: 42%;
  background: var(--landing-purple);
  box-shadow: 0 0 0 8px rgba(79, 70, 229, 0.1);
  animation-delay: 0.8s;
}
</style>
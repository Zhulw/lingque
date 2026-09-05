<template>
  <div class="workflow-background" aria-hidden="true">
    <div class="workflow-glow workflow-glow--left" />
    <div class="workflow-glow workflow-glow--right" />
    <div class="workflow-glow workflow-glow--center" />
    <div class="workflow-grid" />
    <span class="workflow-dot workflow-dot--one" />
    <span class="workflow-dot workflow-dot--two" />
    <span class="workflow-dot workflow-dot--three" />
  </div>
</template>

<style scoped>
.workflow-background {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.workflow-background::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 18% 32%, rgba(94, 234, 212, 0.15), transparent 34%),
    radial-gradient(circle at 82% 22%, rgba(216, 168, 67, 0.08), transparent 30%),
    radial-gradient(circle at 76% 76%, rgba(129, 140, 248, 0.07), transparent 34%),
    linear-gradient(135deg, #f3f6f3 0%, #f1f5f1 46%, #edf4ef 100%);
}

.workflow-background::after {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.28), rgba(255, 255, 255, 0.04)),
    radial-gradient(circle at 50% 0%, rgba(255, 255, 255, 0.42), transparent 46%);
}

.workflow-grid {
  position: absolute;
  inset: 0;
  z-index: 1;
  background:
    linear-gradient(rgba(15, 118, 110, 0.032) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.028) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(circle at center, black 0%, transparent 78%);
}

.workflow-glow {
  position: absolute;
  z-index: 1;
  border-radius: 999px;
  filter: blur(22px);
  opacity: 0.52;
}

.workflow-glow--left {
  left: 6%;
  top: 24%;
  width: 360px;
  height: 360px;
  background: rgba(94, 234, 212, 0.14);
}

.workflow-glow--right {
  right: 8%;
  bottom: 14%;
  width: 340px;
  height: 340px;
  background: rgba(216, 168, 67, 0.09);
}

.workflow-glow--center {
  left: 46%;
  top: 44%;
  width: 420px;
  height: 420px;
  background: rgba(255, 255, 255, 0.28);
  transform: translate(-50%, -50%);
}

.workflow-dot {
  position: absolute;
  z-index: 2;
  width: 9px;
  height: 9px;
  border-radius: 999px;
  background: #c28e20;
  box-shadow: 0 0 24px rgba(20, 184, 166, 0.48);
}

.workflow-dot--one {
  left: 17%;
  top: 31%;
}

.workflow-dot--two {
  right: 20%;
  top: 22%;
  background: #be123c;
  box-shadow: 0 0 24px rgba(99, 102, 241, 0.34);
}

.workflow-dot--three {
  right: 12%;
  bottom: 20%;
  background: #d8a843;
  box-shadow: 0 0 24px rgba(216, 168, 67, 0.46);
}
</style>
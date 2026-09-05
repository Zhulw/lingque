<template>
  <div class="product-background" aria-hidden="true">
    <div class="product-glow product-glow--teal" />
    <div class="product-glow product-glow--purple" />
    <div class="product-grid" />
    <div class="product-node product-node--one" />
    <div class="product-node product-node--two" />
    <div class="product-node product-node--three" />
  </div>
</template>

<style scoped>
.product-background {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}

.product-background::before {
  content: '';
  position: absolute;
  inset: 7% 4% 6%;
  border-radius: 46px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.56), rgba(255, 255, 255, 0.1)),
    radial-gradient(circle at 12% 22%, rgba(94, 234, 212, 0.16), transparent 34%),
    radial-gradient(circle at 82% 26%, rgba(190, 18, 60, 0.12), transparent 32%);
  border: 1px solid rgba(16, 32, 29, 0.06);
}

.product-glow {
  position: absolute;
  border-radius: 999px;
  filter: blur(4px);
}

.product-glow--teal {
  width: 360px;
  height: 360px;
  left: 4%;
  bottom: 4%;
  background: rgba(94, 234, 212, 0.16);
}

.product-glow--purple {
  width: 300px;
  height: 300px;
  right: 7%;
  top: 10%;
  background: rgba(190, 18, 60, 0.1);
}

.product-grid {
  position: absolute;
  inset: 9% 3% 7%;
  opacity: 0.36;
  background-image:
    linear-gradient(rgba(15, 118, 110, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.08) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(circle at 64% 46%, #000 0, rgba(0, 0, 0, 0.72) 42%, transparent 78%);
}

.product-node {
  position: absolute;
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: var(--landing-primary-light);
  box-shadow: 0 0 0 8px rgba(94, 234, 212, 0.12);
}

.product-node--one {
  left: 12%;
  top: 23%;
}

.product-node--two {
  right: 14%;
  top: 62%;
  background: var(--landing-purple);
  box-shadow: 0 0 0 8px rgba(190, 18, 60, 0.1);
}

.product-node--three {
  left: 47%;
  bottom: 16%;
  background: var(--landing-gold);
  box-shadow: 0 0 0 8px rgba(216, 168, 67, 0.12);
}

@media (max-width: 720px) {
  .product-background::before {
    inset: 0;
    border-radius: 0;
  }

  .product-grid {
    opacity: 0.22;
  }
}
</style>

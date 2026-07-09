<template>
  <section class="product-section">
    <ProductBackground />

    <div class="product-container">
      <div class="product-copy">
        <ProductIntro />
      </div>

      <div class="product-map">
        <ProductCapabilityMap />
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import ProductBackground from './product/ProductBackground.vue'
import ProductCapabilityMap from './product/ProductCapabilityMap.vue'
import ProductIntro from './product/ProductIntro.vue'
</script>

<style scoped>
.product-section {
  position: relative;
  width: 100%;
  overflow: hidden;
}

.product-container {
  position: relative;
  z-index: 2;
  width: min(1360px, calc(100% - 88px));
  min-height: 680px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: minmax(420px, 520px) minmax(620px, 700px);
  justify-content: space-between;
  align-items: center;
  column-gap: clamp(72px, 7vw, 120px);
}

.product-copy {
  min-width: 0;
  justify-self: start;
}

.product-map {
  width: min(100%, 700px);
  min-width: 0;
  justify-self: end;
}

@media (max-width: 1240px) {
  .product-container {
    width: min(100% - 64px, 1180px);
    grid-template-columns: 1fr;
    min-height: auto;
    row-gap: 48px;
    padding: 18px 0;
  }

  .product-copy,
  .product-map {
    width: 100%;
    justify-self: stretch;
  }
}

@media (max-width: 720px) {
  .product-container {
    width: min(100% - 32px, 1180px);
    row-gap: 28px;
  }
}
</style>
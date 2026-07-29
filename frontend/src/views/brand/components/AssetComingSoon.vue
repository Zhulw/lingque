<template>
  <section class="coming-soon">
    <div class="coming-soon__copy">
      <div class="coming-soon__breadcrumb">企业资产 / {{ title }}</div>
      <span class="coming-soon__status">规划中 · 敬请期待</span>
      <h1>{{ title }}</h1>
      <p>{{ description }}</p>

      <div class="coming-soon__scope">
        <span>规划范围</span>
        <div>
          <em v-for="item in scope" :key="item">{{ item }}</em>
        </div>
      </div>
    </div>

    <div class="coming-soon__visual" aria-hidden="true">
      <div class="visual-orbit visual-orbit--outer"></div>
      <div class="visual-orbit visual-orbit--inner"></div>
      <div class="visual-core">
        <svg viewBox="0 0 24 24">
          <path v-for="path in iconPaths" :key="path" :d="path"></path>
        </svg>
      </div>
      <span class="visual-dot visual-dot--one"></span>
      <span class="visual-dot visual-dot--two"></span>
      <span class="visual-dot visual-dot--three"></span>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  description: string
  scope: string[]
  iconPaths: string[]
}>()
</script>

<style scoped>
.coming-soon {
  min-height: calc(100vh - 132px);
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(320px, 0.72fr);
  align-items: center;
  gap: 72px;
  padding: clamp(44px, 7vw, 96px);
  overflow: hidden;
  border: 1px solid #e4e8f4;
  border-radius: 24px;
  background:
    radial-gradient(circle at 85% 22%, rgba(111, 93, 246, 0.11), transparent 28%),
    radial-gradient(circle at 60% 100%, rgba(37, 181, 214, 0.08), transparent 32%),
    #ffffff;
  box-shadow: 0 18px 50px rgba(34, 45, 84, 0.06);
}

.coming-soon__copy {
  position: relative;
  z-index: 2;
  max-width: 660px;
}

.coming-soon__breadcrumb {
  margin-bottom: 30px;
  color: #8a93a8;
  font-size: 13px;
  font-weight: 600;
}

.coming-soon__status {
  display: inline-flex;
  align-items: center;
  min-height: 30px;
  padding: 0 12px;
  border: 1px solid rgba(79, 91, 255, 0.14);
  border-radius: 999px;
  background: #f1f3ff;
  color: #4f5bff;
  font-size: 12px;
  font-weight: 700;
}

h1,
p {
  margin: 0;
}

h1 {
  margin-top: 18px;
  color: #172033;
  font-size: clamp(34px, 4vw, 48px);
  line-height: 1.18;
  letter-spacing: -0.035em;
}

p {
  max-width: 620px;
  margin-top: 18px;
  color: #69748a;
  font-size: 16px;
  line-height: 1.8;
}

.coming-soon__scope {
  margin-top: 38px;
}

.coming-soon__scope > span {
  display: block;
  margin-bottom: 12px;
  color: #9098aa;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.coming-soon__scope > div {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
}

.coming-soon__scope em {
  padding: 8px 12px;
  border: 1px solid #e5e8f2;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.82);
  color: #58647a;
  font-size: 13px;
  font-style: normal;
  font-weight: 600;
}

.coming-soon__visual {
  position: relative;
  width: min(34vw, 410px);
  aspect-ratio: 1;
  justify-self: center;
}

.visual-orbit {
  position: absolute;
  inset: 50%;
  border: 1px solid rgba(79, 91, 255, 0.13);
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.visual-orbit--outer {
  width: 100%;
  height: 100%;
  box-shadow:
    inset 0 0 60px rgba(79, 91, 255, 0.025),
    0 0 80px rgba(111, 93, 246, 0.04);
}

.visual-orbit--inner {
  width: 66%;
  height: 66%;
  border-style: dashed;
}

.visual-core {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 112px;
  height: 112px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(79, 91, 255, 0.13);
  border-radius: 31px;
  background: linear-gradient(145deg, #ffffff 0%, #f3f4ff 100%);
  color: #5662f4;
  box-shadow:
    0 24px 60px rgba(79, 91, 255, 0.15),
    inset 0 1px 0 #ffffff;
  transform: translate(-50%, -50%) rotate(-4deg);
}

.visual-core svg {
  width: 43px;
  height: 43px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.visual-dot {
  position: absolute;
  width: 13px;
  height: 13px;
  border: 3px solid #fff;
  border-radius: 50%;
  background: #6f5df6;
  box-shadow: 0 5px 14px rgba(79, 91, 255, 0.25);
}

.visual-dot--one {
  top: 13%;
  left: 47%;
}

.visual-dot--two {
  right: 11%;
  bottom: 28%;
  background: #21b6d7;
}

.visual-dot--three {
  bottom: 13%;
  left: 22%;
  background: #8792ff;
}

@media (max-width: 1080px) {
  .coming-soon {
    min-height: auto;
    grid-template-columns: 1fr;
    gap: 36px;
  }

  .coming-soon__visual {
    width: min(66vw, 330px);
  }
}

@media (max-width: 680px) {
  .coming-soon {
    padding: 28px 22px;
    border-radius: 18px;
  }

  .coming-soon__breadcrumb {
    margin-bottom: 22px;
  }

  .coming-soon__visual {
    width: min(72vw, 280px);
  }
}
</style>

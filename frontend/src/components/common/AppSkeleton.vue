<template>
  <span
    class="lq-skeleton"
    :class="[`lq-skeleton-${variant}`, { block }]"
    :style="style"
  ></span>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** text=文字行 rect=矩形块 circle=圆形 */
    variant?: 'text' | 'rect' | 'circle'
    width?: string
    height?: string
    radius?: string
    /** 占满一行（display:block） */
    block?: boolean
  }>(),
  {
    variant: 'text',
    width: '100%',
    height: '',
    radius: '',
    block: false
  }
)

const style = computed(() => ({
  width: props.width,
  height: props.height || undefined,
  borderRadius: props.radius || undefined
}))
</script>

<style scoped>
.lq-skeleton {
  display: inline-block;
  flex: none;
  background: linear-gradient(90deg, #edf0f6 25%, #f7f9fc 37%, #edf0f6 63%);
  background-size: 400% 100%;
  animation: lq-skeleton-wave 1.4s ease infinite;
}

.lq-skeleton-text {
  height: 12px;
  border-radius: 6px;
}

.lq-skeleton-rect {
  border-radius: 8px;
}

.lq-skeleton-circle {
  border-radius: 50%;
}

.block {
  display: block;
}

@keyframes lq-skeleton-wave {
  0% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0 50%;
  }
}

@media (prefers-reduced-motion: reduce) {
  .lq-skeleton {
    animation: none;
  }
}
</style>

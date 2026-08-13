<template>
  <div
    v-show="visible"
    class="route-progress"
    :class="{ done: finished }"
  >
    <div class="route-progress-bar" :style="{ width: progress + '%' }"></div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const visible = ref(false)
const finished = ref(false)
const progress = ref(0)
let timer: ReturnType<typeof setInterval> | null = null
let hideTimer: ReturnType<typeof setTimeout> | null = null
let activeRequests = 0
let routePending = false

function start() {
  if (hideTimer) {
    clearTimeout(hideTimer)
    hideTimer = null
  }
  finished.value = false
  visible.value = true
  progress.value = 8
  if (timer) clearInterval(timer)
  timer = setInterval(() => {
    // 渐进逼近，避免直接跳到 100%，渲染更真实
    progress.value = Math.min(progress.value + (100 - progress.value) * 0.12 + 1.2, 92)
  }, 200)
}

function done() {
  if (routePending || activeRequests > 0) return
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  progress.value = 100
  finished.value = true
  hideTimer = setTimeout(() => {
    visible.value = false
    progress.value = 0
    finished.value = false
  }, 320)
}

// 组件挂载后注册，首次整页加载不显示进度条（由页面骨架屏承接）
router.beforeEach((to, from) => {
  if (to.fullPath !== from.fullPath) {
    routePending = true
    start()
  }
  return true
})
router.afterEach(() => {
  routePending = false
  done()
})

function handleRequestStart() {
  activeRequests += 1
  start()
}

function handleRequestEnd() {
  activeRequests = Math.max(0, activeRequests - 1)
  done()
}

onMounted(() => {
  window.addEventListener('lingque:request:start', handleRequestStart)
  window.addEventListener('lingque:request:end', handleRequestEnd)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  if (hideTimer) clearTimeout(hideTimer)
  window.removeEventListener('lingque:request:start', handleRequestStart)
  window.removeEventListener('lingque:request:end', handleRequestEnd)
})
</script>

<style scoped>
.route-progress {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 3000;
  height: 3px;
  pointer-events: none;
  overflow: hidden;
  opacity: 1;
  transition: opacity 0.3s ease;
}

.route-progress.done {
  opacity: 0;
}

.route-progress-bar {
  height: 100%;
  border-radius: 0 2px 2px 0;
  background: linear-gradient(90deg, var(--lq-color-primary), var(--lq-color-violet), var(--lq-color-cyan));
  box-shadow: 0 0 8px rgba(79, 91, 255, 0.45);
  transition: width 0.2s ease;
}
</style>

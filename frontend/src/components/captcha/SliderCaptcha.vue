<template>
  <div class="slider-captcha-container">
    <div class="captcha-header">
      <span class="captcha-title">安全验证</span>
      <button class="refresh-btn" @click="fetchCaptcha" title="刷新验证码">
        <svg viewBox="0 0 24 24" width="16" height="16" stroke="currentColor" stroke-width="2" fill="none">
          <path d="M23 4v6h-6M1 20v-6h6"></path>
          <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
        </svg>
      </button>
    </div>

    <!-- 拼图背景画布区域 -->
    <div class="captcha-stage" ref="stageRef">
      <div class="bg-card">
        <div class="pattern-bg"></div>
        <!-- 缺口阴影卡片 -->
        <div 
          class="puzzle-hole" 
          :style="{ left: targetX + 'px', top: yPosition + 'px' }"
        ></div>
        <!-- 被拖动的拼接小块 -->
        <div 
          class="puzzle-block"
          :class="{ shaking: isShaking, success: isSuccess }"
          :style="{ left: currentX + 'px', top: yPosition + 'px' }"
        ></div>
      </div>
      <div v-if="verifying" class="verifying-overlay">
        <div class="spinner"></div>
        <span>正在校验拼图...</span>
      </div>
    </div>

    <!-- 底部滑动条轨 -->
    <div class="slider-track" ref="trackRef">
      <div class="track-bg" :style="{ width: currentX + 20 + 'px' }"></div>
      <div class="track-tip" v-if="!isDragging && currentX === 0">
        向右拖动滑块完成拼图
      </div>
      <div 
        class="slider-handle"
        :class="{ dragging: isDragging, success: isSuccess }"
        :style="{ transform: `translateX(${currentX}px)` }"
        @mousedown="startDrag"
        @touchstart.passive="startDrag"
      >
        <svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor">
          <path d="M8.59 16.59L13.17 12 8.59 7.41 10 6l6 6-6 6-1.41-1.41z"/>
        </svg>
      </div>
    </div>

    <div v-if="errorMessage" class="error-tip">
      {{ errorMessage }}
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import request from '@/api/request'

const emit = defineEmits<{
  (e: 'success', token: string): void
  (e: 'fail'): void
}>()

const sessionId = ref('')
const targetX = ref(120)
const yPosition = ref(30)
const currentX = ref(0)
const isDragging = ref(false)
const verifying = ref(false)
const isShaking = ref(false)
const isSuccess = ref(false)
const errorMessage = ref('')

let startMouseX = 0

async function fetchCaptcha() {
  currentX.value = 0
  errorMessage.value = ''
  isSuccess.value = false
  isShaking.value = false

  try {
    const res = await request.get('/auth/captcha/slider')
    const data = res.data.data
    sessionId.value = data.sessionId
    targetX.value = data.targetX
    yPosition.value = data.yPosition
  } catch (err) {
    errorMessage.value = '获取验证码失败，请重试'
  }
}

function startDrag(e: MouseEvent | TouchEvent) {
  if (isSuccess.value || verifying.value) return
  isDragging.value = true
  errorMessage.value = ''
  
  startMouseX = 'touches' in e ? e.touches[0].clientX : e.clientX

  window.addEventListener('mousemove', onDrag)
  window.addEventListener('mouseup', stopDrag)
  window.addEventListener('touchmove', onDrag)
  window.addEventListener('touchend', stopDrag)
}

function onDrag(e: MouseEvent | TouchEvent) {
  if (!isDragging.value) return
  const clientX = 'touches' in e ? e.touches[0].clientX : e.clientX
  const deltaX = clientX - startMouseX
  // 约束在 0 到 240px 之间
  currentX.value = Math.max(0, Math.min(240, deltaX))
}

async function stopDrag() {
  if (!isDragging.value) return
  isDragging.value = false

  window.removeEventListener('mousemove', onDrag)
  window.removeEventListener('mouseup', stopDrag)
  window.removeEventListener('touchmove', onDrag)
  window.removeEventListener('touchend', stopDrag)

  verifying.value = true
  try {
    const res = await request.post('/auth/captcha/verify', {
      sessionId: sessionId.value,
      moveX: currentX.value
    })
    const result = res.data.data
    if (result.success && result.captchaToken) {
      isSuccess.value = true
      emit('success', result.captchaToken)
    } else {
      isShaking.value = true
      errorMessage.value = result.message || '拼图位置未对齐，请重试'
      emit('fail')
      setTimeout(() => {
        isShaking.value = false
        fetchCaptcha()
      }, 800)
    }
  } catch (err: any) {
    errorMessage.value = '验证服务器响应失败'
    fetchCaptcha()
  } finally {
    verifying.value = false
  }
}

onMounted(() => {
  fetchCaptcha()
})

onUnmounted(() => {
  window.removeEventListener('mousemove', onDrag)
  window.removeEventListener('mouseup', stopDrag)
  window.removeEventListener('touchmove', onDrag)
  window.removeEventListener('touchend', stopDrag)
})
</script>

<style scoped>
.slider-captcha-container {
  width: 100%;
  max-width: 320px;
  background: #ffffff;
  border-radius: 12px;
  padding: 14px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
  user-select: none;
}

.captcha-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.captcha-title {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.refresh-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: #94a3b8;
  transition: color 0.2s;
}

.refresh-btn:hover {
  color: #0284c7;
}

.captcha-stage {
  position: relative;
  width: 292px;
  height: 140px;
  border-radius: 8px;
  overflow: hidden;
  margin-bottom: 12px;
}

.bg-card {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #0369a1 100%);
  position: relative;
}

.pattern-bg {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.15) 1px, transparent 1px);
  background-size: 12px 12px;
}

.puzzle-hole {
  position: absolute;
  width: 42px;
  height: 42px;
  background: rgba(0, 0, 0, 0.55);
  border: 2px dashed rgba(255, 255, 255, 0.6);
  border-radius: 6px;
  box-shadow: inset 0 0 10px rgba(0, 0, 0, 0.8);
}

.puzzle-block {
  position: absolute;
  width: 42px;
  height: 42px;
  background: linear-gradient(135deg, #38bdf8 0%, #0284c7 100%);
  border: 2px solid #ffffff;
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.35);
  transition: transform 0.05s ease-out;
}

.puzzle-block.shaking {
  animation: shake 0.4s ease-in-out;
}

.puzzle-block.success {
  border-color: #22c55e;
  background: linear-gradient(135deg, #4ade80 0%, #16a34a 100%);
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  20%, 60% { transform: translateX(-6px); }
  40%, 80% { transform: translateX(6px); }
}

.verifying-overlay {
  position: absolute;
  inset: 0;
  background: rgba(15, 23, 42, 0.7);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 12px;
  gap: 8px;
}

.spinner {
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #38bdf8;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.slider-track {
  position: relative;
  width: 292px;
  height: 40px;
  background: #f1f5f9;
  border-radius: 20px;
  border: 1px solid #e2e8f0;
  overflow: hidden;
}

.track-bg {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  background: #e0f2fe;
  border-radius: 20px;
}

.track-tip {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #64748b;
  pointer-events: none;
}

.slider-handle {
  position: absolute;
  left: 0;
  top: 0;
  width: 40px;
  height: 38px;
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #0284c7;
  cursor: grab;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
  transition: background 0.2s, color 0.2s;
  touch-action: none;
}

.slider-handle.dragging {
  cursor: grabbing;
  background: #0284c7;
  color: #ffffff;
}

.slider-handle.success {
  background: #22c55e;
  color: #ffffff;
  border-color: #16a34a;
}

.error-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #ef4444;
  text-align: center;
}
</style>

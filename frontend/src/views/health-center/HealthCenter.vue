<template>
  <div class="health-center">
    <div class="page-header">
      <div class="header-glow"></div>
      <div class="page-title-area">
        <div class="page-title-icon">🩺</div>
        <div>
          <h1>系统健康中心</h1>
          <p>一键查看 AI 引擎、数据库、任务队列与官网归因的运行状态</p>
        </div>
      </div>
      <button class="refresh-btn" :disabled="loading" @click="loadSummary">
        <span v-if="loading" class="spinner light"></span>
        {{ loading ? '检查中...' : '重新检查' }}
      </button>
    </div>

    <div v-if="summary" class="overall-card" :class="summary.overall">
      <div class="overall-icon">
        {{ summary.overall === 'ok' ? '✅' : summary.overall === 'warn' ? '⚠️' : '🚨' }}
      </div>
      <div class="overall-info">
        <h2>{{ overallTitle }}</h2>
        <p>{{ overallDesc }}</p>
        <span class="checked-at">检查时间：{{ formatTime(summary.checkedAt) }}</span>
      </div>
    </div>

    <div v-if="loading && !summary" class="loading">正在检查系统状态...</div>
    <div v-else-if="loadError && !summary" class="error-state">
      <p>健康检查加载失败，请稍后重试。</p>
      <button class="retry-btn" @click="loadSummary">重试</button>
    </div>

    <div v-else-if="summary" class="health-grid">
      <div
        v-for="item in summary.items"
        :key="item.key"
        class="health-card"
        :class="item.status"
      >
        <div class="card-head">
          <span class="status-dot"></span>
          <span class="card-title">{{ item.title }}</span>
          <span class="status-label">{{ statusLabel(item.status) }}</span>
        </div>
        <p class="card-message">{{ item.userMessage }}</p>
        <div v-if="item.retryHint" class="card-hint">💡 {{ item.retryHint }}</div>
        <div v-if="isAdmin && item.adminDetail" class="card-admin">
          <span>管理员详情</span>
          <code>{{ item.adminDetail }}</code>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getHealthSummary, type HealthSummary } from '@/api/healthCenter'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const isAdmin = computed(() => auth.isTenantAdmin || auth.isPlatformAdmin)

const summary = ref<HealthSummary | null>(null)
const loading = ref(false)
const loadError = ref(false)

const overallTitle = computed(() => {
  if (!summary.value) return ''
  return summary.value.overall === 'ok' ? '系统运行正常' : summary.value.overall === 'warn' ? '存在需要注意的事项' : '系统存在异常'
})

const overallDesc = computed(() => {
  if (!summary.value) return ''
  const errors = summary.value.items.filter((i) => i.status === 'error').length
  const warns = summary.value.items.filter((i) => i.status === 'warn').length
  if (summary.value.overall === 'ok') return '所有核心功能均可正常使用。'
  if (summary.value.overall === 'warn') return `有 ${warns} 项需要注意、${errors} 项异常，系统已自动降级处理。`
  return `有 ${errors} 项功能异常，请按下方建议处理或联系客服。`
})

function statusLabel(status: string): string {
  const map: Record<string, string> = {
    ok: '正常',
    warn: '注意',
    error: '异常',
    info: '未接入'
  }
  return map[status] ?? status
}

function formatTime(value: string): string {
  if (!value) return ''
  try {
    return new Date(value).toLocaleString('zh-CN', { hour12: false })
  } catch {
    return value
  }
}

async function loadSummary() {
  loading.value = true
  loadError.value = false
  try {
    summary.value = await getHealthSummary()
  } catch (e) {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadSummary)
</script>

<style scoped>
.health-center {
  max-width: 960px;
  margin: 0 auto;
  padding: 24px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

.header-glow {
  position: absolute;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(41, 167, 143, 0.08), transparent 70%);
  filter: blur(40px);
  pointer-events: none;
}

.page-title-area {
  display: flex;
  align-items: center;
  gap: 14px;
}

.page-title-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: linear-gradient(135deg, #be123c, #1d8a75);
  color: #fff;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.page-title-area h1 {
  margin: 0 0 4px;
  font-size: 20px;
  color: #2a1a12;
}

.page-title-area p {
  margin: 0;
  font-size: 13px;
  color: #6b5c4a;
}

.refresh-btn {
  padding: 9px 20px;
  border: none;
  border-radius: 10px;
  background: #be123c;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: background 0.2s ease;
}

.refresh-btn:hover {
  background: #1d8a75;
}

.refresh-btn:disabled {
  opacity: 0.7;
}

.overall-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 22px 24px;
  border-radius: 16px;
  margin-bottom: 20px;
  border: 1px solid;
}

.overall-card.ok {
  background: linear-gradient(135deg, rgba(41, 167, 143, 0.1), rgba(41, 167, 143, 0.04));
  border-color: rgba(41, 167, 143, 0.3);
}

.overall-card.warn {
  background: linear-gradient(135deg, rgba(240, 173, 78, 0.12), rgba(240, 173, 78, 0.04));
  border-color: rgba(240, 173, 78, 0.35);
}

.overall-card.error {
  background: linear-gradient(135deg, rgba(225, 76, 63, 0.1), rgba(225, 76, 63, 0.04));
  border-color: rgba(225, 76, 63, 0.35);
}

.overall-icon {
  font-size: 36px;
  flex-shrink: 0;
}

.overall-info h2 {
  margin: 0 0 4px;
  font-size: 17px;
  color: #2a1a12;
}

.overall-info p {
  margin: 0 0 6px;
  font-size: 13px;
  color: #6b5c4a;
}

.checked-at {
  font-size: 11px;
  color: #9aa9a6;
}

.health-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 14px;
}

.health-card {
  border: 1px solid #e8eeec;
  border-radius: 14px;
  padding: 16px 18px;
  background: #fff;
}

.health-card.ok .status-dot {
  background: #be123c;
}

.health-card.warn .status-dot,
.health-card.info .status-dot {
  background: #f0ad4e;
}

.health-card.error .status-dot {
  background: #e14c3f;
}

.card-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.card-title {
  flex: 1;
  font-size: 14px;
  font-weight: 700;
  color: #2a1a12;
}

.status-label {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(41, 167, 143, 0.1);
  color: #be123c;
  font-weight: 600;
}

.health-card.warn .status-label,
.health-card.info .status-label {
  background: rgba(240, 173, 78, 0.12);
  color: #c47f17;
}

.health-card.error .status-label {
  background: rgba(225, 76, 63, 0.12);
  color: #e14c3f;
}

.card-message {
  margin: 0 0 8px;
  font-size: 12.5px;
  line-height: 1.6;
  color: #4a5a57;
}

.card-hint {
  font-size: 12px;
  color: #be123c;
  background: rgba(41, 167, 143, 0.06);
  padding: 6px 10px;
  border-radius: 8px;
}

.card-admin {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e8eeec;
  font-size: 11px;
}

.card-admin span {
  display: block;
  color: #9aa9a6;
  margin-bottom: 4px;
}

.card-admin code {
  display: block;
  font-size: 11px;
  color: #4a5a57;
  word-break: break-all;
  background: #f6f9f8;
  padding: 6px 8px;
  border-radius: 6px;
}

.loading,
.error-state {
  text-align: center;
  padding: 48px 0;
  color: #6b5c4a;
}

.retry-btn {
  margin-top: 12px;
  padding: 8px 24px;
  border: 1px solid #be123c;
  border-radius: 10px;
  background: #fff;
  color: #be123c;
  font-size: 13px;
  cursor: pointer;
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.spinner.light {
  border-color: rgba(255, 255, 255, 0.4);
  border-top-color: #fff;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>

<template>
  <div class="provider-health-card">
    <div class="card-head">
      <div>
        <h3>AI 引擎模型接入矩阵</h3>
        <p>实时监控各大 AI 搜索引擎的联通状态与专属模型调度。</p>
      </div>
      <span class="provider-count-pill">{{ activeCount }} / {{ providers.length }} 可用</span>
    </div>

    <div class="provider-grid">
      <div
        v-for="item in providers"
        :key="item.code"
        class="provider-item"
        :class="{ 'is-active': item.apiKeyStatus === 'configured' && item.enabled }"
      >
        <div class="provider-item__top">
          <span class="provider-avatar" :style="{ background: getProviderColor(item.code) + '15', color: getProviderColor(item.code) }">
            {{ getProviderShortName(item.name) }}
          </span>
          <span
            class="status-pill"
            :class="item.apiKeyStatus === 'configured' ? 'status-pill--online' : 'status-pill--offline'"
          >
            <span class="pulse-indicator" v-if="item.apiKeyStatus === 'configured'"></span>
            {{ item.apiKeyStatus === 'configured' ? '已联通' : '未配置' }}
          </span>
        </div>

        <div class="provider-item__body">
          <div class="provider-name">{{ item.name }}</div>
          <div class="provider-model" :title="item.model || ''">{{ item.model || '标准调用通道' }}</div>
        </div>

        <div class="provider-item__footer">
          <span class="hint-text">{{ item.apiKeyStatus === 'configured' ? '⚡ 实时高并发检测中' : '⚠️ 前往系统设置配置 Key' }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { AiProviderConfig } from '@/api/ai-providers'

const props = defineProps<{
  providers: AiProviderConfig[]
}>()

const activeCount = computed(() => {
  return props.providers.filter(p => p.apiKeyStatus === 'configured' && p.enabled).length
})

function getProviderShortName(name: string): string {
  if (!name) return 'AI'
  if (name.includes('DeepSeek')) return 'DS'
  if (name.includes('Kimi')) return 'Kimi'
  if (name.includes('豆包')) return '豆包'
  if (name.includes('通义') || name.includes('Qwen')) return '千问'
  if (name.includes('元宝')) return '元宝'
  if (name.includes('ChatGPT') || name.includes('OpenAI')) return 'GPT'
  if (name.includes('Claude')) return 'Claude'
  if (name.includes('Gemini')) return 'Gemini'
  if (name.includes('Perplexity')) return 'PPLX'
  if (name.includes('文心')) return '文心'
  return name.slice(0, 2)
}

function getProviderColor(code: string): string {
  const map: Record<string, string> = {
    deepseek: '#be123c',
    kimi: '#be123c',
    doubao: '#15803d',
    qwen: '#7c3aed',
    yuanbao: '#ea580c',
    chatgpt: '#16a34a',
    claude: '#d97706',
    gemini: '#1d4ed8',
    perplexity: '#be123c'
  }
  return map[code.toLowerCase()] || '#be123c'
}
</script>

<style scoped>
.provider-health-card {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 4px 18px rgba(6, 78, 67, 0.04);
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.card-head h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 800;
  color: var(--lq-color-text);
}

.card-head p {
  margin: 0;
  color: var(--lq-color-text-secondary);
  font-size: 12.5px;
}

.provider-count-pill {
  padding: 3px 10px;
  border-radius: 999px;
  background: #f0fdfa;
  color: #be123c;
  font-size: 11.5px;
  font-weight: 700;
  border: 1px solid rgba(14, 124, 107, 0.2);
}

.provider-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.provider-item {
  background: #fafbf9;
  border: 1px solid var(--lq-color-border-subtle);
  border-radius: 14px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transition: all 0.2s ease;
  position: relative;
}

.provider-item.is-active {
  background: #ffffff;
  border-color: rgba(14, 124, 107, 0.22);
  box-shadow: 0 2px 10px rgba(14, 124, 107, 0.05);
}

.provider-item:hover {
  transform: translateY(-2px);
  border-color: rgba(14, 124, 107, 0.4);
  box-shadow: 0 6px 16px rgba(6, 78, 67, 0.08);
}

.provider-item__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.provider-avatar {
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 800;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 700;
}

.status-pill--online {
  background: #f0fdf4;
  color: #15803d;
  border: 1px solid rgba(5, 150, 105, 0.3);
}

.status-pill--offline {
  background: #f1f5f9;
  color: #64748b;
  border: 1px solid #e6dccb;
}

.pulse-indicator {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #15803d;
  box-shadow: 0 0 6px #15803d;
}

.provider-name {
  font-size: 14px;
  font-weight: 750;
  color: var(--lq-color-text);
  margin-bottom: 2px;
}

.provider-model {
  font-size: 11.5px;
  color: var(--lq-color-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 8px;
}

.provider-item__footer {
  padding-top: 8px;
  border-top: 1px solid var(--lq-color-border-subtle);
  font-size: 10.5px;
}

.hint-text {
  color: var(--lq-color-text-secondary);
}
</style>

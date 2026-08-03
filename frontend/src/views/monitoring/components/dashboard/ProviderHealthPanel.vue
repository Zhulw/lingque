<template>
  <div class="panel">
    <div class="panel-head">
      <div>
        <h3>模型接入状态</h3>
        <p>当前优先使用已联通的三类国内模型。</p>
      </div>
    </div>

    <div class="platform-list">
      <div v-for="item in providers" :key="item.code">
        <span class="platform-icon">{{ item.name.slice(0, 1) }}</span>
        <b>{{ item.name }}</b>
        <strong>{{ providerStatus(item) }}</strong>
        <small>{{ providerHint(item) }}</small>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { AiProviderConfig } from '@/api/ai-providers'

defineProps<{
  providers: AiProviderConfig[]
}>()

function providerStatus(item: AiProviderConfig) {
  if (!item.enabled) return '已停用'
  return item.apiKeyStatus === 'configured' ? '可用' : '缺少 Key'
}

function providerHint(item: AiProviderConfig) {
  if (!item.enabled) return '不参与检测'
  return item.apiKeyStatus === 'configured' ? item.model || '已配置' : '前往系统设置配置'
}
</script>

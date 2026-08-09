<template>
  <section class="panel span-2" style="grid-column: 1 / -1;">
    <div class="panel-head">
      <div>
        <h3>资源额度</h3>
        <p>各项服务的使用量统计</p>
      </div>
    </div>
    <div class="quotas-grid">
      <div v-for="quota in quotas" :key="quota.resourceType" class="quota-item">
        <div class="quota-header">
          <span class="quota-icon">{{ getIcon(quota.resourceType) }}</span>
          <span class="quota-name">{{ quota.resourceName }}</span>
        </div>
        <div class="quota-bar-container">
          <div
            class="quota-bar"
            :style="{ width: quota.percentage + '%', background: getBarColor(quota.percentage) }"
          ></div>
        </div>
        <div class="quota-info">
          <span class="quota-used">{{ formatValue(quota.used) }}</span>
          <span class="quota-divider">/</span>
          <span class="quota-limit">{{ formatValue(quota.limit) }}</span>
          <span v-if="quota.warningLevelReached" class="quota-badge" :class="'badge-' + quota.warningLevelReached">
            已达 {{ quota.warningLevelReached }}%
          </span>
          <span v-else-if="quota.percentage >= 90" class="quota-warning">即将用尽</span>
        </div>
        <div v-if="quota.projectedExhaustDays !== null && quota.projectedExhaustDays !== undefined" class="quota-estimate">
          ⏳ 按当前消耗速度，预计约 <b>{{ quota.projectedExhaustDays }}</b> 天后用完
        </div>
      </div>
    </div>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-if="!loading && quotas.length === 0" class="empty">暂无额度数据</div>
  </section>
</template>

<script setup lang="ts">
import type { UsageQuota } from '@/api/subscription'

defineProps<{
  quotas: UsageQuota[]
  loading: boolean
}>()

function formatValue(value: number): string {
  if (value >= 1000000) {
    return (value / 1000000).toFixed(1) + 'M'
  }
  if (value >= 1000) {
    return (value / 1000).toFixed(1) + 'K'
  }
  if (value >= 1024) {
    return (value / 1024).toFixed(1) + 'GB'
  }
  return value.toString()
}

function getBarColor(percentage: number): string {
  if (percentage >= 90) return '#dc2626'
  if (percentage >= 70) return '#d97706'
  return '#29a78f'
}

function getIcon(resourceType: string): string {
  const icons: Record<string, string> = {
    AI_VISIBILITY_CHECK: '🔍',
    ARTICLE_GENERATE: '📝',
    CRAWLER_TASK: '🕷️',
    EEAT_ASSESSMENT: '📊',
    CONTENT_OPTIMIZER: '✨',
    BRAND_KNOWLEDGE_ASSET: '💡',
    MEDIA_STORAGE: '📁',
    API_REQUEST: '🔌'
  }
  return icons[resourceType] || '📦'
}
</script>

<style scoped>
.quotas-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.quota-item {
  background: #f8faf8;
  border-radius: 12px;
  padding: 16px;
}

.quota-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.quota-icon {
  font-size: 18px;
}

.quota-name {
  font-weight: 500;
  font-size: 14px;
}

.quota-bar-container {
  height: 8px;
  background: #e7ebe7;
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 8px;
}

.quota-bar {
  height: 100%;
  border-radius: 4px;
  transition: width 0.3s ease;
}

.quota-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
}

.quota-used {
  font-weight: 600;
  color: #073b36;
}

.quota-divider {
  color: #9fb5b1;
}

.quota-limit {
  color: #6d7f7b;
}

.quota-warning {
  margin-left: 8px;
  color: #dc2626;
  font-size: 12px;
  font-weight: 500;
}

.quota-badge {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 600;
  padding: 1px 8px;
  border-radius: 999px;
}

.quota-badge.badge-70 {
  color: #d97706;
  background: rgba(217, 119, 6, 0.12);
}

.quota-badge.badge-85 {
  color: #d97706;
  background: rgba(217, 119, 6, 0.2);
}

.quota-badge.badge-95 {
  color: #dc2626;
  background: rgba(220, 38, 38, 0.14);
}

.quota-estimate {
  margin-top: 8px;
  font-size: 12px;
  color: #6d7f7b;
}

.quota-estimate b {
  color: #d97706;
}

.loading, .empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}
</style>

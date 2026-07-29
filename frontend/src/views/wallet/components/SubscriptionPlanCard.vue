<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>当前套餐</h3>
        <p>您的服务订阅信息</p>
      </div>
      <span :class="['badge', statusClass]">{{ subscription.status }}</span>
    </div>
    <div class="plan-card">
      <div class="plan-header">
        <div class="plan-badge">{{ subscription.planShortName }}</div>
        <h2>{{ subscription.planName }}</h2>
        <div class="plan-price">
          <span class="price-symbol">¥</span>
          <span class="price-amount">{{ formatAmount(subscription.totalAmount) }}</span>
          <span class="price-period">/月</span>
        </div>
      </div>
      <div class="plan-info">
        <div class="info-row">
          <span class="info-label">有效期</span>
          <span class="info-value">{{ formatDate(subscription.startDate) }} ~ {{ formatDate(subscription.endDate) }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">自动续费</span>
          <span :class="['badge', subscription.autoRenew ? 'success' : 'neutral']">
            {{ subscription.autoRenew ? '开启' : '关闭' }}
          </span>
        </div>
      </div>
      <button class="btn btn-primary btn-upgrade" @click="showUpgradeDialog = true">
        升级套餐
      </button>
    </div>
    <div v-if="showUpgradeDialog" class="dialog-overlay" @click.self="showUpgradeDialog = false">
      <div class="dialog">
        <h3>选择套餐</h3>
        <div class="plan-list">
          <div
            v-for="plan in plans"
            :key="plan.id"
            :class="['plan-option', { selected: plan.id === subscription.planId }]"
            @click="selectPlan(plan)"
          >
            <div class="option-header">
              <span class="option-badge">{{ plan.shortName }}</span>
              <span v-if="plan.id === subscription.planId" class="current-tag">当前</span>
            </div>
            <h4>{{ plan.name }}</h4>
            <div class="option-price">¥ {{ formatAmount(plan.price) }}/月</div>
            <p class="option-desc">{{ plan.description }}</p>
          </div>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showUpgradeDialog = false">取消</button>
          <button class="btn btn-primary" @click="upgradePlan">确认升级</button>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import type { TenantSubscription, SubscriptionPlan, TenantWallet } from '@/api/subscription'
import { getAllPlans, upgradeSubscription, getTenantWallet } from '@/api/subscription'
import { formatAmount, formatDate } from '../utils'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/feedback'

const props = defineProps<{
  subscription: TenantSubscription
}>()

const emit = defineEmits<{
  (event: 'upgradeSuccess'): void
}>()

const showUpgradeDialog = ref(false)
const plans = ref<SubscriptionPlan[]>([])
const selectedPlan = ref<SubscriptionPlan | null>(null)
const wallet = ref<TenantWallet | null>(null)
const loading = ref(false)

onMounted(async () => {
  await Promise.all([loadPlans(), loadWallet()])
})

async function loadPlans() {
  try {
    plans.value = await getAllPlans()
  } catch (error) {
    console.error('加载套餐列表失败:', error)
  }
}

async function loadWallet() {
  try {
    wallet.value = await getTenantWallet()
  } catch (error) {
    console.error('加载钱包信息失败:', error)
  }
}

const statusClass = computed(() => {
  return props.subscription.status === 'ACTIVE' ? 'success' : props.subscription.status === 'EXPIRED' ? 'danger' : 'gold'
})

function selectPlan(plan: SubscriptionPlan) {
  selectedPlan.value = plan
}

async function upgradePlan() {
  if (!selectedPlan.value) return
  
  const targetPlan = selectedPlan.value
  if (targetPlan.id === props.subscription.planId) {
    notifyInfo('已是当前套餐，无需升级')
    return
  }
  
  if (wallet.value && wallet.value.balance < targetPlan.price) {
    notifyInfo('余额不足，请先充值')
    showUpgradeDialog.value = false
    return
  }
  
  loading.value = true
  try {
    await upgradeSubscription(targetPlan.id)
    await loadWallet()
    emit('upgradeSuccess')
    notifySuccess(`升级成功，已切换至${targetPlan.name}`)
    showUpgradeDialog.value = false
  } catch (error) {
    console.error('套餐升级失败:', error)
    notifyError(error, '套餐升级失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.plan-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 16px;
  padding: 24px;
  color: #fff;
  margin-top: 16px;
}

.plan-header {
  text-align: center;
}

.plan-badge {
  display: inline-block;
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  margin-bottom: 12px;
}

.plan-header h2 {
  margin: 0 0 16px;
  font-size: 24px;
}

.plan-price {
  margin-bottom: 20px;
}

.price-symbol {
  font-size: 20px;
}

.price-amount {
  font-size: 48px;
  font-weight: bold;
}

.price-period {
  font-size: 14px;
  opacity: 0.8;
}

.plan-info {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
}

.info-label {
  opacity: 0.8;
}

.info-value {
  font-weight: 500;
}

.btn-upgrade {
  width: 100%;
  background: #fff;
  color: #667eea;
  font-weight: 600;
}

.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(7, 59, 54, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.dialog {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  width: 600px;
  max-width: 90vw;
  max-height: 80vh;
  overflow-y: auto;
}

.dialog h3 {
  margin: 0 0 16px;
  font-size: 18px;
}

.plan-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
}

.plan-option {
  border: 2px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.plan-option:hover {
  border-color: #667eea;
}

.plan-option.selected {
  border-color: #667eea;
  background: #f5f3ff;
}

.option-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.option-badge {
  background: #667eea;
  color: #fff;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
}

.current-tag {
  background: #29a78f;
  color: #fff;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
}

.option-header h4 {
  margin: 0;
}

.option-price {
  font-size: 16px;
  font-weight: bold;
  color: #667eea;
  margin: 8px 0;
}

.option-desc {
  margin: 0;
  font-size: 13px;
  color: #6d7f7b;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}
</style>

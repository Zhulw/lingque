<template>
  <div v-if="modelValue" class="dialog-overlay" @click.self="closeDialog">
    <div class="dialog">
      <h3>充值</h3>
      <div v-if="!wallet" class="loading">加载中...</div>
      <div v-else>
        <div class="wallet-info">
          <span class="label">当前余额</span>
          <span class="balance">¥ {{ formatAmount(wallet.balance) }}</span>
        </div>
        <div class="amount-options">
          <button
            v-for="amount in quickAmounts"
            :key="amount"
            :class="['amount-btn', { selected: selectedAmount === amount }]"
            @click="selectedAmount = amount"
          >
            ¥{{ amount }}
          </button>
        </div>
        <div class="custom-amount">
          <label>自定义金额</label>
          <input
            v-model.number="customAmount"
            type="number"
            placeholder="请输入金额"
            min="1"
          />
        </div>
        <div v-if="rechargeStep === 'confirm'" class="confirm-section">
          <div class="confirm-row">
            <span>充值金额</span>
            <span class="confirm-amount">¥ {{ finalAmount ? formatAmount(finalAmount) : 0 }}</span>
          </div>
          <div class="confirm-row">
            <span>支付方式</span>
            <span>{{ channel === 'ALIPAY' ? '支付宝' : '微信支付' }}</span>
          </div>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="closeDialog">取消</button>
          <button
            v-if="rechargeStep === 'select'"
            class="btn btn-primary"
            :disabled="!finalAmount"
            @click="goToConfirm"
          >
            下一步
          </button>
          <button
            v-else-if="rechargeStep === 'confirm'"
            class="btn btn-primary"
            :disabled="loading"
            @click="submitRecharge"
          >
            {{ loading ? '处理中...' : '确认充值' }}
          </button>
          <button
            v-else-if="rechargeStep === 'success'"
            class="btn btn-primary"
            @click="closeDialog"
          >
            完成
          </button>
        </div>
        <div v-if="rechargeStep === 'success'" class="success-section">
          <div class="success-icon">✓</div>
          <p>充值成功！</p>
          <p class="success-amount">已到账 ¥ {{ finalAmount ? formatAmount(finalAmount) : 0 }}</p>
        </div>
        <div v-if="rechargeStep === 'pending'" class="pending-section">
          <div class="pending-icon">⏳</div>
          <p>订单已创建，请完成支付</p>
          <p class="order-no">订单号: {{ currentOrder?.orderNo }}</p>
          <button class="btn btn-secondary" @click="handleSimulatePayment">
            模拟支付
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import type { TenantWallet, RechargeOrder } from '@/api/subscription'
import { getTenantWallet, createRechargeOrder, getRechargeOrder, simulatePayment as apiSimulatePayment } from '@/api/subscription'
import { formatAmount } from '../utils'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'rechargeSuccess'): void
}>()

const wallet = ref<TenantWallet | null>(null)
const selectedAmount = ref<number | null>(null)
const customAmount = ref<number | null>(null)
const channel = ref('ALIPAY')
const rechargeStep = ref<'select' | 'confirm' | 'pending' | 'success'>('select')
const loading = ref(false)
const currentOrder = ref<RechargeOrder | null>(null)

const quickAmounts = [100, 500, 1000, 2000]

const finalAmount = computed<number | null>(() => {
  return customAmount.value || selectedAmount.value || null
})

onMounted(async () => {
  await loadWallet()
})

watch(() => props.modelValue, async (newVal) => {
  if (newVal) {
    rechargeStep.value = 'select'
    selectedAmount.value = null
    customAmount.value = null
    currentOrder.value = null
    await loadWallet()
  }
})

async function loadWallet() {
  try {
    wallet.value = await getTenantWallet()
  } catch (error) {
    console.error('加载钱包信息失败:', error)
  }
}

function goToConfirm() {
  if (finalAmount.value) {
    rechargeStep.value = 'confirm'
  }
}

async function submitRecharge() {
  const amount = finalAmount.value
  if (!amount) return
  loading.value = true
  try {
    currentOrder.value = await createRechargeOrder(amount, channel.value)
    rechargeStep.value = 'pending'
    startPolling()
  } catch (error) {
    console.error('创建充值订单失败:', error)
    alert('创建充值订单失败')
  } finally {
    loading.value = false
  }
}

async function handleSimulatePayment() {
  if (!currentOrder.value) return
  try {
    await apiSimulatePayment(currentOrder.value.orderNo)
    await loadWallet()
    rechargeStep.value = 'success'
    emit('rechargeSuccess')
  } catch (error) {
    console.error('支付失败:', error)
    alert('支付失败')
  }
}

let pollingTimer: ReturnType<typeof setInterval> | null = null

function startPolling() {
  pollingTimer = setInterval(async () => {
    if (!currentOrder.value) {
      stopPolling()
      return
    }
    try {
      const order = await getRechargeOrder(currentOrder.value.orderNo)
      if (order.status === 'SUCCESS') {
        await loadWallet()
        rechargeStep.value = 'success'
        emit('rechargeSuccess')
        stopPolling()
      } else if (order.status === 'FAILED' || order.status === 'CLOSED') {
        stopPolling()
      }
    } catch (error) {
      stopPolling()
    }
  }, 3000)
}

function stopPolling() {
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
  }
}

function closeDialog() {
  stopPolling()
  emit('update:modelValue', false)
}
</script>

<style scoped>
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
  width: 400px;
  max-width: 90vw;
}

.dialog h3 {
  margin: 0 0 20px;
  font-size: 18px;
}

.wallet-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #f5f3ff;
  padding: 16px;
  border-radius: 12px;
  margin-bottom: 20px;
}

.wallet-info .label {
  color: #6d7f7b;
}

.wallet-info .balance {
  font-size: 24px;
  font-weight: bold;
  color: #667eea;
}

.amount-options {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-bottom: 20px;
}

.amount-btn {
  padding: 12px;
  border: 2px solid #e7ebe7;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;
}

.amount-btn:hover {
  border-color: #667eea;
}

.amount-btn.selected {
  border-color: #667eea;
  background: #f5f3ff;
  color: #667eea;
  font-weight: bold;
}

.custom-amount {
  margin-bottom: 20px;
}

.custom-amount label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  color: #6d7f7b;
}

.custom-amount input {
  width: 100%;
  padding: 12px;
  border: 2px solid #e7ebe7;
  border-radius: 8px;
  font-size: 16px;
}

.custom-amount input:focus {
  border-color: #667eea;
  outline: none;
}

.confirm-section {
  background: #f8f9fa;
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 20px;
}

.confirm-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
}

.confirm-amount {
  font-weight: bold;
  color: #667eea;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.btn-secondary {
  background: #e7ebe7;
  color: #2d4a45;
  border: none;
  padding: 10px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}

.btn-secondary:hover {
  background: #d5dbd5;
}

.success-section, .pending-section {
  text-align: center;
  padding: 20px 0;
}

.success-icon, .pending-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.success-icon {
  color: #29a78f;
}

.pending-icon {
  color: #f5a623;
}

.success-section p, .pending-section p {
  margin: 4px 0;
}

.success-amount {
  font-weight: bold;
  color: #667eea;
}

.order-no {
  font-size: 12px;
  color: #6d7f7b;
}

.loading {
  text-align: center;
  padding: 40px;
  color: #6d7f7b;
}
</style>

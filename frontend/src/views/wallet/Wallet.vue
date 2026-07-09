<template>
  <div>
    <div class="page-head">
      <div>
        <span>SUBSCRIPTION & QUOTA</span>
        <h1>套餐与额度</h1>
        <p>管理账户套餐、资源额度和交易记录。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" type="button" @click="showRechargeDialog = true">
          充值
        </button>
      </div>
    </div>

    <div class="grid">
      <SubscriptionPlanCard
        v-if="subscription"
        :subscription="subscription"
        @upgrade-success="handleUpgradeSuccess"
      />

      <WalletMetricCards
        v-if="wallet"
        :wallet="wallet"
      />
    </div>

    <UsageQuotasPanel
      :quotas="quotas"
      :loading="quotasLoading"
    />

    <TransactionTable
      v-model="filterType"
      :transactions="transactions"
      :loading="loading"
    />

    <RechargeDialog
      v-model="showRechargeDialog"
      @recharge-success="handleRechargeSuccess"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'

import RechargeDialog from './components/RechargeDialog.vue'
import SubscriptionPlanCard from './components/SubscriptionPlanCard.vue'
import TransactionTable from './components/TransactionTable.vue'
import UsageQuotasPanel from './components/UsageQuotasPanel.vue'
import WalletMetricCards from './components/WalletMetricCards.vue'
import { useWalletPage } from './composables/useWalletPage'
import { getTenantSubscription, getTenantUsageQuotas, type TenantSubscription, type UsageQuota } from '@/api/subscription'

const showRechargeDialog = ref(false)
const {
  wallet,
  transactions,
  loading,
  filterType,
  loadWalletPage
} = useWalletPage()

const subscription = ref<TenantSubscription | null>(null)
const quotas = ref<UsageQuota[]>([])
const quotasLoading = ref(true)

async function loadSubscription() {
  try {
    subscription.value = await getTenantSubscription()
  } catch (error) {
    console.error('加载订阅信息失败:', error)
    subscription.value = null
  }
}

function handleRechargeSuccess() {
  loadWalletPage()
}

function handleUpgradeSuccess() {
  loadSubscription()
  loadQuotas()
}

async function loadQuotas() {
  quotasLoading.value = true
  try {
    quotas.value = await getTenantUsageQuotas()
  } catch (error) {
    console.error('加载额度信息失败:', error)
    quotas.value = []
  } finally {
    quotasLoading.value = false
  }
}

onMounted(async () => {
  await Promise.all([
    loadWalletPage(),
    loadSubscription(),
    loadQuotas()
  ])
})
</script>

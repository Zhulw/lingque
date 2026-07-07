<template>
  <div>
    <div class="page-head">
      <div>
        <span>WALLET MANAGEMENT</span>
        <h1>余额与订单</h1>
        <p>管理账户余额、充值、提现和交易记录。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="showRechargeDialog = true">
          充值暂未开放
        </button>
      </div>
    </div>

    <WalletMetricCards
      v-if="wallet"
      :wallet="wallet"
    />

    <TransactionTable
      v-model="filterType"
      :transactions="transactions"
      :loading="loading"
    />

    <RechargeNoticeDialog v-model="showRechargeDialog" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'

import RechargeNoticeDialog from './components/RechargeNoticeDialog.vue'
import TransactionTable from './components/TransactionTable.vue'
import WalletMetricCards from './components/WalletMetricCards.vue'
import { useWalletPage } from './composables/useWalletPage'

const showRechargeDialog = ref(false)
const {
  wallet,
  transactions,
  loading,
  filterType,
  loadWalletPage
} = useWalletPage()

onMounted(loadWalletPage)
</script>

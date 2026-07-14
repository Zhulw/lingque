<template>
  <div class="metric-grid">
    <article class="metric">
      <div class="metric-top">
        <span>
          <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <rect width="18" height="18" x="3" y="3" rx="2"></rect>
            <path d="M3 9a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2"></path>
            <path d="M3 11h3c.8 0 1.6.3 2.1.9l1.1.9c1.6 1.6 4.1 1.6 5.7 0l1.1-.9c.5-.5 1.3-.9 2.1-.9H21"></path>
          </svg>
        </span>
      </div>
      <small>可用余额</small>
      <strong>¥ {{ formatAmount(wallet.balance) }}</strong>
    </article>
    <article class="metric">
      <div class="metric-top">
        <span>
          <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10"></path>
          </svg>
        </span>
      </div>
      <small>冻结余额</small>
      <strong>¥ {{ formatAmount(wallet.frozenBalance) }}</strong>
    </article>
    <article class="metric">
      <div class="metric-top">
        <span>
          <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 2v20M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"></path>
          </svg>
        </span>
        <span class="badge success">累计</span>
      </div>
      <small>总收入</small>
      <strong>¥ {{ formatAmount(wallet.totalIncome) }}</strong>
    </article>
    <article class="metric">
      <div class="metric-top">
        <span>
          <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M2 9a3 3 0 0 1 0 6v5a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-5a3 3 0 0 1 0-6V4a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2Z"></path>
            <path d="M13 14v2"></path>
            <path d="M7 14v2"></path>
          </svg>
        </span>
        <span class="badge danger">累计</span>
      </div>
      <small>总支出</small>
      <strong>¥ {{ formatAmount(wallet.totalExpense) }}</strong>
    </article>
  </div>
</template>

<script setup lang="ts">
import type { TenantWallet } from '@/api/subscription'
import { formatAmount } from '../utils'

defineProps<{
  wallet: TenantWallet
}>()
</script>

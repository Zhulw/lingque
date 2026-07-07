<template>
  <section class="panel span-2" style="grid-column: 1 / -1;">
    <div class="panel-head">
      <div>
        <h3>交易记录</h3>
        <p>账户收支明细</p>
      </div>
      <div class="page-actions">
        <select
          :value="modelValue"
          class="filter-select"
          @change="updateFilter"
        >
          <option value="">全部类型</option>
          <option value="RECHARGE">充值</option>
          <option value="WITHDRAW">提现</option>
          <option value="TRANSFER_OUT">转出</option>
          <option value="TRANSFER_IN">转入</option>
          <option value="CONSUME">消费</option>
          <option value="FREEZE">冻结</option>
          <option value="UNFREEZE">解冻</option>
        </select>
      </div>
    </div>
    <div class="responsive-table">
      <table>
        <thead>
          <tr>
            <th>交易编号</th>
            <th>类型</th>
            <th>金额</th>
            <th>余额变动</th>
            <th>状态</th>
            <th>备注</th>
            <th>时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="transaction in transactions" :key="transaction.id">
            <td><b>{{ transaction.id }}</b></td>
            <td><span :class="['badge', getTypeClass(transaction.type)]">{{ getTypeLabel(transaction.type) }}</span></td>
            <td :style="{ color: transaction.amount > 0 ? '#29a78f' : '#dc2626' }">
              {{ transaction.amount > 0 ? '+' : '' }}¥ {{ formatAmount(transaction.amount) }}
            </td>
            <td>¥ {{ formatAmount(transaction.balanceAfter) }}</td>
            <td><span :class="['badge', getStatusClass(transaction.status)]">{{ transaction.status }}</span></td>
            <td>{{ transaction.description || '-' }}</td>
            <td>{{ formatDate(transaction.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-if="!loading && transactions.length === 0" class="empty">暂无交易记录</div>
  </section>
</template>

<script setup lang="ts">
import type { Transaction } from '@/api/wallet'
import { formatAmount, formatDate, getStatusClass, getTypeClass, getTypeLabel } from '../utils'

defineProps<{
  modelValue: string
  transactions: Transaction[]
  loading: boolean
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: string): void
}>()

function updateFilter(event: Event) {
  const target = event.target as HTMLSelectElement
  emit('update:modelValue', target.value)
}
</script>

<style scoped>
.filter-select {
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 13px;
  background: #fff;
}

.loading, .empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}
</style>

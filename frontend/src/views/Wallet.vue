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

    <!-- 钱包信息 -->
    <div class="metric-grid" v-if="wallet">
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

    <!-- 交易记录 -->
    <section class="panel span-2" style="grid-column: 1 / -1;">
      <div class="panel-head">
        <div>
          <h3>交易记录</h3>
          <p>账户收支明细</p>
        </div>
        <div class="page-actions">
          <select v-model="filterType" class="filter-select">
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

    <!-- 充值提示 -->
    <div v-if="showRechargeDialog" class="dialog-overlay" @click.self="showRechargeDialog = false">
      <div class="dialog">
        <h3>充值暂未开放</h3>
        <p class="dialog-tip">
          当前客户侧直接充值接口已关闭。后续接入支付订单、支付回调和风控审核后，再开放线上充值。
        </p>
        <div class="dialog-actions">
          <button class="btn btn-primary" @click="showRechargeDialog = false">我知道了</button>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { getWallet, getTransactions, type WalletInfo, type Transaction } from '@/api/wallet'

const wallet = ref<WalletInfo | null>(null)
const transactions = ref<Transaction[]>([])
const loading = ref(true)
const filterType = ref('')

const showRechargeDialog = ref(false)


onMounted(async () => {
  await loadWallet()
  await loadTransactions()
})

watch(filterType, async () => {
  await loadTransactions()
})

async function loadWallet() {
  try {
    wallet.value = await getWallet()
  } catch (error) {
    console.error('钱包加载失败:', error)
    wallet.value = null
  }
}

async function loadTransactions() {
  loading.value = true
  try {
    const result = await getTransactions({
      pageNo: 1,
      pageSize: 20,
      type: filterType.value || undefined
    })
    transactions.value = result.records
  } catch (error) {
    console.error('交易记录加载失败:', error)
    transactions.value = []
  } finally {
    loading.value = false
  }
}

function formatAmount(amount: number) {
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatDate(date: string) {
  return date.replace('T', ' ').slice(0, 16)
}

function getTypeClass(type: string) {
  const typeMap: Record<string, string> = {
    'RECHARGE': 'success',
    'WITHDRAW': 'danger',
    'TRANSFER_OUT': 'danger',
    'TRANSFER_IN': 'success',
    'CONSUME': 'neutral',
    'FREEZE': 'gold',
    'UNFREEZE': 'success'
  }
  return typeMap[type] || 'neutral'
}

function getTypeLabel(type: string) {
  const labelMap: Record<string, string> = {
    'RECHARGE': '充值',
    'WITHDRAW': '提现',
    'TRANSFER_OUT': '转出',
    'TRANSFER_IN': '转入',
    'CONSUME': '消费',
    'FREEZE': '冻结',
    'UNFREEZE': '解冻'
  }
  return labelMap[type] || type
}

function getStatusClass(status: string) {
  const statusMap: Record<string, string> = {
    'COMPLETED': 'success',
    'PENDING': 'gold',
    'FAILED': 'danger'
  }
  return statusMap[status] || 'neutral'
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

.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(7, 59, 54, 0.2);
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
  margin: 0 0 16px;
  font-size: 18px;
}

.dialog-field {
  margin-bottom: 16px;
}

.dialog-field label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
  color: #073b36;
}

.dialog-field input {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 12px;
  font-size: 14px;
  outline: none;
}

.dialog-field input:focus {
  border-color: #29a78f;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}
</style>
<template>
  <div>
    <div class="page-head">
      <div>
        <span>WALLET MANAGEMENT</span>
        <h1>余额与订单</h1>
        <p>管理账户余额、充值、提现和交易记录。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="showRechargeDialog = true">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="8" cy="8" r="6"></circle>
            <path d="M18.09 10.37A6 6 0 1 1 10.34 18"></path>
            <path d="M7 6h1v4"></path>
          </svg>
          充值余额
        </button>
        <button class="btn btn-soft" @click="showWithdrawDialog = true">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 2v20"></path>
            <path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"></path>
          </svg>
          提现
        </button>
        <button class="btn btn-soft" @click="showTransferDialog = true">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path>
            <path d="M12 5l7 7-7 7"></path>
          </svg>
          转账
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
            <option value="recharge">充值</option>
            <option value="withdraw">提现</option>
            <option value="transfer">转账</option>
            <option value="consume">消费</option>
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

    <!-- 充值对话框 -->
    <div v-if="showRechargeDialog" class="dialog-overlay" @click.self="showRechargeDialog = false">
      <div class="dialog">
        <h3>充值余额</h3>
        <div class="dialog-field">
          <label>充值金额</label>
          <input type="number" v-model="rechargeAmount" placeholder="请输入充值金额" />
        </div>
        <div class="dialog-field">
          <label>备注</label>
          <input v-model="rechargeRemark" placeholder="备注（可选）" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showRechargeDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleRecharge" :disabled="rechargeLoading">
            {{ rechargeLoading ? '处理中...' : '确认充值' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 提现对话框 -->
    <div v-if="showWithdrawDialog" class="dialog-overlay" @click.self="showWithdrawDialog = false">
      <div class="dialog">
        <h3>提现</h3>
        <div class="dialog-field">
          <label>提现金额</label>
          <input type="number" v-model="withdrawAmount" placeholder="请输入提现金额" />
        </div>
        <div class="dialog-field">
          <label>备注</label>
          <input v-model="withdrawRemark" placeholder="备注（可选）" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showWithdrawDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleWithdraw" :disabled="withdrawLoading">
            {{ withdrawLoading ? '处理中...' : '确认提现' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 转账对话框 -->
    <div v-if="showTransferDialog" class="dialog-overlay" @click.self="showTransferDialog = false">
      <div class="dialog">
        <h3>转账</h3>
        <div class="dialog-field">
          <label>目标用户ID</label>
          <input type="number" v-model="transferTargetId" placeholder="请输入目标用户ID" />
        </div>
        <div class="dialog-field">
          <label>转账金额</label>
          <input type="number" v-model="transferAmount" placeholder="请输入转账金额" />
        </div>
        <div class="dialog-field">
          <label>备注</label>
          <input v-model="transferRemark" placeholder="备注（可选）" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showTransferDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleTransfer" :disabled="transferLoading">
            {{ transferLoading ? '处理中...' : '确认转账' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { getWallet, getTransactions, recharge, withdraw, transfer, type WalletInfo, type Transaction } from '@/api/wallet'

const wallet = ref<WalletInfo | null>(null)
const transactions = ref<Transaction[]>([])
const loading = ref(true)
const filterType = ref('')

const showRechargeDialog = ref(false)
const rechargeAmount = ref(0)
const rechargeRemark = ref('')
const rechargeLoading = ref(false)

const showWithdrawDialog = ref(false)
const withdrawAmount = ref(0)
const withdrawRemark = ref('')
const withdrawLoading = ref(false)

const showTransferDialog = ref(false)
const transferTargetId = ref(0)
const transferAmount = ref(0)
const transferRemark = ref('')
const transferLoading = ref(false)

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
  } catch {
    // 使用默认数据
    wallet.value = {
      id: 1,
      tenantId: 1,
      balance: 12680,
      frozenBalance: 0,
      totalIncome: 50000,
      totalExpense: 37320,
      currency: 'CNY',
      createdAt: '2026-01-01',
      updatedAt: '2026-06-27'
    }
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
  } catch {
    // 使用默认数据
    transactions.value = [
      { id: 1001, tenantId: 1, walletId: 1, type: 'RECHARGE', amount: 10000, balanceBefore: 12680, balanceAfter: 22680, description: '账户充值', relatedType: 'PAYMENT', relatedId: 0, status: 'COMPLETED', createdBy: 1, createdAt: '2026-06-27T10:30:00Z' },
      { id: 1002, tenantId: 1, walletId: 1, type: 'CONSUME', amount: -5000, balanceBefore: 22680, balanceAfter: 17680, description: '媒体投放费用', relatedType: 'CONSUME', relatedId: 0, status: 'COMPLETED', createdBy: 1, createdAt: '2026-06-26T14:20:00Z' },
      { id: 1003, tenantId: 1, walletId: 1, type: 'RECHARGE', amount: 5000, balanceBefore: 17680, balanceAfter: 22680, description: '账户充值', relatedType: 'PAYMENT', relatedId: 0, status: 'COMPLETED', createdBy: 1, createdAt: '2026-06-25T09:00:00Z' }
    ]
  } finally {
    loading.value = false
  }
}

async function handleRecharge() {
  if (rechargeAmount.value <= 0) {
    return
  }
  rechargeLoading.value = true
  try {
    await recharge({ amount: rechargeAmount.value, description: rechargeRemark.value })
    showRechargeDialog.value = false
    await loadWallet()
    await loadTransactions()
  } catch (error: unknown) {
    const err = error as Error
    console.error('充值失败:', err.message)
  } finally {
    rechargeLoading.value = false
  }
}

function formatAmount(amount: number) {
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function handleWithdraw() {
  if (withdrawAmount.value <= 0) return
  withdrawLoading.value = true
  try {
    await withdraw({ amount: withdrawAmount.value, remark: withdrawRemark.value })
    showWithdrawDialog.value = false
    withdrawAmount.value = 0
    withdrawRemark.value = ''
    await loadWallet()
    await loadTransactions()
  } catch (error: unknown) {
    const err = error as Error
    console.error('提现失败:', err.message)
  } finally {
    withdrawLoading.value = false
  }
}

async function handleTransfer() {
  if (transferAmount.value <= 0 || !transferTargetId.value) return
  transferLoading.value = true
  try {
    await transfer({ toUserId: transferTargetId.value, amount: transferAmount.value, remark: transferRemark.value })
    showTransferDialog.value = false
    transferTargetId.value = 0
    transferAmount.value = 0
    transferRemark.value = ''
    await loadWallet()
    await loadTransactions()
  } catch (error: unknown) {
    const err = error as Error
    console.error('转账失败:', err.message)
  } finally {
    transferLoading.value = false
  }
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
import { ref, watch } from 'vue'
import { getTenantWallet, pageTransactions, type TenantWallet, type TransactionRecord } from '@/api/subscription'

export function useWalletPage() {
  const wallet = ref<TenantWallet | null>(null)
  const transactions = ref<TransactionRecord[]>([])
  const loading = ref(true)
  const filterType = ref('')

  // 请求序号：快速切换筛选时仅采纳最新一次请求的结果，避免旧响应覆盖新筛选
  let txSeq = 0

  watch(filterType, () => {
    loadTransactions()
  })

  async function loadWallet() {
    try {
      wallet.value = await getTenantWallet()
    } catch (error) {
      console.error('钱包加载失败:', error)
      wallet.value = null
    }
  }

  async function loadTransactions() {
    const seq = ++txSeq
    loading.value = true

    try {
      const result = await pageTransactions({
        pageNo: 1,
        pageSize: 20,
        type: filterType.value || undefined
      })
      if (seq === txSeq) {
        transactions.value = result.records
      }
    } catch (error) {
      if (seq === txSeq) {
        console.error('交易记录加载失败:', error)
        transactions.value = []
      }
    } finally {
      if (seq === txSeq) {
        loading.value = false
      }
    }
  }

  async function loadWalletPage() {
    await loadWallet()
    await loadTransactions()
  }

  return {
    wallet,
    transactions,
    loading,
    filterType,
    loadWalletPage,
    loadWallet,
    loadTransactions
  }
}

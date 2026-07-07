import { ref, watch } from 'vue'
import { getTransactions, getWallet, type Transaction, type WalletInfo } from '@/api/wallet'

export function useWalletPage() {
  const wallet = ref<WalletInfo | null>(null)
  const transactions = ref<Transaction[]>([])
  const loading = ref(true)
  const filterType = ref('')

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
    loadTransactions
  }
}

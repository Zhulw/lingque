import { ref } from 'vue'
import {
  getPublishRecords,
  getPublishRecordStats,
  retryPublishRecord,
  startArticleRecheck,
  type ArticlePublishRecord,
  type PublishRecordStatsResponse
} from '@/api/content'
import { useSettingsStore } from '@/stores/settings'

export function usePublishRecords() {
  const settingsStore = useSettingsStore()
  const records = ref<ArticlePublishRecord[]>([])
  const stats = ref<PublishRecordStatsResponse | null>(null)
  const keyword = ref('')
  const channel = ref('')
  const status = ref('')
  const loading = ref(false)
  const recheckingId = ref('')
  const retryingIds = ref(new Set<string>())
  const errorText = ref('')

  async function loadRecords() {
    loading.value = true

    try {
      records.value = await getPublishRecords({
        keyword: keyword.value || undefined,
        channel: channel.value || undefined,
        status: status.value || undefined
      })
    } catch {
      records.value = []
    } finally {
      loading.value = false
    }
  }

  async function loadStats() {
    try {
      stats.value = await getPublishRecordStats()
    } catch {
      stats.value = null
    }
  }

  async function loadAll() {
    await Promise.all([loadRecords(), loadStats()])
  }

  async function startRecheck(record: ArticlePublishRecord) {
    if (!record.articleId) return null

    recheckingId.value = record.id
    errorText.value = ''

    try {
      return await startArticleRecheck(record.articleId, {
        publishRecordId: record.id,
        questionSource: 'keyword_question_library',
        priorityMax: 2,
        questionLimit: 5,
        providers: settingsStore.defaultProvider ? [settingsStore.defaultProvider] : [],
        manualQuestions: []
      })
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '发起回测失败'
      return null
    } finally {
      recheckingId.value = ''
    }
  }

  async function retryRecord(record: ArticlePublishRecord) {
    retryingIds.value = new Set(retryingIds.value).add(record.id)
    errorText.value = ''

    try {
      await retryPublishRecord(record.id)
      await loadAll()
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '重试失败'
    } finally {
      const next = new Set(retryingIds.value)
      next.delete(record.id)
      retryingIds.value = next
    }
  }

  function exportCsv() {
    const headers = ['文章标题', '发布渠道', '发布状态', '公开链接', '错误信息', '发布时间']
    const rows = records.value.map(r => [
      r.articleTitle || '未命名文章',
      r.channelName || r.channel || '-',
      r.publishStatus === 'success' ? '成功' : '失败',
      r.publicPath || r.publicUrl || '',
      r.errorMessage || '',
      r.publishedAt || r.createdAt || ''
    ])

    const bom = '\uFEFF'
    const csvContent = [headers, ...rows]
      .map(row => row.map(cell => `"${String(cell).replace(/"/g, '""')}"`).join(','))
      .join('\n')

    const blob = new Blob([bom + csvContent], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `发布记录_${new Date().toISOString().slice(0, 10)}.csv`
    link.click()
    URL.revokeObjectURL(url)
  }

  return {
    records,
    stats,
    keyword,
    channel,
    status,
    loading,
    recheckingId,
    retryingIds,
    errorText,
    loadAll,
    loadRecords,
    loadStats,
    startRecheck,
    retryRecord,
    exportCsv
  }
}

import { ref } from 'vue'
import { getPublishRecords, startArticleRecheck, type ArticlePublishRecord } from '@/api/content'

export function usePublishRecords() {
  const records = ref<ArticlePublishRecord[]>([])
  const keyword = ref('')
  const channel = ref('')
  const status = ref('')
  const loading = ref(false)
  const recheckingId = ref('')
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
        providers: ['deepseek'],
        manualQuestions: []
      })
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '发起回测失败'
      return null
    } finally {
      recheckingId.value = ''
    }
  }

  return {
    records,
    keyword,
    channel,
    status,
    loading,
    recheckingId,
    errorText,
    loadRecords,
    startRecheck
  }
}

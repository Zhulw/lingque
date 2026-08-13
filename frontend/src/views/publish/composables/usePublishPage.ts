import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { getArticleList, publishSiteArticle, batchPublishSite, type ArticleListItem } from '@/api/content'
import { predictCitation, type CitationPrediction } from '@/api/growth'
import { normalizeArticles } from '../utils'

export function usePublishPage() {
  const articles = ref<ArticleListItem[]>([])
  const keyword = ref('')
  const publishStatus = ref('')
  const loading = ref(false)
  const publishingId = ref('')
  const batchPublishing = ref(false)
  const selectedIds = ref<Set<string>>(new Set())
  const message = ref('')
  const errorText = ref('')
  const predicting = ref(false)
  const prediction = ref<{ article: ArticleListItem; result: CitationPrediction } | null>(null)

  const filteredArticles = computed(() => {
    if (!publishStatus.value) return articles.value
    return articles.value.filter(a => {
      if (publishStatus.value === 'published') return a.publishStatus === 'published'
      if (publishStatus.value === 'unpublished') return a.publishStatus !== 'published'
      return true
    })
  })

  const allSelected = computed(() => {
    const filtered = filteredArticles.value
    if (filtered.length === 0) return false
    return filtered.every(a => selectedIds.value.has(a.id))
  })

  const selectableArticles = computed(() =>
    filteredArticles.value.filter(a => a.publishStatus !== 'published')
  )

  // 搜索防抖 + 请求序号：避免快速输入时旧结果覆盖新结果
  let searchTimer: ReturnType<typeof setTimeout> | undefined
  let articleSeq = 0

  function loadArticles() {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(runLoadArticles, 300)
  }

  async function runLoadArticles() {
    const seq = ++articleSeq
    loading.value = true
    message.value = ''
    errorText.value = ''

    try {
      const data = await getArticleList({
        keyword: keyword.value || undefined
      })
      if (seq !== articleSeq) return
      articles.value = Array.isArray(data)
        ? normalizeArticles(data)
        : normalizeArticles(data?.records || data?.items || [])
    } catch (error: unknown) {
      if (seq !== articleSeq) return
      errorText.value = error instanceof Error ? error.message : '文章加载失败'
      articles.value = []
    } finally {
      if (seq === articleSeq) {
        loading.value = false
      }
    }
  }

  async function publishArticle(item: ArticleListItem) {
    publishingId.value = item.id
    message.value = ''
    errorText.value = ''

    try {
      const result = await publishSiteArticle(item.id)
      item.publishStatus = result.publishStatus
      item.status = 'PUBLISHED'
      message.value = `发布成功：${result.publicPath}`
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '发布失败'
      ElMessage.error(errorText.value)
    } finally {
      publishingId.value = ''
    }
  }

  async function predict(item: ArticleListItem) {
    predicting.value = true
    message.value = ''
    errorText.value = ''
    try {
      const result = await predictCitation({ articleId: Number(item.id) })
      prediction.value = { article: item, result }
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '预测失败'
      ElMessage.error(errorText.value)
    } finally {
      predicting.value = false
    }
  }

  function closePrediction() {
    prediction.value = null
  }

  function toggleSelect(id: string) {
    const next = new Set(selectedIds.value)
    if (next.has(id)) {
      next.delete(id)
    } else {
      next.add(id)
    }
    selectedIds.value = next
  }

  function toggleSelectAll() {
    if (allSelected.value) {
      selectedIds.value = new Set()
    } else {
      selectedIds.value = new Set(selectableArticles.value.map(a => a.id))
    }
  }

  function clearSelection() {
    selectedIds.value = new Set()
  }

  async function batchPublish() {
    if (selectedIds.value.size === 0) {
      errorText.value = '请至少选择一篇文章'
      return
    }
    batchPublishing.value = true
    message.value = ''
    errorText.value = ''

    try {
      const ids = Array.from(selectedIds.value)
      const results = await batchPublishSite(ids)
      const successCount = results.filter(r => r.publishStatus === 'published').length
      const failCount = results.filter(r => r.publishStatus === 'failed').length
      message.value = `批量发布完成：成功 ${successCount} 篇`
      if (failCount > 0) {
        message.value += `，失败 ${failCount} 篇`
      }

      // Update local state for each result
      for (const r of results) {
        const article = articles.value.find(a => a.id === r.articleId)
        if (article) {
          article.publishStatus = r.publishStatus
          article.status = r.publishStatus === 'published' ? 'PUBLISHED' : article.status
        }
      }

      clearSelection()
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '批量发布失败'
    } finally {
      batchPublishing.value = false
    }
  }

  return {
    articles,
    filteredArticles,
    keyword,
    publishStatus,
    loading,
    publishingId,
    batchPublishing,
    selectedIds,
    allSelected,
    selectableArticles,
    message,
    errorText,
    predicting,
    prediction,
    loadArticles,
    publishArticle,
    predict,
    closePrediction,
    toggleSelect,
    toggleSelectAll,
    clearSelection,
    batchPublish
  }
}

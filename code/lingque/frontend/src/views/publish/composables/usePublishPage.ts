import { ref, computed } from 'vue'
import { getArticleList, publishSiteArticle, batchPublishSite, type ArticleListItem } from '@/api/content'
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

  const stats = computed(() => {
    const total = articles.value.length
    const published = articles.value.filter(a => a.publishStatus === 'published').length
    const pending = total - published
    const aiGenerated = articles.value.filter(a => a.sourceType === 'AI_GENERATION').length
    const avgQuality = articles.value.length
      ? Math.round(articles.value.reduce((acc, a) => acc + (a.qualityScore || 0), 0) / articles.value.length)
      : 0
    return { total, published, pending, aiGenerated, avgQuality }
  })

  async function loadArticles() {
    loading.value = true
    message.value = ''
    errorText.value = ''

    try {
      const data = await getArticleList({
        keyword: keyword.value || undefined
      })
      articles.value = Array.isArray(data)
        ? normalizeArticles(data)
        : normalizeArticles(data?.records || data?.items || [])
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '文章加载失败'
      articles.value = []
    } finally {
      loading.value = false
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
    } finally {
      publishingId.value = ''
    }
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
    stats,
    message,
    errorText,
    loadArticles,
    publishArticle,
    toggleSelect,
    toggleSelectAll,
    clearSelection,
    batchPublish
  }
}

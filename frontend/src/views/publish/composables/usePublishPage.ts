import { ref } from 'vue'
import { getArticleList, publishSiteArticle, type ArticleListItem } from '@/api/content'
import { normalizeArticles } from '../utils'

export function usePublishPage() {
  const articles = ref<ArticleListItem[]>([])
  const keyword = ref('')
  const loading = ref(false)
  const publishingId = ref('')
  const message = ref('')
  const errorText = ref('')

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

  return {
    articles,
    keyword,
    loading,
    publishingId,
    message,
    errorText,
    loadArticles,
    publishArticle
  }
}

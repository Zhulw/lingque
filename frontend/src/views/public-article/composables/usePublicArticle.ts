import { ref } from 'vue'
import { getPublicArticle, type PublicArticleResponse } from '@/api/content'

export function usePublicArticle() {
  const article = ref<PublicArticleResponse | null>(null)
  const loading = ref(true)
  const errorText = ref('')

  async function loadArticle(id: string) {
    loading.value = true
    errorText.value = ''

    try {
      article.value = await getPublicArticle(id)
    } catch (error: unknown) {
      errorText.value = error instanceof Error ? error.message : '文章加载失败'
    } finally {
      loading.value = false
    }
  }

  return {
    article,
    loading,
    errorText,
    loadArticle
  }
}

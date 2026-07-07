<template>
  <main class="public-page">
    <PublicArticleCard v-if="article" :article="article" />

    <section v-else class="empty">
      {{ loading ? '文章加载中...' : errorText || '文章不存在或尚未发布' }}
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute } from 'vue-router'

import PublicArticleCard from './components/PublicArticleCard.vue'
import { usePublicArticle } from './composables/usePublicArticle'

const { article, loading, errorText, loadArticle } = usePublicArticle()
const route = useRoute()

onMounted(async () => {
  const id = String(route.params.id || '')
  await loadArticle(id)
})
</script>

<style scoped>
.public-page {
  min-height: 100vh;
  background: #f6f7fb;
  color: #111827;
  padding: 40px 20px;
  box-sizing: border-box;
}

.empty {
  max-width: 720px;
  margin: 120px auto;
  padding: 40px;
  border-radius: 24px;
  background: #ffffff;
  text-align: center;
  color: #64748b;
}
</style>

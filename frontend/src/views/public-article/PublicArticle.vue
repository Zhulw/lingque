<template>
  <main class="public-page">
    <PublicArticleCard
      v-if="article"
      :article="article"
      @convert="handleConvert"
    />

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
import { trackReferral } from '@/api/referral'

const { article, loading, errorText, loadArticle } = usePublicArticle()
const route = useRoute()

/** 会话标识：浏览器会话内复用，用于聚合 AI 引流会话 */
function sessionId() {
  const key = 'lq_referral_session'
  let id = sessionStorage.getItem(key)
  if (!id) {
    id = crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(36).slice(2)}`
    sessionStorage.setItem(key, id)
  }
  return id
}

function sourceParam() {
  const source = new URLSearchParams(window.location.search).get('source')
  return source || undefined
}

function fire(eventType: 'pageview' | 'conversion', eventName?: string) {
  const id = String(route.params.id || '')
  if (!id) return
  trackReferral({
    articleId: id,
    sessionId: sessionId(),
    referer: document.referrer || '',
    pagePath: window.location.pathname + window.location.search,
    eventType,
    eventName,
    source: sourceParam()
  })
}

function handleConvert() {
  fire('conversion', 'footer_cta')
}

onMounted(async () => {
  const id = String(route.params.id || '')
  await loadArticle(id)
  if (article.value) {
    fire('pageview')
  }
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

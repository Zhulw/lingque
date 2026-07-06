<template>
  <main class="public-page">
    <article v-if="article" class="article-card">
      <div class="site-brand">
        <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
        <span>灵雀 GEO 知识库</span>
      </div>

      <header>
        <div class="eyebrow">GEO KNOWLEDGE ARTICLE</div>
        <h1>{{ article.title }}</h1>
        <p v-if="article.summary" class="summary">{{ article.summary }}</p>

        <div class="meta">
          <span>质量评分 {{ article.qualityScore ?? '-' }}</span>
          <span>{{ formatDate(article.updatedAt || article.createdAt) }}</span>
        </div>

        <div class="tags">
          <span v-for="tag in article.tags" :key="tag">{{ tag }}</span>
        </div>
      </header>

      <section class="content markdown-body" v-html="renderMarkdown(article.content)"></section>

      <footer>
        <strong>想系统提升 AI 可见度？</strong>
        <p>可通过品牌知识库、关键词问题库、内容生成和回测诊断，持续建设可被 AI 正确理解和引用的内容资产。</p>
      </footer>
    </article>

    <section v-else class="empty">
      {{ loading ? '文章加载中...' : errorText || '文章不存在或尚未发布' }}
    </section>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getPublicArticle, type PublicArticleResponse } from '@/api/content'

const route = useRoute()
const article = ref<PublicArticleResponse | null>(null)
const loading = ref(true)
const errorText = ref('')

onMounted(async () => {
  const id = String(route.params.id || '')
  try {
    article.value = await getPublicArticle(id)
  } catch (error: any) {
    errorText.value = error?.message || '文章加载失败'
  } finally {
    loading.value = false
  }
})

function formatDate(value?: string) {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 16)
}

function escapeHtml(value: string) {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;')
}

function renderInlineMarkdown(value: string) {
  return value
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/`(.+?)`/g, '<code>$1</code>')
}

function renderMarkdown(value?: string) {
  if (!value) return ''

  const lines = escapeHtml(value).split('\n')
  const html: string[] = []
  let inList = false
  let inOrderedList = false

  function closeLists() {
    if (inList) {
      html.push('</ul>')
      inList = false
    }
    if (inOrderedList) {
      html.push('</ol>')
      inOrderedList = false
    }
  }

  for (const rawLine of lines) {
    const line = rawLine.trim()

    if (!line) {
      closeLists()
      continue
    }

    if (line.startsWith('### ')) {
      closeLists()
      html.push(`<h3>${renderInlineMarkdown(line.slice(4))}</h3>`)
      continue
    }

    if (line.startsWith('## ')) {
      closeLists()
      html.push(`<h2>${renderInlineMarkdown(line.slice(3))}</h2>`)
      continue
    }

    if (line.startsWith('# ')) {
      closeLists()
      html.push(`<h1>${renderInlineMarkdown(line.slice(2))}</h1>`)
      continue
    }

    if (/^-\\s+/.test(line)) {
      if (!inList) {
        closeLists()
        html.push('<ul>')
        inList = true
      }
      html.push(`<li>${renderInlineMarkdown(line.replace(/^-\\s+/, ''))}</li>`)
      continue
    }

    if (/^\\d+\\.\\s+/.test(line)) {
      if (!inOrderedList) {
        closeLists()
        html.push('<ol>')
        inOrderedList = true
      }
      html.push(`<li>${renderInlineMarkdown(line.replace(/^\\d+\\.\\s+/, ''))}</li>`)
      continue
    }

    closeLists()
    html.push(`<p>${renderInlineMarkdown(line)}</p>`)
  }

  closeLists()
  return html.join('')
}
</script>

<style scoped>
.public-page {
  min-height: 100vh;
  background: #f6f7fb;
  color: #111827;
  padding: 40px 20px;
  box-sizing: border-box;
}

.article-card {
  max-width: 980px;
  margin: 0 auto;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 28px;
  padding: 42px;
  box-shadow: 0 24px 80px rgba(15, 23, 42, 0.08);
}

.site-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #0f766e;
  font-weight: 900;
  margin-bottom: 28px;
}

.site-brand img {
  width: 34px;
  height: 34px;
  border-radius: 10px;
}

.eyebrow {
  color: #64748b;
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0.14em;
  margin-bottom: 12px;
}

h1 {
  margin: 0;
  font-size: 40px;
  line-height: 1.25;
  color: #0f172a;
}

.summary {
  margin-top: 18px;
  color: #475569;
  font-size: 17px;
  line-height: 1.8;
}

.meta,
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.meta span,
.tags span {
  padding: 7px 11px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 13px;
  font-weight: 800;
}

.content {
  margin-top: 30px;
  border-top: 1px solid #e5e7eb;
  padding-top: 28px;
}

.markdown-body {
  font-size: 16px;
  line-height: 1.9;
  color: #111827;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  color: #0f172a;
  line-height: 1.45;
  margin: 30px 0 14px;
}

.markdown-body :deep(h1) {
  font-size: 30px;
}

.markdown-body :deep(h2) {
  font-size: 24px;
  padding-bottom: 8px;
  border-bottom: 1px solid #e5e7eb;
}

.markdown-body :deep(h3) {
  font-size: 19px;
}

.markdown-body :deep(p) {
  margin: 14px 0;
}

.markdown-body :deep(strong) {
  font-weight: 900;
  color: #0f172a;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 12px 0 18px;
  padding-left: 24px;
}

.markdown-body :deep(li) {
  margin: 8px 0;
}

.markdown-body :deep(code) {
  padding: 2px 6px;
  border-radius: 6px;
  background: #f1f5f9;
  color: #0f766e;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

footer {
  margin-top: 32px;
  padding: 22px;
  border-radius: 18px;
  background: #ecfdf5;
  color: #065f46;
}

footer p {
  margin-bottom: 0;
  line-height: 1.7;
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

@media (max-width: 760px) {
  .article-card {
    padding: 24px;
  }

  h1 {
    font-size: 28px;
  }
}
</style>

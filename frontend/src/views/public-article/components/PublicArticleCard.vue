<template>
  <article class="article-card">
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

    <footer class="article-footer">
      <strong>想系统提升 AI 可见度？</strong>
      <p>可通过品牌知识库、关键词问题库、内容生成和回测诊断，持续建设可被 AI 正确理解和引用的内容资产。</p>
      <button class="cta-button" type="button" @click="emit('convert')">
        获取 GEO 优化方案
      </button>
    </footer>
  </article>
</template>

<script setup lang="ts">
import type { PublicArticleResponse } from '@/api/content'
import { formatDate, renderMarkdown } from '../utils'

defineProps<{
  article: PublicArticleResponse
}>()

const emit = defineEmits<{
  (e: 'convert'): void
}>()
</script>

<style scoped>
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

.article-footer {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid #e5e7eb;
}

.cta-button {
  margin-top: 6px;
  padding: 10px 20px;
  border: 0;
  border-radius: 12px;
  background: linear-gradient(90deg, #0f766e, #0d9488);
  color: #ffffff;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  transition: opacity 0.2s ease, transform 0.1s ease;
}

.cta-button:hover {
  opacity: 0.92;
}

.cta-button:active {
  transform: translateY(1px);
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

@media (max-width: 760px) {
  .article-card {
    padding: 24px;
  }

  h1 {
    font-size: 28px;
  }
}
</style>

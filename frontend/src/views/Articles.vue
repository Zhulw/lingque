<template>
  <div>
    <div class="page-head">
      <div>
        <span>CONTENT WORKSHOP</span>
        <h1>内容工坊</h1>
        <p>管理和创作品牌内容，追踪文章状态。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="showCreateDialog = true">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"></path>
            <path d="M14 2v4a2 2 0 0 0 2 2h4"></path>
            <path d="M12 9H8"></path>
            <path d="M16 13H8"></path>
            <path d="M16 17H8"></path>
          </svg>
          创建文章
        </button>
      </div>
    </div>

    <!-- 状态统计 -->
    <div class="metric-grid">
      <article class="metric">
        <small>全部文章</small>
        <strong>{{ totalCount }}</strong>
      </article>
      <article class="metric">
        <small>已发布</small>
        <strong>{{ publishedCount }}</strong>
      </article>
      <article class="metric">
        <small>待审核</small>
        <strong>{{ pendingCount }}</strong>
      </article>
      <article class="metric">
        <small>草稿</small>
        <strong>{{ draftCount }}</strong>
      </article>
    </div>

    <!-- 文章列表 -->
    <section class="panel span-2" style="grid-column: 1 / -1;">
      <div class="panel-head">
        <div>
          <h3>文章列表</h3>
          <p>所有内容记录</p>
        </div>
        <div class="page-actions">
          <select v-model="filterStatus" class="filter-select">
            <option value="">全部状态</option>
            <option value="published">已发布</option>
            <option value="pending">待审核</option>
            <option value="draft">草稿</option>
          </select>
          <input v-model="searchKeyword" placeholder="搜索文章..." class="search-input" @keyup.enter="loadArticles" />
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>标题</th>
              <th>摘要</th>
              <th>关键词</th>
              <th>作者</th>
              <th>状态</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="article in articles" :key="article.id">
              <td><b>{{ article.title }}</b></td>
              <td><small>{{ article.summary || '-' }}</small></td>
              <td>
                <span v-for="kw in article.keywords?.slice(0, 3)" :key="kw" class="badge neutral">{{ kw }}</span>
              </td>
              <td>{{ article.authorId || '-' }}</td>
              <td><span :class="['badge', getStatusClass(article.status)]">{{ getStatusLabel(article.status) }}</span></td>
              <td>{{ formatDate(article.createdAt) }}</td>
              <td class="row-actions">
                <button @click="viewArticle(article)">
                  <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0"></path>
                    <circle cx="12" cy="12" r="3"></circle>
                  </svg>
                </button>
                <button @click="editArticle(article)">
                  <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path>
                    <path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="deleteArticleConfirm(article)">
                  <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M3 6h18"></path>
                    <path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path>
                    <path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                    <line x1="10" x2="10" y1="11" y2="17"></line>
                    <line x1="14" x2="14" y1="11" y2="17"></line>
                  </svg>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && articles.length === 0" class="empty">暂无文章</div>
      <div v-if="!loading && total > pageSize" class="pagination">
        <button :disabled="pageNo <= 1" @click="changePage(pageNo - 1)">上一页</button>
        <span>第 {{ pageNo }} / {{ Math.ceil(total / pageSize) }} 页</span>
        <button :disabled="pageNo >= Math.ceil(total / pageSize)" @click="changePage(pageNo + 1)">下一页</button>
      </div>
    </section>

    <!-- 查看文章对话框 -->
    <div v-if="showViewDialog" class="dialog-overlay" @click.self="showViewDialog = false">
      <div class="dialog dialog-large">
        <h3>{{ viewingArticle?.title }}</h3>
        <div v-if="viewingArticle" class="article-detail">
          <div class="article-meta">
            <span><b>状态:</b> <span :class="['badge', getStatusClass(viewingArticle.status)]">{{ getStatusLabel(viewingArticle.status) }}</span></span>
            <span><b>作者:</b> {{ viewingArticle.authorId }}</span>
            <span><b>创建时间:</b> {{ formatDate(viewingArticle.createdAt) }}</span>
          </div>
          <div v-if="viewingArticle.summary" class="article-summary">
            <b>摘要:</b> {{ viewingArticle.summary }}
          </div>
          <div v-if="viewingArticle.keywords?.length" class="article-keywords">
            <b>关键词:</b>
            <span v-for="kw in viewingArticle.keywords" :key="kw" class="badge neutral">{{ kw }}</span>
          </div>
          <div class="article-content">
            <b>内容:</b>
            <div class="content-text">{{ viewingArticle.content }}</div>
          </div>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showViewDialog = false">关闭</button>
        </div>
      </div>
    </div>

    <!-- 编辑文章对话框 -->
    <div v-if="showEditDialog" class="dialog-overlay" @click.self="showEditDialog = false">
      <div class="dialog dialog-large">
        <h3>编辑文章</h3>
        <div class="dialog-field">
          <label>标题</label>
          <input v-model="editForm.title" placeholder="请输入文章标题" />
        </div>
        <div class="dialog-field">
          <label>摘要</label>
          <input v-model="editForm.summary" placeholder="请输入文章摘要（可选）" />
        </div>
        <div class="dialog-field">
          <label>关键词（逗号分隔）</label>
          <input v-model="editKeywordsInput" placeholder="GEO, 品牌增长, AI搜索" />
        </div>
        <div class="dialog-field">
          <label>内容</label>
          <textarea v-model="editForm.content" placeholder="请输入文章内容" rows="8"></textarea>
        </div>
        <div class="dialog-field">
          <label>状态</label>
          <select v-model="editForm.status" class="filter-select">
            <option value="draft">草稿</option>
            <option value="pending">待审核</option>
            <option value="published">已发布</option>
          </select>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showEditDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleUpdateArticle" :disabled="editLoading">
            {{ editLoading ? '保存中...' : '保存修改' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 创建文章对话框 -->
    <div v-if="showCreateDialog" class="dialog-overlay" @click.self="showCreateDialog = false">
      <div class="dialog dialog-large">
        <h3>创建文章</h3>
        <div class="dialog-field">
          <label>标题</label>
          <input v-model="newArticle.title" placeholder="请输入文章标题" />
        </div>
        <div class="dialog-field">
          <label>摘要</label>
          <input v-model="newArticle.summary" placeholder="请输入文章摘要（可选）" />
        </div>
        <div class="dialog-field">
          <label>关键词（逗号分隔）</label>
          <input v-model="keywordsInput" placeholder="GEO, 品牌增长, AI搜索" />
        </div>
        <div class="dialog-field">
          <label>内容</label>
          <textarea v-model="newArticle.content" placeholder="请输入文章内容" rows="8"></textarea>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showCreateDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleCreateArticle" :disabled="createLoading">
            {{ createLoading ? '创建中...' : '创建文章' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { getArticles, createArticle, updateArticle, deleteArticle, type Article, type ArticleUpdateRequest } from '@/api/article'

const articles = ref<Article[]>([])
const loading = ref(true)
const filterStatus = ref('')
const searchKeyword = ref('')
const pageNo = ref(1)
const pageSize = ref(20)
const total = ref(0)

const showCreateDialog = ref(false)
const newArticle = ref({ title: '', content: '', summary: '' })
const keywordsInput = ref('')
const createLoading = ref(false)

const showViewDialog = ref(false)
const viewingArticle = ref<Article | null>(null)

const showEditDialog = ref(false)
const editForm = ref<ArticleUpdateRequest>({ title: '', content: '', summary: '', status: 'draft' })
const editKeywordsInput = ref('')
const editLoading = ref(false)
const editingArticleId = ref<number>(0)

const totalCount = computed(() => articles.value.length)
const publishedCount = computed(() => articles.value.filter(a => a.status === 'published').length)
const pendingCount = computed(() => articles.value.filter(a => a.status === 'pending').length)
const draftCount = computed(() => articles.value.filter(a => a.status === 'draft').length)

onMounted(async () => {
  await loadArticles()
})

watch(filterStatus, async () => {
  await loadArticles()
})

async function loadArticles() {
  loading.value = true
  try {
    const result = await getArticles({
      pageNo: pageNo.value,
      pageSize: pageSize.value,
      status: filterStatus.value || undefined,
      keyword: searchKeyword.value || undefined
    })
    articles.value = result.records
    total.value = result.total
  } catch {
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function handleCreateArticle() {
  if (!newArticle.value.title || !newArticle.value.content) {
    return
  }
  createLoading.value = true
  try {
    const keywords = keywordsInput.value.split(',').map(k => k.trim()).filter(k => k)
    await createArticle({
      title: newArticle.value.title,
      content: newArticle.value.content,
      summary: newArticle.value.summary,
      keywords
    })
    showCreateDialog.value = false
    newArticle.value = { title: '', content: '', summary: '' }
    keywordsInput.value = ''
    await loadArticles()
  } catch (error: unknown) {
    const err = error as Error
    console.error('创建失败:', err.message)
  } finally {
    createLoading.value = false
  }
}

function viewArticle(article: Article) {
  viewingArticle.value = article
  showViewDialog.value = true
}

function editArticle(article: Article) {
  editingArticleId.value = article.id
  editForm.value = {
    title: article.title,
    content: article.content,
    summary: article.summary || '',
    status: article.status
  }
  editKeywordsInput.value = (article.keywords || []).join(', ')
  showEditDialog.value = true
}

async function handleUpdateArticle() {
  if (!editForm.value.title || !editForm.value.content) return
  editLoading.value = true
  try {
    const keywords = editKeywordsInput.value.split(',').map(k => k.trim()).filter(k => k)
    await updateArticle(editingArticleId.value, { ...editForm.value, keywords })
    showEditDialog.value = false
    await loadArticles()
  } catch (error: unknown) {
    const err = error as Error
    console.error('更新失败:', err.message)
  } finally {
    editLoading.value = false
  }
}

function changePage(page: number) {
  pageNo.value = page
  loadArticles()
}

async function deleteArticleConfirm(article: Article) {
  if (confirm('确定要删除这篇文章吗？')) {
    try {
      await deleteArticle(article.id)
      await loadArticles()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }
}

function formatDate(date: string) {
  return date.replace('T', ' ').slice(0, 10)
}

function getStatusClass(status: string) {
  const statusMap: Record<string, string> = {
    'published': 'success',
    'pending': 'gold',
    'draft': 'neutral'
  }
  return statusMap[status] || 'neutral'
}

function getStatusLabel(status: string) {
  const labelMap: Record<string, string> = {
    'published': '已发布',
    'pending': '待审核',
    'draft': '草稿'
  }
  return labelMap[status] || status
}
</script>

<style scoped>
.filter-select {
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 13px;
  background: #fff;
}

.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 16px 0;
}

.pagination button {
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 6px 16px;
  background: #fff;
  color: #073b36;
  font-size: 13px;
  cursor: pointer;
}

.pagination button:hover:not(:disabled) {
  border-color: #29a78f;
  color: #29a78f;
}

.pagination button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.article-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.article-meta {
  display: flex;
  gap: 24px;
  font-size: 13px;
  color: #6d7f7b;
}

.article-summary {
  padding: 12px;
  background: #f8faf9;
  border-radius: 8px;
  font-size: 14px;
}

.article-keywords {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.article-content {
  margin-top: 8px;
}

.content-text {
  margin-top: 8px;
  padding: 12px;
  background: #f8faf9;
  border-radius: 8px;
  white-space: pre-wrap;
  max-height: 300px;
  overflow-y: auto;
  font-size: 14px;
  line-height: 1.7;
}

.search-input {
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 13px;
  background: #fff;
  width: 200px;
}

.loading, .empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}

.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(7, 59, 54, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.dialog {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  width: 400px;
  max-width: 90vw;
}

.dialog-large {
  width: 600px;
}

.dialog h3 {
  margin: 0 0 16px;
  font-size: 18px;
}

.dialog-field {
  margin-bottom: 16px;
}

.dialog-field label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
  color: #073b36;
}

.dialog-field input, .dialog-field textarea {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 12px;
  font-size: 14px;
  outline: none;
  font-family: inherit;
}

.dialog-field input:focus, .dialog-field textarea:focus {
  border-color: #29a78f;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}
</style>
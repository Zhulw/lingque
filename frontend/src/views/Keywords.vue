<template>
  <div>
    <div class="page-head">
      <div>
        <span>KEYWORDS & QUESTIONS</span>
        <h1>关键词与问题</h1>
        <p>发现高价值用户问题，优化关键词策略。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          添加关键词
        </button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>关键词列表</h3>
          <p>所有关键词与问题</p>
        </div>
        <div class="page-actions">
          <select v-model="filterCategory" class="filter-select" @change="loadKeywords">
            <option value="">全部分类</option>
            <option value="brand">品牌词</option>
            <option value="product">产品词</option>
            <option value="question">问题词</option>
            <option value="industry">行业词</option>
          </select>
          <select v-model="filterStatus" class="filter-select" @change="loadKeywords">
            <option value="">全部状态</option>
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
          <input v-model="searchKeyword" placeholder="搜索关键词..." class="search-input" @keyup.enter="loadKeywords" />
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>关键词</th>
              <th>分类</th>
              <th>状态</th>
              <th>搜索量</th>
              <th>竞争度</th>
              <th>趋势</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="kw in keywords" :key="kw.id">
              <td><b>{{ kw.word }}</b></td>
              <td>{{ getCategoryLabel(kw.category) }}</td>
              <td><span :class="['badge', kw.status === 'active' ? 'success' : 'neutral']">{{ kw.status === 'active' ? '启用' : '停用' }}</span></td>
              <td>{{ kw.searchVolume || '-' }}</td>
              <td>{{ kw.competition != null ? kw.competition.toFixed(2) : '-' }}</td>
              <td>
                <span v-if="kw.trend != null" :style="{ color: kw.trend >= 0 ? '#29a78f' : '#dc2626' }">
                  {{ kw.trend >= 0 ? '↑' : '↓' }} {{ Math.abs(kw.trend).toFixed(1) }}%
                </span>
                <span v-else>-</span>
              </td>
              <td>{{ formatDate(kw.updatedAt) }}</td>
              <td class="row-actions">
                <button @click="openEditDialog(kw)" title="编辑">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="handleDelete(kw)" title="删除">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M3 6h18"></path><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                  </svg>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && keywords.length === 0" class="empty">暂无关键词</div>
    </section>

    <div v-if="showDialog" class="dialog-overlay" @click.self="showDialog = false">
      <div class="dialog">
        <h3>{{ editingKeyword ? '编辑关键词' : '添加关键词' }}</h3>
        <div class="dialog-field">
          <label>关键词 *</label>
          <input v-model="form.word" placeholder="请输入关键词" />
        </div>
        <div class="dialog-field">
          <label>分类</label>
          <select v-model="form.category" class="filter-select" style="width:100%">
            <option value="brand">品牌词</option>
            <option value="product">产品词</option>
            <option value="question">问题词</option>
            <option value="industry">行业词</option>
          </select>
        </div>
        <div class="dialog-field">
          <label>搜索量</label>
          <input type="number" v-model="form.searchVolume" placeholder="月搜索量" />
        </div>
        <div class="dialog-field">
          <label>竞争度 (0-1)</label>
          <input type="number" step="0.01" v-model="form.competition" placeholder="0.00-1.00" />
        </div>
        <div class="dialog-field">
          <label>趋势 (%)</label>
          <input type="number" step="0.1" v-model="form.trend" placeholder="如：+5.0 或 -3.2" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getKeywords, createKeyword, updateKeyword, deleteKeyword, type Keyword, type KeywordCreateRequest } from '@/api/keyword'

const keywords = ref<Keyword[]>([])
const loading = ref(true)
const searchKeyword = ref('')
const filterCategory = ref('')
const filterStatus = ref('')
const showDialog = ref(false)
const editingKeyword = ref<Keyword | null>(null)
const saving = ref(false)

const form = ref<KeywordCreateRequest>({
  word: '', category: 'brand', status: 'active', searchVolume: 0, competition: 0, trend: 0
})

onMounted(async () => {
  await loadKeywords()
})

async function loadKeywords() {
  loading.value = true
  try {
    const result = await getKeywords({
      pageNo: 1, pageSize: 50,
      category: filterCategory.value || undefined,
      status: filterStatus.value || undefined,
      keyword: searchKeyword.value || undefined
    })
    keywords.value = result.records
  } catch {
    keywords.value = []
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingKeyword.value = null
  form.value = { word: '', category: 'brand', status: 'active', searchVolume: 0, competition: 0, trend: 0 }
  showDialog.value = true
}

function openEditDialog(kw: Keyword) {
  editingKeyword.value = kw
  form.value = { word: kw.word, category: kw.category, status: kw.status, searchVolume: kw.searchVolume, competition: kw.competition, trend: kw.trend }
  showDialog.value = true
}

async function handleSave() {
  if (!form.value.word) return
  saving.value = true
  try {
    if (editingKeyword.value) {
      await updateKeyword(editingKeyword.value.id, form.value)
    } else {
      await createKeyword(form.value)
    }
    showDialog.value = false
    await loadKeywords()
  } catch (error: unknown) {
    const err = error as Error
    console.error('保存失败:', err.message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(kw: Keyword) {
  if (confirm(`确定要删除关键词「${kw.word}」吗？`)) {
    try {
      await deleteKeyword(kw.id)
      await loadKeywords()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 10)
}

function getCategoryLabel(category: string) {
  const map: Record<string, string> = { brand: '品牌词', product: '产品词', question: '问题词', industry: '行业词' }
  return map[category] || category
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 180px; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 440px; max-width: 90vw; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; }
.dialog-field input:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>
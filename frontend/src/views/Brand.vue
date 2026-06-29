<template>
  <div>
    <div class="page-head">
      <div>
        <span>BRAND KNOWLEDGE</span>
        <h1>品牌知识库</h1>
        <p>管理品牌知识资产，建立可信信源体系。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          新建品牌
        </button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>品牌列表</h3>
          <p>所有品牌知识资产</p>
        </div>
        <div class="page-actions">
          <input v-model="searchKeyword" placeholder="搜索品牌..." class="search-input" @keyup.enter="loadBrands" />
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>品牌名称</th>
              <th>公司名称</th>
              <th>行业</th>
              <th>官网</th>
              <th>状态</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="brand in brands" :key="brand.id">
              <td><b>{{ brand.brandName }}</b></td>
              <td>{{ brand.companyName || '-' }}</td>
              <td>{{ brand.industry || '-' }}</td>
              <td>{{ brand.website || '-' }}</td>
              <td><span :class="['badge', brand.status === 'active' ? 'success' : 'neutral']">{{ getStatusLabel(brand.status) }}</span></td>
              <td>{{ formatDate(brand.updatedAt) }}</td>
              <td class="row-actions">
                <button @click="openEditDialog(brand)" title="编辑">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="handleDelete(brand)" title="删除">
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
      <div v-if="!loading && brands.length === 0" class="empty">暂无品牌数据</div>
    </section>

    <div v-if="showDialog" class="dialog-overlay" @click.self="showDialog = false">
      <div class="dialog dialog-large">
        <h3>{{ editingBrand ? '编辑品牌' : '新建品牌' }}</h3>
        <div class="dialog-field">
          <label>品牌名称 *</label>
          <input v-model="form.brandName" placeholder="请输入品牌名称" />
        </div>
        <div class="dialog-field">
          <label>公司名称</label>
          <input v-model="form.companyName" placeholder="请输入公司名称" />
        </div>
        <div class="dialog-field">
          <label>行业</label>
          <input v-model="form.industry" placeholder="如：科技/消费/医疗" />
        </div>
        <div class="dialog-field">
          <label>官网</label>
          <input v-model="form.website" placeholder="https://" />
        </div>
        <div class="dialog-field">
          <label>主营产品</label>
          <input v-model="form.mainProducts" placeholder="请输入主营产品" />
        </div>
        <div class="dialog-field">
          <label>目标客户</label>
          <input v-model="form.targetCustomers" placeholder="请输入目标客户" />
        </div>
        <div class="dialog-field">
          <label>核心优势</label>
          <textarea v-model="form.coreAdvantages" rows="3" placeholder="请输入核心优势"></textarea>
        </div>
        <div class="dialog-field">
          <label>竞争对手</label>
          <input v-model="form.competitors" placeholder="请输入竞争对手" />
        </div>
        <div class="dialog-field">
          <label>品牌调性</label>
          <input v-model="form.brandTone" placeholder="如：专业/亲和/高端" />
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
import { getBrands, createBrand, updateBrand, deleteBrand, type BrandProfile, type BrandCreateRequest } from '@/api/brand'

const brands = ref<BrandProfile[]>([])
const loading = ref(true)
const searchKeyword = ref('')
const showDialog = ref(false)
const editingBrand = ref<BrandProfile | null>(null)
const saving = ref(false)

const form = ref<BrandCreateRequest>({
  brandName: '',
  companyName: '',
  website: '',
  industry: '',
  mainProducts: '',
  targetCustomers: '',
  coreAdvantages: '',
  competitors: '',
  brandTone: '',
  forbiddenWords: ''
})

onMounted(async () => {
  await loadBrands()
})

async function loadBrands() {
  loading.value = true
  try {
    const result = await getBrands({ pageNo: 1, pageSize: 50, keyword: searchKeyword.value || undefined })
    brands.value = result.records
  } catch {
    brands.value = []
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingBrand.value = null
  form.value = { brandName: '', companyName: '', website: '', industry: '', mainProducts: '', targetCustomers: '', coreAdvantages: '', competitors: '', brandTone: '', forbiddenWords: '' }
  showDialog.value = true
}

function openEditDialog(brand: BrandProfile) {
  editingBrand.value = brand
  form.value = {
    brandName: brand.brandName,
    companyName: brand.companyName,
    website: brand.website,
    industry: brand.industry,
    mainProducts: brand.mainProducts,
    targetCustomers: brand.targetCustomers,
    coreAdvantages: brand.coreAdvantages,
    competitors: brand.competitors,
    brandTone: brand.brandTone,
    forbiddenWords: brand.forbiddenWords
  }
  showDialog.value = true
}

async function handleSave() {
  if (!form.value.brandName) return
  saving.value = true
  try {
    if (editingBrand.value) {
      await updateBrand(editingBrand.value.id, form.value)
    } else {
      await createBrand(form.value)
    }
    showDialog.value = false
    await loadBrands()
  } catch (error: unknown) {
    const err = error as Error
    console.error('保存失败:', err.message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(brand: BrandProfile) {
  if (confirm(`确定要删除品牌「${brand.brandName}」吗？`)) {
    try {
      await deleteBrand(brand.id)
      await loadBrands()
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

function getStatusLabel(status: string) {
  const map: Record<string, string> = { active: '启用', inactive: '停用' }
  return map[status] || status
}
</script>

<style scoped>
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 200px; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 400px; max-width: 90vw; }
.dialog-large { width: 640px; max-height: 85vh; overflow-y: auto; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field textarea { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field textarea:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>
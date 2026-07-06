<template>
  <div class="brand-page">
    <section class="hero-card">
      <div>
        <div class="eyebrow">BRAND KNOWLEDGE</div>
        <h1>品牌知识库</h1>
        <p>沉淀企业事实、产品服务、客户案例、资质背书和 FAQ，作为 AI 创文、可见度诊断和官网知识站的可信信源。</p>
      </div>
      <div class="hero-actions">
        <button class="primary-btn" type="button" @click="openCreateDialog">新增知识项</button>
      </div>
    </section>

    <section class="brand-profile-card">
      <div class="profile-main">
        <div class="profile-logo">
          <img v-if="profileLogoPreviewUrl" :src="profileLogoPreviewUrl" :alt="currentProfile?.brandName || '品牌Logo'" />
          <span v-else>{{ profileAvatar }}</span>
        </div>
        <div>
          <div class="eyebrow">BRAND PROFILE</div>
          <h2>{{ currentProfile?.brandName || '尚未设置品牌档案' }}</h2>
          <p>{{ currentProfile?.companyName || '请先完善品牌名称、公司主体、官网、行业和核心业务，作为后续 AI 创文和诊断的基础事实。' }}</p>
          <div class="profile-tags">
            <span v-if="currentProfile?.industry">{{ currentProfile.industry }}</span>
            <span v-if="currentProfile?.website">{{ currentProfile.website }}</span>
            <span v-if="currentProfile?.brandTone">{{ currentProfile.brandTone }}</span>
          </div>
        </div>
      </div>
      <button class="primary-btn" type="button" @click="openProfileDialog">
        {{ currentProfile ? '编辑品牌档案' : '创建品牌档案' }}
      </button>
    </section>

    <section class="overview-grid">
      <div class="completeness-card">
        <div>
          <span>知识完整度</span>
          <strong>{{ summary.completeness }}%</strong>
        </div>
        <div class="progress">
          <i :style="{ width: `${summary.completeness}%` }"></i>
        </div>
        <p>{{ completenessText }}</p>
      </div>

      <button
        v-for="item in categoryCards"
        :key="item.value"
        type="button"
        class="category-card"
        :class="{ active: filters.category === item.value }"
        @click="toggleCategory(item.value)"
      >
        <span>{{ item.label }}</span>
        <strong>{{ item.count }}</strong>
        <small>{{ item.desc }}</small>
      </button>
    </section>


    <BrandAssetLibrary :brand-profile-id="currentProfile?.id" />

    <section class="knowledge-card">
      <div class="card-head">
        <div>
          <h2>品牌事实库</h2>
          <p>用于约束 AI 输出的事实信息。建议优先完善企业、产品、优势、FAQ 四类内容。</p>
        </div>
        <button class="ghost-btn" type="button" @click="loadAll">刷新</button>
      </div>

      <div class="filters">
        <input v-model="filters.keyword" placeholder="搜索标题或内容" @keyup.enter="loadItems" />
        <select v-model="filters.category" @change="loadItems">
          <option value="">全部分类</option>
          <option v-for="item in categoryOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <select v-model="filters.status" @change="loadItems">
          <option value="">全部状态</option>
          <option value="active">启用</option>
          <option value="inactive">停用</option>
        </select>
        <button class="secondary-btn" type="button" @click="loadItems">查询</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>

      <div v-else-if="items.length === 0" class="empty">
        暂无品牌知识项。点击“新增知识项”，先补充企业介绍、产品服务和 FAQ。
      </div>

      <div v-else class="item-grid">
        <article v-for="item in items" :key="item.id" class="knowledge-item">
          <div class="item-top">
            <span class="pill">{{ categoryLabel(item.category) }}</span>
            <span class="pill soft">{{ statusLabel(item.status) }}</span>
          </div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.content }}</p>
          <div class="item-meta">
            <span>{{ item.sourceName || sourceLabel(item.sourceType) }}</span>
            <span>可信度 {{ item.confidenceScore ?? 80 }}</span>
          </div>

          <div class="item-evidence">
            <button class="evidence-toggle" type="button" @click="toggleItemRelations(item)">
              支撑资料 {{ itemRelationCount(item.id) }} 个
              <span>{{ expandedRelationItemId === item.id ? '收起' : '查看' }}</span>
            </button>

            <div v-if="expandedRelationItemId === item.id" class="evidence-panel">
              <div v-if="relationLoadingItemId === item.id" class="evidence-empty">支撑资料加载中...</div>

              <div v-else-if="itemRelations(item.id).length === 0" class="evidence-empty">
                暂无支撑资料，可在上方品牌素材库中选择资料并关联到该知识项。
              </div>

              <article v-else v-for="relation in itemRelations(item.id)" :key="relation.id" class="evidence-row">
                <div class="evidence-file-icon">{{ (relation.fileType || relation.assetType || 'FILE').toUpperCase().slice(0, 4) }}</div>
                <div class="evidence-main">
                  <strong>{{ relation.assetTitle || relation.originalName || relation.fileName }}</strong>
                  <span>{{ relation.assetType || '资料' }} · 证据强度 {{ relation.evidenceStrength }}/5</span>
                  <p v-if="relation.remark">{{ relation.remark }}</p>
                </div>
                <div class="evidence-actions">
                  <button class="link-btn" type="button" @click="openRelationFile(relation)">打开</button>
                  <button class="link-btn danger" type="button" @click="removeItemRelation(item.id, relation.id)">解除</button>
                </div>
              </article>
            </div>
          </div>

          <div class="item-actions">
            <button class="link-btn" type="button" @click="openEditDialog(item)">编辑</button>
            <button class="link-btn danger" type="button" @click="handleDelete(item)">删除</button>
          </div>
        </article>
      </div>
    </section>

    <div v-if="showProfileDialog" class="dialog-mask" @click.self="closeProfileDialog">
      <section class="dialog">
        <div class="dialog-head">
          <div>
            <div class="eyebrow">BRAND PROFILE</div>
            <h2>{{ currentProfile ? '编辑品牌档案' : '创建品牌档案' }}</h2>
          </div>
          <button class="ghost-btn" type="button" @click="closeProfileDialog">关闭</button>
        </div>

        <div class="logo-upload-row">
          <div class="profile-logo large">
            <img v-if="profileLogoPreviewUrl" :src="profileLogoPreviewUrl" :alt="profileForm.brandName || '品牌Logo'" />
            <span v-else>{{ profileAvatar }}</span>
          </div>
          <div>
            <input
              ref="logoInputRef"
              class="hidden-file-input"
              type="file"
              accept="image/jpeg,image/png,image/webp,image/gif"
              @change="handleProfileLogoChange"
            />
            <button class="secondary-btn" type="button" :disabled="profileLogoUploading" @click="logoInputRef?.click()">
              {{ profileLogoUploading ? '上传中...' : '上传Logo' }}
            </button>
            <p class="upload-tip">支持 JPG、PNG、WEBP、GIF，建议小于 5MB。文件暂存本地，后续可迁移 OSS。</p>
          </div>
        </div>

        <div class="form-grid">
          <label>
            <span>品牌名称</span>
            <input v-model="profileForm.brandName" placeholder="例如：青禾餐饮" />
          </label>
          <label>
            <span>公司主体</span>
            <input v-model="profileForm.companyName" placeholder="例如：青禾智能餐饮科技有限公司" />
          </label>
          <label>
            <span>官网地址</span>
            <input v-model="profileForm.website" placeholder="https://www.example.com" />
          </label>
          <label>
            <span>行业</span>
            <input v-model="profileForm.industry" placeholder="例如：餐饮数字化 / 连锁餐饮" />
          </label>
        </div>

        <label class="full-field">
          <span>核心产品 / 服务</span>
          <textarea v-model="profileForm.mainProducts" rows="4" placeholder="说明主要产品、服务和解决方案。" />
        </label>

        <label class="full-field">
          <span>目标客户</span>
          <textarea v-model="profileForm.targetCustomers" rows="3" placeholder="说明目标客户、使用场景和典型需求。" />
        </label>

        <label class="full-field">
          <span>核心优势</span>
          <textarea v-model="profileForm.coreAdvantages" rows="4" placeholder="说明品牌差异化优势、能力边界和可信事实。" />
        </label>

        <div class="form-grid">
          <label>
            <span>竞品</span>
            <input v-model="profileForm.competitors" placeholder="多个竞品用逗号分隔" />
          </label>
          <label>
            <span>品牌语气</span>
            <input v-model="profileForm.brandTone" placeholder="例如：专业、可信、简洁" />
          </label>
        </div>

        <label class="full-field">
          <span>禁用词 / 风险表达</span>
          <textarea v-model="profileForm.forbiddenWords" rows="3" placeholder="例如：绝对化承诺、虚假背书、无法证明的数据。" />
        </label>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" @click="closeProfileDialog">取消</button>
          <button class="primary-btn" type="button" :disabled="profileSaving" @click="handleSaveProfile">
            {{ profileSaving ? '保存中...' : '保存品牌档案' }}
          </button>
          <span v-if="profileError" class="error-text">{{ profileError }}</span>
        </div>
      </section>
    </div>

    <div v-if="showDialog" class="dialog-mask" @click.self="closeDialog">
      <section class="dialog">
        <div class="dialog-head">
          <div>
            <div class="eyebrow">{{ editingItem ? 'EDIT KNOWLEDGE' : 'NEW KNOWLEDGE' }}</div>
            <h2>{{ editingItem ? '编辑知识项' : '新增知识项' }}</h2>
          </div>
          <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
        </div>

        <div class="form-grid">
          <label>
            <span>知识分类</span>
            <select v-model="form.category">
              <option v-for="item in categoryOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
            </select>
          </label>

          <label>
            <span>状态</span>
            <select v-model="form.status">
              <option value="active">启用</option>
              <option value="inactive">停用</option>
            </select>
          </label>
        </div>

        <label class="full-field">
          <span>标题</span>
          <input v-model="form.title" placeholder="例如：灵雀 GEO 平台适合哪些企业？" />
        </label>

        <label class="full-field">
          <span>知识内容</span>
          <textarea v-model="form.content" rows="8" placeholder="请输入可被 AI 引用的事实内容，尽量准确、具体、可验证。" />
        </label>

        <div class="form-grid">
          <label>
            <span>来源类型</span>
            <select v-model="form.sourceType">
              <option value="manual">人工录入</option>
              <option value="brand_profile">品牌画像</option>
              <option value="upload">资料上传</option>
              <option value="website">官网抓取</option>
            </select>
          </label>

          <label>
            <span>来源名称</span>
            <input v-model="form.sourceName" placeholder="例如：人工录入 / 官网 / 产品手册" />
          </label>

          <label>
            <span>可信度评分</span>
            <input v-model.number="form.confidenceScore" type="number" min="0" max="100" />
          </label>

          <label>
            <span>排序</span>
            <input v-model.number="form.sortOrder" type="number" />
          </label>
        </div>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
          <button class="primary-btn" type="button" :disabled="saving" @click="handleSave">
            {{ saving ? '保存中...' : '保存知识项' }}
          </button>
          <span v-if="errorText" class="error-text">{{ errorText }}</span>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import BrandAssetLibrary from '@/components/brand/BrandAssetLibrary.vue'
import {
  createBrand,
  getCurrentBrand,
  updateBrand,
  type BrandProfile
} from '@/api/brand'
import { getFileObjectUrl, uploadFile } from '@/api/file'
import {
  createBrandKnowledgeItem,
  deleteAssetRelation,
  deleteBrandKnowledgeItem,
  getItemRelations,
  getBrandKnowledgeItems,
  getBrandKnowledgeSummary,
  updateBrandKnowledgeItem,
  type BrandKnowledgeAssetRelation,
  type BrandKnowledgeItem,
  type BrandKnowledgeItemRequest,
  type BrandKnowledgeSummary
} from '@/api/knowledge'

const categoryOptions = [
  { value: 'company', label: '企业与品牌', desc: '公司、品牌、官网、行业定位' },
  { value: 'product', label: '产品与服务', desc: '产品线、服务能力、解决方案' },
  { value: 'case', label: '客户案例', desc: '客户故事、交付成果、应用场景' },
  { value: 'proof', label: '资质与证明', desc: '荣誉、资质、数据、背书' },
  { value: 'faq', label: 'FAQ', desc: '高频问答、售前疑问' },
  { value: 'term', label: '术语', desc: '行业术语、品牌定义' }
]

const emptySummary: BrandKnowledgeSummary = {
  total: '0',
  companyCount: '0',
  productCount: '0',
  caseCount: '0',
  proofCount: '0',
  faqCount: '0',
  termCount: '0',
  completeness: 0,
  categoryCounts: {}
}

const summary = ref<BrandKnowledgeSummary>({ ...emptySummary })
const items = ref<BrandKnowledgeItem[]>([])
const loading = ref(false)
const itemRelationMap = ref<Record<string, BrandKnowledgeAssetRelation[]>>({})
const expandedRelationItemId = ref('')
const relationLoadingItemId = ref('')
const relationObjectUrls = ref<string[]>([])



const saving = ref(false)
const showDialog = ref(false)
const editingItem = ref<BrandKnowledgeItem | null>(null)
const errorText = ref('')

const currentProfile = ref<BrandProfile | null>(null)
const showProfileDialog = ref(false)
const profileSaving = ref(false)
const profileError = ref('')
const profileLogoUploading = ref(false)
const profileLogoPreviewUrl = ref('')
const logoInputRef = ref<HTMLInputElement | null>(null)

const profileForm = reactive({
  brandName: '',
  companyName: '',
  logoFileId: undefined as number | undefined,
  logoUrl: '',
  website: '',
  industry: '',
  mainProducts: '',
  targetCustomers: '',
  coreAdvantages: '',
  competitors: '',
  brandTone: '',
  forbiddenWords: ''
})

const profileAvatar = computed(() => {
  const name = currentProfile.value?.brandName || currentProfile.value?.companyName || '品牌'
  return name.slice(0, 2)
})

const filters = reactive({
  keyword: '',
  category: '',
  status: ''
})

const form = reactive<BrandKnowledgeItemRequest>({
  category: 'company',
  title: '',
  content: '',
  sourceType: 'manual',
  sourceName: '人工录入',
  confidenceScore: 80,
  status: 'active',
  sortOrder: 0
})

const categoryCards = computed(() => [
  { ...categoryOptions[0], count: summary.value.companyCount },
  { ...categoryOptions[1], count: summary.value.productCount },
  { ...categoryOptions[2], count: summary.value.caseCount },
  { ...categoryOptions[3], count: summary.value.proofCount },
  { ...categoryOptions[4], count: summary.value.faqCount },
  { ...categoryOptions[5], count: summary.value.termCount }
])







const completenessText = computed(() => {
  if (summary.value.completeness >= 80) return '知识库较完整，可支撑 AI 创文和诊断。'
  if (summary.value.completeness >= 50) return '知识库已具备基础能力，建议补充 FAQ、案例和资质。'
  return '知识库仍偏薄弱，建议先补充企业、产品和优势信息。'
})

onMounted(() => {
  loadAll()
})

onUnmounted(() => {
  clearProfileLogoPreview()
  relationObjectUrls.value.forEach(url => URL.revokeObjectURL(url))
  relationObjectUrls.value = []
})

async function loadAll() {
  await Promise.all([loadProfile(), loadSummary(), loadItems()])
}

async function loadProfile() {
  try {
    currentProfile.value = await getCurrentBrand()
    await setProfileLogoPreview(currentProfile.value?.logoUrl)
  } catch {
    currentProfile.value = null
    clearProfileLogoPreview()
  }
}

function clearProfileLogoPreview() {
  if (profileLogoPreviewUrl.value && profileLogoPreviewUrl.value.startsWith('blob:')) {
    URL.revokeObjectURL(profileLogoPreviewUrl.value)
  }
  profileLogoPreviewUrl.value = ''
}

async function setProfileLogoPreview(logoUrl?: string) {
  clearProfileLogoPreview()
  if (!logoUrl) return

  try {
    profileLogoPreviewUrl.value = await getFileObjectUrl(logoUrl)
  } catch {
    profileLogoPreviewUrl.value = ''
  }
}

async function handleProfileLogoChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  if (!file.type.startsWith('image/')) {
    profileError.value = '只能上传图片类型的Logo'
    input.value = ''
    return
  }

  if (file.size > 5 * 1024 * 1024) {
    profileError.value = 'Logo文件不能超过5MB'
    input.value = ''
    return
  }

  profileLogoUploading.value = true
  profileError.value = ''

  try {
    const uploaded = await uploadFile(file)
    profileForm.logoFileId = Number(uploaded.id)
    profileForm.logoUrl = uploaded.fileUrl
    clearProfileLogoPreview()
    profileLogoPreviewUrl.value = URL.createObjectURL(file)
  } catch (error: any) {
    profileError.value = error?.message || 'Logo上传失败'
  } finally {
    profileLogoUploading.value = false
    input.value = ''
  }
}

async function loadSummary() {
  try {
    summary.value = await getBrandKnowledgeSummary()
  } catch {
    summary.value = { ...emptySummary }
  }
}

async function loadItems() {
  loading.value = true
  try {
    items.value = await getBrandKnowledgeItems({
      keyword: filters.keyword || undefined,
      category: filters.category || undefined,
      status: filters.status || undefined
    })
    await loadItemRelationsForCurrentItems()
  } catch {
    items.value = []
    itemRelationMap.value = {}
  } finally {
    loading.value = false
  }
}

async function loadItemRelationsForCurrentItems() {
  if (items.value.length === 0) {
    itemRelationMap.value = {}
    return
  }

  const pairs = await Promise.all(items.value.map(async item => {
    try {
      return [item.id, await getItemRelations(item.id)] as const
    } catch {
      return [item.id, []] as const
    }
  }))

  itemRelationMap.value = Object.fromEntries(pairs)
}

async function loadItemRelations(itemId: string) {
  relationLoadingItemId.value = itemId

  try {
    itemRelationMap.value = {
      ...itemRelationMap.value,
      [itemId]: await getItemRelations(itemId)
    }
  } finally {
    relationLoadingItemId.value = ''
  }
}

async function toggleItemRelations(item: BrandKnowledgeItem) {
  if (expandedRelationItemId.value === item.id) {
    expandedRelationItemId.value = ''
    return
  }

  expandedRelationItemId.value = item.id
  await loadItemRelations(item.id)
}

function itemRelations(itemId: string) {
  return itemRelationMap.value[itemId] || []
}

function itemRelationCount(itemId: string) {
  return itemRelations(itemId).length
}

async function openRelationFile(relation: BrandKnowledgeAssetRelation) {
  if (!relation.fileUrl) {
    errorText.value = '文件地址不存在'
    return
  }

  try {
    const url = await getFileObjectUrl(relation.fileUrl)
    relationObjectUrls.value.push(url)
    window.open(url, '_blank', 'noopener,noreferrer')
  } catch (error: any) {
    errorText.value = error?.message || '文件打开失败'
  }
}

async function removeItemRelation(itemId: string, relationId: string) {
  if (!confirm('确定解除该知识项和资料的关联吗？')) return
  await deleteAssetRelation(relationId)
  await loadItemRelations(itemId)
}

function toggleCategory(category: string) {
  filters.category = filters.category === category ? '' : category
  loadItems()
}

function openProfileDialog() {
  profileError.value = ''
  Object.assign(profileForm, {
    brandName: currentProfile.value?.brandName || '',
    companyName: currentProfile.value?.companyName || '',
    logoFileId: currentProfile.value?.logoFileId,
    logoUrl: currentProfile.value?.logoUrl || '',
    website: currentProfile.value?.website || '',
    industry: currentProfile.value?.industry || '',
    mainProducts: currentProfile.value?.mainProducts || '',
    targetCustomers: currentProfile.value?.targetCustomers || '',
    coreAdvantages: currentProfile.value?.coreAdvantages || '',
    competitors: currentProfile.value?.competitors || '',
    brandTone: currentProfile.value?.brandTone || '',
    forbiddenWords: currentProfile.value?.forbiddenWords || ''
  })
  showProfileDialog.value = true
}

function closeProfileDialog() {
  showProfileDialog.value = false
  profileError.value = ''
}

async function handleSaveProfile() {
  if (!profileForm.brandName.trim()) {
    profileError.value = '品牌名称不能为空'
    return
  }

  profileSaving.value = true
  profileError.value = ''

  try {
    if (currentProfile.value?.id) {
      currentProfile.value = await updateBrand((currentProfile.value as any).id, { ...profileForm })
    } else {
      currentProfile.value = await createBrand({ ...profileForm })
    }
    showProfileDialog.value = false
    await setProfileLogoPreview(currentProfile.value?.logoUrl)
    await loadSummary()
  } catch (error: any) {
    profileError.value = error?.message || '品牌档案保存失败'
  } finally {
    profileSaving.value = false
  }
}

function openCreateDialog() {
  editingItem.value = null
  errorText.value = ''
  Object.assign(form, {
    category: filters.category || 'company',
    title: '',
    content: '',
    sourceType: 'manual',
    sourceName: '人工录入',
    confidenceScore: 80,
    status: 'active',
    sortOrder: 0
  })
  showDialog.value = true
}

function openEditDialog(item: BrandKnowledgeItem) {
  editingItem.value = item
  errorText.value = ''
  Object.assign(form, {
    brandProfileId: item.brandProfileId,
    category: item.category,
    title: item.title,
    content: item.content,
    sourceType: item.sourceType || 'manual',
    sourceName: item.sourceName || '',
    confidenceScore: Number(item.confidenceScore ?? 80),
    status: item.status || 'active',
    sortOrder: item.sortOrder || 0
  })
  showDialog.value = true
}

function closeDialog() {
  showDialog.value = false
  errorText.value = ''
}

async function handleSave() {
  if (!form.title.trim() || !form.content.trim()) {
    errorText.value = '标题和内容不能为空'
    return
  }

  saving.value = true
  errorText.value = ''

  try {
    if (editingItem.value) {
      await updateBrandKnowledgeItem(editingItem.value.id, { ...form })
    } else {
      await createBrandKnowledgeItem({ ...form })
    }
    showDialog.value = false
    await loadAll()
  } catch (error: any) {
    errorText.value = error?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function handleDelete(item: BrandKnowledgeItem) {
  if (!confirm(`确定删除知识项「${item.title}」吗？`)) return
  await deleteBrandKnowledgeItem(item.id)
  await loadAll()
}

function categoryLabel(value: string) {
  return categoryOptions.find(item => item.value === value)?.label || value
}

function sourceLabel(value: string) {
  const map: Record<string, string> = {
    manual: '人工录入',
    brand_profile: '品牌画像',
    upload: '资料上传',
    website: '官网抓取'
  }
  return map[value] || value
}

function statusLabel(value: string) {
  return value === 'active' ? '启用' : '停用'
}
</script>

<style scoped>
.brand-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  color: #0f172a;
  box-sizing: border-box;
}

.hero-card,
.knowledge-card,
.completeness-card,
.category-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 800;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
  line-height: 1.2;
}

.hero-card p,
.card-head p,
.completeness-card p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.hero-actions,
.dialog-actions,
.item-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

.link-btn {
  background: transparent;
  color: #2563eb;
}

.link-btn.danger {
  color: #dc2626;
}

.overview-grid {
  display: grid;
  grid-template-columns: 1.4fr repeat(3, 1fr);
  gap: 16px;
  margin: 18px 0;
}

.completeness-card,
.category-card {
  padding: 20px;
}

.completeness-card span,
.category-card span {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.completeness-card strong,
.category-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

.progress {
  height: 8px;
  margin-top: 16px;
  border-radius: 999px;
  background: #e5e7eb;
  overflow: hidden;
}

.progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #0f766e;
}

.category-card {
  text-align: left;
}

.category-card.active {
  border-color: #0f766e;
  background: #ecfdf5;
}

.category-card small {
  display: block;
  margin-top: 8px;
  color: #64748b;
  line-height: 1.5;
}

.knowledge-card {
  padding: 24px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

.filters {
  display: grid;
  grid-template-columns: minmax(260px, 1.4fr) 180px 160px auto;
  gap: 12px;
  margin-bottom: 18px;
}

input,
select,
textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
  color: #111827;
}

textarea {
  resize: vertical;
  line-height: 1.75;
}

.empty {
  padding: 36px;
  text-align: center;
  color: #64748b;
}

.item-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(260px, 1fr));
  gap: 16px;
}

.knowledge-item {
  padding: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #f9fafb;
}

.item-top,
.item-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #dcfce7;
  color: #166534;
  font-size: 12px;
  font-weight: 800;
}

.pill.soft {
  background: #eef2ff;
  color: #3730a3;
}

.knowledge-item h3 {
  margin-top: 14px;
  font-size: 18px;
}

.knowledge-item p {
  margin-top: 10px;
  color: #334155;
  line-height: 1.75;
  white-space: pre-wrap;
}

.item-meta {
  margin-top: 14px;
  color: #64748b;
  font-size: 12px;
}

.item-actions {
  margin-top: 14px;
}

.dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.36);
  backdrop-filter: blur(4px);
}

.dialog {
  width: min(720px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  padding: 26px;
  box-sizing: border-box;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
}

.dialog-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 18px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(220px, 1fr));
  gap: 16px;
}

.full-field {
  display: block;
  margin-top: 16px;
}

label span {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 800;
  color: #334155;
}

.dialog-actions {
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}

.error-text {
  color: #dc2626;
  font-weight: 800;
}

@media (max-width: 1100px) {
  .overview-grid,
  .item-grid,
  .filters,
  .form-grid {
    grid-template-columns: 1fr;
  }

  .hero-card,
  .card-head {
    flex-direction: column;
  }
}

.brand-profile-card {
  margin: 20px 0;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
}

.profile-main {
  display: flex;
  align-items: center;
  gap: 18px;
}

.profile-logo {
  width: 56px;
  height: 56px;
  border-radius: 18px;
  background: #dffcf4;
  color: #047867;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 900;
  flex-shrink: 0;
}

.brand-profile-card h2 {
  margin: 4px 0 8px;
  font-size: 22px;
  color: #052e2b;
}

.brand-profile-card p {
  margin: 0;
  color: #64748b;
  line-height: 1.7;
}

.profile-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 10px;
}

.profile-tags span {
  padding: 5px 9px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #047857;
  font-size: 12px;
  font-weight: 700;
}

.profile-logo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: inherit;
}

.profile-logo span {
  line-height: 1;
}

.profile-logo.large {
  width: 72px;
  height: 72px;
  border-radius: 22px;
}

.logo-upload-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px;
  margin-bottom: 18px;
  border: 1px dashed #cbd5e1;
  border-radius: 18px;
  background: #f8fafc;
}

.hidden-file-input {
  display: none;
}

.upload-tip {
  margin: 8px 0 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}
.profile-logo {
  overflow: hidden;
}

.profile-logo img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: inherit;
}

.profile-logo.large img {
  object-fit: contain;
}

.brand-profile-card {
  overflow: hidden;
}


.asset-card {
  margin: 20px 0;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.asset-list {
  display: grid;
  gap: 12px;
}

.asset-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #f8fafc;
}

.asset-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: #ecfdf5;
  color: #047857;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 900;
  flex-shrink: 0;
}

.asset-info {
  min-width: 0;
  flex: 1;
  display: grid;
  gap: 4px;
}

.asset-info strong {
  color: #0f172a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.asset-info span {
  color: #64748b;
  font-size: 12px;
}

.asset-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}


.asset-head {
  align-items: flex-start;
}

.asset-head-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.asset-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  margin: 18px 0;
}

.asset-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.asset-tabs button {
  border: 1px solid #dbe3ea;
  background: #f8fafc;
  color: #334155;
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 800;
  cursor: pointer;
}

.asset-tabs button.active {
  background: #0f766e;
  border-color: #0f766e;
  color: #ffffff;
}

.asset-tabs span {
  margin-left: 6px;
  opacity: 0.8;
}

.select-all {
  display: flex;
  gap: 6px;
  align-items: center;
  color: #475569;
  font-size: 13px;
  white-space: nowrap;
}

.asset-image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(168px, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.asset-image-card {
  position: relative;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #ffffff;
  overflow: hidden;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.05);
}

.asset-image-card.selected,
.asset-row.selected {
  border-color: #0f766e;
  box-shadow: 0 0 0 2px rgba(15, 118, 110, 0.14);
}

.asset-check {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 2;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 8px;
  padding: 4px;
}

.image-preview {
  height: 132px;
  background: #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: center;
}

.image-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-preview button {
  border: 0;
  background: #e0f2fe;
  color: #0369a1;
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 800;
  cursor: pointer;
}

.asset-card-info {
  padding: 12px;
  display: grid;
  gap: 5px;
}

.asset-card-info strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.asset-card-info span {
  color: #64748b;
  font-size: 12px;
}

.asset-table {
  display: grid;
  gap: 10px;
}

.asset-row {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 14px 14px 46px;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #f8fafc;
}

.asset-row .asset-check {
  left: 12px;
  top: 50%;
  transform: translateY(-50%);
}

.asset-pagination {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-top: 18px;
  color: #64748b;
  font-size: 13px;
}

.asset-pagination div {
  display: flex;
  gap: 8px;
}

.danger-btn {
  color: #b91c1c;
  border-color: #fecaca;
  background: #fff5f5;
}


.item-evidence {
  margin-top: 12px;
  border-top: 1px solid #eef2f7;
  padding-top: 12px;
}

.evidence-toggle {
  width: 100%;
  border: 1px solid #dbe3ea;
  background: #f8fafc;
  color: #0f766e;
  border-radius: 12px;
  padding: 9px 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 900;
  cursor: pointer;
}

.evidence-toggle span {
  color: #64748b;
  font-size: 12px;
}

.evidence-panel {
  margin-top: 10px;
  display: grid;
  gap: 10px;
}

.evidence-empty {
  padding: 12px;
  background: #f8fafc;
  border-radius: 12px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

.evidence-row {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  background: #ffffff;
}

.evidence-file-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: #ecfdf5;
  color: #047857;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 900;
}

.evidence-main {
  min-width: 0;
  display: grid;
  gap: 4px;
}

.evidence-main strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #0f172a;
  font-size: 13px;
}

.evidence-main span {
  color: #64748b;
  font-size: 12px;
}

.evidence-main p {
  margin: 2px 0 0;
  color: #475569;
  font-size: 12px;
  line-height: 1.5;
}

.evidence-actions {
  display: flex;
  gap: 6px;
  align-items: center;
}

</style>

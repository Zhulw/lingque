<template>
  <div ref="switcherRef" class="brand-switcher">
    <button
      class="brand-switcher__trigger"
      :class="{ 'is-active': showMenu }"
      type="button"
      :title="'当前品牌：' + (activeBrand?.name || '未设置')"
      @click="toggleMenu"
    >
      <span class="brand-switcher__logo">{{ activeInitial }}</span>
      <span class="brand-switcher__copy">
        <strong>{{ activeBrand?.name || '选择品牌' }}</strong>
        <small>{{ activeBrand ? (activeBrand.isDefault ? '默认品牌' : '多品牌') : '品牌切换' }}</small>
      </span>
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="m7 10 5 5 5-5"></path>
      </svg>
    </button>

    <div v-if="showMenu" class="brand-switcher__panel">
      <div class="brand-switcher__head">
        <div>
          <strong>品牌切换</strong>
          <small>按品牌隔离检测与内容数据</small>
        </div>
        <button class="brand-switcher__manage" type="button" @click="openManage">管理</button>
      </div>

      <div v-if="loading" class="brand-switcher__state">加载中...</div>
      <div v-else-if="brands.length === 0" class="brand-switcher__state">
        暂无品牌，点击「管理」创建
      </div>
      <button
        v-for="brand in brands"
        :key="brand.id"
        class="brand-switcher__item"
        :class="{ 'is-active': activeBrandId === brand.id }"
        type="button"
        @click="selectBrand(brand.id)"
      >
        <span class="brand-switcher__item-logo">{{ brand.name.slice(0, 1).toUpperCase() }}</span>
        <span class="brand-switcher__item-copy">
          <strong>{{ brand.name }}</strong>
          <small>{{ brand.runCount }} 个检测任务</small>
        </span>
        <em v-if="brand.isDefault">默认</em>
        <svg v-if="activeBrandId === brand.id" viewBox="0 0 24 24" aria-hidden="true">
          <path d="m5 13 4 4L19 7"></path>
        </svg>
      </button>
    </div>

    <!-- 品牌管理弹窗 -->
    <el-dialog v-model="manageVisible" title="品牌管理" width="560px" append-to-body>
      <div v-if="editingBrand" class="brand-manage-form">
        <div class="form-item">
          <label>品牌名称 *</label>
          <el-input v-model="form.name" placeholder="例如：灵雀科技" />
        </div>
        <div class="form-item">
          <label>别名（逗号分隔）</label>
          <el-input v-model="form.aliasesText" placeholder="例如：Lingque, 灵雀AI" />
        </div>
        <div class="form-item">
          <label>官网域名</label>
          <el-input v-model="form.domain" placeholder="https://www.example.com" />
        </div>
        <div class="form-item">
          <label>行业</label>
          <el-input v-model="form.industry" placeholder="例如：企业服务 / 跨境电商" />
        </div>
        <div class="form-item">
          <label>描述</label>
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="品牌定位、目标客户等" />
        </div>
        <div class="form-actions">
          <el-button
            v-if="editingBrand.id && brands.length > 1 && !editingBrand.isDefault"
            type="danger"
            plain
            @click="handleDelete"
          >删除品牌</el-button>
          <div class="form-actions__spacer"></div>
          <el-button @click="manageVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="handleSave">{{ editingBrand.id ? '保存修改' : '创建品牌' }}</el-button>
        </div>
      </div>
      <el-empty v-else description="点击右上角关闭管理" :image-size="60" />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getBrandRegistry,
  createBrandRegistry,
  updateBrandRegistry,
  deleteBrandRegistry,
  setDefaultBrandRegistry,
  type BrandRegistryItem
} from '@/api/brand'

const ACTIVE_BRAND_KEY = 'lingque_active_brand_id'

const switcherRef = ref<HTMLElement | null>(null)
const showMenu = ref(false)
const loading = ref(false)
const brands = ref<BrandRegistryItem[]>([])
const activeBrandId = ref<number | null>(null)

const manageVisible = ref(false)
const editingBrand = ref<BrandRegistryItem | null>(null)
const saving = ref(false)
const form = ref({ name: '', aliasesText: '', domain: '', industry: '', description: '' })

const activeBrand = computed(() =>
  brands.value.find((b) => b.id === activeBrandId.value) || brands.value[0] || null
)
const activeInitial = computed(() => activeBrand.value?.name.slice(0, 1).toUpperCase() || '品')

function toggleMenu() {
  showMenu.value = !showMenu.value
  if (showMenu.value) loadBrands()
}

async function loadBrands() {
  loading.value = true
  try {
    brands.value = await getBrandRegistry()
    // 恢复本地记忆，否则取默认品牌
    const remembered = Number(localStorage.getItem(ACTIVE_BRAND_KEY))
    if (brands.value.some((b) => b.id === remembered)) {
      activeBrandId.value = remembered
    } else {
      activeBrandId.value = brands.value.find((b) => b.isDefault)?.id
        ?? brands.value[0]?.id
        ?? null
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '品牌列表加载失败')
    brands.value = []
  } finally {
    loading.value = false
  }
}

function notifyBrandChanged() {
  window.dispatchEvent(new CustomEvent('lingque:brand-changed', { detail: { brandId: activeBrandId.value } }))
}

function selectBrand(id: number) {
  activeBrandId.value = id
  localStorage.setItem(ACTIVE_BRAND_KEY, String(id))
  showMenu.value = false
  notifyBrandChanged()
}

function openManage() {
  manageVisible.value = true
  showMenu.value = false
  editingBrand.value = activeBrand.value ? { ...activeBrand.value } : null
  resetForm(editingBrand.value)
}

function resetForm(brand: BrandRegistryItem | null) {
  form.value = {
    name: brand?.name || '',
    aliasesText: brand?.aliases?.join(', ') || '',
    domain: brand?.domain || '',
    industry: brand?.industry || '',
    description: brand?.description || ''
  }
}

async function handleSave() {
  if (!form.value.name.trim()) {
    ElMessage.warning('请填写品牌名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.value.name.trim(),
      aliases: form.value.aliasesText.split(/[,，]/).map((s) => s.trim()).filter(Boolean),
      domain: form.value.domain.trim() || undefined,
      industry: form.value.industry.trim() || undefined,
      description: form.value.description.trim() || undefined
    }
    if (editingBrand.value?.id) {
      await updateBrandRegistry(editingBrand.value.id, payload)
      ElMessage.success('品牌已更新')
    } else {
      const created = await createBrandRegistry(payload)
      if (brands.value.length === 0) {
        activeBrandId.value = created.id
        localStorage.setItem(ACTIVE_BRAND_KEY, String(created.id))
      }
      ElMessage.success('品牌已创建')
    }
    manageVisible.value = false
    await loadBrands()
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function handleDelete() {
  if (!editingBrand.value?.id) return
  try {
    await ElMessageBox.confirm(
      `确定删除品牌「${editingBrand.value.name}」吗？该品牌下的检测与内容数据将不再展示。`,
      '删除品牌',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return // 用户取消
  }
  try {
    await deleteBrandRegistry(editingBrand.value.id)
    ElMessage.success('品牌已删除')
    manageVisible.value = false
    if (activeBrandId.value === editingBrand.value.id) {
      localStorage.removeItem(ACTIVE_BRAND_KEY)
    }
    await loadBrands()
    notifyBrandChanged()
  } catch (e: any) {
    ElMessage.error(e?.message || '删除失败')
  }
}

function handleDocumentPointerDown(event: PointerEvent) {
  const target = event.target as Node | null
  if (showMenu.value && switcherRef.value && !switcherRef.value.contains(target)) {
    showMenu.value = false
  }
}

onMounted(() => {
  loadBrands()
  document.addEventListener('pointerdown', handleDocumentPointerDown, true)
})

onUnmounted(() => {
  document.removeEventListener('pointerdown', handleDocumentPointerDown, true)
})
</script>

<style scoped>
.brand-switcher { position: relative; }
.brand-switcher__trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 6px 10px 6px 6px;
  border: 1px solid rgba(27, 64, 92, .12);
  border-radius: 12px;
  background: #fff;
  cursor: pointer;
  transition: box-shadow .18s ease, border-color .18s ease;
}
.brand-switcher__trigger:hover, .brand-switcher__trigger.is-active {
  border-color: #14a68d;
  box-shadow: 0 6px 18px rgba(20, 166, 141, .12);
}
.brand-switcher__logo {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: linear-gradient(135deg, #14a68d, #0b806c);
  color: #fff;
  font-size: 13px;
  font-weight: 800;
}
.brand-switcher__copy { text-align: left; line-height: 1.25; }
.brand-switcher__copy strong { display: block; max-width: 110px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; color: #17233c; }
.brand-switcher__copy small { color: #7a899b; font-size: 11px; }
.brand-switcher__trigger > svg { width: 15px; height: 15px; stroke: #7a899b; }

.brand-switcher__panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  z-index: 3000;
  width: 320px;
  padding: 12px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 18px 50px rgba(17, 53, 82, .16);
  border: 1px solid rgba(27, 64, 92, .08);
}
.brand-switcher__head { display: flex; justify-content: space-between; align-items: center; padding: 4px 6px 10px; }
.brand-switcher__head strong { display: block; font-size: 14px; }
.brand-switcher__head small { color: #8492a6; font-size: 11px; }
.brand-switcher__manage { color: #14a68d; font-size: 12px; font-weight: 700; background: none; border: 0; cursor: pointer; }
.brand-switcher__state { padding: 24px 0; text-align: center; color: #8492a6; font-size: 13px; }
.brand-switcher__item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px;
  margin-bottom: 4px;
  border: 0;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  cursor: pointer;
}
.brand-switcher__item:hover { background: #f2f9f8; }
.brand-switcher__item.is-active { background: #e7f7f3; }
.brand-switcher__item-logo {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: #eef0f3;
  color: #52606f;
  font-size: 14px;
  font-weight: 800;
}
.brand-switcher__item.is-active .brand-switcher__item-logo { background: #14a68d; color: #fff; }
.brand-switcher__item-copy { flex: 1; min-width: 0; line-height: 1.3; }
.brand-switcher__item-copy strong { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; }
.brand-switcher__item-copy small { color: #8492a6; font-size: 11px; }
.brand-switcher__item em { padding: 2px 7px; border-radius: 99px; background: #fff3d6; color: #b7791f; font-size: 10px; font-style: normal; }
.brand-switcher__item > svg { width: 17px; height: 17px; stroke: #14a68d; fill: none; }

.brand-manage-form .form-item { margin-bottom: 12px; }
.form-item label { display: block; margin-bottom: 5px; font-size: 12px; color: #718096; }
.form-actions { display: flex; align-items: center; gap: 8px; margin-top: 16px; }
.form-actions__spacer { flex: 1; }
</style>

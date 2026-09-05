<template>
  <div ref="switcherRef" class="lq-brand-switcher">
    <button
      class="lq-brand-trigger"
      :class="{ 'is-active': showMenu }"
      type="button"
      aria-label="切换品牌"
      :aria-expanded="showMenu"
      @click="toggleMenu"
    >
      <span class="lq-brand-trigger__logo" aria-hidden="true">
        {{ activeInitial }}
      </span>
      <strong>{{ activeBrand?.name || '选择品牌' }}</strong>
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="m6 9 6 6 6-6" />
      </svg>
    </button>

    <div v-if="showMenu" class="lq-brand-panel">
      <header class="lq-brand-panel__head">
        <strong>切换品牌</strong>
        <button type="button" @click="openManage">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="3" />
            <path d="M19.4 15a1.7 1.7 0 0 0 .34 1.88l.06.06-2.83 2.83-.06-.06a1.7 1.7 0 0 0-1.88-.34 1.7 1.7 0 0 0-1.03 1.55V21h-4v-.08A1.7 1.7 0 0 0 8.97 19.4a1.7 1.7 0 0 0-1.88.34l-.06.06-2.83-2.83.06-.06A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.52-1.03H3v-4h.08A1.7 1.7 0 0 0 4.6 8.94a1.7 1.7 0 0 0-.34-1.88L4.2 7l2.83-2.83.06.06a1.7 1.7 0 0 0 1.88.34H9A1.7 1.7 0 0 0 10 3.08V3h4v.08a1.7 1.7 0 0 0 1.03 1.52 1.7 1.7 0 0 0 1.88-.34l.06-.06L19.8 7l-.06.06a1.7 1.7 0 0 0-.34 1.88v.03A1.7 1.7 0 0 0 20.92 10H21v4h-.08A1.7 1.7 0 0 0 19.4 15Z" />
          </svg>
          <span>管理</span>
        </button>
      </header>

      <div v-if="loading" class="lq-brand-state">
        正在加载...
      </div>

      <div v-else-if="loadError" class="lq-brand-state is-error">
        <span>{{ loadError }}</span>
        <button type="button" @click="loadBrands">重试</button>
      </div>

      <div v-else-if="brands.length === 0" class="lq-brand-state">
        暂无品牌
      </div>

      <div v-else class="lq-brand-list">
        <button
          v-for="brand in brands"
          :key="brand.id"
          class="lq-brand-item"
          :class="{ 'is-active': brand.id === activeBrandId }"
          type="button"
          @click="selectBrand(brand.id)"
        >
          <span class="lq-brand-item__logo" aria-hidden="true">
            {{ brand.name.slice(0, 1).toUpperCase() }}
          </span>

          <span class="lq-brand-item__copy">
            <strong>{{ brand.name }}</strong>
            <small v-if="brand.domain">{{ brand.domain }}</small>
          </span>

          <em v-if="brand.isDefault">默认</em>

          <svg
            v-if="brand.id === activeBrandId"
            class="lq-brand-item__check"
            viewBox="0 0 24 24"
            aria-hidden="true"
          >
            <path d="M20 6 9 17l-5-5" />
          </svg>
        </button>
      </div>
    </div>

    <ElDialog
      v-model="manageVisible"
      title="品牌管理"
      width="480px"
      append-to-body
      class="brand-manage-dialog"
    >
      <div class="brand-manage-form">
        <div class="form-item">
          <label>品牌名称 *</label>
          <ElInput v-model="form.name" placeholder="例如：灵雀 GEO" />
        </div>

        <div class="form-item">
          <label>官方主域名</label>
          <ElInput v-model="form.domain" placeholder="例如：https://lingque.com" />
        </div>

        <div class="form-item">
          <label>所属行业</label>
          <ElInput v-model="form.industry" placeholder="例如：企业服务" />
        </div>

        <div class="form-item">
          <label>品牌别名（逗号分隔）</label>
          <ElInput v-model="form.aliasesText" placeholder="例如：灵雀科技，灵雀 GEO" />
        </div>

        <div class="form-item">
          <label>品牌定位</label>
          <ElInput
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="填写品牌的核心业务与定位"
          />
        </div>
      </div>

      <template #footer>
        <div class="form-actions">
          <ElButton
            v-if="editingBrand?.id"
            type="danger"
            text
            @click="handleDelete"
          >
            删除品牌
          </ElButton>
          <div class="form-actions__spacer"></div>
          <ElButton @click="manageVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="saving" @click="handleSave">
            保存
          </ElButton>
        </div>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import {
  ElButton,
  ElDialog,
  ElInput,
  ElMessage,
  ElMessageBox
} from 'element-plus'
import {
  createBrandRegistry,
  deleteBrandRegistry,
  getBrandRegistry,
  updateBrandRegistry,
  type BrandRegistryItem
} from '@/api/brand'

const ACTIVE_BRAND_KEY = 'lingque_active_brand_id'

const switcherRef = ref<HTMLElement | null>(null)
const showMenu = ref(false)
const loading = ref(false)
const loadError = ref('')
const brands = ref<BrandRegistryItem[]>([])
const activeBrandId = ref<number | null>(null)

const manageVisible = ref(false)
const editingBrand = ref<BrandRegistryItem | null>(null)
const saving = ref(false)
const form = ref({
  name: '',
  aliasesText: '',
  domain: '',
  industry: '',
  description: ''
})

const activeBrand = computed(() => {
  return brands.value.find((brand) => brand.id === activeBrandId.value)
    || brands.value[0]
    || null
})

const activeInitial = computed(() => {
  return activeBrand.value?.name.slice(0, 1).toUpperCase() || '品'
})

function getErrorMessage(error: unknown, fallback: string) {
  return error instanceof Error && error.message
    ? error.message
    : fallback
}

function toggleMenu() {
  showMenu.value = !showMenu.value
  if (showMenu.value) loadBrands()
}

async function loadBrands() {
  loading.value = true
  loadError.value = ''

  try {
    brands.value = await getBrandRegistry()
    const remembered = Number(localStorage.getItem(ACTIVE_BRAND_KEY))

    if (brands.value.some((brand) => brand.id === remembered)) {
      activeBrandId.value = remembered
    } else {
      activeBrandId.value = brands.value.find((brand) => brand.isDefault)?.id
        ?? brands.value[0]?.id
        ?? null
    }

    if (activeBrandId.value !== null) {
      localStorage.setItem(ACTIVE_BRAND_KEY, String(activeBrandId.value))
    } else {
      localStorage.removeItem(ACTIVE_BRAND_KEY)
    }
  } catch (error: unknown) {
    brands.value = []
    activeBrandId.value = null
    loadError.value = getErrorMessage(error, '品牌加载失败，请重试')
  } finally {
    loading.value = false
  }
}

function notifyBrandChanged() {
  window.dispatchEvent(new CustomEvent('lingque:brand-changed', {
    detail: { brandId: activeBrandId.value }
  }))
}

function selectBrand(id: number) {
  activeBrandId.value = id
  localStorage.setItem(ACTIVE_BRAND_KEY, String(id))
  showMenu.value = false
  notifyBrandChanged()
  ElMessage.success(`已切换至「${activeBrand.value?.name}」`)
}

function openManage() {
  showMenu.value = false
  editingBrand.value = activeBrand.value
    ? { ...activeBrand.value }
    : null
  resetForm(editingBrand.value)
  manageVisible.value = true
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
      aliases: form.value.aliasesText
        .split(/[,，]/)
        .map((value) => value.trim())
        .filter(Boolean),
      domain: form.value.domain.trim() || undefined,
      industry: form.value.industry.trim() || undefined,
      description: form.value.description.trim() || undefined
    }

    if (editingBrand.value?.id) {
      await updateBrandRegistry(editingBrand.value.id, payload)
      ElMessage.success('品牌已更新')
    } else {
      const created = await createBrandRegistry(payload)
      activeBrandId.value = created.id
      localStorage.setItem(ACTIVE_BRAND_KEY, String(created.id))
      ElMessage.success('品牌已创建')
    }

    manageVisible.value = false
    await loadBrands()
    notifyBrandChanged()
  } catch (error: unknown) {
    ElMessage.error(getErrorMessage(error, '保存失败'))
  } finally {
    saving.value = false
  }
}

async function handleDelete() {
  if (!editingBrand.value?.id) return

  try {
    await ElMessageBox.confirm(
      `确定删除品牌「${editingBrand.value.name}」吗？`,
      '删除品牌',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      }
    )
  } catch {
    return
  }

  try {
    await deleteBrandRegistry(editingBrand.value.id)
    if (activeBrandId.value === editingBrand.value.id) {
      localStorage.removeItem(ACTIVE_BRAND_KEY)
    }
    manageVisible.value = false
    await loadBrands()
    notifyBrandChanged()
    ElMessage.success('品牌已删除')
  } catch (error: unknown) {
    ElMessage.error(getErrorMessage(error, '删除失败'))
  }
}

function handleDocumentPointerDown(event: PointerEvent) {
  const target = event.target as Node | null
  if (
    showMenu.value &&
    target &&
    !switcherRef.value?.contains(target)
  ) {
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
.lq-brand-switcher {
  position: relative;
}

.lq-brand-switcher button,
.lq-brand-switcher input,
.lq-brand-switcher textarea {
  font: inherit;
}

.lq-brand-switcher svg {
  display: block;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.lq-brand-trigger {
  box-sizing: border-box;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  max-width: 188px;
  height: 40px;
  padding: 0 9px 0 5px;
  border: 1px solid #dbe3ee;
  border-radius: 9px;
  background: #ffffff;
  color: #536177;
  cursor: pointer;
  transition:
    border-color 150ms ease,
    background-color 150ms ease,
    color 150ms ease;
}

.lq-brand-trigger:hover,
.lq-brand-trigger.is-active {
  border-color: #c7d6ee;
  background: #f5f8fd;
  color: #1d4ed8;
}

.lq-brand-trigger__logo,
.lq-brand-item__logo {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  border-radius: 8px;
  background: #2563eb;
  color: #ffffff;
  font-size: 11px;
  font-weight: 750;
}

.lq-brand-trigger strong {
  min-width: 0;
  overflow: hidden;
  color: #334155;
  font-size: 12.5px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-brand-trigger > svg {
  width: 14px;
  height: 14px;
  flex: 0 0 14px;
  color: #94a3b8;
  transition: transform 150ms ease;
}

.lq-brand-trigger.is-active > svg {
  transform: rotate(180deg);
}

.lq-brand-panel {
  position: absolute;
  z-index: 120;
  top: calc(100% + 9px);
  right: 0;
  box-sizing: border-box;
  width: 320px;
  padding: 8px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 18px 42px rgba(15, 23, 42, 0.13);
}

.lq-brand-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 42px;
  padding: 0 7px 7px 9px;
  border-bottom: 1px solid #f1f5f9;
}

.lq-brand-panel__head > strong {
  color: #172033;
  font-size: 13px;
  font-weight: 700;
}

.lq-brand-panel__head > button {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 7px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: #64748b;
  font-size: 12px;
  cursor: pointer;
}

.lq-brand-panel__head > button:hover {
  background: #f1f5f9;
  color: #1d4ed8;
}

.lq-brand-panel__head svg {
  width: 15px;
  height: 15px;
}

.lq-brand-state {
  padding: 32px 12px;
  color: #94a3b8;
  font-size: 13px;
  text-align: center;
}

.lq-brand-state span {
  display: block;
}

.lq-brand-state button {
  margin-top: 10px;
  padding: 5px 10px;
  border: 1px solid #dbe3ee;
  border-radius: 7px;
  background: #ffffff;
  color: #2563eb;
  cursor: pointer;
}

.lq-brand-state.is-error {
  color: #b45309;
}

.lq-brand-list {
  display: grid;
  max-height: 260px;
  gap: 3px;
  margin-top: 6px;
  overflow-y: auto;
}

.lq-brand-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 48px;
  padding: 7px 8px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: #536177;
  text-align: left;
  cursor: pointer;
}

.lq-brand-item:hover {
  background: #f5f7fa;
}

.lq-brand-item.is-active {
  border-color: #dbe7ff;
  background: #eff5ff;
}

.lq-brand-item__logo {
  background: #e9eff8;
  color: #536177;
}

.lq-brand-item.is-active .lq-brand-item__logo {
  background: #2563eb;
  color: #ffffff;
}

.lq-brand-item__copy {
  min-width: 0;
  flex: 1;
}

.lq-brand-item__copy strong,
.lq-brand-item__copy small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-brand-item__copy strong {
  color: #334155;
  font-size: 13px;
  font-weight: 650;
}

.lq-brand-item__copy small {
  margin-top: 3px;
  color: #94a3b8;
  font-size: 10.5px;
}

.lq-brand-item em {
  padding: 2px 5px;
  border-radius: 5px;
  background: #f1f5f9;
  color: #64748b;
  font-size: 9px;
  font-style: normal;
  font-weight: 650;
}

.lq-brand-item__check {
  width: 16px;
  height: 16px;
  flex: 0 0 16px;
  color: #2563eb;
  stroke-width: 2.2 !important;
}

.brand-manage-form .form-item {
  margin-bottom: 14px;
}

.brand-manage-form .form-item label {
  display: block;
  margin-bottom: 6px;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
}

.form-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.form-actions__spacer {
  flex: 1;
}

@media (max-width: 1100px) {
  .lq-brand-trigger {
    width: 40px;
    padding: 4px;
  }

  .lq-brand-trigger strong,
  .lq-brand-trigger > svg {
    display: none;
  }
}

@media (max-width: 720px) {
  .lq-brand-panel {
    position: fixed;
    top: 70px;
    right: 12px;
    left: 12px;
    width: auto;
  }
}

@media (prefers-reduced-motion: reduce) {
  .lq-brand-trigger,
  .lq-brand-trigger > svg {
    transition: none;
  }
}
</style>

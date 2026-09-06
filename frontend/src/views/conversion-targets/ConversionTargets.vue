<template>
  <div class="targets-page">
    <header class="page-header">
      <div>
        <h1>转化目标</h1>
        <p>统一约束内容中的品牌展示方式和可使用的行动入口。</p>
      </div>
      <button class="button button-primary" type="button" @click="openCreate">
        新增{{ activeType === 'brand' ? '品牌目标' : '行动目标' }}
      </button>
    </header>

    <nav class="type-tabs" aria-label="转化目标类型">
      <button type="button" :class="{ active: activeType === 'brand' }" @click="activeType = 'brand'">
        品牌目标 <span>{{ brandCount }}</span>
      </button>
      <button type="button" :class="{ active: activeType === 'action' }" @click="activeType = 'action'">
        行动目标 <span>{{ actionCount }}</span>
      </button>
    </nav>

    <section class="data-card">
      <div class="scope-note">
        <template v-if="activeType === 'brand'">品牌目标用于规范内容中的企业、品牌和产品名称。</template>
        <template v-else>行动目标用于生成真实可执行的 CTA，不允许模型虚构联系方式。</template>
      </div>

      <div class="toolbar">
        <div class="search-field">
          <span aria-hidden="true">⌕</span>
          <input v-model="filters.keyword" placeholder="搜索目标" @keyup.enter="load" />
        </div>
        <select v-model="filters.status" aria-label="目标状态" @change="load">
          <option value="">全部状态</option>
          <option value="active">启用</option>
          <option value="inactive">停用</option>
        </select>
        <button class="button button-ghost" type="button" :disabled="loading" @click="load">刷新</button>
      </div>

      <div v-if="loading" class="state">加载中…</div>
      <div v-else-if="visibleTargets.length === 0" class="state state-empty">
        <strong>还没有{{ activeType === 'brand' ? '品牌目标' : '行动目标' }}</strong>
        <span>{{ activeType === 'brand' ? '先录入希望内容稳定展示的规范名称。' : '先录入一个真实可用的咨询或访问入口。' }}</span>
        <button class="button button-primary" type="button" @click="openCreate">新增第一个目标</button>
      </div>

      <div v-else class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>目标名称</th>
              <th>{{ activeType === 'brand' ? '规范名称' : '承接信息' }}</th>
              <th>{{ activeType === 'brand' ? '品牌别名' : '行动类型 / 触发表达' }}</th>
              <th>优先级</th>
              <th>状态</th>
              <th>更新时间</th>
              <th class="actions-col">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="target in visibleTargets" :key="target.id">
              <td class="name-cell">
                <strong>{{ target.name }}</strong>
                <small v-if="target.description">{{ target.description }}</small>
              </td>
              <td class="value-cell">{{ target.targetValue }}</td>
              <td>
                <span v-if="activeType === 'action'" class="tag">{{ actionTypeLabel(target.actionType) }}</span>
                <span v-for="alias in target.aliases.slice(0, 3)" :key="alias" class="tag tag-soft">{{ alias }}</span>
                <span v-if="target.aliases.length > 3" class="more">+{{ target.aliases.length - 3 }}</span>
                <span v-if="activeType === 'brand' && target.aliases.length === 0" class="muted">-</span>
              </td>
              <td>P{{ target.priority }}</td>
              <td>
                <button class="status" :class="`status-${target.status}`" type="button" @click="toggleStatus(target)">
                  {{ target.status === 'active' ? '启用' : '停用' }}
                </button>
              </td>
              <td class="muted nowrap">{{ formatDate(target.updatedAt) }}</td>
              <td class="actions-col">
                <button class="link-button" type="button" @click="openEdit(target)">编辑</button>
                <button class="link-button danger" type="button" @click="remove(target)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <ConversionTargetDialog
      v-model="dialogVisible"
      :editing="!!editingTarget"
      :target-type="dialogType"
      :initial-form="dialogForm"
      :reset-key="dialogResetKey"
      :saving="saving"
      :error-message="errorText"
      @submit="save"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createConversionTarget,
  deleteConversionTarget,
  getConversionTargets,
  updateConversionTarget,
  type ConversionActionType,
  type ConversionTarget,
  type ConversionTargetRequest,
  type ConversionTargetType
} from '@/api/conversion-target'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'
import ConversionTargetDialog from './components/ConversionTargetDialog.vue'

const targets = ref<ConversionTarget[]>([])
const activeType = ref<ConversionTargetType>('brand')
const loading = ref(false)
const saving = ref(false)
const filters = reactive<{ keyword: string; status: '' | 'active' | 'inactive' }>({ keyword: '', status: '' })
const dialogVisible = ref(false)
const editingTarget = ref<ConversionTarget | null>(null)
const dialogType = ref<ConversionTargetType>('brand')
const dialogResetKey = ref(0)
const errorText = ref('')
const dialogForm = ref<ConversionTargetRequest>(createEmptyTarget('brand'))

const visibleTargets = computed(() => targets.value.filter((item) => item.targetType === activeType.value))
const brandCount = computed(() => targets.value.filter((item) => item.targetType === 'brand').length)
const actionCount = computed(() => targets.value.filter((item) => item.targetType === 'action').length)

function createEmptyTarget(type: ConversionTargetType): ConversionTargetRequest {
  return {
    targetType: type,
    name: '',
    targetValue: '',
    aliases: [],
    actionType: type === 'action' ? 'consultation' : undefined,
    description: '',
    status: 'active',
    priority: 3
  }
}

async function load() {
  loading.value = true
  try {
    targets.value = await getConversionTargets({
      keyword: filters.keyword || undefined,
      status: filters.status
    })
  } catch (error) {
    targets.value = []
    notifyError(error, '转化目标加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingTarget.value = null
  dialogType.value = activeType.value
  dialogForm.value = createEmptyTarget(activeType.value)
  errorText.value = ''
  dialogResetKey.value += 1
  dialogVisible.value = true
}

function openEdit(target: ConversionTarget) {
  editingTarget.value = target
  dialogType.value = target.targetType
  dialogForm.value = {
    targetType: target.targetType,
    name: target.name,
    targetValue: target.targetValue,
    aliases: [...target.aliases],
    actionType: target.actionType,
    description: target.description || '',
    status: target.status,
    priority: target.priority
  }
  errorText.value = ''
  dialogResetKey.value += 1
  dialogVisible.value = true
}

async function save(payload: ConversionTargetRequest) {
  if (!payload.name) {
    errorText.value = '请输入目标名称'
    return
  }
  if (!payload.targetValue) {
    errorText.value = payload.targetType === 'brand' ? '请输入品牌规范名称' : '请输入行动承接信息'
    return
  }
  saving.value = true
  errorText.value = ''
  try {
    if (editingTarget.value) {
      await updateConversionTarget(editingTarget.value.id, payload)
    } else {
      await createConversionTarget(payload)
    }
    dialogVisible.value = false
    notifySuccess(editingTarget.value ? '转化目标已更新' : '转化目标已创建')
    await load()
  } catch (error) {
    errorText.value = error instanceof Error ? error.message : '转化目标保存失败'
  } finally {
    saving.value = false
  }
}

async function toggleStatus(target: ConversionTarget) {
  try {
    await updateConversionTarget(target.id, {
      targetType: target.targetType,
      name: target.name,
      targetValue: target.targetValue,
      aliases: [...target.aliases],
      actionType: target.actionType,
      description: target.description,
      status: target.status === 'active' ? 'inactive' : 'active',
      priority: target.priority
    })
    await load()
  } catch (error) {
    notifyError(error, '状态更新失败')
  }
}

async function remove(target: ConversionTarget) {
  const confirmed = await confirmAction(`确定要删除转化目标「${target.name}」吗？`, {
    title: '删除转化目标',
    confirmButtonText: '删除',
    tone: 'error'
  })
  if (!confirmed) return
  try {
    await deleteConversionTarget(target.id)
    await load()
    notifySuccess('转化目标已删除')
  } catch (error) {
    notifyError(error, '删除转化目标失败')
  }
}

function actionTypeLabel(value?: ConversionActionType) {
  return {
    consultation: '咨询',
    lead_form: '留资表单',
    phone: '电话',
    wechat: '微信',
    website: '访问网站',
    download: '资料下载',
    purchase: '购买',
    other: '其他'
  }[value || 'other']
}

function formatDate(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value.slice(0, 16) : date.toLocaleString('zh-CN', { hour12: false })
}

onMounted(load)
</script>

<style scoped>
.targets-page { max-width: 1480px; margin: 0 auto; padding: 4px 0 36px; color: #172033; }
.page-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 24px; margin-bottom: 22px; }
h1 { margin: 0 0 7px; font-size: 26px; letter-spacing: -.025em; }
.page-header p { margin: 0; color: #6b778a; font-size: 13px; }
.button { min-height: 38px; border: 0; border-radius: 9px; padding: 9px 14px; background: #fff; color: #475569; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; }
.button:disabled { cursor: not-allowed; opacity: .55; }
.button-primary { background: #2563eb; color: #fff; box-shadow: 0 6px 16px rgba(37,99,235,.16); }
.button-primary:hover:not(:disabled) { background: #1d4ed8; }
.button-ghost { border: 1px solid #dbe2ec; }
.type-tabs { display: flex; gap: 24px; border-bottom: 1px solid #dfe5ee; }
.type-tabs button { position: relative; border: 0; padding: 0 2px 12px; background: transparent; color: #7b8798; font: inherit; font-size: 14px; font-weight: 700; cursor: pointer; }
.type-tabs button::after { content: ''; position: absolute; right: 0; bottom: -1px; left: 0; height: 2px; border-radius: 2px; background: transparent; }
.type-tabs button.active { color: #172033; }
.type-tabs button.active::after { background: #2563eb; }
.type-tabs span { margin-left: 5px; color: #94a3b8; font-size: 12px; }
.data-card { margin-top: 14px; overflow: hidden; border: 1px solid #e0e6ef; border-radius: 14px; background: #fff; box-shadow: 0 8px 24px rgba(15,23,42,.035); }
.scope-note { padding: 11px 18px; border-bottom: 1px solid #e8eef5; background: #f7faff; color: #526176; font-size: 12px; }
.toolbar { display: flex; gap: 10px; padding: 15px 18px; border-bottom: 1px solid #edf0f4; }
.search-field { position: relative; width: min(360px, 48vw); }
.search-field span { position: absolute; top: 9px; left: 11px; color: #94a3b8; font-size: 18px; }
.search-field input { padding-left: 34px; }
input, select { box-sizing: border-box; min-height: 38px; border: 1px solid #d8dee8; border-radius: 8px; padding: 9px 11px; background: #fff; color: #172033; font: inherit; font-size: 13px; outline: none; }
input:focus, select:focus { border-color: #60a5fa; box-shadow: 0 0 0 3px rgba(96,165,250,.12); }
select { min-width: 132px; }
.table-wrap { overflow-x: auto; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 15px 18px; border-bottom: 1px solid #edf0f4; text-align: left; font-size: 13px; vertical-align: middle; }
th { background: #f8fafc; color: #64748b; font-size: 12px; font-weight: 700; white-space: nowrap; }
tbody tr:last-child td { border-bottom: 0; }
tbody tr:hover { background: #fbfdff; }
.name-cell strong { display: block; }
.name-cell small { display: block; max-width: 280px; margin-top: 5px; overflow: hidden; color: #94a3b8; text-overflow: ellipsis; white-space: nowrap; }
.value-cell { max-width: 330px; overflow-wrap: anywhere; }
.tag { display: inline-flex; margin: 2px 5px 2px 0; border-radius: 6px; padding: 3px 7px; background: #eff6ff; color: #1d4ed8; font-size: 11px; }
.tag-soft { background: #f1f5f9; color: #64748b; }
.more { color: #94a3b8; font-size: 11px; }
.status { border: 0; border-radius: 999px; padding: 4px 9px; background: #f1f5f9; color: #64748b; font: inherit; font-size: 11px; font-weight: 700; cursor: pointer; }
.status-active { background: #ecfdf5; color: #047857; }
.muted { color: #94a3b8; }
.nowrap { white-space: nowrap; }
.actions-col { text-align: right; white-space: nowrap; }
.link-button { border: 0; padding: 4px 6px; background: transparent; color: #2563eb; font: inherit; font-size: 12px; font-weight: 700; cursor: pointer; }
.link-button.danger { color: #dc2626; }
.state { display: flex; min-height: 230px; align-items: center; justify-content: center; color: #94a3b8; font-size: 13px; }
.state-empty { flex-direction: column; gap: 9px; }
.state-empty strong { color: #334155; font-size: 16px; }
.state-empty span { margin-bottom: 5px; }
@media (max-width: 760px) { .page-header { flex-direction: column; } .toolbar { flex-wrap: wrap; } .search-field { width: 100%; } }
</style>

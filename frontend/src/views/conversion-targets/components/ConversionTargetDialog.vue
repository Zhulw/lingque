<template>
  <div v-if="modelValue" class="dialog-mask" @click.self="close">
    <form class="dialog" @submit.prevent="submit">
      <header>
        <div>
          <h2>{{ editing ? '编辑' : '新增' }}{{ targetType === 'brand' ? '品牌目标' : '行动目标' }}</h2>
        </div>
        <button class="close-button" type="button" aria-label="关闭" @click="close">×</button>
      </header>

      <div class="dialog-body">
        <label>
          <span>目标名称 <em>*</em></span>
          <input v-model="form.name" maxlength="120" :placeholder="targetType === 'brand' ? '例如：品牌主名称' : '例如：预约产品演示'" />
        </label>

        <label v-if="targetType === 'action'">
          <span>行动类型 <em>*</em></span>
          <select v-model="form.actionType">
            <option v-for="option in actionTypeOptions" :key="option.value" :value="option.value">{{ option.label }}</option>
          </select>
        </label>

        <label :class="{ wide: targetType === 'brand' }">
          <span>{{ targetType === 'brand' ? '品牌规范名称' : '行动承接信息' }} <em>*</em></span>
          <input
            v-model="form.targetValue"
            maxlength="500"
            :placeholder="targetType === 'brand' ? '内容中应使用的正式品牌或公司名称' : '链接、电话、微信号或具体行动说明'"
          />
        </label>

        <label class="wide">
          <span>{{ targetType === 'brand' ? '品牌别名' : '触发表达' }}</span>
          <textarea
            v-model="aliasesText"
            rows="4"
            :placeholder="targetType === 'brand' ? '每行一个，例如：灵雀\n灵雀 GEO' : '每行一个，例如：立即咨询\n预约演示'"
          />
        </label>

        <label>
          <span>优先级</span>
          <select v-model.number="form.priority">
            <option :value="1">P1 · 最高</option>
            <option :value="2">P2 · 较高</option>
            <option :value="3">P3 · 普通</option>
            <option :value="4">P4 · 较低</option>
            <option :value="5">P5 · 最低</option>
          </select>
        </label>

        <label>
          <span>状态</span>
          <select v-model="form.status">
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
        </label>

        <label class="wide">
          <span>说明</span>
          <textarea v-model="form.description" rows="3" maxlength="500" placeholder="可选：补充使用边界或业务说明" />
        </label>

        <div v-if="errorMessage" class="error-message wide">{{ errorMessage }}</div>
      </div>

      <footer>
        <button class="button button-ghost" type="button" @click="close">取消</button>
        <button class="button button-primary" type="submit" :disabled="saving">{{ saving ? '保存中…' : '保存' }}</button>
      </footer>
    </form>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type {
  ConversionActionType,
  ConversionTargetRequest,
  ConversionTargetType
} from '@/api/conversion-target'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  targetType: ConversionTargetType
  initialForm: ConversionTargetRequest
  resetKey: number
  saving: boolean
  errorMessage: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', value: ConversionTargetRequest): void
}>()

const actionTypeOptions: Array<{ value: ConversionActionType; label: string }> = [
  { value: 'consultation', label: '咨询' },
  { value: 'lead_form', label: '留资表单' },
  { value: 'phone', label: '电话' },
  { value: 'wechat', label: '微信' },
  { value: 'website', label: '访问网站' },
  { value: 'download', label: '资料下载' },
  { value: 'purchase', label: '购买' },
  { value: 'other', label: '其他' }
]

const form = reactive<ConversionTargetRequest>({ ...props.initialForm })
const aliasesText = ref('')

watch(
  () => props.resetKey,
  () => {
    Object.assign(form, props.initialForm, { aliases: [...(props.initialForm.aliases || [])] })
    aliasesText.value = (props.initialForm.aliases || []).join('\n')
  },
  { immediate: true }
)

function submit() {
  const aliases = aliasesText.value
    .split(/[,，\n]/)
    .map((item) => item.trim())
    .filter(Boolean)
  emit('submit', {
    ...form,
    targetType: props.targetType,
    name: form.name.trim(),
    targetValue: form.targetValue.trim(),
    aliases: Array.from(new Set(aliases)),
    actionType: props.targetType === 'action' ? form.actionType || 'consultation' : undefined,
    description: form.description?.trim() || ''
  })
}

function close() {
  emit('update:modelValue', false)
}
</script>

<style scoped>
.dialog-mask { position: fixed; inset: 0; z-index: 140; display: grid; place-items: center; padding: 24px; background: rgba(15,23,42,.38); backdrop-filter: blur(3px); }
.dialog { width: min(680px, 100%); overflow: hidden; border-radius: 14px; background: #fff; box-shadow: 0 24px 70px rgba(15,23,42,.2); }
header, footer { display: flex; align-items: center; justify-content: space-between; padding: 18px 22px; border-bottom: 1px solid #e7ebf1; }
h2 { margin: 0; color: #172033; font-size: 20px; }
.close-button { border: 0; background: transparent; color: #64748b; font-size: 26px; cursor: pointer; }
.dialog-body { display: grid; grid-template-columns: 1fr 1fr; gap: 15px; padding: 20px 22px; }
.wide { grid-column: 1 / -1; }
label > span { display: block; margin-bottom: 7px; color: #475569; font-size: 12px; font-weight: 700; }
label em { color: #dc2626; font-style: normal; }
input, select, textarea { width: 100%; box-sizing: border-box; border: 1px solid #d8dee8; border-radius: 8px; padding: 10px 11px; background: #fff; color: #172033; font: inherit; font-size: 13px; outline: none; }
input:focus, select:focus, textarea:focus { border-color: #60a5fa; box-shadow: 0 0 0 3px rgba(96,165,250,.12); }
textarea { resize: vertical; line-height: 1.55; }
.error-message { padding: 10px 12px; border-radius: 8px; background: #fef2f2; color: #b91c1c; font-size: 12px; }
footer { justify-content: flex-end; gap: 9px; border-top: 1px solid #e7ebf1; border-bottom: 0; }
.button { min-height: 38px; border: 0; border-radius: 8px; padding: 9px 15px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; }
.button:disabled { cursor: not-allowed; opacity: .55; }
.button-ghost { border: 1px solid #dbe2ec; background: #fff; color: #475569; }
.button-primary { background: #2563eb; color: #fff; }
@media (max-width: 620px) { .dialog-body { grid-template-columns: 1fr; } .wide { grid-column: auto; } }
</style>

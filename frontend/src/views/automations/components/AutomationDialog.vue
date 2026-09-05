<template>
  <div v-if="modelValue" class="dialog-overlay" @click.self="closeDialog">
    <div class="dialog">
      <h3>{{ editing ? '编辑自动化' : '创建自动化' }}</h3>
      <div class="dialog-field">
        <label>任务名称 *</label>
        <input v-model="localForm.name" placeholder="请输入任务名称" />
      </div>
      <div class="dialog-field">
        <label>描述</label>
        <input v-model="localForm.description" placeholder="任务描述" />
      </div>
      <div class="dialog-field">
        <label>触发器类型 *</label>
        <select v-model="localForm.triggerType" class="filter-select" style="width:100%">
          <option value="SCHEDULE">定时触发</option>
          <option value="EVENT">事件触发</option>
          <option value="MANUAL">手动触发</option>
        </select>
      </div>
      <div class="dialog-field">
        <label>触发器配置</label>
        <input v-model="localForm.triggerConfig" placeholder='如：{"cron":"0 9 * * *"}' />
      </div>
      <div class="dialog-field">
        <label>动作类型 *</label>
        <select v-model="localForm.actionType" class="filter-select" style="width:100%">
          <option value="PUBLISH">发布文章（媒体分发）</option>
          <option value="PUBLISH_SITE">发布到站内（品牌知识站）</option>
          <option value="SYNC_MEDIA">同步媒体资源</option>
          <option value="MONITOR">执行监测</option>
          <option value="REPORT">生成报告</option>
        </select>
      </div>
      <div class="dialog-field">
        <label>动作配置</label>
        <input v-model="localForm.actionConfig" placeholder='如：{"articleId":123}' />
      </div>
      <div class="dialog-actions">
        <button class="btn btn-soft" @click="closeDialog">取消</button>
        <button class="btn btn-primary" @click="submitForm" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import type { AutomationCreateRequest } from '@/api/automation'
import { createDefaultAutomationForm } from '../utils'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  saving: boolean
  form: AutomationCreateRequest
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: AutomationCreateRequest): void
}>()

const localForm = reactive<AutomationCreateRequest>(createDefaultAutomationForm())

watch(
  () => props.form,
  (value) => {
    Object.assign(localForm, createDefaultAutomationForm(), value)
  },
  { immediate: true, deep: true }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function submitForm() {
  emit('submit', { ...localForm })
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 480px; max-width: 90vw; max-height: 85vh; overflow-y: auto; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #2a1a12; }
.dialog-field input, .dialog-field select { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field select:focus { border-color: #be123c; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>

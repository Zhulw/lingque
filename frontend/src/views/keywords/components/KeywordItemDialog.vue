<template>
  <div v-if="modelValue" class="dialog-mask" @click.self="closeDialog">
    <section class="dialog">
      <div class="dialog-head">
        <div>
          <div class="eyebrow">{{ editing ? 'EDIT QUESTION' : 'NEW QUESTION' }}</div>
          <h2>{{ editing ? '编辑问题 / 关键词' : '新增问题 / 关键词' }}</h2>
        </div>
        <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
      </div>

      <div class="form-grid">
        <label>
          <span>资产类型</span>
          <select v-model="form.itemType">
            <option value="keyword">关键词</option>
            <option value="question">用户问题</option>
          </select>
        </label>

        <label>
          <span>词类</span>
          <select v-model="form.keywordType">
            <option v-for="option in keywordTypeOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <label v-if="form.itemType === 'question'">
          <span>问题类型</span>
          <select v-model="form.questionType">
            <option value="faq">常见问题</option>
            <option value="brand_awareness">品牌认知</option>
            <option value="recommendation">行业推荐</option>
            <option value="solution">需求解决</option>
            <option value="pain_point">痛点问题</option>
            <option value="comparison">对比问题</option>
            <option value="decision">采购决策</option>
          </select>
        </label>
      </div>

      <label class="full-field">
        <span>关键词 / 用户问题</span>
        <textarea
          v-model="form.text"
          rows="3"
          placeholder="例如：企业如何提升 AI 搜索结果中的品牌可见度？"
        />
      </label>

      <div class="form-grid">
        <label>
          <span>用户意图</span>
          <input v-model="form.intent" placeholder="例如：解决方案咨询 / 竞品对比 / 价格评估" />
        </label>

        <label>
          <span>主题簇</span>
          <input v-model="form.clusterName" placeholder="例如：AI可见度提升" />
        </label>

        <label>
          <span>应用场景</span>
          <input v-model="form.scenario" placeholder="例如：GEO内容创作 / 可见度诊断" />
        </label>

        <label>
          <span>优先级</span>
          <select v-model.number="form.priority">
            <option :value="1">P1 最高</option>
            <option :value="2">P2 较高</option>
            <option :value="3">P3 常规</option>
            <option :value="4">P4 观察</option>
            <option :value="5">P5 暂缓</option>
          </select>
        </label>

        <label>
          <span>搜索量</span>
          <input v-model.number="form.searchVolume" type="number" min="0" />
        </label>

        <label>
          <span>竞争度</span>
          <input v-model.number="form.competition" type="number" step="0.01" min="0" max="1" />
        </label>

        <label>
          <span>趋势</span>
          <input v-model.number="form.trend" type="number" step="0.1" />
        </label>

        <label>
          <span>状态</span>
          <select v-model="form.status">
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
        </label>
      </div>

      <div class="usage-options">
        <span>使用范围</span>
        <label><input v-model="form.useForGeneration" type="checkbox" /> 内容生成</label>
        <label><input v-model="form.useForDiagnosis" type="checkbox" /> 可见度监测</label>
        <label><input v-model="form.useForRecheck" type="checkbox" /> 效果回测</label>
        <label v-if="form.itemType === 'question'"><input v-model="form.expectBrandMention" type="checkbox" /> 期望答案提及品牌</label>
      </div>

      <label class="full-field">
        <span>备注</span>
        <input v-model="form.remark" maxlength="500" placeholder="可选，记录来源或维护说明" />
      </label>

      <div class="dialog-actions">
        <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
        <button class="primary-btn" type="button" :disabled="saving" @click="$emit('submit', { ...form })">
          {{ saving ? '保存中...' : '保存' }}
        </button>
        <span v-if="errorMessage" class="error-text">{{ errorMessage }}</span>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import type { KeywordQuestionItemRequest } from '@/api/keyword'
import { defaultKeywordForm, keywordTypeOptions } from '../utils'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  initialForm: KeywordQuestionItemRequest
  resetKey: number
  saving: boolean
  errorMessage: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: KeywordQuestionItemRequest): void
}>()

const form = reactive<KeywordQuestionItemRequest>({ ...defaultKeywordForm })

watch(
  () => props.resetKey,
  () => {
    Object.assign(form, props.initialForm)
  },
  { immediate: true }
)

function closeDialog() {
  emit('update:modelValue', false)
}
</script>

<style scoped>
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
  width: min(760px, 88vw);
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

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 800;
}

h2 {
  margin: 0;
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
  color: #2a1a12;
}

textarea {
  resize: vertical;
  line-height: 1.75;
}

.dialog-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}

.usage-options {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
  padding: 12px 14px;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  background: #f8fafc;
  color: #475569;
  font-size: 13px;
}

.usage-options > span {
  margin: 0 4px 0 0;
  color: #334155;
  font-weight: 800;
}

.usage-options label {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  cursor: pointer;
}

.usage-options input {
  width: auto;
}

.primary-btn,
.secondary-btn,
.ghost-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #2a1a12;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #fde9ec;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #3b342b;
}

.error-text {
  color: #dc2626;
  font-weight: 800;
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>

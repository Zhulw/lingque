<template>
  <div v-if="modelValue" class="drawer-mask" @click.self="close">
    <aside class="drawer" aria-label="关键词组编辑">
      <header class="drawer-head">
        <div>
          <span class="eyebrow">组合词配置</span>
          <h2>{{ editing ? '编辑关键词组' : '新建关键词组' }}</h2>
          <p>五类词只保存为组合规则，预览结果不会直接写入正式词条库。</p>
        </div>
        <button class="icon-btn" type="button" aria-label="关闭" @click="close">×</button>
      </header>

      <form class="editor-body" @submit.prevent="submit">
        <section class="form-section">
          <div class="section-title">基本信息</div>
          <div class="field-grid">
            <label>
              <span>词组名称 <em>*</em></span>
              <input v-model="form.name" maxlength="120" placeholder="例如：华东物流业务词组" />
            </label>
            <label>
              <span>状态</span>
              <select v-model="form.status">
                <option value="draft">草稿</option>
                <option value="active">启用</option>
                <option value="inactive">停用</option>
              </select>
            </label>
            <label>
              <span>业务类型</span>
              <input v-model="form.businessType" maxlength="80" placeholder="例如：跨境物流" />
            </label>
            <label>
              <span>核心业务</span>
              <input v-model="form.coreBusiness" maxlength="160" placeholder="例如：中俄铁路运输" />
            </label>
          </div>
          <label class="field-full">
            <span>备注</span>
            <textarea v-model="form.description" rows="2" maxlength="500" placeholder="说明这组词服务的业务范围和使用场景" />
          </label>
        </section>

        <section class="form-section">
          <div class="section-title-row">
            <div>
              <div class="section-title">五类组合词</div>
              <p class="section-hint">每行一个词，也可以用逗号分隔；核心词至少填写一项。</p>
            </div>
            <span class="term-total">{{ termTotal }} 项</span>
          </div>

          <div class="term-grid">
            <label v-for="option in groupTermOptions" :key="option.key" class="term-field">
              <span>{{ option.label }} <small>{{ option.hint }}</small></span>
              <textarea
                :value="termsToText(form.terms[option.key])"
                rows="5"
                :placeholder="termPlaceholder(option.key)"
                @input="updateTerms(option.key, ($event.target as HTMLTextAreaElement).value)"
              />
              <i>{{ form.terms[option.key].length }} 项</i>
            </label>
          </div>
        </section>

        <section class="form-section">
          <div class="section-title-row">
            <div>
              <div class="section-title">组合规则</div>
              <p class="section-hint">只选择确实要生成的组合，避免无意义的词量膨胀。</p>
            </div>
            <span class="rule-total">{{ form.combinationRules.length }} 条规则</span>
          </div>
          <div class="rule-list">
            <label
              v-for="rule in combinationRuleOptions"
              :key="rule.value"
              class="rule-row"
              :class="{ checked: form.combinationRules.includes(rule.value) }"
            >
              <input
                type="checkbox"
                :checked="form.combinationRules.includes(rule.value)"
                @change="toggleRule(rule.value)"
              />
              <span class="rule-code">{{ rule.value }}</span>
              <span class="rule-label">{{ rule.label }}</span>
              <small>{{ rule.kind }}</small>
            </label>
          </div>
        </section>

        <section class="preview-section">
          <div class="section-title-row">
            <div>
              <div class="section-title">组合预览</div>
              <p class="section-hint">先预览，再保存；正式词条库不会被自动写入。</p>
            </div>
            <button class="button button-secondary" type="button" :disabled="previewing" @click="requestPreview">
              {{ previewing ? '计算中…' : '刷新预览' }}
            </button>
          </div>
          <div v-if="preview" class="preview-result">
            <div class="preview-counts">
              <span><b>{{ preview.keywordCount }}</b> 个关键词</span>
              <span><b>{{ preview.questionCount }}</b> 个问题</span>
              <span v-if="preview.truncated" class="muted">仅展示前 60 条</span>
            </div>
            <div class="preview-columns">
              <div>
                <strong>关键词</strong>
                <p>{{ preview.keywords.length ? preview.keywords.join(' · ') : '暂无可生成组合' }}</p>
              </div>
              <div>
                <strong>问答词</strong>
                <p>{{ preview.questions.length ? preview.questions.join(' · ') : '暂无可生成问题' }}</p>
              </div>
            </div>
          </div>
          <div v-else class="preview-empty">填写词类并点击“刷新预览”查看组合结果。</div>
        </section>

        <div v-if="errorMessage" class="error-message">{{ errorMessage }}</div>

        <footer class="drawer-foot">
          <button class="button button-ghost" type="button" @click="close">取消</button>
          <button class="button button-primary" type="submit" :disabled="saving">
            {{ saving ? '保存中…' : '保存关键词组' }}
          </button>
        </footer>
      </form>
    </aside>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import type { KeywordGroupPreview, KeywordGroupRequest, KeywordTermType } from '@/api/keyword'
import {
  cloneTerms,
  combinationRuleOptions,
  createKeywordGroupForm,
  groupTermOptions,
  parseTermLines,
  termsToText
} from '../utils'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  initialForm: KeywordGroupRequest
  resetKey: number
  saving: boolean
  previewing: boolean
  errorMessage: string
  preview: KeywordGroupPreview | null
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: KeywordGroupRequest): void
  (event: 'preview', payload: KeywordGroupRequest): void
}>()

const form = reactive<KeywordGroupRequest>(createKeywordGroupForm())

watch(
  () => props.resetKey,
  () => {
    const next = props.initialForm || createKeywordGroupForm()
    Object.assign(form, next, { terms: cloneTerms(next.terms) })
  },
  { immediate: true }
)

const termTotal = computed(() => Object.values(form.terms).reduce((sum, values) => sum + values.length, 0))

function updateTerms(key: KeywordTermType, value: string) {
  form.terms[key] = parseTermLines(value)
}

function toggleRule(rule: string) {
  form.combinationRules = form.combinationRules.includes(rule)
    ? form.combinationRules.filter((item) => item !== rule)
    : [...form.combinationRules, rule]
}

function termPlaceholder(key: KeywordTermType) {
  const examples: Record<KeywordTermType, string> = {
    region: '杭州\n宁波\n华东',
    modifier: '专业\n靠谱\n定制',
    core: '铁路运输\n国际物流',
    industry: '跨境物流\n供应链',
    question: '哪家可以承接？\n怎么选择？'
  }
  return examples[key]
}

function submit() {
  emit('submit', {
    ...form,
    name: form.name.trim(),
    businessType: form.businessType?.trim() || '',
    coreBusiness: form.coreBusiness?.trim() || '',
    description: form.description?.trim() || '',
    terms: cloneTerms(form.terms),
    combinationRules: [...form.combinationRules]
  })
}

function requestPreview() {
  emit('preview', {
    ...form,
    terms: cloneTerms(form.terms),
    combinationRules: [...form.combinationRules]
  })
}

function close() {
  emit('update:modelValue', false)
}
</script>

<style scoped>
.drawer-mask {
  position: fixed;
  inset: 0;
  z-index: 120;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.35);
  backdrop-filter: blur(3px);
}

.drawer {
  width: min(820px, 94vw);
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
  box-shadow: -20px 0 48px rgba(15, 23, 42, .18);
}

.drawer-head,
.drawer-foot {
  flex-shrink: 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 22px 26px;
  border-bottom: 1px solid #e5e7eb;
}

.drawer-head h2 { margin: 5px 0 4px; color: #172033; font-size: 22px; }
.drawer-head p { margin: 0; color: #64748b; font-size: 13px; line-height: 1.5; }
.eyebrow { color: #4f46e5; font-size: 11px; font-weight: 800; letter-spacing: .12em; }
.icon-btn { border: 0; background: transparent; color: #64748b; font-size: 28px; line-height: 1; cursor: pointer; }
.icon-btn:hover { color: #172033; }

.editor-body { flex: 1; overflow: auto; padding: 22px 26px 30px; }
.form-section,
.preview-section { padding-bottom: 22px; margin-bottom: 22px; border-bottom: 1px solid #edf0f4; }
.section-title { color: #172033; font-size: 15px; font-weight: 800; }
.section-title-row { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; margin-bottom: 14px; }
.section-hint { margin: 5px 0 0; color: #8a96a8; font-size: 12px; line-height: 1.5; }
.term-total, .rule-total { color: #4f46e5; font-size: 12px; font-weight: 800; }

.field-grid { display: grid; grid-template-columns: 1fr 160px; gap: 14px; }
.field-full { display: block; margin-top: 14px; }
label > span { display: block; margin-bottom: 7px; color: #334155; font-size: 13px; font-weight: 700; }
label em { color: #dc2626; font-style: normal; }
label small { margin-left: 6px; color: #94a3b8; font-weight: 400; }
input, select, textarea { width: 100%; box-sizing: border-box; border: 1px solid #d8dee8; border-radius: 9px; padding: 10px 11px; background: #fff; color: #172033; font: inherit; font-size: 13px; outline: none; transition: border-color .15s, box-shadow .15s; }
input:focus, select:focus, textarea:focus { border-color: #6366f1; box-shadow: 0 0 0 3px rgba(99,102,241,.12); }
textarea { resize: vertical; line-height: 1.55; }

.term-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.term-field { position: relative; }
.term-field i { position: absolute; right: 10px; bottom: 9px; color: #94a3b8; font-size: 11px; font-style: normal; }
.rule-list { display: grid; gap: 8px; }
.rule-row { display: grid; grid-template-columns: 18px 42px 1fr auto; align-items: center; gap: 9px; padding: 10px 12px; border: 1px solid #e2e8f0; border-radius: 9px; color: #475569; cursor: pointer; }
.rule-row.checked { border-color: #a5b4fc; background: #eef2ff; color: #312e81; }
.rule-row input { width: auto; }
.rule-code { color: #4f46e5; font-weight: 800; font-variant-numeric: tabular-nums; }
.rule-label { font-size: 13px; }
.rule-row small { color: #64748b; font-size: 11px; }

.button { border: 0; border-radius: 8px; padding: 10px 15px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; }
.button:disabled { cursor: not-allowed; opacity: .55; }
.button-primary { background: #4f46e5; color: #fff; }
.button-primary:hover:not(:disabled) { background: #4338ca; }
.button-secondary { border: 1px solid #c7d2fe; background: #fff; color: #4f46e5; }
.button-ghost { background: #f1f5f9; color: #475569; }

.preview-section { padding: 14px; border: 1px solid #dbe4f0; border-radius: 10px; background: #f8fafc; }
.preview-result { padding-top: 2px; }
.preview-counts { display: flex; flex-wrap: wrap; gap: 14px; color: #64748b; font-size: 12px; }
.preview-counts b { color: #172033; font-size: 17px; }
.preview-counts .muted { color: #94a3b8; }
.preview-columns { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-top: 12px; }
.preview-columns > div { padding: 11px; border-radius: 8px; background: #fff; border: 1px solid #e5e7eb; }
.preview-columns strong { color: #334155; font-size: 12px; }
.preview-columns p { min-height: 40px; margin: 6px 0 0; color: #64748b; font-size: 12px; line-height: 1.6; }
.preview-empty { padding: 15px 0 4px; color: #94a3b8; font-size: 12px; }
.error-message { margin: -6px 0 16px; padding: 10px 12px; border-radius: 8px; background: #fef2f2; color: #b91c1c; font-size: 13px; }
.drawer-foot { justify-content: flex-end; align-items: center; border-top: 1px solid #e5e7eb; border-bottom: 0; }

@media (max-width: 680px) {
  .drawer-head, .drawer-foot, .editor-body { padding-left: 18px; padding-right: 18px; }
  .field-grid, .term-grid, .preview-columns { grid-template-columns: 1fr; }
}
</style>

<template>
  <div class="group-detail-page">
    <header class="page-header">
      <div class="title-row">
        <button class="back-button" type="button" aria-label="返回关键词列表" @click="goBack">←</button>
        <div>
          <h1>{{ isNew ? '新建关键词组' : '编辑关键词组' }}</h1>
          <p>五类组合词只保存配置，不会自动写入正式词条库。</p>
        </div>
      </div>
      <div class="page-actions">
        <button class="button button-ghost" type="button" :disabled="previewing || loading" @click="runPreview">
          {{ previewing ? '计算中…' : '预览组合' }}
        </button>
        <button class="button button-primary" type="button" :disabled="saving || loading" @click="save">
          {{ saving ? '保存中…' : '保存关键词组' }}
        </button>
      </div>
    </header>

    <div v-if="loading" class="page-state">正在加载关键词组…</div>

    <template v-else>
      <section class="basic-card">
        <label class="field-name">
          <span>词组名称 <em>*</em></span>
          <input v-model="form.name" maxlength="120" placeholder="例如：华东跨境物流" />
        </label>
        <label>
          <span>业务类型</span>
          <input v-model="form.businessType" maxlength="80" placeholder="例如：跨境物流" />
        </label>
        <label>
          <span>核心业务</span>
          <input v-model="form.coreBusiness" maxlength="160" placeholder="例如：中俄铁路运输" />
        </label>
        <label class="field-status">
          <span>状态</span>
          <select v-model="form.status">
            <option value="draft">草稿</option>
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
        </label>
        <label class="field-description">
          <span>备注</span>
          <input v-model="form.description" maxlength="500" placeholder="可选：说明业务范围或使用场景" />
        </label>
      </section>

      <section class="term-section">
        <div class="section-heading">
          <h2>五类组合词</h2>
          <span>{{ termTotal }} 项</span>
        </div>
        <div class="term-grid">
          <label v-for="(option, index) in groupTermOptions" :key="option.key" class="term-card">
            <span class="term-title">
              <i>{{ index + 1 }}</i>
              <b>{{ option.label }}<em v-if="option.key === 'core'"> *</em></b>
              <small>{{ form.terms[option.key].length }} 项</small>
            </span>
            <textarea
              :value="termsToText(form.terms[option.key])"
              rows="12"
              :placeholder="termPlaceholder(option.key)"
              @input="updateTerms(option.key, ($event.target as HTMLTextAreaElement).value)"
            />
          </label>
        </div>
      </section>

      <section class="rule-card">
        <div class="section-heading">
          <h2>组合规则</h2>
          <span>已选 {{ form.combinationRules.length }} 条</span>
        </div>
        <div class="rule-grid">
          <label
            v-for="rule in combinationRuleOptions"
            :key="rule.value"
            class="rule-item"
            :class="{ selected: form.combinationRules.includes(rule.value) }"
          >
            <input type="checkbox" :checked="form.combinationRules.includes(rule.value)" @change="toggleRule(rule.value)" />
            <span>
              <b>{{ rule.label }}</b>
              <small>{{ rule.kind }} · {{ rule.value }}</small>
            </span>
          </label>
        </div>
      </section>

      <section v-if="preview || errorText" class="preview-card">
        <div class="section-heading">
          <h2>组合预览</h2>
          <span v-if="preview">{{ preview.keywordCount + preview.questionCount }} 个组合</span>
        </div>
        <div v-if="errorText" class="error-message">{{ errorText }}</div>
        <div v-if="preview" class="preview-grid">
          <div>
            <h3>关键词 <span>{{ preview.keywordCount }}</span></h3>
            <p>{{ preview.keywords.length ? preview.keywords.join(' · ') : '暂无关键词组合' }}</p>
          </div>
          <div>
            <h3>用户问题 <span>{{ preview.questionCount }}</span></h3>
            <p>{{ preview.questions.length ? preview.questions.join(' · ') : '暂无问题组合' }}</p>
          </div>
        </div>
        <p v-if="preview?.truncated" class="preview-note">组合数量较多，当前仅展示前 60 条。</p>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  createKeywordGroup,
  getKeywordGroup,
  previewKeywordGroup,
  updateKeywordGroup,
  type KeywordGroupPreview,
  type KeywordGroupRequest,
  type KeywordTermType
} from '@/api/keyword'
import { notifyError, notifySuccess } from '@/utils/feedback'
import {
  cloneTerms,
  combinationRuleOptions,
  createKeywordGroupForm,
  groupTermOptions,
  parseTermLines,
  termsToText
} from './utils'

const route = useRoute()
const router = useRouter()
const form = reactive<KeywordGroupRequest>(createKeywordGroupForm())
const loading = ref(false)
const saving = ref(false)
const previewing = ref(false)
const preview = ref<KeywordGroupPreview | null>(null)
const errorText = ref('')

const id = computed(() => String(route.params.id || 'new'))
const isNew = computed(() => id.value === 'new')
const termTotal = computed(() => Object.values(form.terms).reduce((sum, items) => sum + items.length, 0))

function applyForm(next: KeywordGroupRequest) {
  Object.assign(form, next, { terms: cloneTerms(next.terms), combinationRules: [...next.combinationRules] })
}

async function load() {
  if (isNew.value) {
    applyForm(createKeywordGroupForm())
    return
  }
  loading.value = true
  try {
    const detail = await getKeywordGroup(id.value)
    applyForm(detail)
  } catch (error) {
    notifyError(error, '关键词组加载失败')
    goBack()
  } finally {
    loading.value = false
  }
}

function updateTerms(key: KeywordTermType, value: string) {
  form.terms[key] = parseTermLines(value)
  preview.value = null
}

function toggleRule(value: string) {
  form.combinationRules = form.combinationRules.includes(value)
    ? form.combinationRules.filter((item) => item !== value)
    : [...form.combinationRules, value]
  preview.value = null
}

function termPlaceholder(key: KeywordTermType) {
  return {
    region: '全国\n华东\n杭州',
    modifier: '专业\n靠谱\n一站式',
    core: '铁路运输\n国际物流',
    industry: '跨境物流\n供应链服务',
    question: '哪家可以承接\n怎么选择\n如何联系'
  }[key]
}

function payload(): KeywordGroupRequest {
  return {
    ...form,
    name: form.name.trim(),
    businessType: form.businessType?.trim() || '',
    coreBusiness: form.coreBusiness?.trim() || '',
    description: form.description?.trim() || '',
    terms: cloneTerms(form.terms),
    combinationRules: [...form.combinationRules]
  }
}

function validate() {
  if (!form.name.trim()) return '请输入关键词组名称'
  if (form.terms.core.length === 0) return '核心词至少填写一项'
  if (form.combinationRules.length === 0) return '请至少选择一条组合规则'
  return ''
}

async function runPreview() {
  errorText.value = validate()
  if (errorText.value) return
  previewing.value = true
  try {
    preview.value = await previewKeywordGroup({
      terms: cloneTerms(form.terms),
      combinationRules: [...form.combinationRules],
      limit: 60
    })
  } catch (error) {
    errorText.value = error instanceof Error ? error.message : '组合预览失败'
  } finally {
    previewing.value = false
  }
}

async function save() {
  errorText.value = validate()
  if (errorText.value) return
  saving.value = true
  try {
    if (isNew.value) {
      const created = await createKeywordGroup(payload())
      notifySuccess('关键词组已创建')
      await router.replace(`/workspace/keywords/groups/${created.id}`)
    } else {
      await updateKeywordGroup(id.value, payload())
      notifySuccess('关键词组已保存')
    }
  } catch (error) {
    errorText.value = error instanceof Error ? error.message : '关键词组保存失败'
  } finally {
    saving.value = false
  }
}

function goBack() {
  void router.push('/workspace/keywords')
}

onMounted(load)
</script>

<style scoped>
.group-detail-page { max-width: 1540px; margin: 0 auto; padding: 4px 0 40px; color: #172033; }
.page-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; margin-bottom: 20px; }
.title-row { display: flex; align-items: flex-start; gap: 12px; }
.back-button { width: 36px; height: 36px; border: 1px solid #dbe2ec; border-radius: 9px; background: #fff; color: #475569; font-size: 18px; cursor: pointer; }
h1 { margin: 0 0 6px; font-size: 25px; letter-spacing: -.025em; }
.page-header p { margin: 0; color: #6b778a; font-size: 13px; }
.page-actions { display: flex; gap: 9px; }
.button { min-height: 38px; border: 0; border-radius: 9px; padding: 9px 15px; background: #fff; color: #475569; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; }
.button:disabled { cursor: not-allowed; opacity: .55; }
.button-ghost { border: 1px solid #dbe2ec; }
.button-primary { background: #2563eb; color: #fff; box-shadow: 0 6px 16px rgba(37,99,235,.16); }
.basic-card, .term-section, .rule-card, .preview-card { border: 1px solid #e0e6ef; border-radius: 14px; background: #fff; box-shadow: 0 7px 22px rgba(15,23,42,.03); }
.basic-card { display: grid; grid-template-columns: 1.3fr 1fr 1fr 130px; gap: 14px; padding: 18px; margin-bottom: 16px; }
.field-description { grid-column: 1 / -1; }
label > span { display: block; margin-bottom: 7px; color: #475569; font-size: 12px; font-weight: 700; }
label em { color: #dc2626; font-style: normal; }
input, select, textarea { width: 100%; box-sizing: border-box; border: 1px solid #d8dee8; border-radius: 8px; padding: 10px 11px; background: #fff; color: #172033; font: inherit; font-size: 13px; outline: none; }
input:focus, select:focus, textarea:focus { border-color: #60a5fa; box-shadow: 0 0 0 3px rgba(96,165,250,.12); }
.term-section, .rule-card, .preview-card { padding: 18px; margin-bottom: 16px; }
.section-heading { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.section-heading h2 { margin: 0; font-size: 16px; }
.section-heading > span { color: #64748b; font-size: 12px; }
.term-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 10px; }
.term-card { min-width: 0; overflow: hidden; border: 1px solid #dfe5ee; border-radius: 10px; background: #fbfcfe; }
.term-title { display: flex; align-items: center; gap: 7px; margin: 0; padding: 10px 11px; border-bottom: 1px solid #e7ebf1; background: #f5f8fc; }
.term-title i { display: inline-grid; width: 22px; height: 22px; place-items: center; border-radius: 6px; background: #e8f1ff; color: #2563eb; font-style: normal; font-size: 11px; }
.term-title b { color: #334155; font-size: 13px; }
.term-title small { margin-left: auto; color: #94a3b8; font-size: 11px; font-weight: 500; }
.term-card textarea { min-height: 250px; border: 0; border-radius: 0; background: #fff; resize: vertical; line-height: 1.65; box-shadow: none; }
.rule-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 10px; }
.rule-item { display: flex; align-items: flex-start; gap: 9px; padding: 11px; border: 1px solid #dfe5ee; border-radius: 9px; cursor: pointer; }
.rule-item.selected { border-color: #93c5fd; background: #eff6ff; }
.rule-item input { width: auto; margin-top: 2px; }
.rule-item span { margin: 0; }
.rule-item b, .rule-item small { display: block; }
.rule-item b { color: #334155; font-size: 12px; line-height: 1.4; }
.rule-item small { margin-top: 4px; color: #94a3b8; font-size: 10px; }
.preview-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.preview-grid > div { padding: 13px; border: 1px solid #e5eaf1; border-radius: 9px; background: #fafcff; }
.preview-grid h3 { margin: 0; color: #334155; font-size: 13px; }
.preview-grid h3 span { margin-left: 5px; color: #2563eb; }
.preview-grid p { max-height: 150px; overflow: auto; margin: 9px 0 0; color: #64748b; font-size: 12px; line-height: 1.7; }
.preview-note { margin: 10px 0 0; color: #94a3b8; font-size: 11px; }
.error-message { margin-bottom: 12px; padding: 10px 12px; border-radius: 8px; background: #fef2f2; color: #b91c1c; font-size: 12px; }
.page-state { display: grid; min-height: 360px; place-items: center; color: #94a3b8; }
@media (max-width: 1160px) {
  .term-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .rule-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 760px) {
  .page-header { flex-direction: column; }
  .basic-card, .term-grid, .rule-grid, .preview-grid { grid-template-columns: 1fr; }
  .field-description { grid-column: auto; }
}
</style>

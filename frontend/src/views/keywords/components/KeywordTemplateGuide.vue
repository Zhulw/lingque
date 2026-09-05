<template>
  <div class="template-guide">
    <div class="guide-hero">
      <div>
        <div class="eyebrow">INDUSTRY TEMPLATE</div>
        <h2>构建你的第一批 GEO 关键词与问题资产</h2>
        <p>
          根据行业、业务场景和目标客户，从平台模板库中选择关键词、用户问题和诊断问题，
          一键导入后即可用于内容生成、AI 可见度诊断和回测。
        </p>
      </div>
      <div class="guide-hero-actions">
        <button v-if="hasItems" class="ghost-btn" type="button" @click="$emit('close')">返回我的库</button>
        <button v-else class="ghost-btn" type="button" :disabled="onboardingSaving" @click="$emit('dismiss')">
          稍后再说
        </button>
      </div>
    </div>

    <div class="guide-steps">
      <span :class="{ active: selectedIndustryCode }">1 选择行业</span>
      <span :class="{ active: selectedSubIndustryCode }">2 选择业务场景</span>
      <span :class="{ active: selectedTargetAudience }">3 选择目标客户</span>
      <span :class="{ active: selectedTemplateIds.length > 0 }">4 勾选推荐项</span>
      <span :class="{ active: selectedTemplateIds.length > 0 }">5 导入我的库</span>
    </div>

    <div v-if="templateError" class="guide-error">{{ templateError }}</div>
    <div v-if="templateNotice" class="guide-notice">{{ templateNotice }}</div>

    <section class="guide-section">
      <div class="section-head">
        <h3>选择行业</h3>
        <p>行业决定系统推荐的基础问题池。</p>
      </div>
      <div class="option-grid">
        <button
          v-for="industry in industryOptions"
          :key="industry.industryCode"
          type="button"
          :class="{ selected: selectedIndustryCode === industry.industryCode }"
          @click="$emit('select-industry', industry.industryCode)"
        >
          <strong>{{ industry.industryName }}</strong>
          <span>{{ industry.subCount }} 个场景 · {{ industry.templateCount }} 条模板</span>
        </button>
      </div>
    </section>

    <section v-if="selectedIndustryCode" class="guide-section">
      <div class="section-head">
        <h3>选择业务场景</h3>
        <p>细分业务会影响关键词的业务边界和问题表达。</p>
      </div>
      <div class="option-grid compact">
        <button
          v-for="sub in subIndustryOptions"
          :key="sub.subIndustryCode"
          type="button"
          :class="{ selected: selectedSubIndustryCode === sub.subIndustryCode }"
          @click="$emit('select-sub-industry', sub.subIndustryCode)"
        >
          <strong>{{ sub.subIndustryName }}</strong>
          <span>{{ sub.templateCount }} 条模板</span>
        </button>
      </div>
    </section>

    <section v-if="selectedSubIndustryCode" class="guide-section">
      <div class="section-head">
        <h3>选择目标客户</h3>
        <p>目标客户不同，问题会更偏向老板、行政、HR、采购或实际使用者。</p>
      </div>
      <div class="audience-list">
        <button
          v-for="audience in audienceOptions"
          :key="audience"
          type="button"
          :class="{ selected: selectedTargetAudience === audience }"
          @click="$emit('select-audience', audience)"
        >
          {{ audience }}
        </button>
      </div>
    </section>

    <section v-if="selectedTargetAudience" class="guide-section">
      <div class="section-head split">
        <div>
          <h3>选择推荐关键词与问题</h3>
          <p>建议优先保留 P1 项和“可见度诊断问题”，后续可在我的库中继续编辑。</p>
        </div>
        <div class="template-tools">
          <button class="ghost-btn" type="button" @click="$emit('select-all')">全选</button>
          <button class="ghost-btn" type="button" @click="$emit('clear-selection')">清空</button>
        </div>
      </div>

      <div v-if="templateLoading" class="empty">正在加载行业模板...</div>
      <div v-else-if="templates.length === 0" class="empty">
        当前行业场景暂无模板，请更换目标客户或联系平台维护模板库。
      </div>

      <div v-else class="template-groups">
        <div v-for="group in groupedTemplates" :key="group.key" class="template-group">
          <div class="template-group-title">
            <strong>{{ group.title }}</strong>
            <span>{{ group.items.length }} 条</span>
          </div>

          <label
            v-for="tpl in group.items"
            :key="tpl.id"
            class="template-row"
            :class="{ checked: selectedTemplateIds.includes(tpl.id) }"
          >
            <input
              type="checkbox"
              :checked="selectedTemplateIds.includes(tpl.id)"
              @change="$emit('toggle-template', tpl.id)"
            />
            <div>
              <h4>{{ tpl.text }}</h4>
              <p>
                {{ itemTypeLabel(tpl.itemType) }}
                · {{ keywordTypeLabel(tpl.keywordType || undefined) }}
                <template v-if="tpl.questionType"> · {{ questionTypeLabel(tpl.questionType) }}</template>
                · P{{ tpl.priority || 3 }}
              </p>
              <div class="usage-tags">
                <span v-if="tpl.useForGeneration">内容生成</span>
                <span v-if="tpl.useForDiagnosis">可见度诊断</span>
                <span v-if="tpl.useForRecheck">回测</span>
                <span v-if="tpl.expectBrandMention">期望品牌出现</span>
              </div>
            </div>
          </label>
        </div>
      </div>
    </section>

    <section v-if="selectedTargetAudience" class="guide-confirm">
      <div>
        <strong>即将导入 {{ selectedTemplateIds.length }} 条资产</strong>
        <p>导入后会复制到当前租户的“我的关键词与问题库”，并自动跳过重复项。</p>
      </div>
      <button
        class="primary-btn"
        type="button"
        :disabled="importingTemplates || selectedTemplateIds.length === 0"
        @click="$emit('import')"
      >
        {{ importingTemplates ? '导入中...' : `导入 ${selectedTemplateIds.length} 条到我的库` }}
      </button>
    </section>
  </div>
</template>

<script setup lang="ts">
import type { KeywordQuestionTemplate } from '@/api/knowledge'
import { itemTypeLabel, keywordTypeLabel, questionTypeLabel } from '../utils'

defineProps<{
  hasItems: boolean
  onboardingSaving: boolean
  templateError: string
  templateNotice: string
  selectedIndustryCode: string
  selectedSubIndustryCode: string
  selectedTargetAudience: string
  selectedTemplateIds: string[]
  industryOptions: Array<{ industryCode: string; industryName: string; subCount: number; templateCount: number }>
  subIndustryOptions: Array<{ subIndustryCode: string; subIndustryName: string; templateCount: number }>
  audienceOptions: string[]
  templateLoading: boolean
  templates: KeywordQuestionTemplate[]
  groupedTemplates: Array<{ key: string; title: string; items: KeywordQuestionTemplate[] }>
  importingTemplates: boolean
}>()

defineEmits<{
  (event: 'close'): void
  (event: 'dismiss'): void
  (event: 'select-industry', code: string): void
  (event: 'select-sub-industry', code: string): void
  (event: 'select-audience', audience: string): void
  (event: 'select-all'): void
  (event: 'clear-selection'): void
  (event: 'toggle-template', id: string): void
  (event: 'import'): void
}>()
</script>

<style scoped>
.template-guide {
  border: 1px solid #e5e7eb;
  border-radius: 20px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  padding: 22px;
}

.guide-hero {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding: 22px;
  border-radius: 18px;
  background: #2a1a12;
  color: #ffffff;
}

.guide-hero p {
  margin-top: 10px;
  max-width: 860px;
  color: #d1d5db;
  line-height: 1.75;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #c7d2fe;
  font-weight: 800;
}

h2,
h3,
h4,
p {
  margin: 0;
}

.guide-hero-actions,
.template-tools {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.guide-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 18px 0;
}

.guide-steps span {
  padding: 9px 12px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #64748b;
  font-size: 13px;
  font-weight: 800;
}

.guide-steps span.active {
  background: #dcfce7;
  color: #166534;
}

.guide-section {
  margin-top: 18px;
  padding: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #ffffff;
}

.section-head {
  margin-bottom: 14px;
}

.section-head.split {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.section-head h3 {
  font-size: 18px;
}

.section-head p {
  margin-top: 6px;
  color: #64748b;
  line-height: 1.6;
}

.option-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(180px, 1fr));
  gap: 12px;
}

.option-grid.compact {
  grid-template-columns: repeat(4, minmax(150px, 1fr));
}

.option-grid button,
.audience-list button {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #f8fafc;
  padding: 14px;
  text-align: left;
  cursor: pointer;
}

.option-grid button strong {
  display: block;
  color: #0f172a;
  font-size: 15px;
}

.option-grid button span {
  display: block;
  margin-top: 7px;
  color: #64748b;
  font-size: 13px;
}

.option-grid button.selected,
.audience-list button.selected {
  border-color: #2a1a12;
  background: #fde9ec;
}

.audience-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.audience-list button {
  width: auto;
  font-weight: 800;
  color: #334155;
}

.template-groups {
  display: grid;
  gap: 14px;
}

.template-group {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  overflow: hidden;
  background: #ffffff;
}

.template-group-title {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  background: #f8fafc;
  color: #334155;
}

.template-row {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 12px;
  padding: 14px;
  border-top: 1px solid #f0e9dd;
  cursor: pointer;
}

.template-row.checked {
  background: #f8fafc;
}

.template-row input {
  width: auto;
  margin-top: 4px;
}

.template-row h4 {
  color: #0f172a;
  font-size: 15px;
  line-height: 1.5;
}

.template-row p {
  margin-top: 6px;
  color: #64748b;
  font-size: 13px;
}

.usage-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.usage-tags span {
  padding: 5px 8px;
  border-radius: 999px;
  background: #f0fdf4;
  color: #047857;
  font-size: 12px;
  font-weight: 800;
}

.guide-confirm {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  margin-top: 18px;
  padding: 18px;
  border-radius: 18px;
  background: #fefce8;
  border: 1px solid #fde68a;
}

.guide-confirm p {
  margin-top: 6px;
  color: #854d0e;
  line-height: 1.6;
}

.guide-error,
.guide-notice {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 14px;
  font-weight: 800;
}

.guide-error {
  background: #fef2f2;
  color: #b91c1c;
}

.guide-notice {
  background: #f0fdf4;
  color: #047857;
}

.empty {
  padding: 28px;
  text-align: center;
  color: #64748b;
}

.primary-btn,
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

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #3b342b;
}

@media (max-width: 1100px) {
  .option-grid,
  .option-grid.compact {
    grid-template-columns: 1fr;
  }

  .guide-hero,
  .guide-confirm,
  .section-head.split {
    flex-direction: column;
  }
}
</style>

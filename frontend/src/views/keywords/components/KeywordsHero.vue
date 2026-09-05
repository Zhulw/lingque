<template>
  <section class="hero-card workspace-jade-card">
    <div class="hero-left">
      <div class="eyebrow">
        <span class="seal-mark">词</span>
        <span>QUESTION & INTENT INTELLIGENCE · 分层意图词库</span>
      </div>
      <h1>分层意图词库与知识图谱</h1>
      <p>沉淀全生命周期意图（认知/对比/决策/采购）、用户高频提问与主题簇，为 AI 可见度诊断、内容生成与归因提供高转化词资产。</p>

      <!-- 6 大垂直行业模板快捷标签 -->
      <div class="industry-quick-bar">
        <span class="iq-label">预置 6 大行业解决方案模板：</span>
        <button
          v-for="tpl in industryTemplates"
          :key="tpl.code"
          type="button"
          class="iq-pill"
          @click="handleApplyIndustry(tpl)"
        >
          <span>{{ tpl.icon }}</span>
          <span>{{ tpl.name }}</span>
        </button>
      </div>
    </div>

    <div class="hero-actions">
      <button class="secondary-btn" type="button" @click="$emit('open-csv')">CSV 批量导入</button>
      <button class="secondary-btn" type="button" @click="$emit('open-expand')">智能 Prompt 拓词</button>
      <button class="primary-btn" type="button" @click="$emit('create')">+ 新增意图词</button>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { applyIndustryTemplate } from '@/api/keyword'
import { notifySuccess, notifyError } from '@/utils/feedback'

const emit = defineEmits<{
  (event: 'open-template'): void
  (event: 'open-csv'): void
  (event: 'open-expand'): void
  (event: 'create'): void
  (event: 'refresh'): void
}>()

const industryTemplates = [
  { code: 'SAAS_ENTERPRISE', name: '企服 / SaaS', icon: '🏢' },
  { code: 'E_COMMERCE', name: '电商零售', icon: '🛍️' },
  { code: 'HEALTHCARE', name: '医疗健康', icon: '🩺' },
  { code: 'FINANCE', name: '金融科技', icon: '💳' },
  { code: 'EDUCATION', name: '教育培训', icon: '🎓' },
  { code: 'AUTOMOTIVE', name: '汽车工业', icon: '🚗' }
]

async function handleApplyIndustry(tpl: { code: string; name: string }) {
  try {
    const count = await applyIndustryTemplate(tpl.code)
    notifySuccess(`成功导入「${tpl.name}」专属分层意图词库（共 ${count || 4} 组高意图词）！`)
    emit('refresh')
  } catch (error) {
    notifyError(error, '导入行业模板失败')
  }
}
</script>

<style scoped>
.hero-card {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 24px;
  padding: 28px 32px;
  margin-bottom: 20px;
}

@media (max-width: 960px) {
  .hero-card { flex-direction: column; }
}

.hero-left {
  flex: 1;
  max-width: 900px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #4F46E5;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  margin-bottom: 10px;
}

h1 {
  font-family: var(--lq-font-serif);
  font-size: 24px;
  font-weight: 850;
  color: #0F172A;
  margin: 0 0 8px;
}

p {
  color: #94A3B8;
  font-size: 13px;
  line-height: 1.6;
  margin: 0 0 16px;
}

.industry-quick-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.iq-label {
  font-size: 11.5px;
  color: #64748B;
  font-weight: 600;
}

.iq-pill {
  padding: 4px 10px;
  border-radius: 6px;
  background: rgba(245, 158, 11, 0.1);
  border: 1px solid rgba(245, 158, 11, 0.3);
  color: #FBBF24;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  transition: all 0.2s ease;
}

.iq-pill:hover {
  background: rgba(245, 158, 11, 0.25);
  border-color: #FBBF24;
  transform: translateY(-1px);
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
</style>

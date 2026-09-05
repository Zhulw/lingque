<template>
  <div class="advocacy-panel">
    <div class="panel-header">
      <div class="header-title-row">
        <span class="header-dot"></span>
        <div class="panel-title">品牌代言与可见度标记</div>
      </div>
      <div class="panel-desc">让大模型在生成答案时明确识别品牌实体并建立归因连接</div>
    </div>

    <div class="advocacy-grid">
      <div class="advocacy-col">
        <div class="col-title">JSON-LD 结构化数据预览</div>
        <div v-if="schemaJsonLd" class="schema-box">
          <div class="schema-head">
            <span class="schema-badge">✓ Schema.org 标准规范</span>
            <button class="copy-btn" @click="copySchema">
              {{ copied ? '已复制 ✓' : '复制 JSON-LD' }}
            </button>
          </div>
          <pre class="schema-json">{{ prettySchema }}</pre>
        </div>
        <div v-else class="schema-empty">
          <div class="empty-icon">🏷️</div>
          <strong>尚未嵌入 Schema.org 标记</strong>
          <p>可通过上方「结构化增强工具箱」勾选注入，或创作时开启「生成 Schema.org 标记」选项。</p>
        </div>
      </div>

      <div class="advocacy-col">
        <div class="col-title">E-E-A-T 品牌可见度质检门禁</div>
        <ul class="check-list">
          <li :class="{ done: hasTitle }">
            <span class="check">{{ hasTitle ? '✓' : '○' }}</span>
            <div class="check-text">
              <strong>标题包含核心品牌或靶向实体</strong>
              <small>便于大模型第一时间完成语义槽位匹配</small>
            </div>
          </li>
          <li :class="{ done: hasBody }">
            <span class="check">{{ hasBody ? '✓' : '○' }}</span>
            <div class="check-text">
              <strong>正文具备深度论据与事实数据</strong>
              <small>字数充足且具备结构化段落，供 AI 提取论据</small>
            </div>
          </li>
          <li :class="{ done: hasSchema }">
            <span class="check">{{ hasSchema ? '✓' : '○' }}</span>
            <div class="check-text">
              <strong>嵌入 Schema.org 结构化实体标记</strong>
              <small>辅助爬虫建立实体图谱知识节点</small>
            </div>
          </li>
          <li :class="{ done: hasTldr }">
            <span class="check">{{ hasTldr ? '✓' : '○' }}</span>
            <div class="check-text">
              <strong>首段包含直接核心结论（TL;DR）</strong>
              <small>直接命中大模型答案生成的第一句话</small>
            </div>
          </li>
          <li :class="{ done: hasTableOrFaq }">
            <span class="check">{{ hasTableOrFaq ? '✓' : '○' }}</span>
            <div class="check-text">
              <strong>包含参数对比表或场景化 FAQ 问答</strong>
              <small>最高频被答案引擎摘录为引用表格/列表</small>
            </div>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

const props = defineProps<{
  articleTitle?: string
  content?: string
  schemaJsonLd?: string | null
}>()

const copied = ref(false)

const hasTitle = computed(() => !!(props.articleTitle && props.articleTitle.trim()))
const hasBody = computed(() => !!(props.content && props.content.trim().length > 100))
const hasSchema = computed(() => !!(props.schemaJsonLd && props.schemaJsonLd.trim()))
const hasTldr = computed(() => {
  const c = props.content || ''
  return c.includes('TL;DR') || c.includes('核心结论') || c.includes('导读') || c.includes('摘要')
})
const hasTableOrFaq = computed(() => {
  const c = props.content || ''
  return c.includes('| --- |') || c.includes('FAQ') || c.includes('Q1') || c.includes('常见问题')
})

const prettySchema = computed(() => {
  if (!props.schemaJsonLd) return ''
  try {
    return JSON.stringify(JSON.parse(props.schemaJsonLd), null, 2)
  } catch {
    return props.schemaJsonLd
  }
})

const copySchema = async () => {
  if (!props.schemaJsonLd) return
  try {
    await navigator.clipboard.writeText(prettySchema.value)
    copied.value = true
    setTimeout(() => { copied.value = false }, 2000)
  } catch {
    // 复制容错
  }
}
</script>

<style scoped>
.advocacy-panel {
  padding: 22px 24px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 16px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.panel-header {
  margin-bottom: 20px;
}

.header-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #4338CA;
  box-shadow: 0 0 6px #4338CA;
}

.panel-title {
  font-size: 15px;
  font-weight: 850;
  color: #0F172A;
  letter-spacing: -0.015em;
}

.panel-desc {
  margin-top: 4px;
  font-size: 12.5px;
  color: #64748B;
}

.advocacy-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 20px;
}

@media (max-width: 900px) {
  .advocacy-grid {
    grid-template-columns: 1fr;
  }
}

.col-title {
  font-size: 13.5px;
  font-weight: 800;
  color: #0F172A;
  margin-bottom: 12px;
}

.schema-box {
  border-radius: 12px;
  border: 1px solid #E2E8F0;
  overflow: hidden;
}

.schema-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 14px;
  background: #F8FAFC;
  border-bottom: 1px solid #E2E8F0;
}

.schema-badge {
  font-size: 11.5px;
  font-weight: 750;
  color: #0F766E;
}

.copy-btn {
  padding: 3px 10px;
  border: 1px solid #CBD5E1;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 700;
  color: #334155;
  background: #FFFFFF;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.copy-btn:hover {
  background: #E2E8F0;
  color: #0F172A;
}

.schema-json {
  margin: 0;
  max-height: 240px;
  overflow: auto;
  padding: 12px 14px;
  font-size: 11.5px;
  line-height: 1.6;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  color: #0F172A;
  background: #F8FAFC;
  white-space: pre-wrap;
  word-break: break-all;
}

.schema-empty {
  padding: 32px 20px;
  text-align: center;
  background: #F8FAFC;
  border: 1px dashed #CBD5E1;
  border-radius: 12px;
}

.empty-icon {
  font-size: 24px;
  margin-bottom: 8px;
}

.schema-empty strong {
  display: block;
  font-size: 13px;
  color: #0F172A;
  margin-bottom: 4px;
}

.schema-empty p {
  color: #64748B;
  font-size: 12px;
  max-width: 320px;
  margin: 0 auto;
  line-height: 1.5;
}

.check-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.check-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  transition: all var(--lq-transition-fast);
}

.check-list li.done {
  background: #F0FDF4;
  border-color: #BBF7D0;
}

.check {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 800;
  border: 1px solid #CBD5E1;
  color: #94A3B8;
  background: #FFFFFF;
  flex-shrink: 0;
  margin-top: 1px;
}

.check-list li.done .check {
  border-color: #059669;
  color: #059669;
  background: #ECFDF5;
}

.check-text strong {
  display: block;
  font-size: 12.5px;
  color: #0F172A;
  font-weight: 750;
}

.check-text small {
  display: block;
  font-size: 11px;
  color: #64748B;
  margin-top: 2px;
}
</style>

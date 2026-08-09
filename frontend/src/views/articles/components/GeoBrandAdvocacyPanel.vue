<template>
  <div class="advocacy-panel">
    <div class="panel-header">
      <div>
        <div class="panel-title">品牌代言与可见度</div>
        <div class="panel-desc">让大模型在回答中直接"代言"你的品牌——结构化标记与品牌提及策略</div>
      </div>
    </div>

    <div class="advocacy-grid">
      <div class="advocacy-col">
        <div class="col-title">JSON-LD 结构化标记</div>
        <div v-if="schemaJsonLd" class="schema-box">
          <div class="schema-head">
            <span class="schema-badge">Schema.org</span>
            <button class="copy-btn" @click="copySchema">复制</button>
          </div>
          <pre class="schema-json">{{ prettySchema }}</pre>
        </div>
        <div v-else class="schema-empty">
          当前文章尚未生成 JSON-LD 标记。可通过上方「JSON-LD Schema」增强或重新生成文章（开启 Schema 选项）自动注入。
        </div>
      </div>

      <div class="advocacy-col">
        <div class="col-title">品牌可见度清单</div>
        <ul class="check-list">
          <li :class="{ done: hasTitle }">
            <span class="check">{{ hasTitle ? '✓' : '○' }}</span>
            标题中体现品牌或核心主题
          </li>
          <li :class="{ done: hasBody }">
            <span class="check">{{ hasBody ? '✓' : '○' }}</span>
            正文有实质性内容可供 AI 引用
          </li>
          <li :class="{ done: hasSchema }">
            <span class="check">{{ hasSchema ? '✓' : '○' }}</span>
            包含 JSON-LD 结构化数据标记
          </li>
          <li>
            <span class="check">○</span>
            首段直接给出核心结论（TL;DR）
          </li>
          <li>
            <span class="check">○</span>
            使用数据、表格与 FAQ 提升引用命中
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  articleTitle?: string
  content?: string
  schemaJsonLd?: string | null
}>()

const hasTitle = computed(() => !!(props.articleTitle && props.articleTitle.trim()))
const hasBody = computed(() => !!(props.content && props.content.trim().length > 100))
const hasSchema = computed(() => !!(props.schemaJsonLd && props.schemaJsonLd.trim()))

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
    await navigator.clipboard.writeText(props.schemaJsonLd)
  } catch {
    const textarea = document.createElement('textarea')
    textarea.value = props.schemaJsonLd
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
  }
}
</script>

<style scoped>
.advocacy-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 18px 20px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 14px;
}

.panel-title {
  font-size: 15px;
  font-weight: 700;
  color: #f1f5f9;
}

.panel-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.advocacy-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 18px;
}

@media (max-width: 900px) {
  .advocacy-grid {
    grid-template-columns: 1fr;
  }
}

.advocacy-col {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.col-title {
  font-size: 12px;
  font-weight: 700;
  color: #94a3b8;
  letter-spacing: 0.5px;
}

.schema-box {
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  overflow: hidden;
}

.schema-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.06);
}

.schema-badge {
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 10px;
  font-weight: 700;
  color: #a5b4fc;
  background: rgba(129, 140, 248, 0.15);
}

.copy-btn {
  padding: 3px 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 6px;
  font-size: 11px;
  color: #cbd5e1;
  background: transparent;
  cursor: pointer;
}

.copy-btn:hover {
  background: rgba(255, 255, 255, 0.1);
}

.schema-json {
  margin: 0;
  max-height: 220px;
  overflow: auto;
  padding: 12px;
  font-size: 11px;
  line-height: 1.6;
  color: #a5f3fc;
  background: #0b1120;
  white-space: pre-wrap;
  word-break: break-all;
}

.schema-empty {
  padding: 14px;
  font-size: 12px;
  line-height: 1.7;
  color: #94a3b8;
  border: 1px dashed rgba(255, 255, 255, 0.12);
  border-radius: 10px;
}

.check-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.check-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #cbd5e1;
}

.check-list li.done {
  color: #6ee7b7;
}

.check {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  font-size: 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: #94a3b8;
  flex-shrink: 0;
}

.check-list li.done .check {
  border-color: #34d399;
  color: #34d399;
  background: rgba(52, 211, 153, 0.1);
}
</style>

<template>
  <section class="table-card">
    <div class="table-header">
      <div>
        <div class="th-title">
          <span class="th-dot"></span>
          <h2>企业 GEO 结构化内容资产库</h2>
        </div>
        <p>AI 靶向生成、权威媒体分发与多模型回测的内容在此统一沉淀与流转。</p>
      </div>
      <div class="header-actions">
        <span class="table-count">共 <b>{{ articles.length }}</b> 篇资产</span>
        <button class="ghost-btn" type="button" @click="$emit('refresh')">
          🔄 刷新
        </button>
      </div>
    </div>

    <div class="filters">
      <div class="search-input-wrap">
        <svg viewBox="0 0 20 20" width="16" height="16" fill="none" stroke="#64748B" stroke-width="2">
          <circle cx="9" cy="9" r="6" />
          <path d="M13.5 13.5L17 17" />
        </svg>
        <input
          :value="modelValue.keyword"
          placeholder="按标题或核心事实检索文章..."
          @input="updateFilter('keyword', ($event.target as HTMLInputElement).value)"
        />
      </div>
      <select
        :value="modelValue.sourceType"
        @change="updateFilter('sourceType', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部来源渠道</option>
        <option value="AI_GENERATION">AI 靶向自动化生成</option>
        <option value="UPLOAD">上传与外部同步</option>
        <option value="MANUAL">专家人工撰写</option>
      </select>
      <select
        :value="modelValue.reviewStatus"
        @change="updateFilter('reviewStatus', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部审核状态</option>
        <option value="not_submitted">待提交</option>
        <option value="pending">审核中</option>
        <option value="approved">已通过审核</option>
        <option value="rejected">已驳回</option>
      </select>
      <button class="secondary-btn" type="button" @click="$emit('search')">
        查询
      </button>
    </div>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th style="min-width: 340px;">文章标题与靶向</th>
            <th>内容形式</th>
            <th>E-E-A-T评分</th>
            <th>审核状态</th>
            <th>全网发布</th>
            <th>AI回测状态</th>
            <th>Schema标记</th>
            <th>更新时间</th>
            <th style="min-width: 180px; text-align: right;">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="articles.length === 0">
            <td colspan="9" class="empty-cell">
              <div class="table-empty-wrap">
                <div class="empty-icon-box">📚</div>
                <strong>当前筛选条件下暂无文章资产</strong>
                <p>可尝试调整审核状态筛选，或通过上方「AI 靶向创作文章」一键生成首批高权重 GEO 语料。</p>
              </div>
            </td>
          </tr>
          <tr v-for="item in articles" :key="item.id">
            <td>
              <div class="article-title-row">
                <span v-if="detectModel(item)" class="model-badge" :class="detectModel(item)!.cls">
                  {{ detectModel(item)!.label }}
                </span>
                <span class="article-title" @click="$emit('open', item.id, 'view')">
                  {{ item.title }}
                </span>
              </div>
              <div v-if="item.tags?.length" class="article-tags">
                <span v-for="tag in item.tags.slice(0, 3)" :key="tag">{{ tag }}</span>
                <span v-if="item.tags.length > 3" class="tag-more">+{{ item.tags.length - 3 }}</span>
              </div>
            </td>
            <td>
              <span class="source-pill">{{ sourceLabel(item.sourceType) }}</span>
            </td>
            <td>
              <div class="score-cell">
                <strong :class="scoreClass(item.qualityScore)">{{ item.qualityScore ?? '-' }}</strong>
                <small v-if="item.qualityScore">分</small>
              </div>
            </td>
            <td>
              <span class="status-badge" :class="`review-${item.reviewStatus}`">
                {{ reviewLabel(item.reviewStatus) }}
              </span>
            </td>
            <td>
              <span class="status-badge" :class="`publish-${item.publishStatus}`">
                {{ publishLabel(item.publishStatus) }}
              </span>
            </td>
            <td>
              <span class="status-badge" :class="`recheck-${item.visibilityRecheckStatus}`">
                {{ recheckLabel(item.visibilityRecheckStatus) }}
              </span>
            </td>
            <td>
              <span v-if="item.schemaJsonLd" class="schema-badge yes" title="已嵌入 Schema.org 结构化标记">
                ✓ 已标记
              </span>
              <span v-else class="schema-badge no">未标记</span>
            </td>
            <td>
              <span class="date-text">{{ formatDate(item.createdAt) }}</span>
            </td>
            <td class="action-cell">
              <button class="action-pill action-pill--primary" type="button" @click="$emit('open', item.id, 'view')">
                查看
              </button>
              <button class="action-pill action-pill--secondary" type="button" @click="$emit('open', item.id, 'edit')">
                编辑
              </button>
              <button
                v-if="item.publishStatus === 'published'"
                class="action-pill action-pill--teal"
                type="button"
                @click="$emit('recheck', item)"
              >
                回测
              </button>
              <button
                v-else
                class="action-pill action-pill--indigo"
                type="button"
                @click="$emit('publish', item)"
              >
                发布
              </button>
              <button class="action-pill action-pill--danger" type="button" @click="$emit('delete', item)">
                删除
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { ArticleListItem } from '@/api/content'
import {
  formatDate,
  publishLabel,
  recheckLabel,
  reviewLabel,
  sourceLabel,
  type ArticleFilters
} from '../utils'

const router = useRouter()

const props = defineProps<{
  modelValue: ArticleFilters
  articles: ArticleListItem[]
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: ArticleFilters): void
  (event: 'search'): void
  (event: 'refresh'): void
  (event: 'open', id: string, mode: 'view' | 'edit'): void
  (event: 'recheck', item: ArticleListItem): void
  (event: 'publish', item: ArticleListItem): void
  (event: 'delete', item: ArticleListItem): void
}>()

function updateFilter(key: keyof ArticleFilters, value: string) {
  emit('update:modelValue', {
    ...props.modelValue,
    [key]: value
  })
}

function detectModel(item: ArticleListItem) {
  const text = `${item.title} ${(item.tags || []).join(' ')} ${(item.keywords || []).join(' ')}`
  if (text.includes('DeepSeek')) return { label: 'DeepSeek 靶向', cls: 'model-deepseek' }
  if (text.includes('Kimi')) return { label: 'Kimi 靶向', cls: 'model-kimi' }
  if (text.includes('豆包') || text.includes('FAQ')) return { label: '豆包场景', cls: 'model-doubao' }
  if (text.includes('微信') || text.includes('央媒')) return { label: '央媒白帽', cls: 'model-wechat' }
  return null
}

function scoreClass(score?: number | null) {
  if (!score) return ''
  if (score >= 90) return 'text-emerald'
  if (score >= 80) return 'text-indigo'
  return 'text-amber'
}
</script>

<style scoped>
.table-card {
  padding: 24px 28px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 18px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.th-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.th-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #4338CA;
  box-shadow: 0 0 6px #4338CA;
}

.table-header h2 {
  font-size: 18px;
  font-weight: 850;
  color: #0F172A;
  margin: 0;
  letter-spacing: -0.015em;
}

.table-header p {
  color: #64748B;
  font-size: 13px;
  margin: 4px 0 0;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.table-count {
  font-size: 12.5px;
  color: #64748B;
}

.table-count b {
  color: #0F172A;
  font-weight: 800;
}

.ghost-btn {
  padding: 5px 12px;
  border-radius: 8px;
  border: 1px solid #E2E8F0;
  background: #F8FAFC;
  color: #334155;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.ghost-btn:hover {
  background: #E2E8F0;
  color: #0F172A;
}

.filters {
  display: grid;
  grid-template-columns: 1.6fr 1fr 1fr auto;
  gap: 12px;
  margin-bottom: 18px;
}

.search-input-wrap {
  position: relative;
  display: flex;
  align-items: center;
}

.search-input-wrap svg {
  position: absolute;
  left: 12px;
  pointer-events: none;
}

.search-input-wrap input {
  padding-left: 36px;
}

input,
select {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid #CBD5E1;
  border-radius: 10px;
  background: #FFFFFF;
  color: #0F172A;
  font-size: 13px;
  outline: none;
  transition: border-color var(--lq-transition-fast);
}

input:focus,
select:focus {
  border-color: #0F766E;
  box-shadow: 0 0 0 3px rgba(15, 118, 110, 0.1);
}

.secondary-btn {
  padding: 8px 18px;
  border-radius: 10px;
  border: 1px solid #0F766E;
  background: #0F766E;
  color: #FFFFFF;
  font-size: 13px;
  font-weight: 750;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.secondary-btn:hover {
  background: #0D9488;
}

.table-wrap {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  padding: 13px 12px;
  border-bottom: 1px solid #F1F5F9;
  text-align: left;
  vertical-align: middle;
  font-size: 13px;
}

th {
  background: #F8FAFC;
  color: #475569;
  font-size: 12px;
  font-weight: 750;
  letter-spacing: 0.02em;
}

.article-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.article-title {
  font-size: 13.5px;
  font-weight: 750;
  color: #0F172A;
  cursor: pointer;
  transition: color var(--lq-transition-fast);
}

.article-title:hover {
  color: #0F766E;
}

.model-badge {
  font-size: 10.5px;
  font-weight: 800;
  padding: 1px 7px;
  border-radius: 6px;
  white-space: nowrap;
}

.model-deepseek { background: #EEF2FF; color: #4338CA; border: 1px solid #C7D2FE; }
.model-kimi { background: #F0FDF4; color: #15803D; border: 1px solid #BBF7D0; }
.model-doubao { background: #FFFBEB; color: #B45309; border: 1px solid #FDE68A; }
.model-wechat { background: #F0FDFA; color: #0F766E; border: 1px solid #99F6E4; }

.article-tags {
  display: flex;
  gap: 5px;
  margin-top: 5px;
  flex-wrap: wrap;
}

.article-tags span {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 4px;
  background: #F1F5F9;
  color: #64748B;
}

.source-pill {
  font-size: 11.5px;
  color: #475569;
  background: #F8FAFC;
  padding: 2px 8px;
  border-radius: 6px;
  border: 1px solid #E2E8F0;
}

.score-cell strong {
  font-size: 15px;
  font-weight: 850;
}

.text-emerald { color: #059669; }
.text-indigo { color: #4338CA; }
.text-amber { color: #D97706; }

.status-badge {
  font-size: 11px;
  font-weight: 750;
  padding: 2px 8px;
  border-radius: 9999px;
  white-space: nowrap;
}

.review-approved { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
.review-pending { background: #FFFBEB; color: #D97706; border: 1px solid #FDE68A; }
.review-not_submitted { background: #F1F5F9; color: #64748B; border: 1px solid #E2E8F0; }
.review-rejected { background: #FEF2F2; color: #DC2626; border: 1px solid #FECACA; }

.publish-published { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
.publish-unpublished { background: #F8FAFC; color: #94A3B8; border: 1px solid #E2E8F0; }

.recheck-checked { background: #EEF2FF; color: #4338CA; border: 1px solid #C7D2FE; }
.recheck-pending { background: #F8FAFC; color: #94A3B8; border: 1px solid #E2E8F0; }

.schema-badge {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 6px;
  font-weight: 700;
}

.schema-badge.yes { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
.schema-badge.no { background: #F8FAFC; color: #94A3B8; border: 1px solid #E2E8F0; }

.date-text {
  font-size: 11.5px;
  color: #64748B;
  white-space: nowrap;
}

.action-cell {
  text-align: right;
  white-space: nowrap;
}

.action-pill {
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 750;
  cursor: pointer;
  margin-left: 5px;
  border: 1px solid transparent;
  transition: all var(--lq-transition-fast);
}

.action-pill--primary {
  background: #F0FDFA;
  border-color: #CCFBF1;
  color: #0F766E;
}

.action-pill--primary:hover {
  background: #0F766E;
  color: #FFFFFF;
}

.action-pill--secondary {
  background: #F8FAFC;
  border-color: #E2E8F0;
  color: #475569;
}

.action-pill--secondary:hover {
  background: #E2E8F0;
  color: #0F172A;
}

.action-pill--teal {
  background: #ECFDF5;
  border-color: #A7F3D0;
  color: #059669;
}

.action-pill--teal:hover {
  background: #059669;
  color: #FFFFFF;
}

.action-pill--indigo {
  background: #EEF2FF;
  border-color: #C7D2FE;
  color: #4338CA;
}

.action-pill--indigo:hover {
  background: #4338CA;
  color: #FFFFFF;
}

.action-pill--danger {
  background: transparent;
  color: #94A3B8;
}

.action-pill--danger:hover {
  color: #DC2626;
  background: #FEF2F2;
}

.table-empty-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 42px 20px;
  text-align: center;
}

.empty-icon-box {
  width: 50px;
  height: 50px;
  border-radius: 14px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  font-size: 22px;
  display: grid;
  place-items: center;
  margin-bottom: 12px;
}

.table-empty-wrap strong {
  font-size: 14.5px;
  font-weight: 800;
  color: #0F172A;
  margin-bottom: 4px;
}

.table-empty-wrap p {
  color: #64748B;
  font-size: 12.5px;
  max-width: 440px;
  margin: 0;
  line-height: 1.6;
}

@media (max-width: 900px) {
  .filters {
    grid-template-columns: 1fr;
  }
}
</style>

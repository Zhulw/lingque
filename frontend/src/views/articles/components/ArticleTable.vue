<template>
  <section class="table-card">
    <div class="table-header">
      <div>
        <h2>文章资产</h2>
        <p>AI 生成、上传和人工创建的内容统一进入这里管理。</p>
      </div>
      <button class="ghost-btn" type="button" @click="$emit('refresh')">刷新</button>
    </div>

    <div class="filters">
      <input
        :value="modelValue.keyword"
        placeholder="按标题筛选"
        @input="updateFilter('keyword', ($event.target as HTMLInputElement).value)"
      />
      <select
        :value="modelValue.sourceType"
        @change="updateFilter('sourceType', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部来源</option>
        <option value="AI_GENERATION">AI 自动化文章</option>
        <option value="UPLOAD">上传的文章</option>
        <option value="MANUAL">手动创建</option>
      </select>
      <select
        :value="modelValue.reviewStatus"
        @change="updateFilter('reviewStatus', ($event.target as HTMLSelectElement).value)"
      >
        <option value="">全部审核状态</option>
        <option value="not_submitted">未提交</option>
        <option value="pending">待审核</option>
        <option value="approved">已审核</option>
        <option value="rejected">已驳回</option>
      </select>
      <button class="secondary-btn" type="button" @click="$emit('search')">查询</button>
    </div>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>文章标题</th>
            <th>来源</th>
            <th>审核评分</th>
            <th>审核状态</th>
            <th>发布状态</th>
            <th>回测状态</th>
            <th>负责人</th>
            <th>截止时间</th>
            <th>Schema</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="articles.length === 0">
            <td colspan="11" class="empty-cell">
              暂无文章列表数据。AI 创文保存成功后，后续会统一接入文章列表接口展示。
            </td>
          </tr>
          <tr v-for="item in articles" :key="item.id">
            <td>
              <div class="article-title">{{ item.title }}</div>
              <div class="article-tags">
                <span v-for="tag in item.tags || []" :key="tag">{{ tag }}</span>
              </div>
            </td>
            <td>{{ sourceLabel(item.sourceType) }}</td>
            <td>{{ item.qualityScore ?? '-' }}</td>
            <td>{{ reviewLabel(item.reviewStatus) }}</td>
            <td>{{ publishLabel(item.publishStatus) }}</td>
            <td>{{ recheckLabel(item.visibilityRecheckStatus) }}</td>
            <td>{{ item.assigneeName || (item.assigneeId ? '成员 #' + item.assigneeId : '-') }}</td>
            <td>{{ formatDate(item.dueDate) }}</td>
            <td>
              <span v-if="item.schemaJsonLd" class="schema-badge yes">已标记</span>
              <span v-else class="schema-badge no">未标记</span>
            </td>
            <td>{{ formatDate(item.createdAt) }}</td>
            <td>
              <button class="link-btn" type="button" @click="$emit('open', item.id, 'view')">查看</button>
              <button class="link-btn" type="button" @click="$emit('open', item.id, 'edit')">编辑</button>
              <button class="link-btn" type="button" @click="goToSchema(item)">
                {{ item.schemaJsonLd ? '查看 Schema' : '生成 Schema' }}
              </button>
              <button v-if="item.publishStatus === 'published'" class="link-btn" type="button" @click="$emit('recheck', item)">回测</button>
              <button v-if="item.publishStatus !== 'published'" class="link-btn" type="button" @click="$emit('publish', item)">发布</button>
              <button class="link-btn btn-delete" type="button" @click="$emit('delete', item)">删除</button>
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

function goToSchema(item: ArticleListItem) {
  router.push({ path: '/schema', query: { articleId: item.id } })
}
</script>

<style scoped>
.table-card {
  margin-top: 18px;
  padding: 24px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  width: 100%;
  box-sizing: border-box;
  min-height: 320px;
}

.table-header {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

h2,
p {
  margin: 0;
}

.table-header p {
  margin-top: 10px;
  color: #6b7280;
  line-height: 1.7;
}

.filters {
  display: grid;
  grid-template-columns: 1.4fr 1fr 1fr auto;
  gap: 12px;
  margin-bottom: 16px;
}

input,
select {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  background: #ffffff;
  color: #111827;
  font: inherit;
}

.table-wrap {
  overflow: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  background: #ffffff;
}

th,
td {
  padding: 14px 12px;
  border-bottom: 1px solid #e5e7eb;
  text-align: left;
  vertical-align: top;
  font-size: 14px;
}

th {
  color: #6b7280;
  font-size: 13px;
  background: #f9fafb;
}

.article-title {
  font-weight: 800;
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.article-tags span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #374151;
  font-size: 12px;
}

.empty-cell {
  padding: 34px;
  text-align: center;
  color: #6b7280;
}

.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 700;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

.link-btn {
  margin-right: 8px;
  background: transparent;
  color: #2563eb;
}

.link-btn.btn-delete {
  color: #ef4444;
}

.schema-badge {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}

.schema-badge.yes {
  background: #dcfce7;
  color: #166534;
}

.schema-badge.no {
  background: #f3f4f6;
  color: #6b7280;
}

@media (min-width: 1440px) {
  .filters {
    grid-template-columns: minmax(360px, 1.4fr) minmax(220px, 1fr) minmax(220px, 1fr) auto;
  }
}

@media (max-width: 900px) {
  .table-header {
    flex-direction: column;
  }

  .filters {
    grid-template-columns: 1fr;
  }
}
</style>

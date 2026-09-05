<template>
  <div class="audit-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-title-area">
        <div class="page-title-icon">🧾</div>
        <div>
          <h1>审计日志</h1>
          <p>记录租户内所有关键操作，包括请求来源、操作人、执行结果与耗时，满足合规审计需求</p>
        </div>
      </div>
      <div class="header-stats">
        <div class="header-stat">
          <strong>{{ total }}</strong>
          <span>日志总数</span>
        </div>
        <div class="header-stat">
          <strong>{{ moduleOptions.length }}</strong>
          <span>业务模块</span>
        </div>
        <div class="header-stat">
          <strong>{{ pageSize }}</strong>
          <span>每页条数</span>
        </div>
      </div>
    </div>

    <!-- 筛选栏 -->
    <section class="audit-card">
      <div class="filters">
        <select v-model="filters.module">
          <option value="">全部模块</option>
          <option v-for="m in moduleOptions" :key="m" :value="m">{{ moduleLabel(m) }}</option>
        </select>
        <input
          v-model="filters.operation"
          placeholder="按操作类型筛选，如 登录 / 发布 / 创建"
          @keyup.enter="loadLogs(1)"
        />
        <button class="secondary-btn" type="button" @click="loadLogs(1)">查询</button>
        <button class="ghost-btn" type="button" @click="resetFilters">重置</button>
        <button class="ghost-btn" type="button" @click="loadLogs()">刷新</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="logs.length === 0" class="empty">暂无操作日志。进行内容创建、发布、配置等操作后，这里会展示审计记录。</div>
      <p v-if="errorText" class="error-text">{{ errorText }}</p>

      <div v-if="logs.length > 0" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>时间</th>
              <th>操作人</th>
              <th>模块</th>
              <th>操作</th>
              <th>描述</th>
              <th>结果</th>
              <th>耗时</th>
              <th>来源 IP</th>
              <th>请求</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="log in logs" :key="log.id">
              <td class="nowrap">{{ formatDateTime(log.createdAt) }}</td>
              <td>
                <div class="user-cell">{{ log.username || '-' }}</div>
                <div class="muted" v-if="log.userId">#{{ log.userId }}</div>
              </td>
              <td><span class="module-badge">{{ moduleLabel(log.module) }}</span></td>
              <td class="op-cell">{{ log.operation }}</td>
              <td class="desc-cell" :title="log.description">{{ log.description || '-' }}</td>
              <td>
                <span
                  class="status-badge"
                  :class="(log.responseStatus ?? 200) < 400 ? 'ok' : 'err'"
                >{{ log.responseStatus ?? '-' }}</span>
              </td>
              <td class="nowrap">{{ log.executionTime != null ? log.executionTime + ' ms' : '-' }}</td>
              <td class="nowrap">{{ log.ipAddress || '-' }}</td>
              <td>
                <button class="link-btn" type="button" @click="toggleDetail(log.id)">
                  {{ expandedId === log.id ? '收起' : '详情' }}
                </button>
              </td>
            </tr>
            <tr v-if="expandedRow" class="detail-row">
              <td colspan="9">
                <div class="detail-grid">
                  <div>
                    <span>请求方法</span>
                    <code>{{ expandedRow.requestMethod || '-' }}</code>
                  </div>
                  <div>
                    <span>请求地址</span>
                    <code>{{ expandedRow.requestUrl || '-' }}</code>
                  </div>
                  <div class="wide">
                    <span>请求参数</span>
                    <code class="pre">{{ prettyParams(expandedRow.requestParams) }}</code>
                  </div>
                  <div class="wide">
                    <span>User-Agent</span>
                    <code class="pre">{{ expandedRow.userAgent || '-' }}</code>
                  </div>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 分页 -->
      <div v-if="total > 0" class="pagination">
        <button class="ghost-btn" type="button" :disabled="pageNo <= 1" @click="loadLogs(pageNo - 1)">上一页</button>
        <span>第 {{ pageNo }} / {{ totalPages }} 页 · 共 {{ total }} 条</span>
        <button class="ghost-btn" type="button" :disabled="pageNo >= totalPages" @click="loadLogs(pageNo + 1)">下一页</button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { getOperationLogs, type OperationLog } from '@/api/audit'

const logs = ref<OperationLog[]>([])
const loading = ref(false)
const errorText = ref('')
const pageNo = ref(1)
const pageSize = 10
const total = ref(0)
const expandedId = ref<number | string | null>(null)

const filters = reactive({
  module: '',
  operation: ''
})

const moduleOptions = ['AUTH', 'CONTENT', 'MONITORING', 'PUBLISH', 'USER', 'SETTINGS', 'INTEGRATION', 'SSO', 'PLAN', 'SYSTEM']

const moduleLabels: Record<string, string> = {
  AUTH: '认证',
  CONTENT: '内容',
  MONITORING: '监测',
  PUBLISH: '发布',
  USER: '用户',
  SETTINGS: '设置',
  INTEGRATION: '集成',
  SSO: '单点登录',
  PLAN: '监测计划',
  SYSTEM: '系统'
}

function moduleLabel(m: string) {
  return moduleLabels[m] || m
}

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

const expandedRow = computed(() => logs.value.find(l => String(l.id) === String(expandedId.value)) || null)

function toggleDetail(id: number | string) {
  expandedId.value = expandedId.value === id ? null : id
}

function prettyParams(params?: string) {
  if (!params) return '-'
  try {
    return JSON.stringify(JSON.parse(params), null, 2)
  } catch {
    return params
  }
}

function formatDateTime(value?: string) {
  if (!value) return '-'
  const d = new Date(value)
  if (isNaN(d.getTime())) return value.replace('T', ' ').slice(0, 19)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadLogs(page = pageNo.value) {
  loading.value = true
  errorText.value = ''
  try {
    const data = await getOperationLogs({
      pageNo: page,
      pageSize,
      module: filters.module || undefined,
      operation: filters.operation || undefined
    })
    logs.value = data.records || []
    total.value = data.total || 0
    pageNo.value = data.pageNo || page
    expandedId.value = null
  } catch (error: any) {
    errorText.value = error?.message || '加载审计日志失败'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.module = ''
  filters.operation = ''
  loadLogs(1)
}

onMounted(() => loadLogs(1))
</script>

<style scoped>
.audit-page {
  padding: 24px 28px 40px;
  max-width: 1280px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin-bottom: 22px;
  flex-wrap: wrap;
}

.page-title-area {
  display: flex;
  align-items: center;
  gap: 16px;
}

.page-title-icon {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  background: linear-gradient(135deg, #fde9ec, #e0e7ff);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
}

.page-title-area h1 {
  margin: 0;
  font-size: 24px;
}

.page-title-area p {
  margin: 6px 0 0;
  color: #6b7280;
  line-height: 1.6;
  max-width: 640px;
}

.header-stats {
  display: flex;
  gap: 14px;
}

.header-stat {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 14px 20px;
  text-align: center;
  min-width: 96px;
}

.header-stat strong {
  display: block;
  font-size: 22px;
  color: #2a1a12;
}

.header-stat span {
  font-size: 12px;
  color: #6b7280;
}

.audit-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  padding: 24px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.filters {
  display: grid;
  grid-template-columns: 200px 1fr auto auto auto;
  gap: 12px;
  margin-bottom: 18px;
  align-items: center;
}

input,
select {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  background: #ffffff;
  color: #2a1a12;
  font: inherit;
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
  background: #fde9ec;
  color: #1f2937;
}

.ghost-btn {
  padding: 12px 16px;
  background: #f3f4f6;
  color: #3b342b;
}

.ghost-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.link-btn {
  background: transparent;
  color: #be123c;
}

.empty {
  padding: 48px 24px;
  text-align: center;
  color: #6b7280;
}

.error-text {
  color: #ef4444;
  margin: 8px 0;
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
  padding: 12px 12px;
  border-bottom: 1px solid #e5e7eb;
  text-align: left;
  font-size: 13px;
  vertical-align: middle;
}

th {
  color: #6b7280;
  font-size: 12px;
  background: #f9fafb;
  white-space: nowrap;
}

.nowrap {
  white-space: nowrap;
}

.muted {
  color: #9ca3af;
  font-size: 12px;
}

.user-cell {
  font-weight: 700;
}

.module-badge {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 999px;
  background: #fde9ec;
  color: #4338ca;
  font-size: 12px;
  font-weight: 600;
}

.op-cell {
  font-weight: 600;
}

.desc-cell {
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-badge {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-badge.ok {
  background: #dcfce7;
  color: #166534;
}

.status-badge.err {
  background: #fee2e2;
  color: #b91c1c;
}

.detail-row td {
  background: #f9fafb;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 20px;
}

.detail-grid .wide {
  grid-column: span 2;
}

.detail-grid div > span {
  display: block;
  font-size: 12px;
  color: #6b7280;
  margin-bottom: 4px;
}

.detail-grid code {
  display: block;
  background: #f3f4f6;
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 12px;
  word-break: break-all;
}

.detail-grid code.pre {
  white-space: pre-wrap;
  max-height: 180px;
  overflow: auto;
}

.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 18px;
  color: #6b7280;
  font-size: 13px;
}

@media (max-width: 900px) {
  .filters {
    grid-template-columns: 1fr;
  }
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .detail-grid .wide {
    grid-column: span 1;
  }
}
</style>

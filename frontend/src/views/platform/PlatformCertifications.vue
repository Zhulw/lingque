<template>
  <main class="platform-certifications">
    <section class="review-hero">
      <div>
        <span class="review-hero__eyebrow">ENTERPRISE VERIFICATION</span>
        <h1>企业认证资料审核</h1>
        <p>核对企业主体信息与营业执照，审核结果将即时同步至企业工作台。</p>
      </div>
      <button type="button" :disabled="loading" @click="refreshAll">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M20 6v5h-5"></path>
          <path d="M4 18v-5h5"></path>
          <path d="M18.5 9A7 7 0 0 0 6.2 6.2L4 8"></path>
          <path d="M5.5 15A7 7 0 0 0 17.8 17.8L20 16"></path>
        </svg>
        {{ loading ? '刷新中' : '刷新数据' }}
      </button>
      <span class="review-hero__visual" aria-hidden="true">
        <i></i>
        <svg viewBox="0 0 24 24">
          <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z"></path>
          <path d="m9 12 2 2 4-5"></path>
        </svg>
      </span>
    </section>

    <section class="review-stats" aria-label="审核统计">
      <button
        v-for="item in statusOptions"
        :key="item.value"
        type="button"
        :class="[
          `is-${item.tone}`,
          { 'is-active': activeStatus === item.value }
        ]"
        @click="changeStatus(item.value)"
      >
        <span class="review-stats__icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path v-for="path in item.iconPaths" :key="path" :d="path"></path>
          </svg>
        </span>
        <span>
          <small>{{ item.label }}</small>
          <strong>{{ statsLoading ? '—' : stats[item.value] }}</strong>
          <em>{{ item.description }}</em>
        </span>
      </button>
    </section>

    <section class="review-panel">
      <header class="review-panel__header">
        <div>
          <h2>认证申请</h2>
          <p>当前筛选共 {{ total }} 条申请</p>
        </div>

        <div class="review-filters">
          <label class="review-search">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="7"></circle>
              <path d="m20 20-4-4"></path>
            </svg>
            <input
              v-model.trim="keywordInput"
              type="search"
              placeholder="搜索企业名称或统一社会信用代码"
              @keyup.enter="applySearch"
            />
            <button
              v-if="keywordInput"
              type="button"
              aria-label="清空搜索"
              @click="clearSearch"
            >
              ×
            </button>
          </label>
          <button class="review-search-button" type="button" @click="applySearch">
            查询
          </button>
        </div>
      </header>

      <div v-if="errorMessage" class="review-alert">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="12" r="9"></circle>
          <path d="M12 7v6M12 17h.01"></path>
        </svg>
        <span>{{ errorMessage }}</span>
        <button type="button" @click="loadRecords">重新加载</button>
      </div>

      <div class="review-table-shell">
        <table class="review-table">
          <thead>
            <tr>
              <th>企业主体</th>
              <th>企业空间</th>
              <th>提交人</th>
              <th>提交时间</th>
              <th>审核状态</th>
              <th>审核时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody v-if="loading">
            <tr v-for="index in 5" :key="index" class="review-table__skeleton">
              <td><i></i><span></span></td>
              <td><span></span></td>
              <td><span></span></td>
              <td><span></span></td>
              <td><span></span></td>
              <td><span></span></td>
              <td><span></span></td>
            </tr>
          </tbody>
          <tbody v-else-if="records.length">
            <tr v-for="record in records" :key="record.id || record.tenantId">
              <td>
                <div class="company-cell">
                  <span>{{ companyInitial(record.companyName) }}</span>
                  <div>
                    <strong>{{ record.companyName || '未填写企业名称' }}</strong>
                    <small>{{ record.unifiedSocialCreditCode || '—' }}</small>
                  </div>
                </div>
              </td>
              <td>
                <strong class="tenant-name">{{ record.tenantName || '—' }}</strong>
                <small class="tenant-id">空间 ID：{{ record.tenantId }}</small>
              </td>
              <td>
                <template v-if="record.submittedBy">
                  <strong class="submitter-name">{{ record.submittedBy }}</strong>
                  <small :class="['submitter-role', record.submitterRole === 'TENANT_ADMIN' ? 'is-admin' : 'is-member']">
                    {{ record.submitterRole === 'TENANT_ADMIN' ? '管理员' : '普通成员' }}
                  </small>
                </template>
                <span v-else class="text-muted">—</span>
              </td>
              <td>{{ formatDateTime(record.submittedAt) }}</td>
              <td>
                <span :class="['review-status', `is-${record.status.toLowerCase()}`]">
                  <i></i>
                  {{ statusLabel(record.status) }}
                </span>
              </td>
              <td>{{ formatDateTime(record.reviewedAt) }}</td>
              <td>
                <button class="review-action" type="button" @click="openReview(record)">
                  {{ record.status === 'PENDING' ? '查看并审核' : '查看详情' }}
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <path d="m9 6 6 6-6 6"></path>
                  </svg>
                </button>
                <button
                  v-if="record.status === 'APPROVED' && record.submitterRole === 'TENANT_MEMBER'"
                  class="review-action promote-action"
                  type="button"
                  :disabled="promoting === record.id"
                  @click="handlePromote(record)"
                >
                  {{ promoting === record.id ? '提升中...' : '提升为管理员' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>

        <div v-if="!loading && !records.length && !errorMessage" class="review-empty">
          <span>
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 3h7l4 4v14H7z"></path>
              <path d="M14 3v5h5"></path>
              <path d="M10 13h5M10 17h3"></path>
            </svg>
          </span>
          <strong>{{ emptyTitle }}</strong>
          <p>{{ emptyDescription }}</p>
        </div>
      </div>

      <footer v-if="total > 0" class="review-pagination">
        <span>第 {{ pageNo }} / {{ pageCount }} 页，共 {{ total }} 条</span>
        <div>
          <button type="button" :disabled="pageNo <= 1 || loading" @click="changePage(pageNo - 1)">
            上一页
          </button>
          <button
            type="button"
            :disabled="pageNo >= pageCount || loading"
            @click="changePage(pageNo + 1)"
          >
            下一页
          </button>
        </div>
      </footer>
    </section>

    <CertificationReviewDrawer
      :visible="drawerVisible"
      :record="selectedRecord"
      :processing="reviewing"
      :action-error="reviewError"
      @close="closeDrawer"
      @review="handleReview"
    />
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getEnterpriseCertificationsForReview,
  reviewEnterpriseCertification,
  promoteEnterpriseCertification,
  type EnterpriseCertification,
  type EnterpriseCertificationStatus
} from '@/api/certification'
import CertificationReviewDrawer, {
  type CertificationReviewPayload
} from './components/CertificationReviewDrawer.vue'

type ReviewStatusFilter = 'ALL' | Exclude<EnterpriseCertificationStatus, 'UNVERIFIED'>

const statusOptions: Array<{
  value: ReviewStatusFilter
  label: string
  description: string
  tone: string
  iconPaths: string[]
}> = [
  {
    value: 'PENDING',
    label: '待审核',
    description: '需要尽快处理',
    tone: 'warning',
    iconPaths: ['M12 7v5l3 2', 'M21 12a9 9 0 1 1-9-9 9 9 0 0 1 9 9Z']
  },
  {
    value: 'APPROVED',
    label: '已通过',
    description: '认证主体已生效',
    tone: 'success',
    iconPaths: ['M20 6 9 17l-5-5']
  },
  {
    value: 'REJECTED',
    label: '已驳回',
    description: '等待企业重新提交',
    tone: 'danger',
    iconPaths: ['M7 7l10 10', 'M17 7 7 17']
  },
  {
    value: 'ALL',
    label: '全部申请',
    description: '历史认证记录',
    tone: 'primary',
    iconPaths: ['M7 3h7l4 4v14H7z', 'M14 3v5h5', 'M10 13h5', 'M10 17h5']
  }
]

const stats = ref<Record<ReviewStatusFilter, number>>({
  ALL: 0,
  PENDING: 0,
  APPROVED: 0,
  REJECTED: 0
})
const statsLoading = ref(true)
const records = ref<EnterpriseCertification[]>([])
const activeStatus = ref<ReviewStatusFilter>('PENDING')
const pageNo = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(true)
const errorMessage = ref('')
const keywordInput = ref('')
const keyword = ref('')
const drawerVisible = ref(false)
const selectedRecord = ref<EnterpriseCertification | null>(null)
const reviewing = ref(false)
const reviewError = ref('')
const promoting = ref<string | null>(null)

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))
const emptyTitle = computed(() => {
  if (keyword.value) return '未找到匹配的认证申请'
  if (activeStatus.value === 'PENDING') return '当前没有待审核资料'
  return `暂无${statusOptions.find((item) => item.value === activeStatus.value)?.label || ''}记录`
})
const emptyDescription = computed(() => (
  keyword.value
    ? '请调整企业名称或统一社会信用代码后重新查询。'
    : '新的企业认证资料提交后会自动出现在这里。'
))

async function loadStats() {
  statsLoading.value = true
  try {
    const [all, pending, approved, rejected] = await Promise.all([
      getEnterpriseCertificationsForReview({ pageNo: 1, pageSize: 1 }),
      getEnterpriseCertificationsForReview({ pageNo: 1, pageSize: 1, status: 'PENDING' }),
      getEnterpriseCertificationsForReview({ pageNo: 1, pageSize: 1, status: 'APPROVED' }),
      getEnterpriseCertificationsForReview({ pageNo: 1, pageSize: 1, status: 'REJECTED' })
    ])
    stats.value = {
      ALL: all.total,
      PENDING: pending.total,
      APPROVED: approved.total,
      REJECTED: rejected.total
    }
  } catch {
    stats.value = { ALL: 0, PENDING: 0, APPROVED: 0, REJECTED: 0 }
  } finally {
    statsLoading.value = false
  }
}

async function loadRecords() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getEnterpriseCertificationsForReview({
      pageNo: pageNo.value,
      pageSize,
      status: activeStatus.value === 'ALL' ? undefined : activeStatus.value,
      keyword: keyword.value || undefined
    })
    records.value = result.records
    total.value = result.total
  } catch (error) {
    records.value = []
    total.value = 0
    errorMessage.value = error instanceof Error ? error.message : '认证申请加载失败'
  } finally {
    loading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadRecords(), loadStats()])
}

function changeStatus(status: ReviewStatusFilter) {
  if (activeStatus.value === status) return
  activeStatus.value = status
  pageNo.value = 1
  loadRecords()
}

function applySearch() {
  keyword.value = keywordInput.value
  pageNo.value = 1
  loadRecords()
}

function clearSearch() {
  keywordInput.value = ''
  keyword.value = ''
  pageNo.value = 1
  loadRecords()
}

function changePage(nextPage: number) {
  if (nextPage < 1 || nextPage > pageCount.value) return
  pageNo.value = nextPage
  loadRecords()
}

function openReview(record: EnterpriseCertification) {
  selectedRecord.value = record
  reviewError.value = ''
  drawerVisible.value = true
}

function closeDrawer() {
  if (reviewing.value) return
  drawerVisible.value = false
  reviewError.value = ''
}

async function handleReview(payload: CertificationReviewPayload) {
  reviewing.value = true
  reviewError.value = ''
  try {
    await reviewEnterpriseCertification(payload.id, {
      status: payload.status,
      rejectReason: payload.rejectReason
    })
    ElMessage.success(payload.status === 'APPROVED' ? '企业认证已通过' : '认证申请已驳回')
    drawerVisible.value = false
    selectedRecord.value = null
    await refreshAll()
  } catch (error) {
    reviewError.value = error instanceof Error ? error.message : '审核操作失败，请稍后重试'
  } finally {
    reviewing.value = false
  }
}

async function handlePromote(record: EnterpriseCertification) {
  const id = record.id
  if (!id) return
  if (!confirm(`确认将「${record.submittedBy}」提升为「${record.tenantName}」的租户管理员？`)) return

  promoting.value = id
  try {
    await promoteEnterpriseCertification(id)
    ElMessage.success(`已将 ${record.submittedBy} 提升为租户管理员`)
    await refreshAll()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '提升失败，请稍后重试')
  } finally {
    promoting.value = null
  }
}

function statusLabel(status: EnterpriseCertificationStatus) {
  return {
    UNVERIFIED: '未认证',
    PENDING: '待审核',
    APPROVED: '已通过',
    REJECTED: '已驳回'
  }[status]
}

function formatDateTime(value: string | null) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(date)
}

function companyInitial(name: string | null) {
  return (name || '企').slice(0, 1)
}

onMounted(refreshAll)
</script>

<style scoped>
.platform-certifications {
  min-height: 100%;
  display: grid;
  align-content: start;
  gap: 16px;
  box-sizing: border-box;
  padding: 24px 32px 40px;
  background: var(--lq-color-page);
  color: var(--lq-color-text);
}

.review-hero {
  position: relative;
  min-height: 142px;
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 24px 28px;
  overflow: hidden;
  box-sizing: border-box;
  border: 1px solid #dfe4ff;
  border-radius: var(--lq-radius-xl);
  background:
    radial-gradient(circle at 80% 25%, rgba(124, 92, 255, 0.14), transparent 23%),
    linear-gradient(118deg, #fff 0%, #f7f8ff 58%, #f1efff 100%);
  box-shadow: var(--lq-shadow-xs);
}

.review-hero > div,
.review-hero > button {
  position: relative;
  z-index: 2;
}

.review-hero__eyebrow {
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 760;
  letter-spacing: 0.16em;
}

.review-hero h1 {
  margin: 7px 0 8px;
  color: var(--lq-color-text);
  font-size: clamp(27px, 2.25vw, 34px);
  line-height: 1.15;
  letter-spacing: -0.035em;
}

.review-hero p {
  margin: 0;
  color: var(--lq-color-text-secondary);
  font-size: 13px;
  font-weight: 560;
}

.review-hero > button {
  min-height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-left: auto;
  padding: 0 15px;
  border: 1px solid #d8dded;
  border-radius: var(--lq-radius-md);
  background: rgba(255, 255, 255, 0.9);
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  font-weight: 680;
  cursor: pointer;
}

.review-hero > button:hover:not(:disabled) {
  border-color: var(--lq-color-primary);
  color: var(--lq-color-primary);
}

.review-hero > button:disabled {
  opacity: 0.65;
  cursor: wait;
}

.review-hero > button svg {
  width: 16px;
  height: 16px;
}

.review-hero__visual {
  position: absolute;
  z-index: 1;
  top: 50%;
  right: 205px;
  width: 120px;
  height: 120px;
  display: grid;
  place-items: center;
  transform: translateY(-50%);
  color: var(--lq-color-primary);
}

.review-hero__visual i {
  position: absolute;
  inset: 0;
  border: 1px solid rgba(79, 91, 255, 0.14);
  border-radius: 50%;
  box-shadow:
    0 0 0 18px rgba(79, 91, 255, 0.035),
    0 0 0 38px rgba(124, 92, 255, 0.025);
}

.review-hero__visual svg {
  width: 46px;
  height: 46px;
  padding: 13px;
  border-radius: 18px;
  background: linear-gradient(135deg, #fff, #eeedff);
  box-shadow: 0 14px 35px rgba(79, 91, 255, 0.15);
}

.review-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  overflow: hidden;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: #fff;
  box-shadow: var(--lq-shadow-xs);
}

.review-stats > button {
  min-height: 104px;
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 18px 20px;
  border: 0;
  border-right: 1px solid var(--lq-color-border);
  background: #fff;
  color: var(--lq-color-text);
  text-align: left;
  cursor: pointer;
  transition: background var(--lq-transition-fast);
}

.review-stats > button:last-child {
  border-right: 0;
}

.review-stats > button:hover,
.review-stats > button.is-active {
  background: #fafbff;
}

.review-stats > button.is-active {
  box-shadow: inset 0 3px 0 currentColor;
}

.review-stats__icon {
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  display: grid;
  place-items: center;
  border-radius: 12px;
}

.review-stats__icon svg {
  width: 20px;
  height: 20px;
}

.review-stats > button > span:last-child {
  min-width: 0;
  display: grid;
  grid-template-columns: auto 1fr;
  align-items: baseline;
  gap: 3px 8px;
}

.review-stats small {
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  font-weight: 650;
}

.review-stats strong {
  grid-row: 2;
  color: var(--lq-color-text);
  font-size: 25px;
  line-height: 1.1;
}

.review-stats em {
  grid-column: 2;
  grid-row: 2;
  overflow: hidden;
  color: var(--lq-color-text-muted);
  font-size: 10px;
  font-style: normal;
  white-space: nowrap;
}

.review-stats .is-warning {
  color: var(--lq-color-warning);
}

.review-stats .is-warning .review-stats__icon {
  background: var(--lq-color-warning-soft);
}

.review-stats .is-success {
  color: var(--lq-color-success);
}

.review-stats .is-success .review-stats__icon {
  background: var(--lq-color-success-soft);
}

.review-stats .is-danger {
  color: var(--lq-color-danger);
}

.review-stats .is-danger .review-stats__icon {
  background: var(--lq-color-danger-soft);
}

.review-stats .is-primary {
  color: var(--lq-color-primary);
}

.review-stats .is-primary .review-stats__icon {
  background: var(--lq-color-primary-soft);
}

.review-panel {
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: #fff;
  box-shadow: var(--lq-shadow-xs);
}

.review-panel__header {
  min-height: 76px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 14px 20px;
  box-sizing: border-box;
  border-bottom: 1px solid var(--lq-color-border);
}

.review-panel__header h2 {
  margin: 0 0 4px;
  font-size: 17px;
  letter-spacing: -0.02em;
}

.review-panel__header p {
  margin: 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.review-filters {
  display: flex;
  align-items: center;
  gap: 8px;
}

.review-search {
  width: min(370px, 36vw);
  height: 38px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 10px;
  border: 1px solid var(--lq-color-border);
  border-radius: 10px;
  background: #fff;
}

.review-search:focus-within {
  border-color: var(--lq-color-primary);
  box-shadow: 0 0 0 3px rgba(79, 91, 255, 0.09);
}

.review-search > svg {
  width: 16px;
  height: 16px;
  flex: 0 0 auto;
  color: var(--lq-color-text-muted);
}

.review-search input {
  min-width: 0;
  flex: 1;
  border: 0;
  outline: 0;
  color: var(--lq-color-text);
  font-size: 12px;
}

.review-search > button {
  padding: 0 3px;
  border: 0;
  background: transparent;
  color: var(--lq-color-text-muted);
  font-size: 18px;
  cursor: pointer;
}

.review-search-button {
  height: 38px;
  padding: 0 15px;
  border: 1px solid var(--lq-color-primary);
  border-radius: 10px;
  background: var(--lq-color-primary);
  color: #fff;
  font-size: 12px;
  font-weight: 680;
  cursor: pointer;
}

.review-alert {
  display: flex;
  align-items: center;
  gap: 9px;
  margin: 14px 20px 0;
  padding: 11px 13px;
  border: 1px solid #f0c5ca;
  border-radius: 10px;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
  font-size: 12px;
}

.review-alert svg {
  width: 17px;
  height: 17px;
}

.review-alert span {
  flex: 1;
}

.review-alert button {
  border: 0;
  background: transparent;
  color: inherit;
  font-weight: 700;
  cursor: pointer;
}

.review-table-shell {
  min-width: 0;
  overflow-x: auto;
}

.review-table {
  width: 100%;
  min-width: 920px;
  border-collapse: collapse;
  table-layout: fixed;
}

.review-table th,
.review-table td {
  padding: 14px 16px;
  border-bottom: 1px solid #edf0f5;
  text-align: left;
  vertical-align: middle;
}

.review-table th {
  background: #fafbfc;
  color: var(--lq-color-text-muted);
  font-size: 11px;
  font-weight: 680;
}

.review-table th:nth-child(1) { width: 27%; }
.review-table th:nth-child(2) { width: 16%; }
.review-table th:nth-child(3) { width: 14%; }
.review-table th:nth-child(4) { width: 11%; }
.review-table th:nth-child(5) { width: 14%; }
.review-table th:nth-child(6) { width: 13%; }

.review-table td {
  color: var(--lq-color-text-secondary);
  font-size: 11px;
}

.review-table tbody tr:hover {
  background: #fcfcff;
}

.company-cell {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 11px;
}

.company-cell > span {
  width: 35px;
  height: 35px;
  flex: 0 0 35px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--lq-color-primary-soft), #f1edff);
  color: var(--lq-color-primary);
  font-size: 13px;
  font-weight: 760;
}

.company-cell > div,
.tenant-name,
.tenant-id {
  min-width: 0;
}

.company-cell strong,
.company-cell small,
.tenant-name,
.tenant-id {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.company-cell strong,
.tenant-name {
  color: var(--lq-color-text);
  font-size: 12px;
  font-weight: 680;
}

.company-cell small,
.tenant-id {
  margin-top: 4px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.review-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 8px;
  border: 1px solid transparent;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 680;
  white-space: nowrap;
}

.review-status i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.review-status.is-pending {
  border-color: #f0d9a6;
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.review-status.is-approved {
  border-color: #bde7d8;
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.review-status.is-rejected {
  border-color: #f0c5ca;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.review-action {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 7px 9px;
  border: 1px solid #d8dded;
  border-radius: 9px;
  background: #fff;
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 680;
  cursor: pointer;
  white-space: nowrap;
}

.review-action:hover {
  border-color: var(--lq-color-primary);
  background: var(--lq-color-primary-soft);
}

.review-action svg {
  width: 13px;
  height: 13px;
}

.promote-action {
  background: var(--lq-color-primary-soft, #eef0ff);
  color: var(--lq-color-primary, #7c5cff);
  border-color: var(--lq-color-primary-border, #dfe4ff);
  margin-left: 6px;
}

.promote-action:hover {
  background: var(--lq-color-primary, #7c5cff);
  color: #fff;
}

.submitter-name {
  display: block;
  font-size: 13px;
  color: var(--lq-color-text);
}

.submitter-role {
  display: inline-block;
  margin-top: 3px;
  padding: 1px 7px;
  font-size: 10px;
  font-weight: 650;
  border-radius: 999px;
}

.submitter-role.is-member {
  background: #fef3c7;
  color: #92400e;
}

.submitter-role.is-admin {
  background: #d1fae5;
  color: #065f46;
}

.review-table__skeleton td > span,
.review-table__skeleton td > i {
  display: inline-block;
  height: 10px;
  border-radius: 999px;
  background: linear-gradient(90deg, #eff1f5 25%, #f7f8fa 50%, #eff1f5 75%);
  background-size: 200% 100%;
  animation: review-shimmer 1.3s infinite linear;
}

.review-table__skeleton td > span {
  width: 72%;
}

.review-table__skeleton td > i {
  width: 32px;
  height: 32px;
  margin-right: 9px;
  vertical-align: middle;
  border-radius: 9px;
}

@keyframes review-shimmer {
  to { background-position: -200% 0; }
}

.review-empty {
  min-height: 250px;
  display: grid;
  place-items: center;
  align-content: center;
  padding: 30px;
  text-align: center;
}

.review-empty > span {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  margin-bottom: 13px;
  border-radius: 16px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.review-empty svg {
  width: 25px;
  height: 25px;
}

.review-empty strong {
  font-size: 14px;
}

.review-empty p {
  margin: 7px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.review-pagination {
  min-height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 20px;
  border-top: 1px solid var(--lq-color-border);
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.review-pagination > div {
  display: flex;
  gap: 7px;
}

.review-pagination button {
  min-width: 68px;
  height: 32px;
  border: 1px solid var(--lq-color-border);
  border-radius: 9px;
  background: #fff;
  color: var(--lq-color-text-secondary);
  font-size: 11px;
  cursor: pointer;
}

.review-pagination button:hover:not(:disabled) {
  border-color: var(--lq-color-primary);
  color: var(--lq-color-primary);
}

.review-pagination button:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

@media (max-width: 1100px) {
  .review-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .review-stats > button:nth-child(2) {
    border-right: 0;
  }

  .review-stats > button:nth-child(-n + 2) {
    border-bottom: 1px solid var(--lq-color-border);
  }
}

@media (max-width: 760px) {
  .platform-certifications {
    padding: 16px;
  }

  .review-hero {
    min-height: 170px;
    align-items: flex-start;
    flex-direction: column;
    padding: 22px;
  }

  .review-hero > button {
    margin-left: 0;
  }

  .review-hero__visual {
    right: 28px;
  }

  .review-panel__header {
    align-items: flex-start;
    flex-direction: column;
  }

  .review-filters,
  .review-search {
    width: 100%;
  }

  .review-search {
    flex: 1;
  }
}

@media (max-width: 520px) {
  .review-stats {
    grid-template-columns: 1fr;
  }

  .review-stats > button {
    border-right: 0;
    border-bottom: 1px solid var(--lq-color-border);
  }

  .review-stats > button:last-child {
    border-bottom: 0;
  }
}
</style>

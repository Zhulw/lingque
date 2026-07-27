<template>
  <div v-if="visible && record" class="review-drawer-mask" @click.self="handleClose">
    <aside class="review-drawer" role="dialog" aria-modal="true" aria-label="企业认证审核">
      <header class="review-drawer__header">
        <div>
          <span>ENTERPRISE REVIEW</span>
          <h2>{{ record.companyName || '企业认证资料' }}</h2>
          <p>{{ record.unifiedSocialCreditCode || '未填写统一社会信用代码' }}</p>
        </div>
        <button type="button" aria-label="关闭审核详情" :disabled="processing" @click="handleClose">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M6 6l12 12M18 6 6 18"></path>
          </svg>
        </button>
      </header>

      <div class="review-drawer__body">
        <section class="license-preview">
          <header>
            <div>
              <strong>营业执照</strong>
              <small>{{ record.licenseFileName || '认证材料' }}</small>
            </div>
            <button
              v-if="licenseObjectUrl"
              type="button"
              @click="openLicenseInNewWindow"
            >
              新窗口查看
            </button>
          </header>

          <div class="license-preview__canvas">
            <div v-if="licenseLoading" class="license-preview__state">
              <span class="review-spinner"></span>
              <strong>正在读取认证材料</strong>
              <p>文件仅通过平台审核专用权限加载。</p>
            </div>

            <div v-else-if="licenseError" class="license-preview__state is-error">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <circle cx="12" cy="12" r="9"></circle>
                <path d="M12 7v6M12 17h.01"></path>
              </svg>
              <strong>认证材料加载失败</strong>
              <p>{{ licenseError }}</p>
              <button type="button" @click="loadLicense">重新加载</button>
            </div>

            <iframe
              v-else-if="previewKind === 'pdf' && licenseObjectUrl"
              :src="licenseObjectUrl"
              title="营业执照 PDF"
            ></iframe>

            <img
              v-else-if="licenseObjectUrl"
              :src="licenseObjectUrl"
              alt="企业营业执照"
            />
          </div>
        </section>

        <section class="review-information">
          <div class="review-information__heading">
            <div>
              <strong>企业主体信息</strong>
              <small>请与营业执照逐项核对</small>
            </div>
            <span :class="['review-drawer-status', `is-${record.status.toLowerCase()}`]">
              <i></i>
              {{ statusLabel }}
            </span>
          </div>

          <dl class="review-information__grid">
            <div class="is-wide">
              <dt>企业名称</dt>
              <dd>{{ display(record.companyName) }}</dd>
            </div>
            <div>
              <dt>统一社会信用代码</dt>
              <dd>{{ display(record.unifiedSocialCreditCode) }}</dd>
            </div>
            <div>
              <dt>法定代表人</dt>
              <dd>{{ display(record.legalRepresentative) }}</dd>
            </div>
            <div>
              <dt>企业类型</dt>
              <dd>{{ display(record.enterpriseType) }}</dd>
            </div>
            <div>
              <dt>注册资本</dt>
              <dd>{{ display(record.registeredCapital) }}</dd>
            </div>
            <div>
              <dt>成立日期</dt>
              <dd>{{ display(record.establishedDate) }}</dd>
            </div>
            <div>
              <dt>登记机关</dt>
              <dd>{{ display(record.registrationAuthority) }}</dd>
            </div>
            <div class="is-wide">
              <dt>注册地址</dt>
              <dd>{{ display(record.registeredAddress) }}</dd>
            </div>
            <div class="is-wide">
              <dt>经营范围</dt>
              <dd class="is-long">{{ display(record.businessScope) }}</dd>
            </div>
          </dl>

          <div class="review-meta">
            <div>
              <span>企业空间</span>
              <strong>{{ record.tenantName || '—' }}</strong>
              <small>ID：{{ record.tenantId }}</small>
            </div>
            <div>
              <span>提交时间</span>
              <strong>{{ formatDateTime(record.submittedAt) }}</strong>
            </div>
            <div>
              <span>审核时间</span>
              <strong>{{ formatDateTime(record.reviewedAt) }}</strong>
            </div>
          </div>

          <div v-if="record.status === 'REJECTED' && record.rejectReason" class="previous-reject">
            <strong>驳回原因</strong>
            <p>{{ record.rejectReason }}</p>
          </div>

          <div v-if="rejectMode" class="reject-editor">
            <div>
              <strong>填写驳回原因</strong>
              <span>{{ rejectReason.length }} / 500</span>
            </div>
            <textarea
              v-model.trim="rejectReason"
              maxlength="500"
              rows="4"
              placeholder="请明确说明不一致或缺失项，企业用户将看到此内容。"
            ></textarea>
            <p v-if="rejectError">{{ rejectError }}</p>
          </div>

          <div v-if="actionError" class="review-action-error">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="12" cy="12" r="9"></circle>
              <path d="M12 7v6M12 17h.01"></path>
            </svg>
            {{ actionError }}
          </div>
        </section>
      </div>

      <footer class="review-drawer__footer">
        <span v-if="record.status === 'PENDING'">
          审核后状态会立即同步，审核操作不可在当前页面撤回。
        </span>
        <span v-else>
          该申请已处理，当前仅支持查看审核资料。
        </span>

        <div v-if="record.status === 'PENDING'">
          <template v-if="rejectMode">
            <button type="button" :disabled="processing" @click="cancelReject">
              取消驳回
            </button>
            <button
              class="is-danger"
              type="button"
              :disabled="processing"
              @click="submitReject"
            >
              {{ processing ? '处理中...' : '确认驳回' }}
            </button>
          </template>
          <template v-else>
            <button
              class="is-danger-ghost"
              type="button"
              :disabled="processing"
              @click="rejectMode = true"
            >
              驳回申请
            </button>
            <button
              class="is-primary"
              type="button"
              :disabled="processing"
              @click="submitApprove"
            >
              {{ processing ? '处理中...' : '审核通过' }}
            </button>
          </template>
        </div>
        <div v-else>
          <button type="button" @click="handleClose">关闭</button>
        </div>
      </footer>
    </aside>
  </div>
</template>

<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import {
  getEnterpriseCertificationLicenseForReview,
  type EnterpriseCertification
} from '@/api/certification'

export interface CertificationReviewPayload {
  id: string
  status: 'APPROVED' | 'REJECTED'
  rejectReason?: string
}

const props = defineProps<{
  visible: boolean
  record: EnterpriseCertification | null
  processing: boolean
  actionError: string
}>()

const emit = defineEmits<{
  (event: 'close'): void
  (event: 'review', payload: CertificationReviewPayload): void
}>()

const licenseLoading = ref(false)
const licenseError = ref('')
const licenseObjectUrl = ref('')
const previewKind = ref<'image' | 'pdf'>('image')
const rejectMode = ref(false)
const rejectReason = ref('')
const rejectError = ref('')

const statusLabel = computed(() => ({
  UNVERIFIED: '未认证',
  PENDING: '待审核',
  APPROVED: '已通过',
  REJECTED: '已驳回'
}[props.record?.status || 'UNVERIFIED']))

function clearLicenseObjectUrl() {
  if (licenseObjectUrl.value) {
    URL.revokeObjectURL(licenseObjectUrl.value)
    licenseObjectUrl.value = ''
  }
}

async function loadLicense() {
  const id = props.record?.id
  if (!id) return

  clearLicenseObjectUrl()
  licenseLoading.value = true
  licenseError.value = ''

  try {
    const blob = await getEnterpriseCertificationLicenseForReview(id)
    const type = (blob.type || props.record?.licenseFileType || '').toLowerCase()
    previewKind.value = type.includes('pdf') ? 'pdf' : 'image'
    licenseObjectUrl.value = URL.createObjectURL(blob)
  } catch (error) {
    licenseError.value = error instanceof Error ? error.message : '请稍后重试'
  } finally {
    licenseLoading.value = false
  }
}

function openLicenseInNewWindow() {
  if (!licenseObjectUrl.value) return
  window.open(licenseObjectUrl.value, '_blank', 'noopener,noreferrer')
}

function handleClose() {
  if (props.processing) return
  emit('close')
}

async function submitApprove() {
  if (!props.record?.id) return
  try {
    await ElMessageBox.confirm(
      `确认通过“${props.record.companyName || '该企业'}”的实名认证？`,
      '确认审核通过',
      {
        confirmButtonText: '确认通过',
        cancelButtonText: '继续核对',
        type: 'success'
      }
    )
    emit('review', {
      id: props.record.id,
      status: 'APPROVED'
    })
  } catch {
    // User cancelled the confirmation.
  }
}

function cancelReject() {
  rejectMode.value = false
  rejectReason.value = ''
  rejectError.value = ''
}

function submitReject() {
  const id = props.record?.id
  if (!id) return

  const reason = rejectReason.value.trim()
  if (!reason) {
    rejectError.value = '请填写明确的驳回原因'
    return
  }
  if (reason.length > 500) {
    rejectError.value = '驳回原因不能超过 500 个字符'
    return
  }

  rejectError.value = ''
  emit('review', {
    id,
    status: 'REJECTED',
    rejectReason: reason
  })
}

function display(value: string | null) {
  return value || '—'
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

watch(
  () => [props.visible, props.record?.id] as const,
  ([visible]) => {
    rejectMode.value = false
    rejectReason.value = ''
    rejectError.value = ''
    if (visible) {
      loadLicense()
    } else {
      clearLicenseObjectUrl()
    }
  },
  { immediate: true }
)

onUnmounted(clearLicenseObjectUrl)
</script>

<style scoped>
.review-drawer-mask {
  position: fixed;
  z-index: 1200;
  inset: 0;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.38);
  backdrop-filter: blur(3px);
}

.review-drawer {
  width: min(1120px, 92vw);
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #fff;
  color: var(--lq-color-text);
  box-shadow: -30px 0 70px rgba(15, 23, 42, 0.2);
  animation: review-drawer-in 180ms ease-out;
}

@keyframes review-drawer-in {
  from { transform: translateX(30px); opacity: 0; }
}

.review-drawer svg {
  display: block;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.review-drawer__header {
  min-height: 82px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 16px 22px;
  box-sizing: border-box;
  border-bottom: 1px solid var(--lq-color-border);
}

.review-drawer__header span {
  color: var(--lq-color-primary);
  font-size: 9px;
  font-weight: 760;
  letter-spacing: 0.16em;
}

.review-drawer__header h2 {
  margin: 4px 0 3px;
  font-size: 20px;
  line-height: 1.2;
  letter-spacing: -0.025em;
}

.review-drawer__header p {
  margin: 0;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.review-drawer__header > button {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  padding: 0;
  border: 1px solid var(--lq-color-border);
  border-radius: 10px;
  background: #fff;
  color: var(--lq-color-text-secondary);
  cursor: pointer;
}

.review-drawer__header > button:hover:not(:disabled) {
  border-color: var(--lq-color-primary);
  color: var(--lq-color-primary);
}

.review-drawer__header > button svg {
  width: 17px;
  height: 17px;
}

.review-drawer__body {
  min-height: 0;
  flex: 1;
  display: grid;
  grid-template-columns: minmax(400px, 0.95fr) minmax(460px, 1.05fr);
  overflow: hidden;
  background: #f7f8fb;
}

.license-preview,
.review-information {
  min-height: 0;
  overflow-y: auto;
}

.license-preview {
  display: flex;
  flex-direction: column;
  padding: 20px;
  border-right: 1px solid var(--lq-color-border);
}

.license-preview > header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.license-preview > header > div {
  min-width: 0;
}

.license-preview > header strong,
.license-preview > header small {
  display: block;
}

.license-preview > header strong {
  font-size: 13px;
}

.license-preview > header small {
  max-width: 320px;
  margin-top: 3px;
  overflow: hidden;
  color: var(--lq-color-text-muted);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.license-preview > header button {
  padding: 7px 10px;
  border: 1px solid var(--lq-color-border);
  border-radius: 8px;
  background: #fff;
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 650;
  cursor: pointer;
}

.license-preview__canvas {
  min-height: 480px;
  flex: 1;
  display: grid;
  place-items: center;
  overflow: hidden;
  border: 1px solid #dfe3eb;
  border-radius: 14px;
  background:
    linear-gradient(45deg, #eef0f4 25%, transparent 25%),
    linear-gradient(-45deg, #eef0f4 25%, transparent 25%),
    linear-gradient(45deg, transparent 75%, #eef0f4 75%),
    linear-gradient(-45deg, transparent 75%, #eef0f4 75%),
    #f7f8fa;
  background-position: 0 0, 0 10px, 10px -10px, -10px 0;
  background-size: 20px 20px;
}

.license-preview__canvas img {
  max-width: 100%;
  max-height: calc(100vh - 180px);
  display: block;
  object-fit: contain;
}

.license-preview__canvas iframe {
  width: 100%;
  height: 100%;
  min-height: 580px;
  border: 0;
  background: #fff;
}

.license-preview__state {
  max-width: 300px;
  display: grid;
  place-items: center;
  padding: 32px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.92);
  text-align: center;
}

.review-spinner {
  width: 28px;
  height: 28px;
  margin-bottom: 13px;
  border: 3px solid #dfe2ff;
  border-top-color: var(--lq-color-primary);
  border-radius: 50%;
  animation: review-spin 0.8s linear infinite;
}

@keyframes review-spin {
  to { transform: rotate(360deg); }
}

.license-preview__state > svg {
  width: 30px;
  height: 30px;
  margin-bottom: 12px;
  color: var(--lq-color-danger);
}

.license-preview__state strong {
  font-size: 13px;
}

.license-preview__state p {
  margin: 7px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 10px;
  line-height: 1.6;
}

.license-preview__state button {
  margin-top: 12px;
  padding: 7px 12px;
  border: 1px solid var(--lq-color-primary);
  border-radius: 8px;
  background: var(--lq-color-primary);
  color: #fff;
  font-size: 10px;
  cursor: pointer;
}

.review-information {
  padding: 20px 22px 28px;
  background: #fff;
}

.review-information__heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 15px;
}

.review-information__heading strong,
.review-information__heading small {
  display: block;
}

.review-information__heading strong {
  font-size: 14px;
}

.review-information__heading small {
  margin-top: 4px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.review-drawer-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 9px;
  border: 1px solid transparent;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 680;
}

.review-drawer-status i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.review-drawer-status.is-pending {
  border-color: #f0d9a6;
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.review-drawer-status.is-approved {
  border-color: #bde7d8;
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.review-drawer-status.is-rejected {
  border-color: #f0c5ca;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.review-information__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  margin: 0;
  overflow: hidden;
  border: 1px solid var(--lq-color-border);
  border-radius: 12px;
}

.review-information__grid > div {
  min-width: 0;
  padding: 11px 13px;
  border-right: 1px solid var(--lq-color-border);
  border-bottom: 1px solid var(--lq-color-border);
}

.review-information__grid > div:nth-child(even),
.review-information__grid > div.is-wide {
  border-right: 0;
}

.review-information__grid > div.is-wide {
  grid-column: 1 / -1;
}

.review-information__grid > div:last-child {
  border-bottom: 0;
}

.review-information__grid dt {
  margin-bottom: 5px;
  color: var(--lq-color-text-muted);
  font-size: 9px;
  font-weight: 600;
}

.review-information__grid dd {
  margin: 0;
  color: var(--lq-color-text);
  font-size: 11px;
  font-weight: 620;
  line-height: 1.55;
  word-break: break-word;
}

.review-information__grid dd.is-long {
  max-height: 104px;
  overflow-y: auto;
  color: var(--lq-color-text-secondary);
  font-weight: 520;
}

.review-meta {
  display: grid;
  grid-template-columns: 1.15fr 1fr 1fr;
  gap: 9px;
  margin-top: 12px;
}

.review-meta > div {
  min-width: 0;
  padding: 10px 11px;
  border-radius: 10px;
  background: var(--lq-color-surface-soft);
}

.review-meta span,
.review-meta strong,
.review-meta small {
  display: block;
}

.review-meta span {
  color: var(--lq-color-text-muted);
  font-size: 9px;
}

.review-meta strong {
  margin-top: 5px;
  overflow: hidden;
  color: var(--lq-color-text);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.review-meta small {
  margin-top: 3px;
  color: var(--lq-color-text-muted);
  font-size: 9px;
}

.previous-reject,
.reject-editor,
.review-action-error {
  margin-top: 12px;
  padding: 11px 12px;
  border-radius: 10px;
}

.previous-reject {
  border: 1px solid #f0c5ca;
  background: var(--lq-color-danger-soft);
}

.previous-reject strong {
  color: var(--lq-color-danger);
  font-size: 10px;
}

.previous-reject p {
  margin: 5px 0 0;
  color: #9f3440;
  font-size: 10px;
  line-height: 1.6;
}

.reject-editor {
  border: 1px solid #f0c5ca;
  background: #fff8f9;
}

.reject-editor > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.reject-editor strong {
  color: var(--lq-color-danger);
  font-size: 11px;
}

.reject-editor span {
  color: var(--lq-color-text-muted);
  font-size: 9px;
}

.reject-editor textarea {
  width: 100%;
  resize: vertical;
  box-sizing: border-box;
  padding: 10px 11px;
  border: 1px solid #e4b9bf;
  border-radius: 9px;
  background: #fff;
  color: var(--lq-color-text);
  font-size: 11px;
  line-height: 1.6;
  outline: 0;
}

.reject-editor textarea:focus {
  border-color: var(--lq-color-danger);
  box-shadow: 0 0 0 3px rgba(223, 77, 90, 0.08);
}

.reject-editor > p {
  margin: 6px 0 0;
  color: var(--lq-color-danger);
  font-size: 10px;
}

.review-action-error {
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid #f0c5ca;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
  font-size: 10px;
}

.review-action-error svg {
  width: 16px;
  height: 16px;
}

.review-drawer__footer {
  min-height: 70px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 12px 20px;
  box-sizing: border-box;
  border-top: 1px solid var(--lq-color-border);
  background: #fff;
}

.review-drawer__footer > span {
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.review-drawer__footer > div {
  display: flex;
  gap: 8px;
}

.review-drawer__footer button {
  min-width: 88px;
  height: 38px;
  padding: 0 14px;
  border: 1px solid var(--lq-color-border);
  border-radius: 10px;
  background: #fff;
  color: var(--lq-color-text-secondary);
  font-size: 11px;
  font-weight: 680;
  cursor: pointer;
}

.review-drawer__footer button:disabled {
  opacity: 0.6;
  cursor: wait;
}

.review-drawer__footer button.is-primary {
  border-color: var(--lq-color-primary);
  background: var(--lq-color-primary);
  color: #fff;
}

.review-drawer__footer button.is-danger {
  border-color: var(--lq-color-danger);
  background: var(--lq-color-danger);
  color: #fff;
}

.review-drawer__footer button.is-danger-ghost {
  border-color: #efc3c8;
  color: var(--lq-color-danger);
}

@media (max-width: 920px) {
  .review-drawer {
    width: 96vw;
  }

  .review-drawer__body {
    display: block;
    overflow-y: auto;
  }

  .license-preview,
  .review-information {
    overflow: visible;
  }

  .license-preview {
    min-height: 520px;
    border-right: 0;
    border-bottom: 1px solid var(--lq-color-border);
  }
}

@media (max-width: 640px) {
  .review-drawer {
    width: 100vw;
  }

  .review-information__grid,
  .review-meta {
    grid-template-columns: 1fr;
  }

  .review-information__grid > div {
    grid-column: 1 / -1;
    border-right: 0;
  }

  .review-drawer__footer {
    align-items: stretch;
    flex-direction: column;
  }

  .review-drawer__footer > div,
  .review-drawer__footer button {
    width: 100%;
  }
}
</style>

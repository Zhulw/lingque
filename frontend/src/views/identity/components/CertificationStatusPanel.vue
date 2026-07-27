<template>
  <div class="certification-status">
    <template v-if="certification.status === 'UNVERIFIED'">
      <section class="onboarding-card">
        <div class="onboarding-card__main">
          <span class="onboarding-icon">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z" />
              <path d="M9 12h6M12 9v6" />
            </svg>
          </span>
          <span class="section-kicker">ENTERPRISE IDENTITY</span>
          <h2>完成认证，建立可信企业主体</h2>
          <p>
            提交营业执照与主体信息，由平台人工核验。认证通过后，企业主体信息将作为工作台的可信身份基础。
          </p>

          <button
            v-if="canSubmit"
            class="primary-button"
            type="button"
            @click="$emit('start')"
          >
            开始企业认证
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m9 18 6-6-6-6" />
            </svg>
          </button>
          <div v-else class="permission-notice">
            当前账号可查看认证状态，请联系企业管理员提交认证资料。
          </div>
        </div>

        <aside class="onboarding-card__aside">
          <h3>认证前请准备</h3>
          <ul class="material-list">
            <li>
              <span>01</span>
              <div>
                <strong>企业营业执照</strong>
                <p>彩色原件照片或扫描件，信息完整清晰。</p>
              </div>
            </li>
            <li>
              <span>02</span>
              <div>
                <strong>企业主体信息</strong>
                <p>名称、信用代码、法人、地址与经营范围。</p>
              </div>
            </li>
            <li>
              <span>03</span>
              <div>
                <strong>管理员账号</strong>
                <p>仅本企业 TENANT_ADMIN 可以提交认证。</p>
              </div>
            </li>
          </ul>
        </aside>
      </section>

      <section class="process-card">
        <header>
          <div>
            <span class="section-kicker">VERIFICATION PROCESS</span>
            <h2>认证流程</h2>
          </div>
          <span class="process-time">预计 1–2 个工作日</span>
        </header>
        <div class="process-steps">
          <div v-for="(step, index) in processSteps" :key="step.title" class="process-step">
            <span class="process-step__number">{{ index + 1 }}</span>
            <div>
              <strong>{{ step.title }}</strong>
              <p>{{ step.desc }}</p>
            </div>
            <i v-if="index < processSteps.length - 1"></i>
          </div>
        </div>
      </section>
    </template>

    <template v-else>
      <section :class="['state-card', `state-card--${certification.status.toLowerCase()}`]">
        <div class="state-card__icon">
          <svg v-if="certification.status === 'APPROVED'" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z" />
            <path d="m9 12 2 2 4-5" />
          </svg>
          <svg v-else-if="certification.status === 'PENDING'" viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 7v5l3 2" />
          </svg>
          <svg v-else viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 7v6M12 17h.01" />
          </svg>
        </div>
        <div class="state-card__content">
          <span class="section-kicker">{{ stateCopy.kicker }}</span>
          <h2>{{ stateCopy.title }}</h2>
          <p>{{ stateCopy.description }}</p>
          <div v-if="certification.status === 'REJECTED'" class="reject-reason">
            <span>驳回原因</span>
            <strong>{{ certification.rejectReason || '认证资料未通过平台审核，请核对后重新提交。' }}</strong>
          </div>
        </div>
        <div class="state-card__meta">
          <span>{{ stateDateLabel }}</span>
          <strong>{{ stateDate }}</strong>
          <button
            v-if="certification.status === 'REJECTED' && canSubmit"
            class="primary-button"
            type="button"
            @click="$emit('start')"
          >
            修改并重新提交
          </button>
        </div>
      </section>

      <section class="subject-card">
        <header class="subject-card__header">
          <div>
            <span class="section-kicker">VERIFIED SUBJECT</span>
            <h2>认证主体信息</h2>
          </div>
          <span v-if="certification.status === 'APPROVED'" class="verified-mark">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m7 12 3 3 7-7" />
            </svg>
            灵雀认证
          </span>
        </header>

        <div class="subject-grid">
          <div
            v-for="item in subjectFields"
            :key="item.label"
            :class="item.span ? `span-${item.span}` : undefined"
          >
            <span>{{ item.label }}</span>
            <strong>{{ item.value || '--' }}</strong>
          </div>
        </div>

        <div class="business-scope">
          <span>经营范围</span>
          <p>{{ certification.businessScope || '--' }}</p>
        </div>
      </section>

      <section class="material-card">
        <div class="material-file">
          <span class="material-file__icon">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M6 3h9l4 4v14H6V3Z" />
              <path d="M15 3v5h4M9 13h7M9 17h5" />
            </svg>
          </span>
          <div>
            <span>认证材料</span>
            <strong>{{ certification.licenseFileName || '营业执照' }}</strong>
            <p>{{ fileTypeText }} · 已安全保存</p>
          </div>
        </div>
        <button
          class="secondary-button"
          type="button"
          :disabled="!certification.licenseDownloadUrl"
          @click="$emit('view-license')"
        >
          查看认证材料
        </button>
      </section>

      <p v-if="certification.status === 'APPROVED'" class="readonly-note">
        认证主体信息为只读数据。如企业名称、法定代表人等发生变更，请联系平台客服申请重新认证。
      </p>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { EnterpriseCertification } from '@/api/certification'

const props = defineProps<{
  certification: EnterpriseCertification
  canSubmit: boolean
}>()

defineEmits<{
  (event: 'start'): void
  (event: 'view-license'): void
}>()

const processSteps = [
  { title: '填写主体信息', desc: '依据营业执照如实填写企业登记信息。' },
  { title: '提交认证材料', desc: '上传清晰、完整且在有效期内的执照。' },
  { title: '平台人工审核', desc: '核对主体信息与企业空间的一致性。' },
  { title: '认证完成', desc: '通过后展示只读的认证主体信息。' }
]

const stateCopy = computed(() => {
  if (props.certification.status === 'APPROVED') {
    return {
      kicker: 'IDENTITY VERIFIED',
      title: '企业实名认证已完成',
      description: '企业主体信息已通过平台核验，并作为当前工作台的可信身份基础。'
    }
  }
  if (props.certification.status === 'REJECTED') {
    return {
      kicker: 'ACTION REQUIRED',
      title: '认证资料需要修改',
      description: '本次提交未通过审核，请根据驳回原因核对材料后重新提交。'
    }
  }
  return {
    kicker: 'UNDER REVIEW',
    title: '认证资料审核中',
    description: '平台正在核验企业主体与营业执照信息，审核期间无需重复提交。'
  }
})

const subjectFields = computed(() => [
  { label: '企业名称', value: props.certification.companyName, span: 2 },
  { label: '统一社会信用代码', value: props.certification.unifiedSocialCreditCode },
  { label: '法定代表人', value: props.certification.legalRepresentative },
  { label: '企业类型', value: props.certification.enterpriseType },
  { label: '注册资本', value: props.certification.registeredCapital || '--' },
  { label: '成立日期', value: formatDate(props.certification.establishedDate) },
  { label: '登记机关', value: props.certification.registrationAuthority, span: 2 },
  { label: '注册地址', value: props.certification.registeredAddress, span: 3 }
])

const stateDateLabel = computed(() => (
  props.certification.status === 'PENDING' ? '提交时间' : '审核时间'
))

const stateDate = computed(() => formatDateTime(
  props.certification.status === 'PENDING'
    ? props.certification.submittedAt
    : props.certification.reviewedAt
))

const fileTypeText = computed(() => {
  const fileType = String(props.certification.licenseFileType || '').toUpperCase()
  return fileType ? `${fileType} 文件` : '认证文件'
})

function formatDate(value?: string | null) {
  if (!value) return '--'
  const date = new Date(`${value}T00:00:00`)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).format(date)
}

function formatDateTime(value?: string | null) {
  if (!value) return '--'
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
</script>

<style scoped>
.certification-status {
  display: grid;
  gap: 16px;
}

.onboarding-card,
.process-card,
.state-card,
.subject-card,
.material-card {
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
}

.onboarding-card {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(310px, 0.75fr);
  overflow: hidden;
}

.onboarding-card__main {
  padding: 34px 36px;
}

.onboarding-icon {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  margin-bottom: 20px;
  border: 1px solid #dfe4ff;
  border-radius: 15px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.onboarding-icon svg,
.state-card__icon svg,
.material-file__icon svg {
  width: 25px;
  height: 25px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.section-kicker {
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 780;
  letter-spacing: 0.15em;
}

.onboarding-card h2,
.process-card h2,
.state-card h2,
.subject-card h2 {
  margin: 7px 0 0;
  color: var(--lq-color-text);
  font-size: 20px;
  line-height: 1.3;
}

.onboarding-card__main > p {
  max-width: 690px;
  margin: 12px 0 24px;
  color: var(--lq-color-text-secondary);
  font-size: 13px;
  line-height: 1.8;
}

.primary-button,
.secondary-button {
  min-height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  padding: 0 15px;
  border-radius: var(--lq-radius-md);
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: transform var(--lq-transition-fast), box-shadow var(--lq-transition-fast);
}

.primary-button {
  border: 1px solid var(--lq-color-primary);
  background: var(--lq-color-primary);
  color: #fff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.18);
}

.primary-button:hover { transform: translateY(-1px); }

.primary-button svg {
  width: 16px;
  height: 16px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.permission-notice {
  display: inline-flex;
  padding: 11px 13px;
  border: 1px solid #dfe5ef;
  border-radius: var(--lq-radius-md);
  background: var(--lq-color-surface-soft);
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.onboarding-card__aside {
  padding: 32px;
  border-left: 1px solid var(--lq-color-border);
  background:
    radial-gradient(circle at 100% 0, rgba(79, 91, 255, 0.09), transparent 28%),
    var(--lq-color-surface-soft);
}

.onboarding-card__aside h3 {
  margin: 0 0 20px;
  color: var(--lq-color-text);
  font-size: 14px;
}

.material-list {
  display: grid;
  gap: 18px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.material-list li {
  display: grid;
  grid-template-columns: 30px 1fr;
  gap: 11px;
}

.material-list li > span {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border: 1px solid #dfe4ff;
  border-radius: 9px;
  background: #fff;
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 800;
}

.material-list strong {
  display: block;
  color: var(--lq-color-text);
  font-size: 12px;
}

.material-list p {
  margin: 4px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
  line-height: 1.55;
}

.process-card {
  padding: 25px 28px 27px;
}

.process-card header,
.subject-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.process-time {
  padding: 7px 10px;
  border-radius: 999px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 700;
}

.process-steps {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0;
  margin-top: 25px;
}

.process-step {
  position: relative;
  display: grid;
  grid-template-columns: 34px 1fr;
  gap: 11px;
  padding-right: 24px;
}

.process-step__number {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border: 1px solid #dfe4ff;
  border-radius: 10px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 800;
}

.process-step strong {
  display: block;
  color: var(--lq-color-text);
  font-size: 12px;
}

.process-step p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
  line-height: 1.55;
}

.process-step > i {
  position: absolute;
  top: 16px;
  right: 10px;
  width: 18px;
  height: 1px;
  background: #dce2ee;
}

.process-step > i::after {
  content: "";
  position: absolute;
  top: -3px;
  right: 0;
  width: 6px;
  height: 6px;
  border-top: 1px solid #b9c2d1;
  border-right: 1px solid #b9c2d1;
  transform: rotate(45deg);
}

.state-card {
  display: grid;
  grid-template-columns: 58px minmax(0, 1fr) auto;
  align-items: center;
  gap: 18px;
  padding: 24px 26px;
}

.state-card--approved { border-color: #caeadf; }
.state-card--pending { border-color: #f0dfb9; }
.state-card--rejected { border-color: #f0cfd3; }

.state-card__icon {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  border-radius: 15px;
}

.state-card--approved .state-card__icon {
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.state-card--pending .state-card__icon {
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.state-card--rejected .state-card__icon {
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.state-card__content > p {
  margin: 7px 0 0;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  line-height: 1.65;
}

.state-card__meta {
  min-width: 170px;
  display: grid;
  justify-items: end;
  gap: 5px;
}

.state-card__meta > span {
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.state-card__meta > strong {
  color: var(--lq-color-text-secondary);
  font-size: 12px;
}

.state-card__meta .primary-button { margin-top: 8px; }

.reject-reason {
  display: grid;
  gap: 5px;
  margin-top: 13px;
  padding: 10px 12px;
  border-radius: var(--lq-radius-sm);
  background: var(--lq-color-danger-soft);
}

.reject-reason span {
  color: var(--lq-color-danger);
  font-size: 10px;
  font-weight: 700;
}

.reject-reason strong {
  color: #9c3340;
  font-size: 12px;
  line-height: 1.6;
}

.subject-card {
  padding: 26px 28px 28px;
}

.verified-mark {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 10px;
  border: 1px solid #bde7d8;
  border-radius: 999px;
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
  font-size: 11px;
  font-weight: 800;
}

.verified-mark svg {
  width: 14px;
  height: 14px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.subject-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0;
  margin-top: 24px;
  border-top: 1px solid var(--lq-color-border);
  border-left: 1px solid var(--lq-color-border);
}

.subject-grid > div {
  min-height: 88px;
  display: grid;
  align-content: center;
  gap: 8px;
  padding: 15px 18px;
  border-right: 1px solid var(--lq-color-border);
  border-bottom: 1px solid var(--lq-color-border);
}

.subject-grid > div.span-2 { grid-column: span 2; }
.subject-grid > div.span-3 { grid-column: span 3; }

.subject-grid span,
.business-scope > span,
.material-file span {
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.subject-grid strong {
  color: var(--lq-color-text);
  font-size: 13px;
  line-height: 1.55;
  overflow-wrap: anywhere;
}

.business-scope {
  padding: 17px 18px;
  border: 1px solid var(--lq-color-border);
  border-top: 0;
}

.business-scope p {
  margin: 8px 0 0;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  line-height: 1.75;
}

.material-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 20px 22px;
}

.material-file {
  display: flex;
  align-items: center;
  gap: 13px;
}

.material-file__icon {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.material-file strong {
  display: block;
  margin-top: 3px;
  color: var(--lq-color-text);
  font-size: 13px;
}

.material-file p {
  margin: 3px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.secondary-button {
  border: 1px solid var(--lq-color-border-strong);
  background: #fff;
  color: var(--lq-color-text);
}

.secondary-button:not(:disabled):hover {
  transform: translateY(-1px);
  border-color: #bdc5ff;
}

.secondary-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.readonly-note {
  margin: -2px 4px 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
  line-height: 1.65;
}

@media (max-width: 980px) {
  .onboarding-card { grid-template-columns: 1fr; }
  .onboarding-card__aside {
    border-top: 1px solid var(--lq-color-border);
    border-left: 0;
  }
  .process-steps { grid-template-columns: repeat(2, 1fr); gap: 22px; }
  .process-step > i { display: none; }
  .subject-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 680px) {
  .onboarding-card__main,
  .onboarding-card__aside,
  .subject-card { padding: 22px; }
  .process-card { padding: 22px; }
  .process-steps { grid-template-columns: 1fr; }
  .state-card { grid-template-columns: 48px 1fr; padding: 20px; }
  .state-card__icon { width: 44px; height: 44px; }
  .state-card__meta {
    grid-column: 1 / -1;
    width: 100%;
    justify-items: start;
    padding-top: 14px;
    border-top: 1px solid var(--lq-color-border);
  }
  .subject-grid { grid-template-columns: 1fr; }
  .subject-grid > div.span-2,
  .subject-grid > div.span-3 { grid-column: span 1; }
  .material-card { align-items: stretch; flex-direction: column; }
  .secondary-button { width: 100%; }
}
</style>

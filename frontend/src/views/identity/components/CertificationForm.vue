<template>
  <form class="certification-form" @submit.prevent="handleSubmit">
    <header class="form-header">
      <div>
        <span class="section-kicker">CERTIFICATION APPLICATION</span>
        <h2>{{ isResubmission ? '修改企业认证资料' : '提交企业认证资料' }}</h2>
        <p>请严格按照营业执照填写。带 <b>*</b> 的项目为必填项。</p>
      </div>
      <button class="close-button" type="button" aria-label="关闭表单" @click="$emit('cancel')">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="m6 6 12 12M18 6 6 18" />
        </svg>
      </button>
    </header>

    <div v-if="errorMessage" class="form-error">{{ errorMessage }}</div>

    <section class="form-section">
      <div class="form-section__heading">
        <span>01</span>
        <div>
          <h3>企业登记信息</h3>
          <p>以下信息应与营业执照保持完全一致。</p>
        </div>
      </div>

      <div class="form-grid">
        <label class="field field--wide">
          <span>企业名称 <b>*</b></span>
          <input v-model.trim="form.companyName" maxlength="128" placeholder="请输入营业执照上的企业名称" />
        </label>

        <label class="field">
          <span>统一社会信用代码 <b>*</b></span>
          <input
            v-model.trim="form.unifiedSocialCreditCode"
            maxlength="18"
            placeholder="18 位统一社会信用代码"
            @input="normalizeCreditCode"
          />
        </label>

        <label class="field">
          <span>法定代表人 <b>*</b></span>
          <input v-model.trim="form.legalRepresentative" maxlength="64" placeholder="请输入法定代表人姓名" />
        </label>

        <label class="field">
          <span>企业类型 <b>*</b></span>
          <select v-model="form.enterpriseType">
            <option value="" disabled>请选择企业类型</option>
            <option v-for="item in enterpriseTypes" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label class="field">
          <span>注册资本</span>
          <input v-model.trim="form.registeredCapital" maxlength="64" placeholder="例如：1000 万元人民币" />
        </label>

        <label class="field">
          <span>成立日期 <b>*</b></span>
          <input v-model="form.establishedDate" type="date" :max="today" />
        </label>

        <label class="field">
          <span>登记机关 <b>*</b></span>
          <input v-model.trim="form.registrationAuthority" maxlength="128" placeholder="请输入登记机关" />
        </label>

        <label class="field field--wide">
          <span>注册地址 <b>*</b></span>
          <input v-model.trim="form.registeredAddress" maxlength="255" placeholder="请输入营业执照登记住所" />
        </label>

        <label class="field field--wide">
          <span>经营范围 <b>*</b></span>
          <textarea
            v-model.trim="form.businessScope"
            maxlength="4000"
            rows="5"
            placeholder="请输入营业执照上的完整经营范围"
          ></textarea>
          <small>{{ form.businessScope.length }}/4000</small>
        </label>
      </div>
    </section>

    <section class="form-section">
      <div class="form-section__heading">
        <span>02</span>
        <div>
          <h3>营业执照</h3>
          <p>支持 JPG、PNG、WEBP 或 PDF，单个文件不超过 20MB。</p>
        </div>
      </div>

      <label :class="['upload-zone', { 'has-file': selectedFile || existingFileName }]">
        <input
          ref="fileInput"
          type="file"
          accept=".jpg,.jpeg,.png,.webp,.pdf,image/jpeg,image/png,image/webp,application/pdf"
          @change="handleFileChange"
        />
        <span class="upload-zone__icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 16V4M7 9l5-5 5 5" />
            <path d="M5 14v5h14v-5" />
          </svg>
        </span>
        <template v-if="selectedFile">
          <strong>{{ selectedFile.name }}</strong>
          <p>{{ formatFileSize(selectedFile.size) }} · 点击可重新选择</p>
        </template>
        <template v-else-if="existingFileName">
          <strong>{{ existingFileName }}</strong>
          <p>当前认证材料 · 点击可替换</p>
        </template>
        <template v-else>
          <strong>点击选择营业执照文件</strong>
          <p>请确保边缘完整、文字清晰、无反光或遮挡</p>
        </template>
      </label>
    </section>

    <footer class="form-footer">
      <p>
        提交即表示你确认以上信息真实有效。平台仅将认证材料用于主体核验，并按租户权限隔离保存。
      </p>
      <div>
        <button class="secondary-button" type="button" :disabled="submitting" @click="$emit('cancel')">
          取消
        </button>
        <button class="primary-button" type="submit" :disabled="submitting">
          <span v-if="submitting" class="loading-dot"></span>
          {{ submitting ? '正在提交…' : '提交平台审核' }}
        </button>
      </div>
    </footer>
  </form>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type {
  EnterpriseCertification,
  EnterpriseCertificationSubmitRequest
} from '@/api/certification'

export interface CertificationFormSubmitPayload {
  data: Omit<EnterpriseCertificationSubmitRequest, 'licenseFileId'> & {
    licenseFileId?: string
  }
  file: File | null
}

const props = defineProps<{
  initialValue: EnterpriseCertification
  submitting: boolean
  serverError?: string
}>()

const emit = defineEmits<{
  (event: 'submit', payload: CertificationFormSubmitPayload): void
  (event: 'cancel'): void
}>()

const enterpriseTypes = [
  '有限责任公司',
  '股份有限公司',
  '个人独资企业',
  '合伙企业',
  '外商投资企业',
  '其他企业'
]

const today = new Date().toISOString().slice(0, 10)
const selectedFile = ref<File | null>(null)
const existingFileName = ref('')
const existingLicenseFileId = ref<string | undefined>()
const localError = ref('')
const errorMessage = ref('')
const isResubmission = ref(false)

const form = reactive({
  companyName: '',
  unifiedSocialCreditCode: '',
  legalRepresentative: '',
  enterpriseType: '',
  registeredCapital: '',
  establishedDate: '',
  registeredAddress: '',
  businessScope: '',
  registrationAuthority: ''
})

watch(
  () => props.initialValue,
  (value) => {
    form.companyName = value.companyName || ''
    form.unifiedSocialCreditCode = value.unifiedSocialCreditCode || ''
    form.legalRepresentative = value.legalRepresentative || ''
    form.enterpriseType = value.enterpriseType || ''
    form.registeredCapital = value.registeredCapital || ''
    form.establishedDate = value.establishedDate || ''
    form.registeredAddress = value.registeredAddress || ''
    form.businessScope = value.businessScope || ''
    form.registrationAuthority = value.registrationAuthority || ''
    existingFileName.value = value.licenseFileName || ''
    existingLicenseFileId.value = value.licenseFileId || undefined
    selectedFile.value = null
    localError.value = ''
    isResubmission.value = value.status === 'REJECTED'
  },
  { immediate: true }
)

watch(
  [localError, () => props.serverError],
  ([local, server]) => {
    errorMessage.value = local || server || ''
  },
  { immediate: true }
)

function normalizeCreditCode(event: Event) {
  const input = event.target as HTMLInputElement
  form.unifiedSocialCreditCode = input.value.toUpperCase().replace(/\s+/g, '')
}

function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  const extension = file.name.split('.').pop()?.toLowerCase()
  if (!extension || !['jpg', 'jpeg', 'png', 'webp', 'pdf'].includes(extension)) {
    localError.value = '营业执照仅支持 JPG、PNG、WEBP 或 PDF 格式'
    input.value = ''
    return
  }
  if (file.size > 20 * 1024 * 1024) {
    localError.value = '营业执照文件不能超过 20MB'
    input.value = ''
    return
  }

  selectedFile.value = file
  localError.value = ''
}

function handleSubmit() {
  const requiredFields: Array<[string, string]> = [
    [form.companyName, '请填写企业名称'],
    [form.unifiedSocialCreditCode, '请填写统一社会信用代码'],
    [form.legalRepresentative, '请填写法定代表人'],
    [form.enterpriseType, '请选择企业类型'],
    [form.establishedDate, '请选择成立日期'],
    [form.registrationAuthority, '请填写登记机关'],
    [form.registeredAddress, '请填写注册地址'],
    [form.businessScope, '请填写经营范围']
  ]

  const emptyField = requiredFields.find(([value]) => !value)
  if (emptyField) {
    localError.value = emptyField[1]
    scrollToTop()
    return
  }

  if (!/^[0-9A-HJ-NPQRTUWXY]{18}$/.test(form.unifiedSocialCreditCode)) {
    localError.value = '统一社会信用代码格式不正确'
    scrollToTop()
    return
  }

  if (form.establishedDate > today) {
    localError.value = '成立日期不能晚于当前日期'
    scrollToTop()
    return
  }

  if (!selectedFile.value && !existingLicenseFileId.value) {
    localError.value = '请上传营业执照'
    scrollToTop()
    return
  }

  localError.value = ''
  emit('submit', {
    data: {
      companyName: form.companyName.trim(),
      unifiedSocialCreditCode: form.unifiedSocialCreditCode.trim(),
      legalRepresentative: form.legalRepresentative.trim(),
      enterpriseType: form.enterpriseType,
      registeredCapital: form.registeredCapital.trim(),
      establishedDate: form.establishedDate,
      registeredAddress: form.registeredAddress.trim(),
      businessScope: form.businessScope.trim(),
      registrationAuthority: form.registrationAuthority.trim(),
      licenseFileId: existingLicenseFileId.value
    },
    file: selectedFile.value
  })
}

function scrollToTop() {
  const element = document.querySelector('.workspace-main')
  element?.scrollTo({ top: 0, behavior: 'smooth' })
}

function formatFileSize(size: number) {
  if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}
</script>

<style scoped>
.certification-form {
  overflow: hidden;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
}

.form-header,
.form-footer {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding: 24px 28px;
}

.form-header {
  border-bottom: 1px solid var(--lq-color-border);
  background:
    radial-gradient(circle at 95% 0, rgba(79, 91, 255, 0.08), transparent 26%),
    var(--lq-color-surface-soft);
}

.section-kicker {
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 780;
  letter-spacing: 0.15em;
}

.form-header h2 {
  margin: 7px 0 6px;
  color: var(--lq-color-text);
  font-size: 21px;
}

.form-header p,
.form-section__heading p,
.form-footer > p {
  margin: 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
  line-height: 1.65;
}

.form-header b,
.field b { color: var(--lq-color-danger); }

.close-button {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  border: 1px solid var(--lq-color-border);
  border-radius: 10px;
  background: #fff;
  color: var(--lq-color-text-muted);
  cursor: pointer;
}

.close-button:hover {
  border-color: #bdc5ff;
  color: var(--lq-color-primary);
}

.close-button svg,
.upload-zone__icon svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.form-error {
  margin: 20px 28px 0;
  padding: 11px 13px;
  border: 1px solid #f0c5ca;
  border-radius: var(--lq-radius-sm);
  background: var(--lq-color-danger-soft);
  color: #a33642;
  font-size: 12px;
  font-weight: 650;
}

.form-section {
  padding: 28px;
  border-bottom: 1px solid var(--lq-color-border);
}

.form-section__heading {
  display: grid;
  grid-template-columns: 35px 1fr;
  gap: 12px;
  margin-bottom: 22px;
}

.form-section__heading > span {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid #dfe4ff;
  border-radius: 10px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 800;
}

.form-section__heading h3 {
  margin: 0 0 4px;
  color: var(--lq-color-text);
  font-size: 14px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px 20px;
}

.field {
  position: relative;
  display: grid;
  gap: 8px;
}

.field--wide { grid-column: 1 / -1; }

.field > span {
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  font-weight: 650;
}

.field input,
.field select,
.field textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid var(--lq-color-border-strong);
  border-radius: var(--lq-radius-sm);
  outline: none;
  background: #fff;
  color: var(--lq-color-text);
  font: inherit;
  font-size: 13px;
  transition: border-color var(--lq-transition-fast), box-shadow var(--lq-transition-fast);
}

.field input,
.field select {
  min-height: 42px;
  padding: 0 12px;
}

.field textarea {
  min-height: 118px;
  resize: vertical;
  padding: 11px 12px 26px;
  line-height: 1.7;
}

.field input:focus,
.field select:focus,
.field textarea:focus {
  border-color: #9da7ff;
  box-shadow: 0 0 0 3px rgba(79, 91, 255, 0.09);
}

.field input::placeholder,
.field textarea::placeholder { color: #aab2c1; }

.field small {
  position: absolute;
  right: 11px;
  bottom: 8px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.upload-zone {
  min-height: 150px;
  display: grid;
  place-items: center;
  align-content: center;
  gap: 7px;
  padding: 22px;
  border: 1px dashed #bfc7d8;
  border-radius: var(--lq-radius-md);
  background: var(--lq-color-surface-soft);
  text-align: center;
  cursor: pointer;
  transition: border-color var(--lq-transition-fast), background var(--lq-transition-fast);
}

.upload-zone:hover,
.upload-zone.has-file {
  border-color: #9da7ff;
  background: #f7f7ff;
}

.upload-zone input { display: none; }

.upload-zone__icon {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  margin-bottom: 3px;
  border-radius: 12px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.upload-zone strong {
  color: var(--lq-color-text);
  font-size: 13px;
}

.upload-zone p {
  margin: 0;
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.form-footer {
  align-items: center;
  background: var(--lq-color-surface-soft);
}

.form-footer > p { max-width: 620px; }
.form-footer > div {
  display: flex;
  flex: 0 0 auto;
  gap: 10px;
}

.primary-button,
.secondary-button {
  min-height: 40px;
  padding: 0 16px;
  border-radius: var(--lq-radius-md);
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}

.primary-button {
  border: 1px solid var(--lq-color-primary);
  background: var(--lq-color-primary);
  color: #fff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.18);
}

.secondary-button {
  border: 1px solid var(--lq-color-border-strong);
  background: #fff;
  color: var(--lq-color-text);
}

.primary-button:disabled,
.secondary-button:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.loading-dot {
  width: 12px;
  height: 12px;
  display: inline-block;
  margin-right: 6px;
  border: 2px solid rgba(255, 255, 255, 0.45);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
  vertical-align: -2px;
}

@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 720px) {
  .form-header,
  .form-section,
  .form-footer { padding: 22px; }
  .form-grid { grid-template-columns: 1fr; }
  .field--wide { grid-column: auto; }
  .form-footer {
    align-items: stretch;
    flex-direction: column;
  }
  .form-footer > div { width: 100%; }
  .form-footer button { flex: 1; }
}
</style>

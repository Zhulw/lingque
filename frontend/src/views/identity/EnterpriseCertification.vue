<template>
  <main class="enterprise-certification-page">
    <CertificationHero
      :status="certification.status"
      :can-submit="(authStore.isTenantAdmin || authStore.isTenantMember) && !formVisible"
      @action="openForm"
    />

    <div v-if="notice" class="page-notice page-notice--success">
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="m6 12 4 4 8-8" />
      </svg>
      {{ notice }}
    </div>

    <section v-if="loading" class="loading-panel">
      <span class="loading-spinner"></span>
      <div>
        <strong>正在读取企业认证状态</strong>
        <p>请稍候，系统正在同步当前企业空间信息。</p>
      </div>
    </section>

    <section v-else-if="loadError" class="error-panel">
      <span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v6M12 17h.01" />
        </svg>
      </span>
      <div>
        <strong>认证状态暂时无法读取</strong>
        <p>{{ loadError }}</p>
      </div>
      <button type="button" @click="loadCertification">重新加载</button>
    </section>

    <CertificationForm
      v-else-if="formVisible"
      :initial-value="certification"
      :submitting="submitting"
      :server-error="submitError"
      @submit="handleSubmit"
      @cancel="closeForm"
    />

    <CertificationStatusPanel
      v-else
      :certification="certification"
      :can-submit="authStore.isTenantAdmin || authStore.isTenantMember"
      @start="openForm"
      @view-license="viewLicense"
    />
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  getCurrentEnterpriseCertification,
  submitEnterpriseCertification,
  type EnterpriseCertification
} from '@/api/certification'
import { getFileObjectUrl, uploadFile } from '@/api/file'
import { useAuthStore } from '@/stores/auth'
import CertificationForm, {
  type CertificationFormSubmitPayload
} from './components/CertificationForm.vue'
import CertificationHero from './components/CertificationHero.vue'
import CertificationStatusPanel from './components/CertificationStatusPanel.vue'

const authStore = useAuthStore()
const loading = ref(true)
const submitting = ref(false)
const formVisible = ref(false)
const loadError = ref('')
const submitError = ref('')
const notice = ref('')

const certification = ref<EnterpriseCertification>({
  id: null,
  tenantId: '',
  tenantName: '',
  companyName: null,
  unifiedSocialCreditCode: null,
  legalRepresentative: null,
  enterpriseType: null,
  registeredCapital: null,
  establishedDate: null,
  registeredAddress: null,
  businessScope: null,
  registrationAuthority: null,
  licenseFileId: null,
  licenseFileName: null,
  licenseFileType: null,
  licenseDownloadUrl: null,
  licenseThumbnailUrl: null,
  status: 'UNVERIFIED',
  rejectReason: null,
  submittedBy: null,
  submitterRole: null,
  submittedAt: null,
  reviewedAt: null,
  createdAt: null,
  updatedAt: null
})

async function loadCertification() {
  loading.value = true
  loadError.value = ''
  try {
    certification.value = await getCurrentEnterpriseCertification()
  } catch (error) {
    loadError.value = error instanceof Error ? error.message : '请稍后重试'
  } finally {
    loading.value = false
  }
}

function openForm() {
  if (!authStore.isTenantAdmin && !authStore.isTenantMember) return
  if (!['UNVERIFIED', 'REJECTED'].includes(certification.value.status)) return
  notice.value = ''
  submitError.value = ''
  formVisible.value = true
}

function closeForm() {
  if (submitting.value) return
  formVisible.value = false
  submitError.value = ''
}

async function handleSubmit(payload: CertificationFormSubmitPayload) {
  submitting.value = true
  submitError.value = ''

  try {
    let licenseFileId = payload.data.licenseFileId
    if (payload.file) {
      const uploaded = await uploadFile(payload.file)
      licenseFileId = String(uploaded.id)
    }
    if (!licenseFileId) {
      throw new Error('请上传营业执照')
    }

    certification.value = await submitEnterpriseCertification({
      ...payload.data,
      licenseFileId
    })
    formVisible.value = false
    notice.value = '认证资料已提交，平台将在 1–2 个工作日内完成审核。'
    scrollContentTop()
  } catch (error) {
    submitError.value = error instanceof Error ? error.message : '认证资料提交失败，请稍后重试'
    scrollContentTop()
  } finally {
    submitting.value = false
  }
}

async function viewLicense() {
  const url = certification.value.licenseDownloadUrl
  if (!url) return

  const preview = window.open('', '_blank')
  try {
    const objectUrl = await getFileObjectUrl(url)
    if (preview) {
      preview.location.href = objectUrl
    } else {
      const link = document.createElement('a')
      link.href = objectUrl
      link.target = '_blank'
      link.click()
    }
    window.setTimeout(() => URL.revokeObjectURL(objectUrl), 60_000)
  } catch (error) {
    preview?.close()
    submitError.value = error instanceof Error ? error.message : '认证材料读取失败'
  }
}

function scrollContentTop() {
  document.querySelector('.workspace-main')?.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(loadCertification)
</script>

<style scoped>
.enterprise-certification-page {
  min-height: 100%;
  display: grid;
  align-content: start;
  gap: 16px;
  box-sizing: border-box;
  padding: 24px 32px 40px;
  background: var(--lq-color-page);
  color: var(--lq-color-text);
}

.page-notice,
.loading-panel,
.error-panel {
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-md);
  background: #fff;
  box-shadow: var(--lq-shadow-xs);
}

.page-notice {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 12px 14px;
  font-size: 12px;
  font-weight: 650;
}

.page-notice--success {
  border-color: #bde7d8;
  background: var(--lq-color-success-soft);
  color: #15803d;
}

.page-notice svg {
  width: 16px;
  height: 16px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.loading-panel,
.error-panel {
  min-height: 210px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 28px;
}

.loading-panel strong,
.error-panel strong {
  display: block;
  color: var(--lq-color-text);
  font-size: 14px;
}

.loading-panel p,
.error-panel p {
  margin: 6px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 12px;
}

.loading-spinner {
  width: 26px;
  height: 26px;
  border: 3px solid #e4e7ff;
  border-top-color: var(--lq-color-primary);
  border-radius: 50%;
  animation: spin 0.75s linear infinite;
}

.error-panel > span {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.error-panel svg {
  width: 23px;
  height: 23px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.error-panel button {
  min-height: 38px;
  margin-left: 12px;
  padding: 0 14px;
  border: 1px solid var(--lq-color-border-strong);
  border-radius: var(--lq-radius-sm);
  background: #fff;
  color: var(--lq-color-text);
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 760px) {
  .enterprise-certification-page {
    padding: 18px 16px 32px;
  }

  .error-panel {
    align-items: flex-start;
    flex-direction: column;
  }

  .error-panel button { margin-left: 0; }
}
</style>

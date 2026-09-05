<template>
  <div class="page-head">
    <div>
      <span>RUN REPORT</span>
      <h1>{{ overview?.name || '检测报告' }}</h1>
      <p>
        {{ overview?.brandName || '-' }} · {{ overview?.industry || '-' }}
        <template v-if="overview?.region">
          · <b class="region-tag">{{ regionName(overview.region) }}</b>
        </template>
      </p>
    </div>

    <div class="page-actions">
      <button class="btn btn-soft" type="button" @click="emit('back')">
        返回列表
      </button>

      <button class="btn btn-soft" type="button" :disabled="exporting === 'pdf'" @click="onExportPdf">
        {{ exporting === 'pdf' ? '导出中...' : '导出 PDF' }}
      </button>

      <button class="btn btn-soft" type="button" :disabled="exporting === 'excel'" @click="onExportExcel">
        {{ exporting === 'excel' ? '导出中...' : '导出 Excel' }}
      </button>

      <button class="btn btn-dark" type="button" :disabled="sharing" @click="onShare">
        {{ sharing ? '生成中...' : '分享报告' }}
      </button>

      <button class="btn btn-dark" type="button" :disabled="loading" @click="emit('refresh')">
        {{ loading ? '刷新中...' : '刷新报告' }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { VisibilityRunReport } from '@/api/visibility'
import { regionName } from '@/api/visibility'
import { exportReportPdf, exportReportExcel, generateReportShareLink } from '@/api/report'
import { notifySuccess, notifyError } from '@/utils/feedback'

const props = defineProps<{
  overview?: VisibilityRunReport['overview'] | null
  loading?: boolean
  runId?: number | string | null
}>()

const emit = defineEmits<{
  back: []
  refresh: []
}>()

const exporting = ref<'pdf' | 'excel' | ''>('')
const sharing = ref(false)

function triggerDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}

async function onExportPdf() {
  if (!props.runId) return
  exporting.value = 'pdf'
  try {
    const blob = await exportReportPdf(props.runId)
    triggerDownload(blob, `report_${props.runId}.pdf`)
    notifySuccess('PDF 报告已导出')
  } catch (error) {
    notifyError(error, 'PDF 导出失败')
  } finally {
    exporting.value = ''
  }
}

async function onExportExcel() {
  if (!props.runId) return
  exporting.value = 'excel'
  try {
    const blob = await exportReportExcel(props.runId)
    triggerDownload(blob, `report_${props.runId}.xlsx`)
    notifySuccess('Excel 报告已导出')
  } catch (error) {
    notifyError(error, 'Excel 导出失败')
  } finally {
    exporting.value = ''
  }
}

async function onShare() {
  if (!props.runId) return
  sharing.value = true
  try {
    const { link } = await generateReportShareLink(props.runId)
    const fullUrl = `${window.location.origin}${link}`
    await navigator.clipboard.writeText(fullUrl)
    notifySuccess('分享链接已复制到剪贴板')
  } catch (error) {
    notifyError(error, '生成分享链接失败')
  } finally {
    sharing.value = false
  }
}
</script>

<style scoped>
.region-tag {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--lq-color-primary-soft, #fde9ec);
  color: var(--lq-color-primary, #be123c);
  font-weight: 600;
}
</style>

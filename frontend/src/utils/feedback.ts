import { ElMessage, ElMessageBox } from 'element-plus'

type ConfirmTone = 'warning' | 'error' | 'info' | 'success'

export function getErrorMessage(error: unknown, fallback: string) {
  if (typeof error === 'string' && error.trim()) return error

  const candidate = error as {
    message?: string
    response?: {
      data?: {
        message?: string
      }
    }
  }

  return candidate?.response?.data?.message || candidate?.message || fallback
}

export function notifySuccess(message: string) {
  ElMessage.success({ message, showClose: true })
}

export function notifyInfo(message: string) {
  ElMessage.info({ message, showClose: true })
}

export function notifyError(error: unknown, fallback: string) {
  ElMessage.error({
    message: getErrorMessage(error, fallback),
    showClose: true,
    duration: 5000
  })
}

export async function confirmAction(
  message: string,
  options: {
    title?: string
    confirmButtonText?: string
    cancelButtonText?: string
    tone?: ConfirmTone
  } = {}
) {
  try {
    await ElMessageBox.confirm(message, options.title || '确认操作', {
      confirmButtonText: options.confirmButtonText || '确认',
      cancelButtonText: options.cancelButtonText || '取消',
      type: options.tone || 'warning',
      closeOnClickModal: false,
      distinguishCancelAndClose: true,
      autofocus: false
    })
    return true
  } catch {
    return false
  }
}

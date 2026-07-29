import { onBeforeUnmount, type Ref } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { confirmAction } from '@/utils/feedback'

export function useUnsavedChangesGuard(
  dirty: Ref<boolean>,
  message = '当前页面还有未保存的修改，确定要离开吗？'
) {
  function handleBeforeUnload(event: BeforeUnloadEvent) {
    if (!dirty.value) return
    event.preventDefault()
    event.returnValue = ''
  }

  onBeforeRouteLeave(async () => {
    if (!dirty.value) return true
    return confirmAction(message, {
      title: '尚未保存',
      confirmButtonText: '离开页面',
      tone: 'warning'
    })
  })

  window.addEventListener('beforeunload', handleBeforeUnload)
  onBeforeUnmount(() => {
    window.removeEventListener('beforeunload', handleBeforeUnload)
  })
}

import { computed, ref } from 'vue'
import {
  createMedia,
  deleteMedia,
  getMediaPage,
  updateMedia,
  type MediaCategory,
  type MediaCreateRequest,
  type MediaOutlet
} from '@/api/media'
import { createDefaultMediaForm, mediaToForm, splitTags } from '../utils'
import { notifyError } from '@/utils/feedback'

export function useMediaPage() {
  const mediaList = ref<MediaOutlet[]>([])
  const loading = ref(true)
  const searchKeyword = ref('')
  const filterCategory = ref('')
  const editingMedia = ref<MediaOutlet | null>(null)
  const saving = ref(false)
  const tagsInput = ref('')
  const form = ref<MediaCreateRequest>(createDefaultMediaForm())

  const stats = computed(() => {
    const total = mediaList.value.length
    const available = mediaList.value.filter((m) => m.isAvailable).length
    const paidOfficial = mediaList.value.filter((m) => m.category === 'PAID_OFFICIAL').length
    const thirdParty = mediaList.value.filter((m) => m.category === 'THIRD_PARTY').length
    const commercial = mediaList.value.filter((m) => m.category === 'COMMERCIAL').length
    const selfMedia = mediaList.value.filter((m) => m.category === 'SELF_MEDIA').length
    return { total, available, paidOfficial, thirdParty, commercial, selfMedia }
  })

  async function loadMedia() {
    loading.value = true

    try {
      const result = await getMediaPage({
        pageNo: 1,
        pageSize: 50,
        category: (filterCategory.value || undefined) as MediaCategory | undefined,
        keyword: searchKeyword.value || undefined
      })
      mediaList.value = result.records
    } catch (error: unknown) {
      mediaList.value = []
      notifyError(error, '媒体渠道加载失败')
    } finally {
      loading.value = false
    }
  }

  function prepareCreate() {
    editingMedia.value = null
    form.value = createDefaultMediaForm()
    tagsInput.value = ''
  }

  function prepareEdit(media: MediaOutlet) {
    editingMedia.value = media
    form.value = mediaToForm(media)
    tagsInput.value = (media.tags || []).join(',')
  }

  async function saveMedia(payload: MediaCreateRequest, tags: string) {
    if (!payload.code || !payload.name) return false

    saving.value = true

    try {
      const data = { ...payload, tags: splitTags(tags) }

      if (editingMedia.value) {
        await updateMedia(editingMedia.value.id, data)
      } else {
        await createMedia(data)
      }

      await loadMedia()
      return true
    } catch (error: unknown) {
      notifyError(error, '保存渠道失败')
      return false
    } finally {
      saving.value = false
    }
  }

  async function removeMedia(media: MediaOutlet) {
    try {
      await deleteMedia(media.id)
      await loadMedia()
      return true
    } catch (error: unknown) {
      notifyError(error, '删除渠道失败')
      return false
    }
  }

  return {
    mediaList,
    loading,
    searchKeyword,
    filterCategory,
    editingMedia,
    saving,
    tagsInput,
    form,
    stats,
    loadMedia,
    prepareCreate,
    prepareEdit,
    saveMedia,
    removeMedia
  }
}

import { ref } from 'vue'
import {
  createSiteConfig,
  deleteSiteConfig,
  getSiteConfigs,
  updateSiteConfig,
  type SiteConfig,
  type SiteConfigCreateRequest
} from '@/api/site'
import { createDefaultSiteForm, siteToForm } from '../utils'
import { notifyError } from '@/utils/feedback'

export function useSitePage() {
  const sites = ref<SiteConfig[]>([])
  const loading = ref(true)
  const editingSite = ref<SiteConfig | null>(null)
  const saving = ref(false)
  const form = ref<SiteConfigCreateRequest>(createDefaultSiteForm())

  async function loadSites() {
    loading.value = true

    try {
      const result = await getSiteConfigs({ pageNo: 1, pageSize: 50 })
      sites.value = result.records
    } catch (error: unknown) {
      sites.value = []
      notifyError(error, '品牌知识站加载失败')
    } finally {
      loading.value = false
    }
  }

  function prepareCreate() {
    editingSite.value = null
    form.value = createDefaultSiteForm()
  }

  function prepareEdit(site: SiteConfig) {
    editingSite.value = site
    form.value = siteToForm(site)
  }

  async function saveSite(payload: SiteConfigCreateRequest) {
    if (!payload.siteName) return false

    saving.value = true

    try {
      if (editingSite.value) {
        await updateSiteConfig(editingSite.value.id, payload)
      } else {
        await createSiteConfig(payload)
      }
      await loadSites()
      return true
    } catch (error: unknown) {
      notifyError(error, '保存品牌知识站失败')
      return false
    } finally {
      saving.value = false
    }
  }

  async function removeSite(site: SiteConfig) {
    try {
      await deleteSiteConfig(site.id)
      await loadSites()
      return true
    } catch (error: unknown) {
      notifyError(error, '删除品牌知识站失败')
      return false
    }
  }

  return {
    sites,
    loading,
    editingSite,
    saving,
    form,
    loadSites,
    prepareCreate,
    prepareEdit,
    saveSite,
    removeSite
  }
}

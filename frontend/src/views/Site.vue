<template>
  <div>
    <div class="page-head">
      <div>
        <span>SITE CONFIG</span>
        <h1>品牌知识站</h1>
        <p>配置品牌知识站点的展示内容</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          新建站点
        </button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>站点配置列表</h3>
          <p>所有品牌知识站配置</p>
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>站点名称</th>
              <th>域名</th>
              <th>描述</th>
              <th>状态</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="site in sites" :key="site.id">
              <td><b>{{ site.siteName }}</b></td>
              <td>{{ site.domain || '-' }}</td>
              <td><small>{{ site.siteDescription || '-' }}</small></td>
              <td><span :class="['badge', site.isActive ? 'success' : 'neutral']">{{ site.isActive ? '启用' : '停用' }}</span></td>
              <td>{{ formatDate(site.updatedAt) }}</td>
              <td class="row-actions">
                <button @click="openEditDialog(site)" title="编辑">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="handleDelete(site)" title="删除">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M3 6h18"></path><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                  </svg>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && sites.length === 0" class="empty">暂无站点配置</div>
    </section>

    <div v-if="showDialog" class="dialog-overlay" @click.self="showDialog = false">
      <div class="dialog dialog-large">
        <h3>{{ editingSite ? '编辑站点' : '新建站点' }}</h3>
        <div class="dialog-field">
          <label>站点名称 *</label>
          <input v-model="form.siteName" placeholder="请输入站点名称" />
        </div>
        <div class="dialog-field">
          <label>域名</label>
          <input v-model="form.domain" placeholder="如：brand.example.com" />
        </div>
        <div class="dialog-field">
          <label>站点描述</label>
          <textarea v-model="form.siteDescription" rows="2" placeholder="站点描述"></textarea>
        </div>
        <div class="dialog-field">
          <label>Logo URL</label>
          <input v-model="form.logoUrl" placeholder="Logo图片地址" />
        </div>
        <div class="dialog-field">
          <label>SEO关键词（逗号分隔）</label>
          <input v-model="form.seoKeywords" placeholder="GEO,品牌增长,AI搜索" />
        </div>
        <div class="dialog-field">
          <label>SEO描述</label>
          <input v-model="form.seoDescription" placeholder="SEO描述" />
        </div>
        <div class="dialog-field">
          <label>社交链接</label>
          <input v-model="form.socialLinks" placeholder='如：{"wechat":"","weibo":""}' />
        </div>
        <div class="dialog-field">
          <label>联系信息</label>
          <input v-model="form.contactInfo" placeholder="联系方式" />
        </div>
        <div class="dialog-field">
          <label>
            <input type="checkbox" v-model="form.isActive" /> 启用站点
          </label>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getSiteConfigs, createSiteConfig, updateSiteConfig, deleteSiteConfig, type SiteConfig, type SiteConfigCreateRequest } from '@/api/site'

const sites = ref<SiteConfig[]>([])
const loading = ref(true)
const showDialog = ref(false)
const editingSite = ref<SiteConfig | null>(null)
const saving = ref(false)

const form = ref<SiteConfigCreateRequest>({
  siteName: '', domain: '', siteDescription: '', logoUrl: '', faviconUrl: '',
  seoKeywords: '', seoDescription: '', socialLinks: '', contactInfo: '', customCss: '', customJs: '', isActive: true
})

onMounted(async () => {
  await loadSites()
})

async function loadSites() {
  loading.value = true
  try {
    const result = await getSiteConfigs({ pageNo: 1, pageSize: 50 })
    sites.value = result.records
  } catch {
    sites.value = []
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingSite.value = null
  form.value = {
    siteName: '', domain: '', siteDescription: '', logoUrl: '', faviconUrl: '',
    seoKeywords: '', seoDescription: '', socialLinks: '', contactInfo: '', customCss: '', customJs: '', isActive: true
  }
  showDialog.value = true
}

function openEditDialog(site: SiteConfig) {
  editingSite.value = site
  form.value = {
    siteName: site.siteName, domain: site.domain, siteDescription: site.siteDescription,
    logoUrl: site.logoUrl, faviconUrl: site.faviconUrl, seoKeywords: site.seoKeywords,
    seoDescription: site.seoDescription, socialLinks: site.socialLinks, contactInfo: site.contactInfo,
    customCss: site.customCss, customJs: site.customJs, isActive: site.isActive
  }
  showDialog.value = true
}

async function handleSave() {
  if (!form.value.siteName) return
  saving.value = true
  try {
    if (editingSite.value) {
      await updateSiteConfig(editingSite.value.id, form.value)
    } else {
      await createSiteConfig(form.value)
    }
    showDialog.value = false
    await loadSites()
  } catch (error: unknown) {
    const err = error as Error
    console.error('保存失败:', err.message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(site: SiteConfig) {
  if (confirm(`确定要删除站点「${site.siteName}」吗？`)) {
    try {
      await deleteSiteConfig(site.id)
      await loadSites()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 10)
}
</script>

<style scoped>
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 400px; max-width: 90vw; }
.dialog-large { width: 560px; max-height: 85vh; overflow-y: auto; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field textarea { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field textarea:focus { border-color: #29a78f; }
.dialog-field input[type="checkbox"] { width: auto; margin-right: 8px; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>

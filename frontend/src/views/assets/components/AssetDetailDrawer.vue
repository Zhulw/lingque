<template>
  <Teleport to="body">
    <div v-if="asset" class="drawer-layer" @click.self="$emit('close')">
      <aside class="drawer" role="dialog" aria-modal="true" aria-label="素材详情">
        <header>
          <h2>素材详情</h2>
          <button class="close-button" type="button" aria-label="关闭" @click="$emit('close')">×</button>
        </header>

        <div class="drawer-body">
          <button class="asset-preview" type="button" @click="$emit('open', asset)">
            <img v-if="isImage && previewUrl" :src="previewUrl" :alt="asset.title" />
            <span v-else>{{ fileBadge }}</span>
          </button>

          <form class="edit-form" @submit.prevent="submit">
            <label>
              <span>素材名称</span>
              <input v-model.trim="form.title" maxlength="255" required />
            </label>

            <label>
              <span>素材用途</span>
              <select v-model="form.assetRole">
                <option value="source_material">企业资料</option>
                <option value="product">产品素材</option>
                <option value="case">客户案例</option>
                <option value="proof">资质证明</option>
                <option value="article_image">文章配图</option>
                <option value="cover">文章封面</option>
              </select>
            </label>

            <label>
              <span>素材说明</span>
              <textarea v-model.trim="form.description" rows="3" maxlength="2000" />
            </label>

            <dl>
              <div><dt>文件名</dt><dd>{{ asset.originalName || asset.fileName }}</dd></div>
              <div><dt>文件类型</dt><dd>{{ String(asset.fileType || asset.assetType).toUpperCase() }}</dd></div>
              <div><dt>文件大小</dt><dd>{{ formatSize(asset.fileSize) }}</dd></div>
              <div><dt>更新时间</dt><dd>{{ formatDate(asset.updatedAt) }}</dd></div>
            </dl>

            <div class="form-actions">
              <button class="danger-button" type="button" @click="$emit('delete', asset)">删除</button>
              <span />
              <button class="secondary-button" type="button" @click="$emit('open', asset)">打开文件</button>
              <button class="primary-button" type="submit" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
            </div>
          </form>

          <section class="relation-section">
            <div class="section-heading">
              <h3>关联知识</h3>
              <span>{{ relations.length }} 条</span>
            </div>

            <div class="relation-add">
              <select v-model="knowledgeItemId" :disabled="relationLoading || availableKnowledgeItems.length === 0">
                <option value="">选择知识条目</option>
                <option v-for="item in availableKnowledgeItems" :key="item.id" :value="item.id">
                  {{ item.title }}
                </option>
              </select>
              <button type="button" :disabled="!knowledgeItemId || relationLoading" @click="linkKnowledge">
                关联
              </button>
            </div>

            <div v-if="relationLoading" class="relation-state">关联信息加载中...</div>
            <div v-else-if="relations.length === 0" class="relation-state">暂未关联知识条目</div>
            <div v-else class="relation-list">
              <div v-for="relation in relations" :key="relation.id">
                <strong>{{ relation.knowledgeTitle || '未命名知识条目' }}</strong>
                <button type="button" @click="$emit('unlink', relation)">解除</button>
              </div>
            </div>
          </section>
        </div>
      </aside>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import type { Asset, AssetRelation, AssetRole, AssetUpdateRequest } from '@/api/assets'
import type { BrandKnowledgeItem } from '@/api/knowledge'

const props = defineProps<{
  asset: Asset | null
  previewUrl?: string
  relations: AssetRelation[]
  knowledgeItems: BrandKnowledgeItem[]
  saving: boolean
  relationLoading: boolean
}>()

const emit = defineEmits<{
  (event: 'close'): void
  (event: 'save', asset: Asset, payload: AssetUpdateRequest): void
  (event: 'open', asset: Asset): void
  (event: 'delete', asset: Asset): void
  (event: 'link', knowledgeItemId: string): void
  (event: 'unlink', relation: AssetRelation): void
}>()

const form = reactive<{ title: string; assetRole: AssetRole; description: string }>({
  title: '',
  assetRole: 'source_material',
  description: ''
})
const knowledgeItemId = ref('')

const isImage = computed(() => {
  if (!props.asset) return false
  return props.asset.assetType === 'image' || ['jpg', 'jpeg', 'png', 'webp', 'gif'].includes(String(props.asset.fileType).toLowerCase())
})

const fileBadge = computed(() => String(props.asset?.fileType || props.asset?.assetType || 'FILE').toUpperCase().slice(0, 4))
const linkedKnowledgeIds = computed(() => new Set(props.relations.map((relation) => relation.knowledgeItemId)))
const availableKnowledgeItems = computed(() => props.knowledgeItems.filter((item) => !linkedKnowledgeIds.value.has(item.id)))

watch(() => props.asset?.id, () => {
  if (!props.asset) return
  form.title = props.asset.title || props.asset.originalName || props.asset.fileName
  form.assetRole = props.asset.assetRole === 'company' ? 'source_material' : props.asset.assetRole
  form.description = props.asset.description || ''
  knowledgeItemId.value = ''
}, { immediate: true })

function submit() {
  if (!props.asset || !form.title) return
  emit('save', props.asset, {
    title: form.title,
    assetRole: form.assetRole,
    description: form.description
  })
}

function linkKnowledge() {
  if (!knowledgeItemId.value) return
  emit('link', knowledgeItemId.value)
  knowledgeItemId.value = ''
}

function formatSize(value?: number) {
  const size = Number(value || 0)
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${Math.ceil(size / 1024)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

function formatDate(value?: string) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 16).replace('T', ' ')
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', hour12: false
  }).format(date)
}
</script>

<style scoped>
.drawer-layer {
  position: fixed;
  z-index: 1100;
  inset: 0;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, .32);
}

.drawer {
  display: flex;
  width: min(480px, 100vw);
  height: 100%;
  flex-direction: column;
  background: #fff;
  box-shadow: -20px 0 50px rgba(15, 23, 42, .15);
}

header { display: flex; align-items: center; justify-content: space-between; min-height: 66px; padding: 0 24px; border-bottom: 1px solid #e7ebef; }
h2, h3, dl, dd { margin: 0; }
h2 { color: #172033; font-size: 18px; }
.close-button { width: 34px; height: 34px; border: 0; border-radius: 8px; background: transparent; color: #64748b; font-size: 24px; cursor: pointer; }
.close-button:hover { background: #f2f5f6; }
.drawer-body { flex: 1; padding: 22px 24px 32px; overflow-y: auto; }

.asset-preview { display: grid; width: 100%; height: 220px; padding: 0; place-items: center; overflow: hidden; border: 1px solid #e2e8ec; border-radius: 12px; background: #f1f5f5; color: #0f766e; font-size: 22px; font-weight: 800; cursor: pointer; }
.asset-preview img { width: 100%; height: 100%; object-fit: contain; }
.edit-form { display: grid; gap: 16px; margin-top: 22px; }
.edit-form label { display: grid; gap: 7px; color: #425064; font-size: 13px; font-weight: 650; }
.edit-form input, .edit-form select, .edit-form textarea, .relation-add select { width: 100%; box-sizing: border-box; border: 1px solid #d7e0e5; border-radius: 9px; outline: 0; background: #fff; color: #172033; font: inherit; font-size: 13px; }
.edit-form input, .edit-form select, .relation-add select { height: 40px; padding: 0 11px; }
.edit-form textarea { padding: 10px 11px; resize: vertical; }
.edit-form input:focus, .edit-form select:focus, .edit-form textarea:focus, .relation-add select:focus { border-color: #0f766e; box-shadow: 0 0 0 3px rgba(15, 118, 110, .08); }

dl { display: grid; gap: 9px; padding: 14px; border-radius: 10px; background: #f7f9fa; }
dl div { display: grid; grid-template-columns: 78px minmax(0, 1fr); gap: 12px; color: #657285; font-size: 12px; }
dt { color: #8a96a4; }
dd { overflow-wrap: anywhere; }
.form-actions { display: flex; align-items: center; gap: 8px; }
.form-actions > span { flex: 1; }
.form-actions button, .relation-add button { height: 38px; padding: 0 14px; border-radius: 8px; font-weight: 650; cursor: pointer; }
.danger-button { border: 1px solid #efcccc; background: #fff; color: #b42318; }
.secondary-button { border: 1px solid #d7e0e5; background: #fff; color: #425064; }
.primary-button, .relation-add button { border: 1px solid #0f766e; background: #0f766e; color: #fff; }
button:disabled { cursor: not-allowed; opacity: .55; }

.relation-section { margin-top: 28px; padding-top: 22px; border-top: 1px solid #e7ebef; }
.section-heading { display: flex; align-items: center; justify-content: space-between; }
.section-heading h3 { color: #172033; font-size: 15px; }
.section-heading span { color: #8090a0; font-size: 12px; }
.relation-add { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 8px; margin-top: 14px; }
.relation-state { padding: 22px 0; color: #8a96a4; font-size: 13px; text-align: center; }
.relation-list { display: grid; gap: 8px; margin-top: 14px; }
.relation-list div { display: flex; align-items: center; justify-content: space-between; gap: 12px; min-height: 40px; padding: 0 11px; border: 1px solid #e2e8ec; border-radius: 8px; }
.relation-list strong { overflow: hidden; color: #425064; font-size: 13px; text-overflow: ellipsis; white-space: nowrap; }
.relation-list button { flex: 0 0 auto; border: 0; background: transparent; color: #b42318; font-size: 12px; cursor: pointer; }
</style>

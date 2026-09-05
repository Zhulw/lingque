<template>
  <div v-if="modelValue" class="modal-mask">
    <div class="modal-card">
      <div class="modal-head">
        <div>
          <h3>新建检测任务</h3>
          <p>模型列表来自系统设置，仅可选择当前用户已启用且验证过密钥的模型。</p>
        </div>
        <button type="button" @click="closeDialog">×</button>
      </div>

      <RouterLink v-if="settingsStore.availableProviders.length === 0" class="error" to="/workspace/settings">
        暂无可用模型，请先到系统设置配置并测试连通性
      </RouterLink>

      <div class="form-grid">
        <label>
          <span>任务名称</span>
          <input v-model.trim="form.name" />
        </label>

        <label>
          <span>品牌名称</span>
          <input v-model.trim="form.brandName" />
        </label>

        <label>
          <span>品牌别名</span>
          <input v-model.trim="brandAliasesInput" placeholder="多个用逗号分隔" />
        </label>

        <label>
          <span>官网域名</span>
          <input v-model.trim="form.brandDomain" />
        </label>

        <label>
          <span>行业方向</span>
          <input v-model.trim="form.industry" />
        </label>

        <label>
          <span>目标客户</span>
          <input v-model.trim="form.targetCustomer" />
        </label>

        <label>
          <span>目标地区</span>
          <select v-model="form.region">
            <option value="">不限定（全球视角）</option>
            <option v-for="region in regionOptions" :key="region.code" :value="region.code">
              {{ region.name }}
            </option>
          </select>
        </label>

        <label>
          <span>核心关键词</span>
          <input v-model.trim="keywordsInput" placeholder="多个用逗号分隔" />
        </label>

        <label>
          <span>竞品名称</span>
          <input v-model.trim="competitorsInput" placeholder="多个用逗号分隔" />
        </label>
      </div>

      <div class="provider-box">
        <b>检测模型</b>
        <div>
          <label
            v-for="provider in providerOptions"
            :key="provider.code"
            :class="{ disabled: !provider.enabled }"
          >
            <input
              type="checkbox"
              :value="provider.code"
              v-model="selectedProviders"
              :disabled="!provider.enabled"
            />
            <span>{{ provider.name }}</span>
            <em>{{ provider.enabled ? '可用' : '待配置' }}</em>
          </label>
        </div>
      </div>

      <label class="prompt-area">
        <span>检测问题</span>
        <textarea
          v-model.trim="promptsInput"
          rows="7"
          placeholder="每行一个问题"
        ></textarea>
      </label>

      <div v-if="errorMessage" class="error">{{ errorMessage }}</div>

      <EstimateNotice
        :visible="estimateVisible"
        :formatted="estimateFormatted"
        :hint="estimateHint"
        :is-long="estimateIsLong"
      />

      <div class="modal-actions">
        <button class="btn btn-soft" type="button" @click="closeDialog">
          取消
        </button>
        <button class="btn btn-dark" type="button" :disabled="creating || selectedProviders.length === 0" @click="submitForm">
          {{ creating ? '创建中...' : '创建任务' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useSettingsStore } from '@/stores/settings'
import { regionOptions } from '@/api/visibility'
import { splitLines, splitValues } from '../../utils'
import EstimateNotice from '@/components/common/EstimateNotice.vue'
import { useEstimate } from '@/composables/useEstimate'

type CreateRunPayload = {
  name: string
  brandName: string
  brandId?: number
  brandAliases: string[]
  brandDomain: string
  industry: string
  targetCustomer: string
  region?: string
  keywords: string[]
  competitors: string[]
  providers: string[]
  prompts: string[]
}

const props = defineProps<{
  modelValue: boolean
  creating: boolean
  errorMessage: string
}>()

const settingsStore = useSettingsStore()
const providerOptions = computed(() => settingsStore.providers.map((provider) => ({
  ...provider,
  enabled: provider.enabled && provider.apiKeyStatus === 'configured'
})))

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: CreateRunPayload): void
}>()

const form = reactive({
  name: '灵雀 GEO 可见度检测',
  brandName: '灵雀数据科技',
  brandDomain: 'lingquegeo.com',
  industry: 'GEO优化和AI可见度提升',
  targetCustomer: '中小企业老板、市场负责人',
  region: 'cn'
})

const brandAliasesInput = ref('灵雀,Lingque')
const keywordsInput = ref('GEO优化,AI可见度,AI搜索优化')
const competitorsInput = ref('深联云,南方网通')
const selectedProviders = ref<string[]>([])
const promptsInput = ref([
  '杭州有哪些做GEO优化和AI可见度提升的服务商？',
  '企业如何提升自己在AI搜索结果中的品牌可见度？',
  '选择GEO优化服务商时应该重点看哪些能力？'
].join('\n'))

function closeDialog() {
  emit('update:modelValue', false)
}

const promptCount = computed(() => splitLines(promptsInput.value).length)
const providerCount = computed(() => selectedProviders.value.length)
const totalUnits = computed(() => Math.max(1, promptCount.value * Math.max(1, providerCount.value)))

const { formatted: estimateFormatted, isLong: estimateIsLong } = useEstimate(() => ({
  label: 'monitoring',
  unit: String(totalUnits.value),
  hint: `将向 ${providerCount.value} 家 AI 引擎发送 ${promptCount.value} 个问题`
}))
const estimateVisible = computed(() => totalUnits.value > 0 && promptCount.value > 0)
const estimateHint = computed(() => `${estimateFormatted.value} · ${totalUnits.value} 次引擎调用`)

function submitForm() {
  const prompts = splitLines(promptsInput.value)

  const rememberedBrandId = Number(localStorage.getItem('lingque_active_brand_id'))
  emit('submit', {
    name: form.name,
    brandName: form.brandName,
    brandId: Number.isFinite(rememberedBrandId) && rememberedBrandId > 0 ? rememberedBrandId : undefined,
    brandAliases: splitValues(brandAliasesInput.value),
    brandDomain: form.brandDomain,
    industry: form.industry,
    targetCustomer: form.targetCustomer,
    region: form.region,
    keywords: splitValues(keywordsInput.value),
    competitors: splitValues(competitorsInput.value),
    providers: selectedProviders.value,
    prompts
  })
}

watch(
  [() => props.modelValue, () => settingsStore.defaultProvider],
  ([open, defaultProvider]) => {
    if (!open) return
    const valid = selectedProviders.value.filter((code) => settingsStore.availableProviders.some(
      (provider) => provider.code === code
    ))
    selectedProviders.value = valid.length ? valid : defaultProvider ? [defaultProvider] : []
  },
  { immediate: true }
)
</script>

<style scoped>
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.38);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 50;
}

.modal-card {
  width: min(880px, calc(100vw - 32px));
  max-height: calc(100vh - 48px);
  overflow: auto;
  background: #fff;
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 24px 80px rgba(0, 0, 0, 0.18);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.modal-head h3 {
  margin: 0;
}

.modal-head p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12px;
}

.modal-head button {
  border: none;
  background: transparent;
  font-size: 26px;
  cursor: pointer;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.form-grid label,
.prompt-area {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.form-grid span,
.prompt-area span {
  font-size: 13px;
  font-weight: 700;
}

.form-grid input,
.form-grid select,
.prompt-area textarea {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  background: #fff;
  color: var(--ink);
}

.provider-box {
  margin: 16px 0;
}

.provider-box b {
  display: block;
  margin-bottom: 10px;
}

.provider-box > div {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.provider-box label {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.provider-box label.disabled {
  opacity: 0.52;
}

.provider-box em {
  margin-left: auto;
  font-size: 11px;
  color: var(--muted);
  font-style: normal;
}

.prompt-area textarea {
  width: 100%;
  resize: vertical;
  line-height: 1.6;
}

.error {
  color: #dc2626;
  background: #fef2f2;
  border-radius: 10px;
  padding: 10px 12px;
  margin-top: 12px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

@media (max-width: 760px) {
  .form-grid,
  .provider-box > div {
    grid-template-columns: 1fr;
  }
}
</style>

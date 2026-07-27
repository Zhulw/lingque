<template>
  <div v-if="modelValue" class="dialog-mask" @click.self="closeDialog">
    <section class="dialog">
      <div class="dialog-head">
        <div>
          <div class="eyebrow">BRAND PROFILE</div>
          <h2>{{ hasProfile ? '编辑品牌档案' : '创建品牌档案' }}</h2>
        </div>
        <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
      </div>

      <div class="logo-upload-row">
        <div class="profile-logo large">
          <img v-if="logoPreviewUrl" :src="logoPreviewUrl" :alt="form.brandName || '品牌Logo'" />
          <span v-else>{{ avatar }}</span>
        </div>
        <div>
          <input
            ref="logoInputRef"
            class="hidden-file-input"
            type="file"
            accept="image/jpeg,image/png,image/webp,image/gif"
            @change="handleLogoChange"
          />
          <button class="secondary-btn" type="button" :disabled="logoUploading" @click="logoInputRef?.click()">
            {{ logoUploading ? '上传中...' : '上传Logo' }}
          </button>
          <p class="upload-tip">支持 JPG、PNG、WEBP、GIF，建议小于 5MB。文件暂存本地，后续可迁移 OSS。</p>
        </div>
      </div>

      <div class="form-grid">
        <label>
          <span>品牌名称</span>
          <input v-model="form.brandName" placeholder="例如：青禾餐饮" />
        </label>
        <label>
          <span>公司主体</span>
          <input v-model="form.companyName" placeholder="例如：青禾智能餐饮科技有限公司" />
        </label>
        <label>
          <span>官网地址</span>
          <input v-model="form.website" placeholder="https://www.example.com" />
        </label>
        <label>
          <span>行业</span>
          <input v-model="form.industry" placeholder="例如：餐饮数字化 / 连锁餐饮" />
        </label>
      </div>

      <label class="full-field">
        <span>核心产品 / 服务</span>
        <textarea v-model="form.mainProducts" rows="4" placeholder="说明主要产品、服务和解决方案。" />
      </label>

      <label class="full-field">
        <span>目标客户</span>
        <textarea v-model="form.targetCustomers" rows="3" placeholder="说明目标客户、使用场景和典型需求。" />
      </label>

      <label class="full-field">
        <span>核心优势</span>
        <textarea v-model="form.coreAdvantages" rows="4" placeholder="说明品牌差异化优势、能力边界和可信事实。" />
      </label>

      <div class="form-grid">
        <label>
          <span>竞品</span>
          <input v-model="form.competitors" placeholder="多个竞品用逗号分隔" />
        </label>
        <label>
          <span>品牌语气</span>
          <input v-model="form.brandTone" placeholder="例如：专业、可信、简洁" />
        </label>
      </div>

      <label class="full-field">
        <span>禁用词 / 风险表达</span>
        <textarea v-model="form.forbiddenWords" rows="3" placeholder="例如：绝对化承诺、虚假背书、无法证明的数据。" />
      </label>

      <label class="full-field">
        <span>Brand Voice（品牌声音）</span>
        <textarea
          v-model="form.brandVoice"
          rows="4"
          placeholder='以 JSON 或自然语言描述品牌声音，例如：{"tone":"专业、可信、简洁","targetAudience":"中小企业市场负责人","forbiddenWords":"第一、唯一、保证","preferredPhrases":"可帮助、建议、适合"}'
        />
      </label>

      <div class="dialog-actions">
        <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
        <button class="primary-btn" type="button" :disabled="saving" @click="$emit('submit', { ...form })">
          {{ saving ? '保存中...' : '保存品牌档案' }}
        </button>
        <span v-if="errorMessage" class="error-text">{{ errorMessage }}</span>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { defaultProfileForm, type BrandProfileForm } from '../utils'

const props = defineProps<{
  modelValue: boolean
  initialForm: BrandProfileForm
  resetKey: number
  hasProfile: boolean
  avatar: string
  logoPreviewUrl: string
  logoUploading: boolean
  saving: boolean
  errorMessage: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'logo-change', file: File): void
  (event: 'submit', payload: BrandProfileForm): void
}>()

const logoInputRef = ref<HTMLInputElement | null>(null)
const form = reactive<BrandProfileForm>({ ...defaultProfileForm })

watch(
  () => props.resetKey,
  () => {
    Object.assign(form, props.initialForm)
  },
  { immediate: true }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function handleLogoChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (file) emit('logo-change', file)
  input.value = ''
}
</script>

<style scoped>
.dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.36);
  backdrop-filter: blur(4px);
}

.dialog {
  width: min(720px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  padding: 26px;
  box-sizing: border-box;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
}

.dialog-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 18px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 800;
}

h2,
p {
  margin: 0;
}

.logo-upload-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px;
  margin-bottom: 18px;
  border: 1px dashed #cbd5e1;
  border-radius: 18px;
  background: #f8fafc;
}

.profile-logo {
  width: 56px;
  height: 56px;
  border-radius: 18px;
  background: #eef0ff;
  color: #4f5bdf;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 900;
  flex-shrink: 0;
  overflow: hidden;
}

.profile-logo.large {
  width: 72px;
  height: 72px;
  border-radius: 22px;
}

.profile-logo img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: inherit;
}

.hidden-file-input {
  display: none;
}

.upload-tip {
  margin: 8px 0 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(220px, 1fr));
  gap: 16px;
}

.full-field {
  display: block;
  margin-top: 16px;
}

label span {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 800;
  color: #334155;
}

input,
textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
  color: #111827;
}

textarea {
  resize: vertical;
  line-height: 1.75;
}

.dialog-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}

.primary-btn,
.secondary-btn,
.ghost-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #4f5bff;
  color: #ffffff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.17);
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

.error-text {
  color: #dc2626;
  font-weight: 800;
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>

<template>
  <section class="brand-profile-card">
    <div class="profile-main">
      <div class="profile-logo">
        <img v-if="logoPreviewUrl" :src="logoPreviewUrl" :alt="profile?.brandName || '品牌Logo'" />
        <span v-else>{{ avatar }}</span>
      </div>
      <div>
        <div class="eyebrow">品牌档案</div>
        <h2>{{ profile?.brandName || '尚未设置品牌档案' }}</h2>
        <p>{{ profile?.companyName || '请先完善品牌名称、公司主体、官网、行业和核心业务，作为后续 AI 创文和诊断的基础事实。' }}</p>
        <div class="profile-tags">
          <span v-if="profile?.industry">{{ profile.industry }}</span>
          <span v-if="profile?.website">{{ profile.website }}</span>
          <span v-if="profile?.brandTone">{{ profile.brandTone }}</span>
        </div>
      </div>
    </div>
    <button class="primary-btn" type="button" @click="$emit('edit')">
      {{ profile ? '编辑品牌档案' : '创建品牌档案' }}
    </button>
  </section>
</template>

<script setup lang="ts">
import type { BrandProfile } from '@/api/brand'

defineProps<{
  profile: BrandProfile | null
  avatar: string
  logoPreviewUrl: string
}>()

defineEmits<{
  (event: 'edit'): void
}>()
</script>

<style scoped>
.brand-profile-card {
  margin: 0;
  padding: 22px;
  background: #ffffff;
  border: 1px solid #e2e6f2;
  border-radius: 18px;
  box-shadow: 0 12px 32px rgba(34, 45, 84, 0.045);
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
  overflow: hidden;
}

.profile-main {
  display: flex;
  align-items: center;
  gap: 18px;
}

.profile-logo {
  width: 56px;
  height: 56px;
  border: 1px solid #e4e7f6;
  border-radius: 16px;
  background: linear-gradient(145deg, #f0f2ff, #f7f4ff);
  color: #5360f4;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 900;
  flex-shrink: 0;
  overflow: hidden;
}

.profile-logo img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: inherit;
}

.profile-logo span {
  line-height: 1;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.08em;
  color: #7a8498;
  font-weight: 800;
}

h2,
p {
  margin: 0;
}

h2 {
  margin: 4px 0 8px;
  font-size: 22px;
  color: #172033;
}

p {
  color: #64748b;
  line-height: 1.7;
}

.profile-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 10px;
}

.profile-tags span {
  padding: 5px 9px;
  border-radius: 999px;
  border: 1px solid #e4e7f4;
  background: #f7f8fc;
  color: #58647a;
  font-size: 12px;
  font-weight: 700;
}

.primary-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
  padding: 12px 18px;
  background: #4f5bff;
  color: #ffffff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.17);
}

@media (max-width: 1100px) {
  .brand-profile-card {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>

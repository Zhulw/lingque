<template>
  <section class="profile-card">
    <div class="profile-card__identity">
      <div class="profile-card__logo">
        <img v-if="logoPreviewUrl" :src="logoPreviewUrl" :alt="profile?.brandName || '企业 Logo'" />
        <span v-else>{{ avatar }}</span>
      </div>

      <div class="profile-card__copy">
        <span>企业档案</span>
        <h2>{{ profile?.brandName || '尚未创建企业档案' }}</h2>
        <p>{{ profile?.companyName || '先完善企业名称、官网、行业与核心业务。' }}</p>
      </div>
    </div>

    <div v-if="profile" class="profile-card__facts">
      <span v-if="profile.industry">{{ profile.industry }}</span>
      <span v-if="profile.website">{{ profile.website }}</span>
      <span v-if="profile.brandTone">{{ profile.brandTone }}</span>
    </div>

    <button class="profile-card__edit" type="button" @click="$emit('edit')">
      {{ profile ? '编辑档案' : '创建档案' }}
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
.profile-card {
  display: grid;
  grid-template-columns: minmax(280px, 1fr) minmax(180px, auto) auto;
  align-items: center;
  gap: 24px;
  padding: 18px 22px;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  background: #ffffff;
}

.profile-card__identity {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 14px;
}

.profile-card__logo {
  display: grid;
  width: 48px;
  height: 48px;
  flex: 0 0 auto;
  place-items: center;
  overflow: hidden;
  border: 1px solid #dbe4e6;
  border-radius: 13px;
  background: #f3f8f7;
  color: #0f766e;
  font-weight: 800;
}

.profile-card__logo img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.profile-card__copy {
  min-width: 0;
}

.profile-card__copy > span {
  color: #64748b;
  font-size: 11px;
  font-weight: 650;
}

.profile-card__copy h2,
.profile-card__copy p {
  overflow: hidden;
  margin: 0;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-card__copy h2 {
  margin-top: 2px;
  color: #0f172a;
  font-size: 17px;
}

.profile-card__copy p {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
}

.profile-card__facts {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 7px;
}

.profile-card__facts span {
  max-width: 210px;
  overflow: hidden;
  padding: 5px 9px;
  border-radius: 999px;
  background: #f4f7f8;
  color: #475569;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-card__edit {
  padding: 8px 13px;
  border: 1px solid #cbd5e1;
  border-radius: 9px;
  background: #ffffff;
  color: #334155;
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
}

.profile-card__edit:hover {
  border-color: #0f766e;
  color: #0f766e;
}

@media (max-width: 980px) {
  .profile-card {
    grid-template-columns: 1fr auto;
  }

  .profile-card__facts {
    grid-column: 1 / -1;
    grid-row: 2;
    justify-content: flex-start;
  }
}

@media (max-width: 620px) {
  .profile-card {
    grid-template-columns: 1fr;
  }

  .profile-card__facts,
  .profile-card__edit {
    grid-column: auto;
    grid-row: auto;
  }
}
</style>

<template>
  <aside
    class="platform-sidebar"
    :class="{
      'is-collapsed': collapsed,
      'is-mobile-open': mobileOpen
    }"
  >
    <div class="platform-sidebar__brand">
      <router-link class="platform-product" to="/platform/certifications">
        <span class="platform-product__mark">
          <img :src="OFFICIAL_LOGO_SRC" alt="" />
        </span>
        <span class="platform-product__copy">
          <strong>灵雀 GEO</strong>
          <small>平台管理</small>
        </span>
      </router-link>

      <button
        class="platform-sidebar__collapse"
        type="button"
        :aria-label="collapsed ? '展开侧边栏' : '收起侧边栏'"
        :title="collapsed ? '展开侧边栏' : '收起侧边栏'"
        @click="emit('toggle-collapse')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path v-if="collapsed" d="m9 6 6 6-6 6"></path>
          <path v-else d="m15 6-6 6 6 6"></path>
        </svg>
      </button>
    </div>

    <div class="platform-context" title="平台审核工作台">
      <span class="platform-context__icon" aria-hidden="true">
        <svg viewBox="0 0 24 24">
          <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z"></path>
          <path d="m9 12 2 2 4-5"></path>
        </svg>
      </span>
      <span class="platform-context__copy">
        <small>当前工作台</small>
        <strong>平台审核中心</strong>
      </span>
    </div>

    <nav class="platform-navigation" aria-label="平台管理导航">
      <router-link
        class="platform-navigation__item"
        to="/platform/users"
        :class="{ 'is-active': route.path.startsWith('/platform/users') }"
        :title="collapsed ? '普通用户管理' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path>
            <circle cx="9" cy="7" r="4"></circle>
            <path d="M23 21v-2a4 4 0 0 0-3-3.87"></path>
            <path d="M16 3.13a4 4 0 0 1 0 7.75"></path>
          </svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>普通用户管理</strong>
          <small>隔离账号与凭证管理</small>
        </span>
      </router-link>

      <router-link
        class="platform-navigation__item"
        to="/platform/certifications"
        :class="{ 'is-active': route.path.startsWith('/platform/certifications') }"
        :title="collapsed ? '资料审核' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="M7 3h7l4 4v14H7z"></path>
            <path d="M14 3v5h5"></path>
            <path d="m10 15 1.6 1.6L15 13"></path>
          </svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>资料审核</strong>
          <small>企业实名认证审核</small>
        </span>
      </router-link>
    </nav>

    <div class="platform-sidebar__footer">
      <span class="platform-sidebar__footer-icon" aria-hidden="true">
        <svg viewBox="0 0 24 24">
          <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z"></path>
          <path d="M12 8v5"></path>
          <path d="M12 17h.01"></path>
        </svg>
      </span>
      <span>
        <strong>平台级权限</strong>
        <small>审核操作将记录管理员身份</small>
      </span>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'

defineProps<{
  collapsed: boolean
  mobileOpen: boolean
}>()

const emit = defineEmits<{
  (event: 'toggle-collapse'): void
  (event: 'close-mobile'): void
}>()

const route = useRoute()
const OFFICIAL_LOGO_SRC = '/lingque-official-logo-v4.png'
</script>

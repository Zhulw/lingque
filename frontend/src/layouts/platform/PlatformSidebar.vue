<template>
  <aside
    class="platform-sidebar"
    :class="{
      'is-collapsed': collapsed,
      'is-mobile-open': mobileOpen
    }"
  >
    <div class="platform-sidebar__brand">
      <router-link class="platform-product" to="/platform/dashboard">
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

    <div class="platform-context" title="平台运营工作台">
      <span class="platform-context__icon" aria-hidden="true">
        <svg viewBox="0 0 24 24">
          <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z"></path>
          <path d="m9 12 2 2 4-5"></path>
        </svg>
      </span>
      <span class="platform-context__copy">
        <small>当前工作台</small>
        <strong>平台运营中心</strong>
      </span>
    </div>

    <nav class="platform-navigation" aria-label="平台管理导航">
      <router-link
        class="platform-navigation__item"
        to="/platform/dashboard"
        :class="{ 'is-active': route.path === '/platform/dashboard' }"
        :title="collapsed ? '平台总览' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <rect x="3" y="3" width="7" height="7" rx="1"></rect>
            <rect x="14" y="3" width="7" height="7" rx="1"></rect>
            <rect x="3" y="14" width="7" height="7" rx="1"></rect>
            <rect x="14" y="14" width="7" height="7" rx="1"></rect>
          </svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>平台总览</strong>
          <small>运营指标与风险处置</small>
        </span>
      </router-link>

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
        to="/platform/content"
        :class="{ 'is-active': route.path.startsWith('/platform/content') }"
        :title="collapsed ? '用户内容管理' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
            <polyline points="14 2 14 8 20 8"></polyline>
            <line x1="16" y1="13" x2="8" y2="13"></line>
            <line x1="16" y1="17" x2="8" y2="17"></line>
            <polyline points="10 9 9 9 8 9"></polyline>
          </svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>用户内容管理</strong>
          <small>跨租户内容管控与审核</small>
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

      <router-link
        class="platform-navigation__item"
        to="/platform/ai-engines"
        :class="{ 'is-active': route.path.startsWith('/platform/ai-engines') }"
        :title="collapsed ? 'AI 引擎管理' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <rect x="4" y="4" width="16" height="16" rx="4"></rect>
            <path d="M9 9h6v6H9zM12 1v3M12 20v3M1 12h3M20 12h3"></path>
          </svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>AI 引擎管理</strong>
          <small>统一模型与调用策略</small>
        </span>
      </router-link>

      <router-link
        class="platform-navigation__item"
        to="/platform/acquisition-platforms"
        :class="{ 'is-active': route.path.startsWith('/platform/acquisition-platforms') }"
        :title="collapsed ? '获客平台设置' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24"><path d="M4 12h16M12 4v16"></path><circle cx="12" cy="12" r="9"></circle></svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>获客平台设置</strong>
          <small>OAuth 模板与平台开关</small>
        </span>
      </router-link>

      <router-link
        class="platform-navigation__item"
        to="/platform/plans"
        :class="{ 'is-active': route.path.startsWith('/platform/plans') }"
        :title="collapsed ? '套餐与配额管理' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <rect x="2" y="5" width="20" height="14" rx="2"></rect>
            <line x1="2" y1="10" x2="22" y2="10"></line>
            <path d="M6 15h4"></path>
          </svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>套餐与配额管理</strong>
          <small>订阅套餐与租户额度</small>
        </span>
      </router-link>

      <router-link
        class="platform-navigation__item"
        to="/platform/customer-support"
        :class="{ 'is-active': route.path.startsWith('/platform/customer-support') }"
        :title="collapsed ? '客户服务' : undefined"
        @click="emit('close-mobile')"
      >
        <span class="platform-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24"><path d="M4 5h16v11H8l-4 4V5Z"></path><path d="M8 9h8M8 12h5"></path></svg>
        </span>
        <span class="platform-navigation__copy">
          <strong>客户服务</strong>
          <small>工单、回复与满意度闭环</small>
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

<template>
  <aside
    class="workspace-sidebar"
    :class="{
      'is-collapsed': collapsed,
      'is-mobile-open': mobileOpen
    }"
  >
    <div class="workspace-sidebar__brand">
      <router-link class="workspace-product" to="/workspace/dashboard" @click="emit('close-mobile')">
        <div class="workspace-product__mark" aria-hidden="true">
          <img :src="OFFICIAL_LOGO_SRC" alt="" />
        </div>
        <span class="workspace-product__name">灵雀 AI 答案增长</span>
      </router-link>

      <button
        class="workspace-sidebar__collapse"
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

    <div class="workspace-switcher" :title="workspaceName">
      <span
        class="workspace-switcher__logo"
        :class="{ 'is-platform-fallback': !workspaceLogoSrc }"
        aria-hidden="true"
      >
        <img
          :src="workspaceLogoSrc || OFFICIAL_LOGO_SRC"
          alt=""
          @error="handleWorkspaceLogoError"
        />
      </span>
      <span>
        <small>当前品牌空间</small>
        <strong>{{ workspaceName }}</strong>
      </span>
    </div>

    <div class="workspace-navigation__caption">
      <span>品牌增长中枢</span>
      <i>GROWTH OS</i>
    </div>

    <nav class="workspace-navigation" aria-label="AI 答案增长主导航">
      <div
        v-for="section in workspaceNavigation"
        :key="section.id"
        class="workspace-navigation__section"
        :class="{
          'is-active': !settingsActive && activeSection.id === section.id,
          'is-expanded': expandedSectionId === section.id
        }"
      >
        <router-link
          class="workspace-navigation__primary"
          :to="section.path"
          :title="collapsed ? `${section.label}：${section.description}` : undefined"
          :aria-current="!settingsActive && activeSection.id === section.id ? 'page' : undefined"
          :aria-expanded="
            visibleChildren(section).length
              ? expandedSectionId === section.id
              : undefined
          "
          @click="handlePrimaryNavigation(section, $event)"
        >
          <span class="workspace-navigation__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path
                v-for="path in workspaceIconPaths[section.icon]"
                :key="path"
                :d="path"
              ></path>
            </svg>
          </span>
          <span class="workspace-navigation__copy">
            <strong>{{ section.label }}</strong>
            <small>{{ section.description }}</small>
          </span>
          <svg
            v-if="section.children.length"
            class="workspace-navigation__chevron"
            viewBox="0 0 24 24"
            aria-hidden="true"
          >
            <path d="m9 7 5 5-5 5"></path>
          </svg>
        </router-link>

        <div
          v-if="visibleChildren(section).length"
          class="workspace-navigation__children-shell"
          :class="{
            'is-expanded':
              (!collapsed || mobileOpen) && expandedSectionId === section.id
          }"
          :aria-hidden="
            childMenuNavigable(section) ? undefined : 'true'
          "
        >
          <div class="workspace-navigation__children-clip">
            <strong class="workspace-navigation__flyout-title">{{ section.label }}</strong>
            <div class="workspace-navigation__children">
              <router-link
                v-for="child in visibleChildren(section)"
                :key="child.path"
                :to="child.path"
                :tabindex="
                  childMenuNavigable(section) ? undefined : -1
                "
                :class="{ 'is-active': isChildActive(section.id, child.path) }"
                @click="emit('close-mobile')"
                >
                  <span class="workspace-navigation__child-icon" aria-hidden="true">
                  <svg viewBox="0 0 24 24">
                    <path
                      v-for="path in workspaceIconPaths[child.icon]"
                      :key="path"
                      :d="path"
                    ></path>
                  </svg>
                  </span>
                  <span>{{ child.label }}</span>
              </router-link>
            </div>
          </div>
        </div>
      </div>
    </nav>

    <div class="workspace-engine-state" aria-label="系统运行状态">
      <span class="workspace-engine-state__orb">✦</span>
      <span>
        <strong>AI 增长引擎运行中</strong>
        <small><i></i> 数据持续校准</small>
      </span>
    </div>

    <div
      v-if="visibleSettings.length"
      ref="settingsPopoverRef"
      class="workspace-sidebar__footer"
    >
      <div v-if="settingsOpen" class="workspace-settings-menu">
        <router-link
          v-for="item in visibleSettings"
          :key="item.path"
          :to="item.path"
          :class="{ 'is-active': isWorkspaceTargetActive(item.path, route.path, route.query) }"
          @click="handleSettingsNavigation"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path
              v-for="path in workspaceIconPaths[item.icon]"
              :key="path"
              :d="path"
            ></path>
          </svg>
          <span>{{ item.label }}</span>
        </router-link>
      </div>

      <button
        class="workspace-settings-trigger"
        :class="{ 'is-active': settingsActive }"
        type="button"
        :title="collapsed ? '组织与设置' : undefined"
        :aria-expanded="settingsOpen"
        @click="settingsOpen = !settingsOpen"
      >
        <span class="workspace-navigation__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path
              v-for="path in workspaceIconPaths.settings"
              :key="path"
              :d="path"
            ></path>
          </svg>
        </span>
        <span class="workspace-settings-trigger__copy">
          <strong>品牌空间设置</strong>
          <small>成员、额度、授权与系统配置</small>
        </span>
      </button>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import {
  canAccessNavigationItem,
  getActiveWorkspaceSection,
  isWorkspaceTargetActive,
  normalizeWorkspaceRole,
  workspaceIconPaths,
  workspaceNavigation,
  workspaceSettingsNavigation,
  type WorkspaceNavigationSection
} from '@/config/workspace-navigation'

const props = defineProps<{
  collapsed: boolean
  mobileOpen: boolean
  workspaceName: string
  workspaceLogoSrc: string
}>()

const emit = defineEmits<{
  (event: 'toggle-collapse'): void
  (event: 'close-mobile'): void
}>()

const route = useRoute()
const authStore = useAuthStore()
const OFFICIAL_LOGO_SRC = '/lingque-official-logo-v4.png'
const currentRole = computed(() => normalizeWorkspaceRole(authStore.userRole))
const activeSection = computed(() => getActiveWorkspaceSection(route.path, route.query))
const settingsOpen = ref(false)
const settingsPopoverRef = ref<HTMLElement | null>(null)
const expandedSectionId = ref<string>(
  activeSection.value.children.length ? activeSection.value.id : ''
)

const visibleSettings = computed(() => {
  return workspaceSettingsNavigation.filter((item) => {
    return canAccessNavigationItem(item.roles, currentRole.value)
  })
})

const settingsActive = computed(() => {
  return visibleSettings.value.some((item) => {
    return isWorkspaceTargetActive(item.path, route.path, route.query)
  })
})

function visibleChildren(section: WorkspaceNavigationSection) {
  return section.children.filter((item) => {
    return canAccessNavigationItem(item.roles, currentRole.value)
  })
}

function isChildActive(_sectionId: string, target: string) {
  const section = workspaceNavigation.find((item) => item.id === _sectionId)
  const matchingTargets = visibleChildren(section!).filter((item) => {
    return isWorkspaceTargetActive(item.path, route.path, route.query)
  })
  const mostSpecificTarget = matchingTargets.sort((a, b) => b.path.length - a.path.length)[0]
  return mostSpecificTarget?.path === target
}

function childMenuNavigable(section: WorkspaceNavigationSection) {
  if (props.collapsed && !props.mobileOpen) return true
  return expandedSectionId.value === section.id
}

function handlePrimaryNavigation(section: WorkspaceNavigationSection, event: MouseEvent) {
  emit('close-mobile')

  if (!visibleChildren(section).length) {
    expandedSectionId.value = ''
    return
  }

  if (props.collapsed && !props.mobileOpen) {
    expandedSectionId.value = ''
    return
  }

  const isExpanded = expandedSectionId.value === section.id
  const isCurrentSection = activeSection.value.id === section.id

  if (isExpanded) {
    event.preventDefault()
    expandedSectionId.value = ''
    return
  }

  if (isCurrentSection) {
    event.preventDefault()
  }
  expandedSectionId.value = section.id
}

function handleWorkspaceLogoError(event: Event) {
  const image = event.target as HTMLImageElement
  image.parentElement?.classList.add('is-platform-fallback')
  image.src = OFFICIAL_LOGO_SRC
}

function handleSettingsNavigation() {
  settingsOpen.value = false
  emit('close-mobile')
}

function handleDocumentPointerDown(event: PointerEvent) {
  const target = event.target as Node | null
  if (
    settingsOpen.value
    && target
    && !settingsPopoverRef.value?.contains(target)
  ) {
    settingsOpen.value = false
  }
}

function handleDismissKey(event: KeyboardEvent) {
  if (event.key !== 'Escape') return
  settingsOpen.value = false
  expandedSectionId.value = ''
}

watch(
  () => route.fullPath,
  () => {
    settingsOpen.value = false
    expandedSectionId.value = settingsActive.value || !activeSection.value.children.length
      ? ''
      : activeSection.value.id
  }
)

watch(
  () => props.collapsed,
  (collapsed) => {
    if (collapsed) {
      settingsOpen.value = false
      expandedSectionId.value = ''
    }
  }
)

onMounted(() => {
  document.addEventListener('pointerdown', handleDocumentPointerDown, true)
  window.addEventListener('keydown', handleDismissKey)
})

onUnmounted(() => {
  document.removeEventListener('pointerdown', handleDocumentPointerDown, true)
  window.removeEventListener('keydown', handleDismissKey)
})
</script>

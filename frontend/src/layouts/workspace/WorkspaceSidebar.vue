<template>
  <aside
    class="lq-sidebar"
    :class="{
      'is-collapsed': collapsed,
      'is-mobile-open': mobileOpen
    }"
  >
    <header class="lq-sidebar__header">
      <router-link
        class="lq-product"
        to="/workspace/dashboard"
        aria-label="灵雀 GEO 工作台"
        @click="emit('close-mobile')"
      >
        <span class="lq-product__mark" aria-hidden="true">
          <img :src="OFFICIAL_LOGO_SRC" alt="" />
        </span>
        <span class="lq-product__name">灵雀 GEO</span>
      </router-link>

      <button
        class="lq-sidebar__collapse"
        type="button"
        :aria-label="collapsed ? '展开侧边栏' : '收起侧边栏'"
        :title="collapsed ? '展开侧边栏' : '收起侧边栏'"
        @click="emit('toggle-collapse')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path v-if="collapsed" d="m9 6 6 6-6 6" />
          <path v-else d="m15 6-6 6 6 6" />
        </svg>
      </button>
    </header>

    <div class="lq-workspace" :title="workspaceName">
      <span
        class="lq-workspace__logo"
        :class="{ 'is-platform-fallback': !workspaceLogoSrc }"
        aria-hidden="true"
      >
        <img
          :src="workspaceLogoSrc || OFFICIAL_LOGO_SRC"
          alt=""
          @error="handleWorkspaceLogoError"
        />
      </span>

      <strong class="lq-workspace__name">
        {{ workspaceName }}
      </strong>
    </div>

    <nav class="lq-navigation" aria-label="工作台主导航">
      <div
        v-for="section in workspaceNavigation"
        :key="section.id"
        class="lq-navigation__section"
        :class="{
          'is-active':
            !settingsActive && activeSection.id === section.id,
          'is-expanded':
            expandedSectionId === section.id
        }"
      >
        <router-link
          class="lq-navigation__primary"
          :to="section.path"
          :title="collapsed ? section.label : undefined"
          :aria-current="
            !settingsActive && activeSection.id === section.id
              ? 'page'
              : undefined
          "
          :aria-expanded="
            visibleChildren(section).length
              ? expandedSectionId === section.id
              : undefined
          "
          @click="handlePrimaryNavigation(section, $event)"
        >
          <span
            class="lq-navigation__icon"
            aria-hidden="true"
          >
            <svg viewBox="0 0 24 24">
              <path
                v-for="path in workspaceIconPaths[section.icon]"
                :key="path"
                :d="path"
              />
            </svg>
          </span>

          <span class="lq-navigation__label">
            {{ section.label }}
          </span>

          <svg
            v-if="visibleChildren(section).length"
            class="lq-navigation__chevron"
            viewBox="0 0 24 24"
            aria-hidden="true"
          >
            <path d="m9 7 5 5-5 5" />
          </svg>
        </router-link>

        <div
          v-if="visibleChildren(section).length"
          class="lq-navigation__children-shell"
          :class="{
            'is-expanded':
              (!collapsed || mobileOpen) &&
              expandedSectionId === section.id
          }"
          :aria-hidden="
            childMenuNavigable(section)
              ? undefined
              : 'true'
          "
        >
          <div class="lq-navigation__children-panel">
            <div class="lq-navigation__children">
              <router-link
                v-for="child in visibleChildren(section)"
                :key="child.path"
                :to="child.path"
                :tabindex="
                  childMenuNavigable(section)
                    ? undefined
                    : -1
                "
                :class="{
                  'is-active':
                    isChildActive(section.id, child.path)
                }"
                @click="emit('close-mobile')"
              >
                <span
                  class="lq-navigation__child-icon"
                  aria-hidden="true"
                >
                  <svg viewBox="0 0 24 24">
                    <path
                      v-for="path in workspaceIconPaths[child.icon]"
                      :key="path"
                      :d="path"
                    />
                  </svg>
                </span>

                <span>{{ child.label }}</span>
              </router-link>
            </div>
          </div>
        </div>
      </div>
    </nav>

    <div
      v-if="visibleSettings.length"
      ref="settingsPopoverRef"
      class="lq-sidebar__footer"
    >
      <div
        v-if="settingsOpen"
        class="lq-settings-menu"
      >
        <router-link
          v-for="item in visibleSettings"
          :key="item.path"
          :to="item.path"
          :class="{
            'is-active': isWorkspaceTargetActive(
              item.path,
              route.path,
              route.query
            )
          }"
          @click="handleSettingsNavigation"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path
              v-for="path in workspaceIconPaths[item.icon]"
              :key="path"
              :d="path"
            />
          </svg>

          <span>{{ item.label }}</span>
        </router-link>
      </div>

      <button
        class="lq-settings-trigger"
        :class="{
          'is-active': settingsActive || settingsOpen
        }"
        type="button"
        :title="collapsed ? '工作区设置' : undefined"
        :aria-expanded="settingsOpen"
        @click="settingsOpen = !settingsOpen"
      >
        <span
          class="lq-navigation__icon"
          aria-hidden="true"
        >
          <svg viewBox="0 0 24 24">
            <path
              v-for="path in workspaceIconPaths.settings"
              :key="path"
              :d="path"
            />
          </svg>
        </span>

        <span class="lq-settings-trigger__label">
          工作区设置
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

<style scoped>
.lq-sidebar {
  position: relative;
  z-index: 40;
  box-sizing: border-box;
  display: flex;
  flex: 0 0 248px;
  flex-direction: column;
  width: 248px;
  height: 100vh;
  height: 100svh;
  padding: 16px 12px 12px;
  border-right: 1px solid #e2e8f0;
  background: #ffffff;
  color: #172033;
  transition:
    width 180ms ease,
    flex-basis 180ms ease,
    transform 180ms ease;
}

.lq-sidebar.is-collapsed {
  width: 72px;
  flex-basis: 72px;
  padding-inline: 10px;
}

.lq-sidebar svg {
  display: block;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.lq-sidebar__header {
  display: flex;
  align-items: center;
  min-height: 44px;
  padding: 0 4px 12px;
  border-bottom: 1px solid #f1f5f9;
}

.lq-product {
  display: inline-flex;
  min-width: 0;
  align-items: center;
  gap: 10px;
  color: #172033;
  text-decoration: none;
}

.lq-product__mark {
  display: block;
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  overflow: hidden;
  border-radius: 8px;
  background: #ffffff;
}

.lq-product__mark img {
  width: 40px;
  height: 40px;
  max-width: none;
  object-fit: contain;
  transform: translate(-4px, -1px);
}

.lq-product__name {
  overflow: hidden;
  font-size: 17px;
  font-weight: 760;
  letter-spacing: -0.02em;
  white-space: nowrap;
}

.lq-sidebar__collapse {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  margin-left: auto;
  padding: 0;
  flex: 0 0 30px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #94a3b8;
  cursor: pointer;
  transition:
    background-color 150ms ease,
    color 150ms ease;
}

.lq-sidebar__collapse:hover {
  background: #f1f5f9;
  color: #334155;
}

.lq-sidebar__collapse svg {
  width: 17px;
  height: 17px;
}

.lq-workspace {
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 48px;
  margin: 14px 0 12px;
  padding: 7px 9px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #f8fafc;
}

.lq-workspace__logo {
  display: block;
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  overflow: hidden;
  border: 1px solid #dbe3ee;
  border-radius: 8px;
  background: #ffffff;
}

.lq-workspace__logo img {
  box-sizing: border-box;
  width: 100%;
  height: 100%;
  padding: 3px;
  object-fit: contain;
}

.lq-workspace__logo.is-platform-fallback img {
  width: 38px;
  height: 38px;
  max-width: none;
  padding: 0;
  transform: translate(-4px, -1px);
}

.lq-workspace__name {
  min-width: 0;
  overflow: hidden;
  color: #334155;
  font-size: 13px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-navigation {
  min-height: 0;
  flex: 1;
  padding: 2px 0 12px;
  overflow-x: hidden;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #dbe3ee transparent;
}

.lq-navigation::-webkit-scrollbar {
  width: 5px;
}

.lq-navigation::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: #dbe3ee;
}

.lq-navigation__section {
  position: relative;
  margin-bottom: 3px;
}

.lq-navigation__primary,
.lq-settings-trigger {
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  min-height: 42px;
  padding: 6px 10px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: #536177;
  text-decoration: none;
  cursor: pointer;
  transition:
    border-color 150ms ease,
    background-color 150ms ease,
    color 150ms ease;
}

.lq-navigation__primary:hover,
.lq-settings-trigger:hover {
  background: #f5f7fa;
  color: #172033;
}

.lq-navigation__section.is-active
  > .lq-navigation__primary,
.lq-settings-trigger.is-active {
  border-color: #dbe7ff;
  background: #eff5ff;
  color: #1d4ed8;
}

.lq-navigation__icon {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  flex: 0 0 24px;
  color: #7c8aa0;
}

.lq-navigation__section.is-active
  > .lq-navigation__primary
  .lq-navigation__icon,
.lq-settings-trigger.is-active
  .lq-navigation__icon {
  color: #2563eb;
}

.lq-navigation__icon svg,
.lq-navigation__child-icon svg,
.lq-settings-menu svg {
  width: 18px;
  height: 18px;
}

.lq-navigation__label,
.lq-settings-trigger__label {
  min-width: 0;
  overflow: hidden;
  flex: 1;
  font-size: 13.5px;
  font-weight: 620;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lq-navigation__chevron {
  width: 15px;
  height: 15px;
  flex: 0 0 15px;
  color: #94a3b8;
  transition: transform 160ms ease;
}

.lq-navigation__section.is-expanded
  > .lq-navigation__primary
  .lq-navigation__chevron {
  transform: rotate(90deg);
}

.lq-navigation__children-shell {
  display: grid;
  grid-template-rows: 0fr;
  opacity: 0;
  transition:
    grid-template-rows 180ms ease,
    opacity 150ms ease;
}

.lq-navigation__children-shell.is-expanded {
  grid-template-rows: 1fr;
  opacity: 1;
}

.lq-navigation__children-panel {
  min-height: 0;
  overflow: hidden;
}

.lq-navigation__children {
  display: grid;
  gap: 2px;
  margin: 3px 0 6px;
  padding-left: 35px;
}

.lq-navigation__children > a {
  display: flex;
  align-items: center;
  gap: 9px;
  min-height: 36px;
  padding: 5px 9px;
  border-radius: 8px;
  color: #718096;
  font-size: 12.5px;
  font-weight: 560;
  text-decoration: none;
  transition:
    background-color 150ms ease,
    color 150ms ease;
}

.lq-navigation__children > a:hover {
  background: #f5f7fa;
  color: #334155;
}

.lq-navigation__children > a.is-active {
  background: #eff5ff;
  color: #1d4ed8;
  font-weight: 650;
}

.lq-navigation__child-icon {
  display: grid;
  place-items: center;
  width: 17px;
  height: 17px;
  flex: 0 0 17px;
}

.lq-navigation__child-icon svg {
  width: 15px;
  height: 15px;
}

.lq-sidebar__footer {
  position: relative;
  padding-top: 10px;
  border-top: 1px solid #f1f5f9;
}

.lq-settings-menu {
  position: absolute;
  z-index: 90;
  right: 0;
  bottom: calc(100% + 8px);
  display: grid;
  width: 216px;
  gap: 3px;
  padding: 8px;
  border: 1px solid #e2e8f0;
  border-radius: 11px;
  background: #ffffff;
  box-shadow: 0 16px 36px rgba(15, 23, 42, 0.12);
}

.lq-settings-menu > a {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 38px;
  padding: 6px 9px;
  border-radius: 8px;
  color: #536177;
  font-size: 13px;
  font-weight: 580;
  text-decoration: none;
}

.lq-settings-menu > a:hover {
  background: #f5f7fa;
  color: #172033;
}

.lq-settings-menu > a.is-active {
  background: #eff5ff;
  color: #1d4ed8;
}

.lq-sidebar.is-collapsed
  .lq-product,
.lq-sidebar.is-collapsed
  .lq-workspace__name,
.lq-sidebar.is-collapsed
  .lq-navigation__label,
.lq-sidebar.is-collapsed
  .lq-navigation__chevron,
.lq-sidebar.is-collapsed
  .lq-settings-trigger__label {
  display: none;
}

.lq-sidebar.is-collapsed
  .lq-sidebar__header {
  justify-content: center;
  padding-inline: 0;
}

.lq-sidebar.is-collapsed
  .lq-sidebar__collapse {
  margin-left: 0;
}

.lq-sidebar.is-collapsed
  .lq-workspace,
.lq-sidebar.is-collapsed
  .lq-navigation__primary,
.lq-sidebar.is-collapsed
  .lq-settings-trigger {
  justify-content: center;
  padding-inline: 8px;
}

.lq-sidebar.is-collapsed
  .lq-navigation__children-shell {
  display: none;
}

.lq-sidebar.is-collapsed
  .lq-settings-menu {
  right: auto;
  bottom: 0;
  left: calc(100% + 10px);
}

@media (max-width: 900px) {
  .lq-sidebar,
  .lq-sidebar.is-collapsed {
    position: fixed;
    inset: 0 auto 0 0;
    width: 260px;
    height: 100vh;
    height: 100svh;
    flex-basis: 260px;
    padding: 16px 12px 12px;
    box-shadow: 20px 0 50px rgba(15, 23, 42, 0.14);
    transform: translateX(-104%);
  }

  .lq-sidebar.is-mobile-open {
    transform: translateX(0);
  }

  .lq-sidebar.is-mobile-open
    .lq-product {
    display: inline-flex;
  }

  .lq-sidebar.is-mobile-open
    .lq-workspace__name,
  .lq-sidebar.is-mobile-open
    .lq-navigation__label,
  .lq-sidebar.is-mobile-open
    .lq-navigation__chevron,
  .lq-sidebar.is-mobile-open
    .lq-settings-trigger__label {
    display: block;
  }

  .lq-sidebar.is-mobile-open
    .lq-sidebar__header {
    justify-content: initial;
    padding-inline: 4px;
  }

  .lq-sidebar.is-mobile-open
    .lq-sidebar__collapse {
    margin-left: auto;
  }

  .lq-sidebar.is-mobile-open
    .lq-workspace,
  .lq-sidebar.is-mobile-open
    .lq-navigation__primary,
  .lq-sidebar.is-mobile-open
    .lq-settings-trigger {
    justify-content: initial;
    padding-inline: 10px;
  }

  .lq-sidebar.is-mobile-open
    .lq-navigation__children-shell {
    display: grid;
  }

  .lq-sidebar.is-mobile-open
    .lq-settings-menu {
    right: 0;
    bottom: calc(100% + 8px);
    left: auto;
  }
}

@media (prefers-reduced-motion: reduce) {
  .lq-sidebar,
  .lq-navigation__primary,
  .lq-navigation__children-shell,
  .lq-navigation__chevron,
  .lq-settings-trigger {
    transition: none;
  }
}
</style>

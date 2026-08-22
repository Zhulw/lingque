<template>
  <header class="landing-nav" :class="`tone-${navTone}`" aria-label="官网主导航">
    <div class="nav-inner">
      <RouterLink class="brand" to="/" @click.prevent="scrollToSection('hero')">
        <span class="brand-mark">
          <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
        </span>
        <span class="brand-text">
          <strong>灵雀 GEO</strong>
          <small>AI Answer Growth OS</small>
        </span>
      </RouterLink>

      <nav class="nav-links" aria-label="页面导航">
        <a
          v-for="item in navItems"
          :key="item.id"
          :href="`#${item.id}`"
          :class="{ active: activeSection === item.id }"
          @click.prevent="scrollToSection(item.id)"
        >
          {{ item.label }}
        </a>
      </nav>

      <div class="nav-actions">
        <RouterLink class="login-link" to="/login">登录</RouterLink>
        <RouterLink class="nav-cta" to="/login?redirect=/workspace/monitoring/runs">
          免费跑一次 AI 监测
          <span>→</span>
        </RouterLink>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

type SectionId = 'hero' | 'product' | 'workflow' | 'trust'
type NavTone = 'light' | 'dark'

const navItems: Array<{
  id: SectionId
  label: string
}> = [
  { id: 'hero', label: '首页' },
  { id: 'product', label: '产品能力' },
  { id: 'workflow', label: '增长闭环' },
  { id: 'trust', label: '企业级能力' },
]

const observedSections: SectionId[] = ['hero', 'product', 'workflow', 'trust']

const sectionToneMap: Record<SectionId, NavTone> = {
  hero: 'light',
  product: 'light',
  workflow: 'dark',
  trust: 'light',
}

const activeSection = ref<SectionId>('hero')
const lockedSection = ref<SectionId | null>(null)

const navTone = computed(() => {
  return sectionToneMap[activeSection.value] || 'light'
})

let ticking = false
let scrollLockTimer: number | undefined

function getSectionTop(id: SectionId) {
  const target = document.getElementById(id)

  if (!target) {
    return 0
  }

  return target.offsetTop
}

function scrollToSection(id: SectionId) {
  const target = document.getElementById(id)

  if (!target) {
    return
  }

  activeSection.value = id
  lockedSection.value = id

  window.clearTimeout(scrollLockTimer)

  window.scrollTo({
    top: getSectionTop(id),
    behavior: 'smooth',
  })

  window.history.replaceState(null, '', id === 'hero' ? '/' : `#${id}`)

  scrollLockTimer = window.setTimeout(() => {
    lockedSection.value = null
    updateActiveSection()
  }, 780)
}

function updateActiveSection() {
  if (lockedSection.value) {
    activeSection.value = lockedSection.value
    return
  }

  const scrollY = window.scrollY
  const viewportMiddle = scrollY + window.innerHeight * 0.42

  let current: SectionId = 'hero'

  for (const id of observedSections) {
    const target = document.getElementById(id)

    if (!target) {
      continue
    }

    const top = target.offsetTop
    const bottom = top + target.offsetHeight

    if (viewportMiddle >= top && viewportMiddle < bottom) {
      current = id
      break
    }
  }

  activeSection.value = current
}

function requestActiveUpdate() {
  if (ticking) {
    return
  }

  ticking = true

  window.requestAnimationFrame(() => {
    updateActiveSection()
    ticking = false
  })
}

function syncFromHash() {
  const hash = window.location.hash.replace('#', '') as SectionId

  if (observedSections.includes(hash)) {
    window.setTimeout(() => {
      scrollToSection(hash)
    }, 80)
    return
  }

  updateActiveSection()
}

onMounted(() => {
  syncFromHash()

  window.addEventListener('scroll', requestActiveUpdate, { passive: true })
  window.addEventListener('resize', requestActiveUpdate)
})

onBeforeUnmount(() => {
  window.clearTimeout(scrollLockTimer)
  window.removeEventListener('scroll', requestActiveUpdate)
  window.removeEventListener('resize', requestActiveUpdate)
})
</script>

<style scoped>
.landing-nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  width: 100%;
  padding: 14px 0 10px;
  transition:
    background 0.28s ease,
    color 0.28s ease,
    backdrop-filter 0.28s ease;
  backdrop-filter: blur(18px);
}

.landing-nav.tone-light {
  background: linear-gradient(
    180deg,
    rgba(251, 250, 246, 0.92) 0%,
    rgba(251, 250, 246, 0.74) 72%,
    rgba(251, 250, 246, 0) 100%
  );
}

.landing-nav.tone-dark {
  background: linear-gradient(
    180deg,
    rgba(5, 48, 43, 0.94) 0%,
    rgba(5, 48, 43, 0.8) 72%,
    rgba(5, 48, 43, 0) 100%
  );
}

.nav-inner {
  width: var(--landing-container, min(1180px, calc(100% - 48px)));
  height: 64px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 36px;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 13px;
  width: fit-content;
  color: var(--landing-text-main, #10201d);
  text-decoration: none;
}

.brand-mark {
  width: 46px;
  height: 46px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(16, 32, 29, 0.08);
  box-shadow: 0 10px 28px rgba(18, 36, 32, 0.08);
  backdrop-filter: blur(14px);
  transition:
    background 0.28s ease,
    border-color 0.28s ease,
    box-shadow 0.28s ease;
}

.brand-mark img {
  width: 36px;
  height: 36px;
  object-fit: contain;
}

.brand-text {
  display: grid;
  gap: 2px;
}

.brand-text strong {
  color: var(--landing-text-main, #10201d);
  font-size: 18px;
  line-height: 1;
  font-weight: 950;
  letter-spacing: -0.03em;
  transition: color 0.28s ease;
}

.brand-text small {
  color: var(--landing-text-soft, #8a9692);
  font-size: 10px;
  line-height: 1;
  font-weight: 850;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  transition: color 0.28s ease;
}

.nav-links {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  padding: 7px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow:
    0 14px 42px rgba(18, 36, 32, 0.065),
    inset 0 1px 0 rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(20px);
  transition:
    background 0.28s ease,
    border-color 0.28s ease,
    box-shadow 0.28s ease;
}

.nav-links a {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 86px;
  height: 38px;
  padding: 0 16px;
  border-radius: 999px;
  color: var(--landing-text-muted, #63716d);
  text-decoration: none;
  font-size: 14px;
  font-weight: 850;
  letter-spacing: -0.01em;
  white-space: nowrap;
  transition:
    color 0.18s ease,
    background 0.18s ease,
    transform 0.18s ease,
    box-shadow 0.18s ease;
}

.nav-links a:hover {
  color: var(--landing-primary-dark, #0b4f4a);
  background: rgba(15, 118, 110, 0.08);
  transform: translateY(-1px);
  box-shadow: inset 0 0 0 1px rgba(15, 118, 110, 0.08);
}

.nav-links a.active {
  color: #fff;
  background: linear-gradient(
    135deg,
    var(--landing-primary, #0f766e),
    var(--landing-primary-dark, #0b4f4a)
  );
  box-shadow:
    0 12px 26px rgba(15, 118, 110, 0.2),
    inset 0 1px 0 rgba(255, 255, 255, 0.22);
}

.nav-actions {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}

.login-link {
  color: var(--landing-text-muted, #63716d);
  text-decoration: none;
  font-size: 14px;
  font-weight: 850;
  transition: color 0.18s ease;
}

.login-link:hover {
  color: var(--landing-text-main, #10201d);
}

.nav-cta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  height: 46px;
  padding: 0 20px;
  border-radius: 999px;
  color: #fff;
  text-decoration: none;
  background:
    linear-gradient(135deg, rgba(15, 118, 110, 0.98), rgba(11, 79, 74, 0.98));
  box-shadow:
    0 16px 38px rgba(15, 118, 110, 0.22),
    inset 0 1px 0 rgba(255, 255, 255, 0.22);
  font-size: 14px;
  font-weight: 950;
  transition:
    transform 0.18s ease,
    box-shadow 0.18s ease,
    background 0.28s ease;
}

.nav-cta:hover {
  transform: translateY(-2px);
  box-shadow:
    0 22px 46px rgba(15, 118, 110, 0.28),
    inset 0 1px 0 rgba(255, 255, 255, 0.24);
}

.nav-cta span {
  transition: transform 0.18s ease;
}

.nav-cta:hover span {
  transform: translateX(2px);
}

.tone-dark .brand-text strong,
.tone-dark .login-link {
  color: rgba(255, 255, 255, 0.96);
}

.tone-dark .brand-text small {
  color: rgba(255, 255, 255, 0.58);
}

.tone-dark .nav-links {
  border-color: rgba(255, 255, 255, 0.16);
  background: rgba(255, 255, 255, 0.13);
  box-shadow:
    0 18px 44px rgba(0, 0, 0, 0.12),
    inset 0 1px 0 rgba(255, 255, 255, 0.14);
}

.tone-dark .nav-links a {
  color: rgba(255, 255, 255, 0.68);
}

.tone-dark .nav-links a:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.12);
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.12);
}

.tone-dark .nav-links a.active {
  color: #07312d;
  background: rgba(255, 255, 255, 0.94);
  box-shadow:
    0 14px 30px rgba(0, 0, 0, 0.14),
    inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.tone-dark .nav-cta {
  color: #07312d;
  background: rgba(255, 255, 255, 0.94);
  box-shadow:
    0 16px 38px rgba(0, 0, 0, 0.14),
    inset 0 1px 0 rgba(255, 255, 255, 0.92);
}

.tone-dark .brand-mark {
  border-color: rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.88);
}

@media (max-width: 1000px) {
  .landing-nav {
    padding: 12px 0 8px;
  }

  .nav-inner {
    width: min(100% - 28px, 760px);
    height: 56px;
    grid-template-columns: 1fr auto;
  }

  .nav-links {
    display: none;
  }

  .brand-text small {
    display: none;
  }

  .brand-text strong {
    font-size: 16px;
  }

  .brand-mark {
    width: 42px;
    height: 42px;
    border-radius: 14px;
  }

  .brand-mark img {
    width: 33px;
    height: 33px;
  }

  .login-link {
    display: none;
  }

  .nav-cta {
    height: 42px;
    padding: 0 16px;
    font-size: 13px;
  }
}

@media (max-width: 520px) {
  .brand-text {
    display: none;
  }

  .nav-cta {
    padding: 0 14px;
  }
}
</style>

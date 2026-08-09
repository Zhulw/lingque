<template>
  <div class="tutorial-page">
    <section class="tutorial-hero">
      <div class="tutorial-hero__glow tutorial-hero__glow--one"></div>
      <div class="tutorial-hero__glow tutorial-hero__glow--two"></div>
      <div class="tutorial-hero__content">
        <div class="tutorial-kicker">
          <span class="tutorial-kicker__mark">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3V4Z"></path>
              <path d="M8 4v16M11 9h5M11 13h5"></path>
            </svg>
          </span>
          灵雀新手学院
        </div>
        <h1>从第一次登录，到跑通 GEO 增长闭环</h1>
        <p>
          按真实业务顺序学习系统全部客户功能。每一步都告诉你去哪里、怎么做，
          以及做到什么程度才算完成。
        </p>
        <div class="tutorial-hero__actions">
          <button class="tutorial-button tutorial-button--primary" type="button" @click="startQuickGuide">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9 6 6 6-6 6"></path></svg>
            {{ completedCount ? '继续学习' : '开始 8 步快速上手' }}
          </button>
          <button class="tutorial-button tutorial-button--soft" type="button" @click="focusSearch">
            <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"></circle><path d="m20 20-4-4"></path></svg>
            搜索功能教程
          </button>
        </div>
        <div class="tutorial-hero__meta">
          <span><strong>{{ totalGuides }}</strong> 个功能指南</span>
          <span><strong>{{ totalSteps }}</strong> 个清晰步骤</span>
          <span><strong>8</strong> 个业务阶段</span>
        </div>
      </div>

      <aside class="tutorial-progress-card" aria-label="学习进度">
        <div class="tutorial-progress-card__head">
          <span>你的学习进度</span>
          <strong>{{ progressPercent }}%</strong>
        </div>
        <div class="tutorial-progress-ring" :style="{ '--progress': `${progressPercent * 3.6}deg` }">
          <div>
            <strong>{{ completedCount }}</strong>
            <span>/ {{ totalGuides }} 已掌握</span>
          </div>
        </div>
        <div class="tutorial-progress-card__bar"><i :style="{ width: `${progressPercent}%` }"></i></div>
        <p v-if="nextGuide">下一项：{{ nextGuide.title }}</p>
        <p v-else>太棒了，全部指南已经完成。</p>
        <button v-if="completedCount" type="button" @click="resetProgress">重置进度</button>
      </aside>
    </section>

    <section class="tutorial-quickstart">
      <div class="tutorial-section-heading">
        <div>
          <span>推荐路径</span>
          <h2>新客户 8 步快速上手</h2>
          <p>第一次使用建议按顺序完成，约 60 分钟搭好完整运营基础。</p>
        </div>
        <div class="tutorial-quickstart__count">{{ quickCompleted }}/8 完成</div>
      </div>
      <div class="tutorial-path" role="list">
        <button
          v-for="(guide, index) in quickGuides"
          :key="guide.id"
          class="tutorial-path__item"
          :class="{ 'is-complete': isCompleted(guide.id) }"
          type="button"
          role="listitem"
          @click="openGuide(guide.id)"
        >
          <span class="tutorial-path__number">
            <svg v-if="isCompleted(guide.id)" viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12 4 4L19 7"></path></svg>
            <template v-else>{{ index + 1 }}</template>
          </span>
          <span>
            <small>第 {{ index + 1 }} 步</small>
            <strong>{{ guide.title }}</strong>
          </span>
          <svg class="tutorial-path__arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 6 6 6-6 6"></path></svg>
        </button>
      </div>
    </section>

    <div class="tutorial-workspace">
      <aside class="tutorial-nav">
        <div class="tutorial-search">
          <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"></circle><path d="m20 20-4-4"></path></svg>
          <input
            ref="searchInputRef"
            v-model="query"
            type="search"
            placeholder="搜索功能或问题"
            aria-label="搜索教程"
          />
          <button v-if="query" type="button" aria-label="清空搜索" @click="query = ''">×</button>
        </div>

        <nav aria-label="教程章节">
          <button
            v-for="chapter in tutorialChapters"
            :key="chapter.id"
            type="button"
            :class="{ 'is-active': activeChapter === chapter.id }"
            @click="scrollToChapter(chapter.id)"
          >
            <i :style="{ background: chapter.color }"></i>
            <span><small>{{ chapter.index }}</small>{{ chapter.title }}</span>
            <em>{{ chapterCompleted(chapter) }}/{{ chapter.guides.length }}</em>
          </button>
        </nav>

        <div class="tutorial-help-card">
          <span>没找到答案？</span>
          <strong>问问 GEO 运营小助理</strong>
          <p>它可以结合你所在的页面继续讲解。</p>
        </div>
      </aside>

      <main class="tutorial-content">
        <div v-if="query && !filteredChapters.length" class="tutorial-empty">
          <span>
            <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"></circle><path d="m20 20-4-4"></path></svg>
          </span>
          <h3>没有找到“{{ query }}”</h3>
          <p>试试搜索“生图”“API Key”“流量归因”或“发布”。</p>
          <button type="button" @click="query = ''">查看全部教程</button>
        </div>

        <section
          v-for="chapter in filteredChapters"
          :id="`tutorial-${chapter.id}`"
          :key="chapter.id"
          class="tutorial-chapter"
          :data-chapter="chapter.id"
        >
          <header class="tutorial-chapter__header">
            <div class="tutorial-chapter__index" :style="{ '--chapter-color': chapter.color }">{{ chapter.index }}</div>
            <div>
              <span>{{ chapter.eyebrow }}</span>
              <h2>{{ chapter.title }}</h2>
              <p>{{ chapter.description }}</p>
            </div>
          </header>

          <article
            v-for="guide in chapter.guides"
            :id="`guide-${guide.id}`"
            :key="guide.id"
            class="tutorial-guide"
            :class="{
              'is-open': openGuideIds.has(guide.id),
              'is-complete': isCompleted(guide.id)
            }"
          >
            <button class="tutorial-guide__trigger" type="button" @click="toggleGuide(guide.id)">
              <span class="tutorial-guide__status">
                <svg v-if="isCompleted(guide.id)" viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12 4 4L19 7"></path></svg>
                <span v-else>{{ guide.steps.length }}</span>
              </span>
              <span class="tutorial-guide__intro">
                <span class="tutorial-guide__badges">
                  <em>{{ guide.time }}</em>
                  <em v-if="guide.role" class="is-role">{{ guide.role }}</em>
                </span>
                <strong>{{ guide.title }}</strong>
                <small>{{ guide.summary }}</small>
              </span>
              <span class="tutorial-guide__chevron">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 9 5 5 5-5"></path></svg>
              </span>
            </button>

            <div v-if="openGuideIds.has(guide.id)" class="tutorial-guide__body">
              <ol class="tutorial-steps">
                <li v-for="(item, stepIndex) in guide.steps" :key="item.title">
                  <span>{{ stepIndex + 1 }}</span>
                  <div><strong>{{ item.title }}</strong><p>{{ item.detail }}</p></div>
                </li>
              </ol>

              <div v-if="guide.tips?.length" class="tutorial-tips">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 18h6M10 22h4"></path><path d="M8.5 15.5A7 7 0 1 1 15.5 15.5C14.4 16.3 14 17 14 18h-4c0-1-.4-1.7-1.5-2.5Z"></path></svg>
                <div><strong>操作提示</strong><p v-for="tip in guide.tips" :key="tip">{{ tip }}</p></div>
              </div>

              <div class="tutorial-result">
                <span>完成标志</span>
                <p>{{ guide.result }}</p>
              </div>

              <footer class="tutorial-guide__footer">
                <router-link v-if="guide.route" :to="guide.route" class="tutorial-enter-link">
                  {{ guide.routeLabel || '进入功能' }}
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9 6 6 6-6 6"></path></svg>
                </router-link>
                <button
                  class="tutorial-complete-button"
                  :class="{ 'is-complete': isCompleted(guide.id) }"
                  type="button"
                  @click="toggleComplete(guide.id)"
                >
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m5 12 4 4L19 7"></path></svg>
                  {{ isCompleted(guide.id) ? '已掌握 · 点击取消' : '标记为已掌握' }}
                </button>
              </footer>
            </div>
          </article>
        </section>

        <section v-if="!query" class="tutorial-faq">
          <div class="tutorial-section-heading">
            <div><span>常见问题</span><h2>遇到问题，先看这里</h2></div>
          </div>
          <div class="tutorial-faq__list">
            <details v-for="faq in tutorialFaqs" :key="faq.question">
              <summary>{{ faq.question }}<span>＋</span></summary>
              <p>{{ faq.answer }}</p>
            </details>
          </div>
        </section>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  quickStartGuideIds,
  tutorialChapters,
  tutorialFaqs,
  type TutorialChapter,
  type TutorialGuide
} from './tutorial-data'

const STORAGE_KEY = 'lingque_tutorial_completed_v1'
const query = ref('')
const activeChapter = ref(tutorialChapters[0].id)
const searchInputRef = ref<HTMLInputElement | null>(null)
const openGuideIds = ref(new Set<string>([quickStartGuideIds[0]]))
const completedGuideIds = ref(new Set<string>())
let chapterObserver: IntersectionObserver | null = null

const allGuides = computed(() => tutorialChapters.flatMap((chapter) => chapter.guides))
const totalGuides = computed(() => allGuides.value.length)
const totalSteps = computed(() => allGuides.value.reduce((sum, guide) => sum + guide.steps.length, 0))
const completedCount = computed(() => completedGuideIds.value.size)
const progressPercent = computed(() => Math.round((completedCount.value / totalGuides.value) * 100))
const nextGuide = computed(() => allGuides.value.find((guide) => !isCompleted(guide.id)))
const quickGuides = computed(() => quickStartGuideIds
  .map((id) => allGuides.value.find((guide) => guide.id === id))
  .filter((guide): guide is TutorialGuide => Boolean(guide)))
const quickCompleted = computed(() => quickGuides.value.filter((guide) => isCompleted(guide.id)).length)

const filteredChapters = computed(() => {
  const keyword = query.value.trim().toLowerCase()
  if (!keyword) return tutorialChapters
  return tutorialChapters
    .map((chapter) => ({
      ...chapter,
      guides: chapter.guides.filter((guide) => [
        guide.title,
        guide.summary,
        guide.result,
        ...guide.keywords,
        ...guide.steps.flatMap((item) => [item.title, item.detail]),
        ...(guide.tips || [])
      ].join(' ').toLowerCase().includes(keyword))
    }))
    .filter((chapter) => chapter.guides.length)
})

function isCompleted(id: string) {
  return completedGuideIds.value.has(id)
}

function persistProgress() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify([...completedGuideIds.value]))
}

function toggleComplete(id: string) {
  const next = new Set(completedGuideIds.value)
  if (next.has(id)) next.delete(id)
  else {
    next.add(id)
    ElMessage.success('学习进度已记录')
  }
  completedGuideIds.value = next
  persistProgress()
}

function chapterCompleted(chapter: TutorialChapter) {
  return chapter.guides.filter((guide) => isCompleted(guide.id)).length
}

function toggleGuide(id: string) {
  const next = new Set(openGuideIds.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  openGuideIds.value = next
}

async function openGuide(id: string) {
  query.value = ''
  openGuideIds.value = new Set([...openGuideIds.value, id])
  await nextTick()
  document.getElementById(`guide-${id}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

function startQuickGuide() {
  const target = quickGuides.value.find((guide) => !isCompleted(guide.id)) || quickGuides.value[0]
  if (target) openGuide(target.id)
}

function focusSearch() {
  searchInputRef.value?.focus()
  searchInputRef.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

function scrollToChapter(id: string) {
  activeChapter.value = id
  document.getElementById(`tutorial-${id}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function resetProgress() {
  try {
    await ElMessageBox.confirm('确定清空所有教程学习记录吗？', '重置学习进度', {
      confirmButtonText: '确认重置', cancelButtonText: '取消', type: 'warning'
    })
    completedGuideIds.value = new Set()
    persistProgress()
    ElMessage.success('学习进度已重置')
  } catch {
    // 用户取消。
  }
}

onMounted(() => {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]')
    const validIds = new Set(allGuides.value.map((guide) => guide.id))
    completedGuideIds.value = new Set(
      Array.isArray(saved) ? saved.filter((id): id is string => typeof id === 'string' && validIds.has(id)) : []
    )
  } catch {
    completedGuideIds.value = new Set()
  }

  chapterObserver = new IntersectionObserver((entries) => {
    const visible = entries
      .filter((entry) => entry.isIntersecting)
      .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0]
    const chapterId = (visible?.target as HTMLElement | undefined)?.dataset.chapter
    if (chapterId) activeChapter.value = chapterId
  }, { rootMargin: '-120px 0px -60% 0px', threshold: [0.05, 0.2, 0.5] })
  document.querySelectorAll<HTMLElement>('[data-chapter]').forEach((element) => chapterObserver?.observe(element))
})

onBeforeUnmount(() => chapterObserver?.disconnect())
</script>

<style scoped>
.tutorial-page {
  --ink: #192238;
  --muted: #657087;
  --line: #e8eaf1;
  width: min(1480px, 100%);
  margin: 0 auto;
  padding: 26px 30px 80px;
  color: var(--ink);
}

.tutorial-hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 50px;
  min-height: 400px;
  padding: 54px 58px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, .12);
  border-radius: 30px;
  color: #fff;
  background: linear-gradient(130deg, #161b35 0%, #252452 52%, #21365d 100%);
  box-shadow: 0 24px 60px rgba(26, 31, 64, .2);
}

.tutorial-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  opacity: .18;
  background-image: linear-gradient(rgba(255,255,255,.08) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,.08) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: linear-gradient(to right, #000, transparent 75%);
}

.tutorial-hero__glow { position: absolute; border-radius: 999px; filter: blur(2px); pointer-events: none; }
.tutorial-hero__glow--one { width: 360px; height: 360px; right: 220px; top: -220px; background: rgba(127, 99, 255, .26); }
.tutorial-hero__glow--two { width: 260px; height: 260px; left: 36%; bottom: -210px; background: rgba(54, 209, 181, .2); }
.tutorial-hero__content, .tutorial-progress-card { position: relative; z-index: 1; }
.tutorial-hero__content { align-self: center; max-width: 760px; }
.tutorial-kicker { display: flex; align-items: center; gap: 10px; margin-bottom: 22px; color: #d9d8ff; font-size: 14px; font-weight: 700; letter-spacing: .12em; }
.tutorial-kicker__mark { display: grid; place-items: center; width: 36px; height: 36px; border: 1px solid rgba(255,255,255,.2); border-radius: 12px; background: rgba(255,255,255,.1); }
.tutorial-kicker svg { width: 20px; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
.tutorial-hero h1 { max-width: 700px; margin: 0; font-size: clamp(36px, 4vw, 56px); line-height: 1.12; letter-spacing: -.04em; }
.tutorial-hero__content > p { max-width: 660px; margin: 22px 0 0; color: rgba(240,243,255,.72); font-size: 17px; line-height: 1.85; }
.tutorial-hero__actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 30px; }
.tutorial-button { display: inline-flex; align-items: center; gap: 8px; min-height: 46px; padding: 0 20px; border: 0; border-radius: 13px; font-weight: 700; cursor: pointer; transition: transform .2s, box-shadow .2s, background .2s; }
.tutorial-button:hover { transform: translateY(-2px); }
.tutorial-button svg { width: 18px; fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
.tutorial-button--primary { color: #28204e; background: #fff; box-shadow: 0 12px 28px rgba(0,0,0,.18); }
.tutorial-button--soft { color: #fff; border: 1px solid rgba(255,255,255,.2); background: rgba(255,255,255,.08); }
.tutorial-hero__meta { display: flex; flex-wrap: wrap; gap: 24px; margin-top: 30px; color: rgba(235,239,255,.62); font-size: 13px; }
.tutorial-hero__meta strong { color: #fff; font-size: 16px; }

.tutorial-progress-card { align-self: center; padding: 24px; border: 1px solid rgba(255,255,255,.14); border-radius: 22px; background: rgba(255,255,255,.08); box-shadow: inset 0 1px 0 rgba(255,255,255,.1); backdrop-filter: blur(14px); }
.tutorial-progress-card__head { display: flex; align-items: center; justify-content: space-between; color: rgba(255,255,255,.72); font-size: 13px; }
.tutorial-progress-card__head strong { color: #a99cff; font-size: 22px; }
.tutorial-progress-ring { display: grid; place-items: center; width: 144px; height: 144px; margin: 24px auto; border-radius: 50%; background: conic-gradient(#9e8dff var(--progress), rgba(255,255,255,.1) 0); }
.tutorial-progress-ring::before { content: ''; grid-area: 1 / 1; width: 120px; height: 120px; border-radius: 50%; background: #25274e; }
.tutorial-progress-ring div { z-index: 1; grid-area: 1 / 1; display: flex; flex-direction: column; align-items: center; }
.tutorial-progress-ring strong { font-size: 38px; line-height: 1; }
.tutorial-progress-ring span { margin-top: 6px; color: rgba(255,255,255,.58); font-size: 12px; }
.tutorial-progress-card__bar { height: 6px; overflow: hidden; border-radius: 99px; background: rgba(255,255,255,.1); }
.tutorial-progress-card__bar i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #a28fff, #70d7c1); transition: width .35s ease; }
.tutorial-progress-card p { min-height: 40px; margin: 15px 0 0; color: rgba(255,255,255,.68); font-size: 13px; line-height: 1.55; }
.tutorial-progress-card button { padding: 0; border: 0; color: #c9c4ff; background: transparent; font-size: 12px; cursor: pointer; }

.tutorial-quickstart { margin-top: 48px; }
.tutorial-section-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 20px; margin-bottom: 22px; }
.tutorial-section-heading span { color: #6b5bd5; font-size: 12px; font-weight: 800; letter-spacing: .14em; text-transform: uppercase; }
.tutorial-section-heading h2 { margin: 6px 0 0; font-size: 27px; letter-spacing: -.025em; }
.tutorial-section-heading p { margin: 8px 0 0; color: var(--muted); font-size: 14px; }
.tutorial-quickstart__count { flex: 0 0 auto; padding: 9px 14px; border: 1px solid #dedaf8; border-radius: 99px; color: #5c4eb8; background: #f6f4ff; font-size: 13px; font-weight: 700; }
.tutorial-path { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.tutorial-path__item { position: relative; display: flex; align-items: center; gap: 13px; min-width: 0; padding: 17px; border: 1px solid var(--line); border-radius: 16px; text-align: left; color: var(--ink); background: #fff; cursor: pointer; box-shadow: 0 5px 18px rgba(30,39,70,.04); transition: .2s ease; }
.tutorial-path__item:hover { z-index: 1; border-color: #c9c2f2; transform: translateY(-3px); box-shadow: 0 13px 28px rgba(48,43,98,.1); }
.tutorial-path__item.is-complete { border-color: #cce8df; background: #f8fdfa; }
.tutorial-path__number { display: grid; flex: 0 0 auto; place-items: center; width: 36px; height: 36px; border-radius: 12px; color: #6152c4; background: #f0edff; font-weight: 800; }
.is-complete .tutorial-path__number { color: #19745e; background: #dff5ec; }
.tutorial-path__number svg { width: 18px; fill: none; stroke: currentColor; stroke-width: 2.5; }
.tutorial-path__item > span:nth-child(2) { display: flex; min-width: 0; flex-direction: column; }
.tutorial-path__item small { color: #9299aa; font-size: 10px; }
.tutorial-path__item strong { overflow: hidden; margin-top: 3px; font-size: 13px; text-overflow: ellipsis; white-space: nowrap; }
.tutorial-path__arrow { width: 16px; margin-left: auto; fill: none; stroke: #a1a6b4; stroke-width: 2; }

.tutorial-workspace { display: grid; grid-template-columns: 236px minmax(0, 1fr); gap: 34px; margin-top: 54px; align-items: start; }
.tutorial-nav { position: sticky; top: 24px; }
.tutorial-search { position: relative; display: flex; align-items: center; height: 44px; margin-bottom: 18px; border: 1px solid #dddfea; border-radius: 13px; background: #fff; box-shadow: 0 5px 18px rgba(30,39,70,.04); }
.tutorial-search svg { width: 18px; margin-left: 14px; fill: none; stroke: #8d94a5; stroke-width: 1.8; }
.tutorial-search input { min-width: 0; flex: 1; height: 100%; padding: 0 8px; border: 0; outline: 0; color: var(--ink); background: transparent; }
.tutorial-search button { width: 34px; border: 0; color: #8d94a5; background: transparent; font-size: 20px; cursor: pointer; }
.tutorial-nav nav { display: flex; flex-direction: column; gap: 4px; }
.tutorial-nav nav button { display: flex; align-items: center; gap: 10px; min-height: 43px; padding: 0 10px; border: 0; border-radius: 11px; color: #687286; text-align: left; background: transparent; cursor: pointer; transition: .18s; }
.tutorial-nav nav button:hover { color: var(--ink); background: #f4f5f8; }
.tutorial-nav nav button.is-active { color: #39305f; background: #f1effc; font-weight: 700; }
.tutorial-nav nav i { width: 7px; height: 7px; border-radius: 99px; }
.tutorial-nav nav span { display: flex; flex: 1; gap: 8px; }
.tutorial-nav nav small { width: 18px; color: #a2a8b6; font-size: 10px; }
.tutorial-nav nav em { color: #a0a6b3; font-size: 10px; font-style: normal; }
.tutorial-help-card { margin-top: 22px; padding: 17px; border: 1px solid #e3e0f4; border-radius: 15px; background: linear-gradient(145deg, #f8f7ff, #f0f7fa); }
.tutorial-help-card span { color: #7667cc; font-size: 11px; font-weight: 700; }
.tutorial-help-card strong { display: block; margin-top: 6px; font-size: 13px; }
.tutorial-help-card p { margin: 6px 0 0; color: #7a8395; font-size: 11px; line-height: 1.55; }

.tutorial-content { min-width: 0; }
.tutorial-chapter { scroll-margin-top: 24px; margin-bottom: 58px; }
.tutorial-chapter__header { display: flex; gap: 18px; margin-bottom: 20px; }
.tutorial-chapter__index { display: grid; flex: 0 0 auto; place-items: center; width: 48px; height: 48px; border-radius: 15px; color: var(--chapter-color); background: color-mix(in srgb, var(--chapter-color) 10%, white); font-size: 15px; font-weight: 900; }
.tutorial-chapter__header span { color: #7e8596; font-size: 11px; font-weight: 700; letter-spacing: .12em; }
.tutorial-chapter__header h2 { margin: 2px 0 4px; font-size: 25px; letter-spacing: -.02em; }
.tutorial-chapter__header p { max-width: 760px; margin: 0; color: var(--muted); font-size: 14px; line-height: 1.7; }
.tutorial-guide { margin-bottom: 12px; overflow: hidden; border: 1px solid var(--line); border-radius: 18px; background: #fff; box-shadow: 0 5px 18px rgba(31,39,69,.035); transition: border-color .2s, box-shadow .2s; }
.tutorial-guide.is-open { border-color: #d5d0ef; box-shadow: 0 15px 40px rgba(39,35,77,.08); }
.tutorial-guide.is-complete { border-color: #d4eade; }
.tutorial-guide__trigger { display: flex; align-items: center; gap: 16px; width: 100%; min-height: 96px; padding: 18px 20px; border: 0; text-align: left; color: inherit; background: transparent; cursor: pointer; }
.tutorial-guide__status { display: grid; flex: 0 0 auto; place-items: center; width: 40px; height: 40px; border-radius: 13px; color: #6556c8; background: #f0edff; font-size: 12px; font-weight: 800; }
.is-complete .tutorial-guide__status { color: #19745e; background: #e2f5ed; }
.tutorial-guide__status svg { width: 19px; fill: none; stroke: currentColor; stroke-width: 2.5; }
.tutorial-guide__intro { display: flex; min-width: 0; flex: 1; flex-direction: column; }
.tutorial-guide__intro > strong { margin-top: 5px; font-size: 17px; letter-spacing: -.01em; }
.tutorial-guide__intro > small { margin-top: 5px; overflow: hidden; color: var(--muted); font-size: 13px; text-overflow: ellipsis; white-space: nowrap; }
.tutorial-guide__badges { display: flex; gap: 7px; }
.tutorial-guide__badges em { padding: 3px 7px; border-radius: 6px; color: #777f90; background: #f4f5f7; font-size: 10px; font-style: normal; }
.tutorial-guide__badges em.is-role { color: #96601d; background: #fff3de; }
.tutorial-guide__chevron { display: grid; flex: 0 0 auto; place-items: center; width: 32px; height: 32px; border-radius: 10px; background: #f5f5f8; }
.tutorial-guide__chevron svg { width: 17px; fill: none; stroke: #757d8d; stroke-width: 2; transition: transform .2s; }
.is-open .tutorial-guide__chevron svg { transform: rotate(180deg); }
.tutorial-guide__body { padding: 4px 22px 22px 78px; border-top: 1px solid #f0f1f4; }
.tutorial-steps { margin: 0; padding: 22px 0 0; list-style: none; }
.tutorial-steps li { position: relative; display: grid; grid-template-columns: 32px minmax(0, 1fr); gap: 14px; padding-bottom: 22px; }
.tutorial-steps li:not(:last-child)::before { content: ''; position: absolute; top: 32px; bottom: 0; left: 15px; width: 1px; background: #e2e4eb; }
.tutorial-steps li > span { z-index: 1; display: grid; place-items: center; width: 32px; height: 32px; border: 1px solid #dddfea; border-radius: 50%; color: #6556c8; background: #fff; font-size: 12px; font-weight: 800; }
.tutorial-steps strong { font-size: 14px; }
.tutorial-steps p { margin: 5px 0 0; color: #667185; font-size: 13px; line-height: 1.7; }
.tutorial-tips { display: flex; gap: 12px; margin: 0 0 18px 46px; padding: 14px 16px; border: 1px solid #f0dfb8; border-radius: 13px; color: #71501c; background: #fffaf0; }
.tutorial-tips svg { flex: 0 0 auto; width: 20px; fill: none; stroke: #b57b1f; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
.tutorial-tips strong { display: block; font-size: 12px; }
.tutorial-tips p { margin: 4px 0 0; color: #826737; font-size: 12px; line-height: 1.55; }
.tutorial-result { margin-left: 46px; padding: 14px 16px; border-left: 3px solid #4eaa8d; border-radius: 0 11px 11px 0; background: #f2faf7; }
.tutorial-result span { color: #33806a; font-size: 10px; font-weight: 800; letter-spacing: .1em; }
.tutorial-result p { margin: 4px 0 0; color: #365b50; font-size: 13px; }
.tutorial-guide__footer { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin: 20px 0 0 46px; padding-top: 18px; border-top: 1px solid #eff0f3; }
.tutorial-enter-link, .tutorial-complete-button { display: inline-flex; align-items: center; gap: 7px; min-height: 38px; padding: 0 13px; border-radius: 10px; font-size: 12px; font-weight: 700; text-decoration: none; cursor: pointer; }
.tutorial-enter-link { color: #fff; background: #332d61; }
.tutorial-enter-link svg, .tutorial-complete-button svg { width: 15px; fill: none; stroke: currentColor; stroke-width: 2.2; }
.tutorial-complete-button { border: 1px solid #dcdfe7; color: #60697a; background: #fff; }
.tutorial-complete-button.is-complete { border-color: #bfe2d5; color: #20745f; background: #effaf6; }

.tutorial-empty { padding: 70px 24px; border: 1px dashed #daddE7; border-radius: 20px; text-align: center; background: #fafbfc; }
.tutorial-empty > span { display: grid; place-items: center; width: 52px; height: 52px; margin: 0 auto; border-radius: 16px; color: #7a6bc8; background: #efedfb; }
.tutorial-empty svg { width: 23px; fill: none; stroke: currentColor; stroke-width: 1.8; }
.tutorial-empty h3 { margin: 16px 0 6px; }
.tutorial-empty p { margin: 0; color: var(--muted); font-size: 13px; }
.tutorial-empty button { margin-top: 18px; padding: 9px 14px; border: 0; border-radius: 9px; color: #fff; background: #393265; cursor: pointer; }
.tutorial-faq { margin-top: 10px; }
.tutorial-faq__list { display: grid; gap: 10px; }
.tutorial-faq details { border: 1px solid var(--line); border-radius: 14px; background: #fff; }
.tutorial-faq summary { display: flex; align-items: center; justify-content: space-between; padding: 17px 19px; font-size: 14px; font-weight: 700; cursor: pointer; list-style: none; }
.tutorial-faq summary::-webkit-details-marker { display: none; }
.tutorial-faq summary span { color: #7c6fd0; font-size: 20px; font-weight: 400; transition: transform .2s; }
.tutorial-faq details[open] summary span { transform: rotate(45deg); }
.tutorial-faq details p { margin: 0; padding: 0 19px 18px; color: var(--muted); font-size: 13px; line-height: 1.75; }

@media (max-width: 1100px) {
  .tutorial-page { padding-inline: 22px; }
  .tutorial-hero { grid-template-columns: 1fr 250px; gap: 28px; padding: 42px; }
  .tutorial-path { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .tutorial-workspace { grid-template-columns: 205px minmax(0, 1fr); gap: 24px; }
}

@media (max-width: 800px) {
  .tutorial-page { padding: 16px 14px 60px; }
  .tutorial-hero { grid-template-columns: 1fr; min-height: auto; padding: 32px 24px; border-radius: 22px; }
  .tutorial-progress-card { display: none; }
  .tutorial-hero h1 { font-size: 34px; }
  .tutorial-hero__content > p { font-size: 15px; }
  .tutorial-workspace { display: block; margin-top: 38px; }
  .tutorial-nav { position: static; margin-bottom: 32px; }
  .tutorial-nav nav { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .tutorial-help-card { display: none; }
  .tutorial-guide__body { padding-left: 20px; }
}

@media (max-width: 560px) {
  .tutorial-path { grid-template-columns: 1fr; }
  .tutorial-section-heading { align-items: flex-start; flex-direction: column; }
  .tutorial-nav nav { grid-template-columns: 1fr 1fr; }
  .tutorial-guide__trigger { gap: 11px; min-height: 90px; padding: 15px 13px; }
  .tutorial-guide__status { width: 34px; height: 34px; }
  .tutorial-guide__intro > small { white-space: normal; }
  .tutorial-guide__body { padding: 3px 14px 18px; }
  .tutorial-tips, .tutorial-result, .tutorial-guide__footer { margin-left: 0; }
  .tutorial-guide__footer { align-items: stretch; flex-direction: column; }
  .tutorial-enter-link, .tutorial-complete-button { justify-content: center; }
}
</style>

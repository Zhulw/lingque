<template>
  <div>
    <!-- 页面头部 -->
    <div class="page-head">
      <div>
        <span>GROWTH OVERVIEW</span>
        <h1>早上好，{{ userName }}</h1>
        <p>近30天品牌在生成式搜索中的可见度持续增长。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="showCreatePlanDialog = true">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135-1.582a.5.5 0 0 1 0-.962L8.5 9.936A2 2 0 0 0 9.937 8.5l1.582-6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964L15.5 14.063a2 2 0 0 0-1.437 1.437l-1.582 6.135a.5.5 0 0 1-.963 0z"></path>
            <path d="M20 3v4"></path>
            <path d="M22 5h-4"></path>
            <path d="M4 17v2"></path>
            <path d="M5 18H3"></path>
          </svg>
          创建内容计划
        </button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="metric-grid">
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"></path>
              <path d="M14 2v4a2 2 0 0 0 2 2h4"></path>
            </svg>
          </span>
          <span class="badge success">+{{ stats.growthRate }}%</span>
        </div>
        <small>文章总数</small>
        <strong>{{ stats.articleCount }}</strong>
        <div class="spark">
          <i v-for="n in 7" :key="n" :style="{ height: getRandomHeight() }"></i>
        </div>
      </article>
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4.9 16.1C1 12.2 1 5.8 4.9 1.9"></path>
              <path d="M7.8 4.7a6.14 6.14 0 0 0-.8 7.5"></path>
              <circle cx="12" cy="9" r="2"></circle>
              <path d="M16.2 4.8c2 2 2.26 5.11.8 7.47"></path>
              <path d="M19.1 1.9a9.96 9.96 0 0 1 0 14.1"></path>
            </svg>
          </span>
          <span class="badge success">+{{ stats.growthRate }}%</span>
        </div>
        <small>媒体资源</small>
        <strong>{{ stats.mediaCount }}</strong>
        <div class="spark">
          <i v-for="n in 7" :key="n" :style="{ height: getRandomHeight() }"></i>
        </div>
      </article>
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M2.586 17.414A2 2 0 0 0 2 18.828V21a1 1 0 0 0 1 1h3a1 1 0 0 0 1-1v-1a1 1 0 0 1 1-1h1a1 1 0 0 0 1-1v-1a1 1 0 0 1 1-1h.172a2 2 0 0 0 1.414-.586l.814-.814a6.5 6.5 0 1 0-4-4z"></path>
              <circle cx="16.5" cy="7.5" r=".5" fill="currentColor"></circle>
            </svg>
          </span>
          <span class="badge success">+{{ stats.growthRate }}%</span>
        </div>
        <small>关键词总数</small>
        <strong>{{ stats.keywordCount }}</strong>
        <div class="spark">
          <i v-for="n in 7" :key="n" :style="{ height: getRandomHeight() }"></i>
        </div>
      </article>
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M14.536 21.686a.5.5 0 0 0 .937-.024l6.5-19a.496.496 0 0 0-.635-.635l-19 6.5a.5.5 0 0 0-.024.937l7.93 3.18a2 2 0 0 1 1.112 1.11z"></path>
              <path d="m21.854 2.147-10.94 10.939"></path>
            </svg>
          </span>
          <span class="badge success">{{ stats.growthRate }}%</span>
        </div>
        <small>发布任务</small>
        <strong>{{ stats.taskCount }}</strong>
        <div class="spark">
          <i v-for="n in 7" :key="n" :style="{ height: getRandomHeight() }"></i>
        </div>
      </article>
    </div>

    <!-- Dashboard 网格 -->
    <div class="dashboard-grid">
      <!-- AI 可见度 -->
      <section class="panel span-2">
        <div class="panel-head">
          <div>
            <h3>AI 可见度监测</h3>
            <p>品牌提及率与推荐率</p>
          </div>
        </div>
        <div class="metrics-row">
          <div class="metric-card">
            <small>提及率</small>
            <strong>{{ stats.mentionRate }}%</strong>
          </div>
          <div class="metric-card">
            <small>推荐率</small>
            <strong>{{ stats.recommendRate }}%</strong>
          </div>
          <div class="metric-card">
            <small>已完成任务</small>
            <strong>{{ stats.completedTaskCount }}</strong>
          </div>
        </div>
      </section>

      <!-- 内容统计 -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>内容统计</h3>
            <p>文章与关键词统计</p>
          </div>
        </div>
        <div class="stat-list">
          <div class="stat-item">
            <span>文章总数</span>
            <strong>{{ stats.articleCount }}</strong>
          </div>
          <div class="stat-item">
            <span>媒体资源</span>
            <strong>{{ stats.mediaCount }}</strong>
          </div>
          <div class="stat-item">
            <span>关键词</span>
            <strong>{{ stats.keywordCount }}</strong>
          </div>
        </div>
      </section>

      <!-- 任务统计 -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>任务统计</h3>
            <p>发布任务情况</p>
          </div>
        </div>
        <div class="stat-list">
          <div class="stat-item">
            <span>总任务数</span>
            <strong>{{ stats.taskCount }}</strong>
          </div>
          <div class="stat-item">
            <span>已完成</span>
            <strong>{{ stats.completedTaskCount }}</strong>
          </div>
          <div class="stat-item">
            <span>增长率</span>
            <strong>{{ stats.growthRate }}%</strong>
          </div>
        </div>
      </section>
    </div>

    <!-- 创建内容计划对话框 -->
    <div v-if="showCreatePlanDialog" class="dialog-overlay" @click.self="showCreatePlanDialog = false">
      <div class="dialog">
        <h3>创建内容计划</h3>
        <div class="dialog-field">
          <label>计划名称</label>
          <input v-model="planForm.name" placeholder="请输入计划名称" />
        </div>
        <div class="dialog-field">
          <label>描述</label>
          <input v-model="planForm.description" placeholder="计划描述（可选）" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showCreatePlanDialog = false">取消</button>
          <button class="btn btn-primary" @click="showCreatePlanDialog = false">确定</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { getDashboardStats, type DashboardStats } from '@/api/dashboard'

const authStore = useAuthStore()

const userName = computed(() => authStore.displayName || '灵雀团队')

const showCreatePlanDialog = ref(false)
const planForm = ref({ name: '', description: '' })

// 默认统计数据
const stats = ref<DashboardStats>({
  articleCount: 0,
  mediaCount: 0,
  keywordCount: 0,
  taskCount: 0,
  completedTaskCount: 0,
  mentionRate: 0,
  recommendRate: 0,
  growthRate: 0
})

// 加载真实数据
onMounted(async () => {
  try {
    const realStats = await getDashboardStats()
    stats.value = realStats
  } catch {
    // 使用默认数据
  }
})

const sparkHeights = ref<number[]>([40, 55, 35, 60, 50, 70, 45])

function getRandomHeight() {
  return sparkHeights.value[Math.floor(Math.random() * sparkHeights.value.length)] + '%'
}
</script>

<style scoped>
.metrics-row {
  display: flex;
  gap: 24px;
  padding: 20px 0;
}

.metric-card {
  flex: 1;
  background: #f8faf9;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
}

.metric-card small {
  display: block;
  color: #6d7f7b;
  font-size: 13px;
  margin-bottom: 8px;
}

.metric-card strong {
  font-size: 32px;
  color: #073b36;
}

.stat-list {
  padding: 16px 0;
}

.stat-item {
  display: flex;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid #e7ebe7;
}

.stat-item:last-child {
  border-bottom: none;
}

.stat-item small {
  color: #6d7f7b;
}

.stat-item strong {
  color: #073b36;
}

.dialog-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(7, 59, 54, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.dialog {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  width: 400px;
  max-width: 90vw;
}

.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; }
.dialog-field input:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>

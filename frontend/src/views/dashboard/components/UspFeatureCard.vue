<template>
  <section class="usp-section lq-card lq-card--glass">
    <header class="usp-head">
      <div>
        <span class="usp-eyebrow">CORE COMPETITIVE ADVANTAGES</span>
        <h2>灵雀 GEO 核心优势与独家卖点</h2>
        <p>对比传统 SEO 与单一 AI 工具，灵雀 GEO 提供独有的全闭环自动化增长引擎</p>
      </div>
      <router-link to="/workspace/flywheel" class="usp-badge-btn">
        <span>查看 7 步增长飞轮</span>
      </router-link>
    </header>

    <div class="usp-grid">
      <button
        v-for="usp in uspList"
        :key="usp.id"
        class="usp-card lq-card--hover"
        type="button"
        @click="$emit('navigate', usp.route)"
      >
        <div class="usp-card__header">
          <span :class="['usp-icon', `usp-icon--${usp.tag}`]">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path v-for="d in usp.iconPaths" :key="d" :d="d" />
            </svg>
          </span>
          <span class="usp-badge">{{ usp.badge }}</span>
        </div>

        <div class="usp-card__body">
          <h3>{{ usp.title }}</h3>
          <p>{{ usp.description }}</p>
        </div>

        <div class="usp-card__footer">
          <span class="usp-metric">
            <strong>{{ usp.highlightVal }}</strong>
            <small>{{ usp.highlightLabel }}</small>
          </span>
          <span class="usp-link-text">
            查看详情
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M5 12h14M12 5l7 7-7 7" />
            </svg>
          </span>
        </div>
      </button>
    </div>
  </section>
</template>

<script setup lang="ts">
defineEmits<{
  (event: 'navigate', path: string): void
}>()

const uspList = [
  {
    id: 'flywheel',
    tag: 'primary',
    badge: '核心差异化',
    title: '7 步飞轮 + Autopilot 巡航',
    description: '从 AI 监测、智能诊断、内容生成到多渠道分发与回测，实现全流程无人值守自动闭环。',
    highlightVal: '7 步',
    highlightLabel: '可配置自动化闭环',
    route: '/workspace/flywheel',
    iconPaths: [
      'M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z',
      'M9 12l2 2 4-4'
    ]
  },
  {
    id: 'gateway',
    tag: 'violet',
    badge: '国内外全覆盖',
    title: '国内外双轨 AI 网关矩阵',
    description: '原生支持 DeepSeek V3/R1、Kimi、通义千问、豆包 + ChatGPT 4o、Claude 3.5、Perplexity。',
    highlightVal: '10+ 款',
    highlightLabel: '主流 AI 引擎直连',
    route: '/workspace/monitoring',
    iconPaths: [
      'M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm0 18a8 8 0 1 1 8-8 8 8 8 0 0 1-8 8z',
      'M2 12h20M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z'
    ]
  },
  {
    id: 'eeat',
    tag: 'cyan',
    badge: 'Google 标准',
    title: 'E-E-A-T 权威提分与 RAG 赋能',
    description: '结合 Google E-E-A-T 框架评估权威度，通过品牌知识库注入统一事实口径，降低幻觉与引用缺失风险。',
    highlightVal: 'E-E-A-T',
    highlightLabel: '权威规范评分与注入',
    route: '/workspace/eeat',
    iconPaths: [
      'M12 15l-2 5l9-11h-7l2-5l-9 11h7z'
    ]
  },
  {
    id: 'alert',
    tag: 'amber',
    badge: '智能防跌闭环',
    title: '引述率暴跌预警与 1-Click 方案',
    description: '每日静默巡检，一旦发现品牌 AI 推荐率异常下跌，即刻触发站内预警并推送一键修复方案。',
    highlightVal: '自动',
    highlightLabel: '异常检测与任务提醒',
    route: '/workspace/alert',
    iconPaths: [
      'M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9',
      'M13.73 21a2 2 0 0 1-3.46 0'
    ]
  }
]
</script>

<style scoped>
.usp-section {
  padding: 24px;
  border-radius: var(--lq-radius-xl);
}

.usp-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 20px;
}

.usp-eyebrow {
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 760;
  letter-spacing: 0.14em;
}

.usp-head h2 {
  margin: 6px 0 0;
  color: var(--lq-color-text);
  font-size: 20px;
  font-weight: 760;
  line-height: 1.25;
}

.usp-head p {
  margin: 4px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 13px;
}

.usp-badge-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: var(--lq-radius-full);
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: background var(--lq-transition-fast), transform var(--lq-transition-fast);
}

.usp-badge-btn:hover {
  background: #e0e7ff;
  transform: translateY(-1px);
}

.usp-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.usp-card {
  width: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 20px;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: transform var(--lq-transition-base), box-shadow var(--lq-transition-base), border-color var(--lq-transition-base);
}

.usp-card:hover {
  border-color: var(--lq-color-border-glow);
  box-shadow: var(--lq-shadow-md);
  transform: translateY(-3px);
}

.usp-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.usp-icon {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 12px;
}

.usp-icon svg {
  width: 22px;
  height: 22px;
}

.usp-icon--primary {
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.usp-icon--violet {
  background: var(--lq-color-violet-soft);
  color: var(--lq-color-violet);
}

.usp-icon--cyan {
  background: var(--lq-color-cyan-soft);
  color: var(--lq-color-cyan);
}

.usp-icon--amber {
  background: var(--lq-color-amber-soft);
  color: var(--lq-color-amber);
}

.usp-badge {
  padding: 3px 8px;
  border-radius: var(--lq-radius-sm);
  background: #f1f5f9;
  color: var(--lq-color-text-secondary);
  font-size: 11px;
  font-weight: 700;
}

.usp-card__body h3 {
  margin: 0 0 6px;
  color: var(--lq-color-text);
  font-size: 15px;
  font-weight: 760;
  line-height: 1.3;
}

.usp-card__body p {
  margin: 0;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  line-height: 1.5;
}

.usp-card__footer {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid #f1f5f9;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.usp-metric strong {
  display: block;
  color: var(--lq-color-primary);
  font-size: 16px;
  font-weight: 800;
}

.usp-metric small {
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.usp-link-text {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--lq-color-text-muted);
  font-size: 12px;
  font-weight: 600;
  transition: color var(--lq-transition-fast);
}

.usp-link-text svg {
  width: 14px;
  height: 14px;
  transition: transform var(--lq-transition-fast);
}

.usp-card:hover .usp-link-text {
  color: var(--lq-color-primary);
}

.usp-card:hover .usp-link-text svg {
  transform: translateX(3px);
}

@media (max-width: 1180px) {
  .usp-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .usp-grid {
    grid-template-columns: 1fr;
  }

  .usp-head {
    flex-direction: column;
    gap: 12px;
  }
}
</style>

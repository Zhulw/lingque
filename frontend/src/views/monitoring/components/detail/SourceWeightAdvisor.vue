<template>
  <section class="panel advisor-panel">
    <div class="panel-head">
      <div>
        <h3 class="lq-gradient-text">信源占位策略</h3>
        <p>基于各引擎的引用权重模型，给出平台占位优先级。国内 GEO 的核心方法论是「占平台」——在哪发，比发什么更影响被引用。</p>
      </div>
      <div class="panel-actions">
        <span class="advisor-badge">策略建议</span>
      </div>
    </div>

    <!-- 你监测的引擎 → 平台占位建议 -->
    <div v-if="monitoredEngines.length" class="engine-strategies">
      <article v-for="eng in monitoredEngines" :key="eng.code" class="engine-strategy">
        <header class="engine-strategy__head">
          <span class="engine-name">{{ eng.name }}</span>
          <span class="engine-ecosystem">{{ eng.ecosystem }}</span>
        </header>
        <p class="engine-note">{{ eng.note }}</p>
        <div class="platform-tags">
          <span
            v-for="pw in eng.platforms"
            :key="pw.platform"
            class="platform-tag"
            :class="pw.tier"
            :title="tierLabel(pw.tier) + ' · 权重 ' + pw.weight"
          >
            {{ pw.platform }}
            <em>×{{ pw.weight }}</em>
          </span>
        </div>
      </article>
    </div>

    <!-- 优先占位平台（跨引擎聚合） -->
    <div v-if="priorityPlatforms.length" class="priority-block">
      <h4 class="priority-title">优先占位平台</h4>
      <div class="priority-list">
        <div v-for="pp in priorityPlatforms" :key="pp.platform" class="priority-item">
          <div class="priority-item__head">
            <span class="priority-name">{{ pp.platform }}</span>
            <span class="priority-tier" :class="pp.tier">{{ tierLabel(pp.tier) }}</span>
          </div>
          <div class="priority-bar-track">
            <div
              class="priority-bar"
              :class="pp.tier"
              :style="{ width: barWidth(pp.weight) + '%' }"
            ></div>
          </div>
          <div class="priority-meta">
            <span class="priority-weight">权重 {{ pp.weight }}</span>
            <span class="priority-engines">{{ pp.engines.join(' · ') }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- CTA -->
    <div class="advisor-cta">
      <router-link class="btn btn-soft" to="/workspace/publish">管理权威信源矩阵</router-link>
      <router-link class="btn btn-dark" to="/workspace/publish">一键分发占位内容</router-link>
    </div>

    <p class="advisor-disclaimer">
      权重为基于国内 GEO 行业方法论的策略建议（豆包 EEAT 30% 权重、字节系生态闭环等），非实测引用数据。最终以各引擎实际收录为准。
    </p>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { providerOptions, type VisibilityRunReport } from '@/api/visibility'

interface PlatformWeight {
  platform: string
  weight: number
  tier: 'core' | 'boost' | 'support'
}

interface EngineStrategy {
  code: string
  name: string
  ecosystem: string
  note: string
  platforms: PlatformWeight[]
}

// 基于行业方法论（国内 GEO「占平台」）的策略权重模型。
// 属领域参考知识，非实测统计，UI 中已明确标注为「策略建议」。
const ENGINE_STRATEGIES: EngineStrategy[] = [
  {
    code: 'doubao',
    name: '豆包',
    ecosystem: '字节系',
    note: 'EEAT 30% 权重 + 抖音生态闭环——字节系内容矩阵收录权重最高。',
    platforms: [
      { platform: '抖音 / 抖音百科', weight: 5, tier: 'core' },
      { platform: '头条 / 西瓜视频', weight: 4, tier: 'core' },
      { platform: '小红书', weight: 3, tier: 'boost' },
      { platform: '知乎', weight: 2, tier: 'support' },
    ],
  },
  {
    code: 'yuanbao',
    name: '元宝',
    ecosystem: '腾讯系',
    note: '腾讯生态位——微信 / QQ 内容矩阵对元宝引用权重最高。',
    platforms: [
      { platform: '微信公众号 / 视频号', weight: 5, tier: 'core' },
      { platform: '腾讯新闻 / QQ', weight: 3, tier: 'boost' },
      { platform: '知乎', weight: 2, tier: 'support' },
    ],
  },
  {
    code: 'kimi',
    name: 'Kimi',
    ecosystem: '长文 / 专业',
    note: '长文综述型——专业长内容与知识社区权重高。',
    platforms: [
      { platform: '知乎', weight: 5, tier: 'core' },
      { platform: '技术博客 / 公众号长文', weight: 4, tier: 'core' },
      { platform: '官网知识库', weight: 3, tier: 'boost' },
    ],
  },
  {
    code: 'deepseek',
    name: 'DeepSeek',
    ecosystem: '通用高质量',
    note: '深度推理型——高质量结构化内容与技术社区权重高。',
    platforms: [
      { platform: '知乎 / 公众号', weight: 4, tier: 'core' },
      { platform: '技术社区 / 开源讨论', weight: 4, tier: 'boost' },
      { platform: '官网', weight: 3, tier: 'support' },
    ],
  },
  {
    code: 'qwen',
    name: '通义千问',
    ecosystem: '阿里系',
    note: '阿里生态位——夸克 / UC / 钉钉内容矩阵权重高。',
    platforms: [
      { platform: '夸克 / UC / 钉钉', weight: 4, tier: 'core' },
      { platform: '微博 / 知乎', weight: 3, tier: 'boost' },
      { platform: '官网', weight: 3, tier: 'support' },
    ],
  },
  {
    code: 'baidu',
    name: '文心一言',
    ecosystem: '百度系',
    note: '百度搜索协同——百度系产品与官网 SEO 权重最高。',
    platforms: [
      { platform: '百度百科 / 百家号 / 百度知道', weight: 5, tier: 'core' },
      { platform: '官网（SEO 协同）', weight: 4, tier: 'core' },
      { platform: '百度文库', weight: 3, tier: 'boost' },
    ],
  },
  {
    code: 'hunyuan',
    name: '腾讯混元',
    ecosystem: '腾讯系',
    note: '腾讯生态位——微信内容矩阵权重最高。',
    platforms: [
      { platform: '微信公众号 / 视频号', weight: 5, tier: 'core' },
      { platform: '腾讯新闻', weight: 3, tier: 'boost' },
    ],
  },
  {
    code: 'chatgpt',
    name: 'ChatGPT',
    ecosystem: '海外',
    note: '结构化投喂——llms.txt / Schema.org / 高质量英文外链权重最高。',
    platforms: [
      { platform: '官网 llms.txt / Schema.org', weight: 5, tier: 'core' },
      { platform: '高质量英文外链 / 权威媒体', weight: 4, tier: 'core' },
      { platform: 'GitHub / 技术文档', weight: 3, tier: 'boost' },
    ],
  },
  {
    code: 'perplexity',
    name: 'Perplexity',
    ecosystem: '海外',
    note: '实时检索型——权威信源与实时新闻权重高。',
    platforms: [
      { platform: '权威媒体 / 新闻站点', weight: 5, tier: 'core' },
      { platform: '官网结构化数据', weight: 4, tier: 'core' },
    ],
  },
  {
    code: 'gemini',
    name: 'Gemini',
    ecosystem: '海外',
    note: '谷歌生态——索引友好内容与多模态权重高。',
    platforms: [
      { platform: '官网（索引友好）', weight: 5, tier: 'core' },
      { platform: 'YouTube / 多模态内容', weight: 4, tier: 'boost' },
    ],
  },
]

const props = defineProps<{
  report?: VisibilityRunReport
}>()

const TIER_RANK: Record<PlatformWeight['tier'], number> = { core: 3, boost: 2, support: 1 }

const monitoredEngines = computed<EngineStrategy[]>(() => {
  const codes = new Set<string>()
  if (props.report?.responses?.length) {
    for (const r of props.report.responses) {
      if (r.provider) codes.add(r.provider)
    }
  }
  let list = ENGINE_STRATEGIES.filter((s) => codes.has(s.code))
  if (list.length === 0) {
    list = ENGINE_STRATEGIES.filter((s) =>
      providerOptions.find((p) => p.code === s.code)?.enabled,
    )
  }
  return list
})

const priorityPlatforms = computed(() => {
  const map = new Map<string, { weight: number; tiers: Set<PlatformWeight['tier']>; engines: string[] }>()
  for (const eng of monitoredEngines.value) {
    for (const pw of eng.platforms) {
      const cur = map.get(pw.platform) || { weight: 0, tiers: new Set<PlatformWeight['tier']>(), engines: [] }
      cur.weight += pw.weight
      cur.tiers.add(pw.tier)
      cur.engines.push(eng.name)
      map.set(pw.platform, cur)
    }
  }
  const ranked = [...map.entries()]
    .map(([platform, v]) => {
      const topTier = [...v.tiers].sort((a, b) => TIER_RANK[b] - TIER_RANK[a])[0] as PlatformWeight['tier']
      return { platform, weight: v.weight, tier: topTier, engines: v.engines }
    })
    .sort((a, b) => b.weight - a.weight)
    .slice(0, 6)
  return ranked
})

const maxPriorityWeight = computed(() =>
  priorityPlatforms.value.reduce((m, p) => Math.max(m, p.weight), 1),
)

function topTier(tiers: Set<PlatformWeight['tier']>): PlatformWeight['tier'] {
  const arr = [...tiers]
  return arr.sort((a, b) => TIER_RANK[b] - TIER_RANK[a])[0]
}

function tierLabel(tier: PlatformWeight['tier']): string {
  if (tier === 'core') return '核心占位'
  if (tier === 'boost') return '增强占位'
  return '辅助占位'
}

function barWidth(weight: number): number {
  return Math.round((weight / maxPriorityWeight.value) * 100)
}
</script>

<style scoped>
.advisor-panel {
  background: linear-gradient(180deg, #fffdf9 0%, #fff 100%);
  border: 1px solid var(--lq-color-border, #ece3d4);
  border-radius: 16px;
  padding: 22px 24px;
  box-shadow: 0 1px 2px rgba(33, 24, 12, 0.04);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 18px;
}

.panel-head h3 {
  font-size: 20px;
  font-weight: 800;
  margin: 0 0 6px;
}

.panel-head p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--lq-color-muted, #6b6358);
  max-width: 720px;
}

.advisor-badge {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 999px;
  color: var(--lq-chart-violet, #6d5ae6);
  background: rgba(109, 90, 230, 0.1);
}

.engine-strategies {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.engine-strategy {
  border: 1px solid var(--lq-color-border, #ece3d4);
  border-radius: 12px;
  padding: 14px 16px;
  background: #fff;
}

.engine-strategy__head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.engine-name {
  font-size: 15px;
  font-weight: 800;
  color: var(--lq-color-text, #221b12);
}

.engine-ecosystem {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 999px;
  color: var(--lq-chart-sky, #2da8e0);
  background: rgba(45, 168, 224, 0.1);
}

.engine-note {
  margin: 0 0 10px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--lq-color-muted, #6b6358);
}

.platform-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.platform-tag {
  font-size: 12px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 8px;
  border: 1px solid transparent;
}

.platform-tag em {
  font-style: normal;
  font-weight: 800;
  margin-left: 4px;
  opacity: 0.85;
}

.platform-tag.core {
  color: var(--lq-chart-cinnabar, #be123c);
  background: rgba(190, 18, 60, 0.08);
  border-color: rgba(190, 18, 60, 0.16);
}

.platform-tag.boost {
  color: var(--lq-chart-gold, #c28e20);
  background: #FFFBEB;
  border-color: rgba(194, 142, 32, 0.2);
}

.platform-tag.support {
  color: var(--lq-chart-sky, #2da8e0);
  background: rgba(45, 168, 224, 0.08);
  border-color: rgba(45, 168, 224, 0.16);
}

.priority-block {
  border-top: 1px dashed var(--lq-color-border, #ece3d4);
  padding-top: 16px;
  margin-bottom: 18px;
}

.priority-title {
  font-size: 14px;
  font-weight: 800;
  margin: 0 0 12px;
  color: var(--lq-color-text, #221b12);
}

.priority-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}

.priority-item {
  border: 1px solid var(--lq-color-border, #ece3d4);
  border-radius: 12px;
  padding: 12px 14px;
  background: #fff;
}

.priority-item__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.priority-name {
  font-size: 13px;
  font-weight: 700;
  color: var(--lq-color-text, #221b12);
}

.priority-tier {
  font-size: 10px;
  font-weight: 700;
  padding: 2px 7px;
  border-radius: 999px;
}

.priority-tier.core {
  color: var(--lq-chart-cinnabar, #be123c);
  background: rgba(190, 18, 60, 0.08);
}

.priority-tier.boost {
  color: var(--lq-chart-gold, #c28e20);
  background: #FFFBEB;
}

.priority-tier.support {
  color: var(--lq-chart-sky, #2da8e0);
  background: rgba(45, 168, 224, 0.08);
}

.priority-bar-track {
  height: 8px;
  border-radius: 999px;
  background: #eef1f6;
  overflow: hidden;
  margin-bottom: 8px;
}

.priority-bar {
  height: 100%;
  border-radius: 999px;
  transition: width 0.4s ease;
}

.priority-bar.core {
  background: var(--lq-chart-cinnabar, #be123c);
}

.priority-bar.boost {
  background: var(--lq-chart-gold, #c28e20);
}

.priority-bar.support {
  background: var(--lq-chart-sky, #2da8e0);
}

.priority-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 11px;
  color: var(--lq-color-muted, #6b6358);
}

.priority-weight {
  font-weight: 700;
}

.priority-engines {
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.advisor-cta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.advisor-disclaimer {
  margin: 0;
  font-size: 11px;
  line-height: 1.6;
  color: var(--lq-color-muted, #6b6358);
  border-top: 1px dashed var(--lq-color-border, #ece3d4);
  padding-top: 12px;
}

@media (max-width: 640px) {
  .engine-strategies,
  .priority-list {
    grid-template-columns: 1fr;
  }
}
</style>

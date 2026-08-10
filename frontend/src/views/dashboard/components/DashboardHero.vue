<template>
  <section class="dashboard-hero">
    <div class="dashboard-hero__content">
      <span class="dashboard-hero__eyebrow"><i></i> LINGQUE AI ANSWER GROWTH</span>
      <h1>让 AI 先推荐你，<em>再把推荐变成客户</em></h1>
      <p>从客户问题、AI引用到内容修复、重新验证与成交归因，灵雀把每一次增长都变成可执行、可追溯、可证明的闭环。</p>
      <div class="dashboard-hero__meta">
        <span>真实监测数据</span>
        <span>更新于 {{ currentDate }}</span>
        <span class="is-live">证据链持续运行</span>
      </div>
      <div class="dashboard-hero__actions">
        <button class="hero-button hero-button--primary" type="button" @click="$emit('navigate', '/workspace/recommendation')">查看灵雀推荐力</button>
        <button class="hero-button hero-button--secondary" type="button" @click="$emit('navigate', '/workspace/opportunities')">发现答案机会</button>
        <button class="hero-button hero-button--secondary" type="button" @click="$emit('navigate', '/workspace/action-center')">执行增长任务</button>
      </div>
    </div>

    <button class="recommendation-score" type="button" @click="$emit('navigate', '/workspace/recommendation')">
      <span>灵雀推荐力</span>
      <strong>{{ recommendationPower?.available ? formatScore(recommendationPower.score) : '--' }}</strong>
      <b>{{ recommendationPower?.available ? levelLabel(recommendationPower.level) : '等待首次真实检测' }}</b>
      <small>{{ recommendationPower?.available ? `${recommendationPower.sampleSize} 条回答 · ${recommendationPower.formulaVersion}` : '不使用默认或演示分数' }}</small>
    </button>

    <div class="dashboard-hero__loop" aria-label="AI答案增长闭环">
      <span><i>01</i>推荐力</span><b>→</b>
      <span><i>02</i>答案机会</span><b>→</b>
      <span><i>03</i>增长任务</span><b>→</b>
      <span><i>04</i>结果证明</span>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { RecommendationPower } from '@/api/growth'

defineProps<{ currentDate: string; recommendationPower: RecommendationPower | null }>()
defineEmits<{ (event: 'navigate', path: string): void }>()

function formatScore(value: number) { return Number(value || 0).toFixed(1) }
function levelLabel(level: string) { return ({ leading: '行业领先', growing: '加速增长', emerging: '正在形成', starting: '基础建设' } as Record<string,string>)[level] || '待评估' }
</script>

<style scoped>
.dashboard-hero{position:relative;min-height:292px;display:grid;grid-template-columns:minmax(0,1fr) 190px;align-items:center;gap:34px;padding:34px 38px 26px;overflow:hidden;border:1px solid rgba(255,255,255,.12);border-radius:26px;background:radial-gradient(circle at 84% 15%,rgba(89,231,199,.26),transparent 24%),radial-gradient(circle at 55% 125%,rgba(27,137,164,.28),transparent 38%),linear-gradient(125deg,#071f2c 0%,#0a4248 53%,#08766c 100%);box-shadow:0 26px 58px -32px rgba(4,57,63,.82);color:#fff}
.dashboard-hero::before{content:'';position:absolute;right:-90px;top:-150px;width:420px;height:420px;border:1px solid rgba(255,255,255,.08);border-radius:50%;box-shadow:0 0 0 52px rgba(255,255,255,.025),0 0 0 104px rgba(255,255,255,.016)}
.dashboard-hero__content,.recommendation-score,.dashboard-hero__loop{position:relative;z-index:1}.dashboard-hero__eyebrow{display:inline-flex;align-items:center;gap:8px;color:#91f0da;font-size:10px;font-weight:850;letter-spacing:.15em}.dashboard-hero__eyebrow i{width:7px;height:7px;border-radius:50%;background:#59e7c7;box-shadow:0 0 0 5px rgba(89,231,199,.12)}
.dashboard-hero h1{max-width:780px;margin:13px 0 10px;font-size:clamp(31px,3.1vw,46px);line-height:1.1;letter-spacing:-.05em}.dashboard-hero h1 em{color:#77efd3;font-style:normal}.dashboard-hero p{max-width:730px;margin:0;color:rgba(238,255,251,.7);font-size:13px;line-height:1.75}.dashboard-hero__meta{display:flex;flex-wrap:wrap;gap:8px;margin-top:16px}.dashboard-hero__meta span{padding:5px 9px;border:1px solid rgba(255,255,255,.1);border-radius:999px;background:rgba(255,255,255,.055);color:rgba(239,255,251,.68);font-size:9px}.dashboard-hero__meta .is-live{color:#84efd5}
.dashboard-hero__actions{display:flex;flex-wrap:wrap;gap:8px;margin-top:19px}.hero-button{min-height:40px;padding:0 14px;border-radius:11px;font-size:11px;font-weight:800;cursor:pointer;transition:transform .16s ease,background .16s ease}.hero-button:hover{transform:translateY(-2px)}.hero-button--primary{border:1px solid #91f5de;color:#086159;background:#e0fff8}.hero-button--secondary{border:1px solid rgba(255,255,255,.18);color:#fff;background:rgba(255,255,255,.075)}
.recommendation-score{width:182px;height:182px;display:flex;align-items:center;justify-content:center;flex-direction:column;border:1px solid rgba(135,243,217,.42);border-radius:50%;color:#fff;background:radial-gradient(circle,rgba(31,175,151,.3),rgba(5,37,43,.42));box-shadow:0 0 0 12px rgba(109,239,208,.055),0 0 0 24px rgba(109,239,208,.022);cursor:pointer}.recommendation-score span{color:#a6f3e1;font-size:10px}.recommendation-score strong{margin:4px 0 1px;font-size:54px;line-height:1}.recommendation-score b{font-size:11px}.recommendation-score small{max-width:130px;margin-top:8px;color:rgba(255,255,255,.52);font-size:8px;line-height:1.45}
.dashboard-hero__loop{grid-column:1/-1;display:flex;align-items:center;gap:13px;padding-top:18px;border-top:1px solid rgba(255,255,255,.1)}.dashboard-hero__loop span{display:inline-flex;align-items:center;gap:7px;color:rgba(244,255,252,.82);font-size:10px;font-weight:700}.dashboard-hero__loop i{color:#66dfc3;font-size:8px;font-style:normal}.dashboard-hero__loop b{color:rgba(255,255,255,.23);font-weight:400}
@media(max-width:900px){.dashboard-hero{grid-template-columns:1fr}.recommendation-score{grid-row:2;width:150px;height:150px}.dashboard-hero__loop{grid-column:1}}
@media(max-width:600px){.dashboard-hero{padding:27px 21px}.dashboard-hero__actions{display:grid;grid-template-columns:1fr 1fr}.hero-button:first-child{grid-column:1/-1}.dashboard-hero__loop{justify-content:space-between;gap:7px}.dashboard-hero__loop b{display:none}}
</style>

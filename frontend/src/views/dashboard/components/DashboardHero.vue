<template>
  <section class="dashboard-hero">
    <div class="dashboard-hero__content">
      <span class="dashboard-hero__eyebrow"><i></i> 今日增长指挥台</span>
      <h1>让 AI 搜索增长的下一步，<em>一眼可见</em></h1>
      <p>从品牌诊断到内容回测，灵雀会持续发现机会，并把复杂数据转成可以立刻执行的动作。</p>
      <div class="dashboard-hero__meta">
        <span>近 30 天数据</span>
        <span>更新于 {{ currentDate }}</span>
        <span class="is-live">系统运行正常</span>
      </div>
    </div>

    <div class="dashboard-hero__actions">
      <button class="hero-button hero-button--primary" type="button" @click="$emit('navigate', '/workspace/monitoring/runs')">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 15.5A8 8 0 1 1 19.2 9" /><path d="M12 12l5-4" /><path d="M12 20v-2" /></svg>
        开始 AI 诊断
      </button>
      <button class="hero-button hero-button--secondary" type="button" @click="$emit('navigate', '/workspace/articles')">
        <span>✦</span>创作 GEO 内容
      </button>
      <button class="hero-button hero-button--secondary" type="button" @click="$emit('navigate', '/workspace/flywheel')">
        <span>↻</span>启动自动飞轮
      </button>
    </div>

    <div class="dashboard-hero__loop" aria-label="GEO 增长闭环">
      <span><i>01</i>诊断</span><b>→</b>
      <span><i>02</i>创作</span><b>→</b>
      <span><i>03</i>发布</span><b>→</b>
      <span><i>04</i>回测</span>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{ currentDate: string }>()
defineEmits<{ (event: 'navigate', path: string): void }>()
</script>

<style scoped>
.dashboard-hero{position:relative;min-height:252px;display:grid;grid-template-columns:minmax(0,1fr) auto;align-items:start;gap:24px;padding:30px 32px 24px;overflow:hidden;border:1px solid rgba(255,255,255,.12);border-radius:24px;background:radial-gradient(circle at 84% 18%,rgba(60,220,190,.22),transparent 25%),radial-gradient(circle at 64% 120%,rgba(15,145,163,.25),transparent 35%),linear-gradient(125deg,#082d2a 0%,#075e56 52%,#087f73 100%);box-shadow:0 24px 52px -28px rgba(4,68,62,.75);color:#fff}
.dashboard-hero::before{content:'';position:absolute;right:-80px;top:-120px;width:360px;height:360px;border:1px solid rgba(255,255,255,.09);border-radius:50%;box-shadow:0 0 0 48px rgba(255,255,255,.025),0 0 0 96px rgba(255,255,255,.018)}
.dashboard-hero__content,.dashboard-hero__actions,.dashboard-hero__loop{position:relative;z-index:1}
.dashboard-hero__eyebrow{display:inline-flex;align-items:center;gap:8px;color:#bff9ec;font-size:11px;font-weight:750;letter-spacing:.12em}
.dashboard-hero__eyebrow i{width:7px;height:7px;border-radius:50%;background:#55e6c1;box-shadow:0 0 0 5px rgba(85,230,193,.12)}
.dashboard-hero h1{max-width:720px;margin:13px 0 10px;font-size:clamp(28px,2.7vw,40px);line-height:1.15;letter-spacing:-.045em}.dashboard-hero h1 em{color:#7ff0d4;font-style:normal}
.dashboard-hero p{max-width:680px;margin:0;color:rgba(231,255,249,.72);font-size:13px;line-height:1.75}
.dashboard-hero__meta{display:flex;flex-wrap:wrap;gap:8px;margin-top:18px}.dashboard-hero__meta span{padding:5px 9px;border:1px solid rgba(255,255,255,.1);border-radius:999px;background:rgba(255,255,255,.06);color:rgba(239,255,251,.7);font-size:10px}.dashboard-hero__meta .is-live{color:#8cf2d8}
.dashboard-hero__actions{display:flex;gap:9px}.hero-button{min-height:42px;display:inline-flex;align-items:center;justify-content:center;gap:8px;padding:0 15px;border-radius:12px;font-size:12px;font-weight:720;cursor:pointer;transition:transform 160ms ease,background 160ms ease,box-shadow 160ms ease}.hero-button:hover{transform:translateY(-2px)}.hero-button svg{width:17px;height:17px}.hero-button--primary{border:1px solid #84f1d6;background:#dffff7;color:#075e56;box-shadow:0 12px 28px rgba(0,24,22,.2)}.hero-button--secondary{border:1px solid rgba(255,255,255,.2);background:rgba(255,255,255,.09);color:#fff}.hero-button--secondary:hover{background:rgba(255,255,255,.15)}
.dashboard-hero__loop{grid-column:1/-1;display:flex;align-items:center;gap:12px;padding-top:18px;border-top:1px solid rgba(255,255,255,.1)}.dashboard-hero__loop span{display:inline-flex;align-items:center;gap:7px;color:rgba(244,255,252,.84);font-size:11px;font-weight:650}.dashboard-hero__loop i{color:#62ddc0;font-size:9px;font-style:normal}.dashboard-hero__loop b{color:rgba(255,255,255,.25);font-weight:400}
@media(max-width:980px){.dashboard-hero{grid-template-columns:1fr}.dashboard-hero__actions{grid-row:2}.dashboard-hero__loop{grid-column:1}}
@media(max-width:600px){.dashboard-hero{padding:24px 20px}.dashboard-hero__actions{width:100%}.hero-button{flex:1;padding:0 10px}.dashboard-hero__loop{gap:7px;justify-content:space-between}.dashboard-hero__loop b{display:none}}
</style>

<template>
  <section class="prediction-panel">
    <div class="prediction-head">
      <div><span>PRE-PUBLISH PREDICTION</span><h3>发布前引用预测</h3><p>检查内容是否具备被 AI 检索、理解和引用的基础条件。</p></div>
      <button type="button" :disabled="loading || !title.trim() || !content.trim()" @click="analyze">{{ loading ? '分析中...' : result ? '重新预测' : '开始预测' }}</button>
    </div>
    <template v-if="result">
      <div class="prediction-summary">
        <div :class="['prediction-score', result.level]"><strong>{{ result.score }}</strong><span>/ 100</span></div>
        <div><b>估算引用潜力 {{ result.estimatedCitationProbability }}%</b><p>{{ result.methodology }}</p></div>
      </div>
      <div class="prediction-checks">
        <article v-for="check in result.checks" :key="check.key" :class="{ passed: check.passed }">
          <span>{{ check.passed ? '✓' : '!' }}</span><div><b>{{ check.label }}</b><p>{{ check.evidence }}</p><small v-if="!check.passed">{{ check.recommendation }}</small></div><em>{{ check.score }}/{{ check.maxScore }}</em>
        </article>
      </div>
      <div v-if="result.matchedPrompts.length" class="matched-prompts"><span>可能覆盖的监测问题</span><i v-for="prompt in result.matchedPrompts" :key="prompt">{{ prompt }}</i></div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { predictCitation, type CitationPrediction } from '@/api/growth'
const props = defineProps<{ articleId?: string; title: string; summary?: string; content: string; hasSchema?: boolean; keywords?: string[] }>()
const loading = ref(false); const result = ref<CitationPrediction | null>(null)
async function analyze(){loading.value=true;try{result.value=await predictCitation({articleId:props.articleId?Number(props.articleId):undefined,title:props.title,summary:props.summary,content:props.content,hasSchema:props.hasSchema,keywords:props.keywords});ElMessage.success('引用潜力预测已更新')}catch(e:any){ElMessage.error(e?.message||'预测失败')}finally{loading.value=false}}
</script>

<style scoped>
.prediction-panel{margin-top:18px;padding:18px;border:1px solid #dfeae8;border-radius:16px;background:linear-gradient(150deg,#f8fcfb,#eef8f5)}.prediction-head{display:flex;align-items:flex-start;justify-content:space-between;gap:16px}.prediction-head span{color:#118b76;font-size:10px;font-weight:900;letter-spacing:.12em}.prediction-head h3{margin:5px 0 3px;color:#264e49}.prediction-head p{margin:0;color:#7c908d;font-size:11px}.prediction-head button{padding:9px 13px;border:0;border-radius:9px;color:#fff;background:#138d78;cursor:pointer}.prediction-head button:disabled{opacity:.5;cursor:not-allowed}.prediction-summary{display:grid;grid-template-columns:auto 1fr;align-items:center;gap:15px;margin-top:16px;padding:13px;border-radius:12px;background:#fff}.prediction-score{display:flex;align-items:baseline;color:#a65d2d}.prediction-score.high{color:#0c826c}.prediction-score.medium{color:#a57519}.prediction-score strong{font-size:32px}.prediction-score span{font-size:10px}.prediction-summary b{color:#36544f}.prediction-summary p{margin:4px 0 0;color:#8a9996;font-size:9px;line-height:1.5}.prediction-checks{display:grid;grid-template-columns:1fr 1fr;gap:7px;margin-top:10px}.prediction-checks article{display:grid;grid-template-columns:auto 1fr auto;gap:8px;padding:10px;border:1px solid #f0ded8;border-radius:10px;background:#fffaf8}.prediction-checks article.passed{border-color:#dcece8;background:#fff}.prediction-checks article>span{color:#c16b4d;font-weight:900}.prediction-checks article.passed>span{color:#118672}.prediction-checks b{color:#435a56;font-size:11px}.prediction-checks p{margin:3px 0 0;color:#879491;font-size:9px}.prediction-checks small{display:block;margin-top:4px;color:#a46350;font-size:9px;line-height:1.4}.prediction-checks em{color:#81908d;font-size:9px;font-style:normal}.matched-prompts{display:flex;flex-wrap:wrap;gap:6px;margin-top:10px}.matched-prompts span{width:100%;color:#607c77;font-size:10px;font-weight:800}.matched-prompts i{padding:5px 7px;border-radius:7px;color:#376760;background:#e2f1ed;font-size:9px;font-style:normal}@media(max-width:700px){.prediction-checks{grid-template-columns:1fr}}
</style>

<template>
  <section id="discovery" class="panel discovery-panel">
    <div class="section-heading">
      <div><span class="section-kicker">P3 INTELLIGENCE</span><h2>趋势与引用增长地图</h2></div>
      <div class="heading-actions"><span>全部来自真实监测与流量数据</span><el-button :loading="loading" @click="load">刷新</el-button></div>
    </div>
    <div class="discovery-tabs">
      <button v-for="item in tabs" :key="item.key" :class="{ active: activeTab === item.key }" type="button" @click="activeTab = item.key">{{ item.label }}</button>
    </div>

    <div v-if="activeTab === 'trends'" class="tab-body">
      <div v-if="trends.length" class="trend-grid">
        <article v-for="item in trends" :key="item.question" class="trend-card">
          <div class="trend-top"><span :class="item.trend">{{ trendLabel(item.trend) }}</span><b>机会分 {{ item.opportunityScore.toFixed(0) }}</b></div>
          <h3>{{ item.question }}</h3>
          <div class="trend-metrics"><span>样本变化 <b>{{ signed(item.sampleGrowth) }}%</b></span><span>品牌提及 <b>{{ item.currentMentionRate.toFixed(1) }}%</b></span><span>平台 <b>{{ item.providerCount }}</b></span></div>
          <p>{{ item.recommendedAction }}</p>
          <el-button link type="primary" @click="createFromTrend(item)">基于趋势创作内容 →</el-button>
        </article>
      </div>
      <el-empty v-else description="积累两个监测周期后，这里会识别上升问题和品牌缺口" :image-size="70" />
    </div>

    <div v-else-if="activeTab === 'urls'" class="tab-body table-wrap">
      <table v-if="urls.length"><thead><tr><th>引用 URL</th><th>本期 / 上期</th><th>状态</th><th>Bot / 会话 / 转化</th><th>建议</th></tr></thead>
        <tbody><tr v-for="item in urls" :key="item.url"><td class="url-cell"><b>{{ item.domain || host(item.url) }}</b><span>{{ shortUrl(item.url) }}</span><em v-if="item.owned">自有</em></td><td><strong>{{ item.currentCitations }}</strong> / {{ item.previousCitations }}<small :class="item.citationDelta >= 0 ? 'positive' : 'negative'">{{ signed(item.citationGrowth) }}%</small></td><td><span :class="['url-status', item.status]">{{ urlStatus(item.status) }}</span></td><td>{{ item.botVisits }} / {{ item.aiSessions }} / {{ item.conversions }}<small v-if="item.revenue">¥{{ item.revenue.toLocaleString() }}</small></td><td class="advice">{{ item.recommendedAction }}</td></tr></tbody>
      </table>
      <el-empty v-else description="监测回答产生引用来源后，这里会展示 URL 级增长地图" :image-size="70" />
    </div>

    <div v-else class="tab-body delivery-body">
      <template v-if="delivery">
        <div class="delivery-hero"><div><span>AGENT DELIVERY</span><h3>{{ delivery.publishedArticles }} 篇公开文章已支持机器友好交付</h3><p>同一事实内容可按轻量 HTML、Markdown 和 JSON 输出，不改变人类页面。</p></div><strong>{{ delivery.publishedArticles }}</strong></div>
        <div class="endpoint-grid"><button type="button" @click="copy(delivery.llmsTxtUrl)"><span>LLMS.TXT</span><b>{{ delivery.llmsTxtUrl }}</b><i>复制地址</i></button><button type="button" @click="copy(delivery.manifestUrl)"><span>AGENT MANIFEST</span><b>{{ delivery.manifestUrl }}</b><i>复制地址</i></button></div>
        <div v-if="delivery.articles.length" class="delivery-list"><div v-for="article in delivery.articles" :key="article.id"><span>{{ article.title }}</span><button type="button" @click="open(article.htmlUrl)">HTML</button><button type="button" @click="open(article.markdownUrl)">Markdown</button></div></div>
      </template>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAgentDeliveryStatus, getPromptTrends, getUrlCitations, type AgentDeliveryStatus, type PromptTrendItem, type UrlCitationItem } from '@/api/growth'
const router = useRouter(); const loading = ref(false); const activeTab = ref('trends')
const trends = ref<PromptTrendItem[]>([]); const urls = ref<UrlCitationItem[]>([]); const delivery = ref<AgentDeliveryStatus | null>(null)
const tabs = [{ key:'trends',label:'Prompt 趋势发现'},{ key:'urls',label:'URL 引用地图'},{ key:'delivery',label:'Agent 内容交付'}]
async function load(){loading.value=true;try{[trends.value,urls.value,delivery.value]=await Promise.all([getPromptTrends(),getUrlCitations(),getAgentDeliveryStatus()])}catch(e:any){ElMessage.error(e?.message||'增长发现数据加载失败')}finally{loading.value=false}}
function createFromTrend(item:PromptTrendItem){router.push({path:'/workspace/articles',query:{action:'create_from_report',sourceType:'PROMPT_TREND',topic:item.question,prompt:`请围绕用户问题“${item.question}”创作一篇可被 AI 引用的权威内容。直接回答问题，补充数据、案例、FAQ、Schema 和行动引导。`}})}
const signed=(v:number)=>`${Number(v)>=0?'+':''}${Number(v||0).toFixed(1)}`
const trendLabel=(v:string)=>({rising:'↑ 上升趋势',stable:'→ 稳定',declining:'↓ 回落'} as Record<string,string>)[v]||v
const urlStatus=(v:string)=>({growing:'引用增长',stable:'保持稳定',declining:'引用下降',lost:'引用丢失'} as Record<string,string>)[v]||v
function host(v:string){try{return new URL(v).hostname}catch{return '未知来源'}} function shortUrl(v:string){return v.length>72?`${v.slice(0,69)}…`:v}
function absolute(v:string){return v.startsWith('http')?v:`${window.location.origin}${v}`} function open(v:string){window.open(absolute(v),'_blank','noopener')}
async function copy(v:string){await navigator.clipboard.writeText(absolute(v));ElMessage.success('地址已复制')}
onMounted(load)
</script>

<style scoped>
.discovery-panel{scroll-margin-top:90px}.heading-actions{display:flex;align-items:center;gap:12px;color:#7d8998;font-size:11px}.discovery-tabs{display:flex;gap:5px;padding:5px;border-radius:13px;background:#f0f4f5}.discovery-tabs button{flex:1;padding:10px;border:0;border-radius:9px;color:#71808f;background:transparent;cursor:pointer}.discovery-tabs button.active{color:#126f68;background:#fff;box-shadow:0 4px 14px rgba(30,70,80,.08);font-weight:800}.tab-body{margin-top:16px}.trend-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px}.trend-card{padding:16px;border:1px solid #e7edef;border-radius:14px;background:linear-gradient(155deg,#fff,#f8fbfb)}.trend-top{display:flex;justify-content:space-between;font-size:10px}.trend-top span{padding:4px 7px;border-radius:99px}.trend-top .rising{color:#0c7c69;background:#e3f6f0}.trend-top .stable{color:#557080;background:#edf2f4}.trend-top .declining{color:#a45c48;background:#f9ebe7}.trend-top b{color:#176d82}.trend-card h3{min-height:38px;margin:13px 0 10px;font-size:14px}.trend-metrics{display:flex;gap:10px;color:#83909e;font-size:9px}.trend-metrics b{color:#365466}.trend-card>p{min-height:36px;margin:11px 0 4px;color:#718093;font-size:10px;line-height:1.55}.url-cell{max-width:290px}.url-cell b,.url-cell span{display:block}.url-cell span{overflow:hidden;color:#8a97a4;font-size:9px;text-overflow:ellipsis}.url-cell em{display:inline-block;margin-top:4px;color:#0e7b67;font-size:9px;font-style:normal}.table-wrap{overflow:auto}.table-wrap table{width:100%;border-collapse:collapse}.table-wrap th,.table-wrap td{padding:12px;border-bottom:1px solid #edf1f2;text-align:left;font-size:11px}.table-wrap th{color:#8a97a4;background:#f6f8f9}.table-wrap td>small{display:block;margin-top:4px}.positive{color:#118572}.negative{color:#c65d48}.url-status{padding:5px 7px;border-radius:7px}.url-status.growing{color:#0e7b67;background:#e4f5f0}.url-status.lost,.url-status.declining{color:#a95745;background:#f9ebe7}.url-status.stable{color:#536d7a;background:#edf2f4}.advice{min-width:210px;color:#667889}.delivery-hero{display:flex;align-items:center;justify-content:space-between;padding:20px;border-radius:16px;color:#fff;background:linear-gradient(125deg,#123c59,#14766f)}.delivery-hero span{color:#65e0cf;font-size:10px;font-weight:800}.delivery-hero h3{margin:7px 0;font-size:18px}.delivery-hero p{margin:0;color:rgba(255,255,255,.65);font-size:11px}.delivery-hero>strong{font-size:46px}.endpoint-grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:12px}.endpoint-grid button{display:grid;grid-template-columns:auto 1fr auto;gap:12px;padding:14px;border:1px solid #e3eaec;border-radius:12px;text-align:left;background:#fff;cursor:pointer}.endpoint-grid span{color:#176d82;font-size:10px;font-weight:900}.endpoint-grid b{overflow:hidden;color:#536577;font-size:10px;text-overflow:ellipsis}.endpoint-grid i{color:#13917d;font-size:10px;font-style:normal}.delivery-list{margin-top:12px}.delivery-list>div{display:flex;align-items:center;gap:8px;padding:10px 2px;border-bottom:1px solid #edf1f2}.delivery-list span{flex:1;color:#4a5d70;font-size:11px}.delivery-list button{border:0;color:#147d75;background:none;font-size:10px;cursor:pointer}@media(max-width:1000px){.trend-grid{grid-template-columns:1fr 1fr}}@media(max-width:650px){.trend-grid,.endpoint-grid{grid-template-columns:1fr}.heading-actions{display:none}}
</style>

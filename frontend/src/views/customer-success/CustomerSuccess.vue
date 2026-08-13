<template>
  <div class="success-page" v-loading="loading">
    <header class="success-hero">
      <div><span>LINGQUE OUTCOME PROOF</span><h1>从 AI 引用到客户，每一步都能证明</h1><p>把推荐力、引用URL、AI访问、咨询与成交连接成管理层看得懂的结果报告。</p></div>
      <div class="hero-actions"><select v-model.number="days" @change="load"><option :value="7">近 7 天</option><option :value="30">近 30 天</option><option :value="90">近 90 天</option></select><button type="button" :disabled="downloading" @click="downloadReport('weekly')">{{ downloading ? '生成中...' : '导出周报 PDF' }}</button><button type="button" :disabled="downloading" @click="downloadReport('monthly')">导出月报 PDF</button></div>
    </header>

    <div v-if="errorMessage" class="error-card">{{ errorMessage }} <button type="button" @click="load">重新加载</button></div>
    <template v-if="data">
      <section class="outcome-strip">
        <article><span>灵雀推荐力</span><strong>{{ data.recommendationPower.available ? number(data.recommendationPower.score) : '--' }}</strong><em>{{ data.recommendationPower.available ? data.recommendationPower.formulaVersion : '等待真实样本' }}</em></article>
        <article><span>AI 可见度</span><strong>{{ number(data.impactProof.current.visibilityScore) }}</strong><em :class="tone(delta('visibility'))">{{ deltaText('visibility') }}</em></article>
        <article><span>品牌提及率</span><strong>{{ percent(data.impactProof.current.mentionRate) }}</strong><em :class="tone(delta('mention'))">{{ deltaText('mention') }}</em></article>
        <article><span>AI 引流会话</span><strong>{{ data.attribution.aiSessions }}</strong><em>近 {{ days }} 天</em></article>
        <article><span>客户转化</span><strong>{{ data.attribution.conversions }}</strong><em>{{ percent(data.attribution.conversionRate) }} 转化率</em></article>
        <article><span>可追溯证据</span><strong>{{ percent(data.evidenceTrail.traceableRate) }}</strong><em>{{ data.evidenceTrail.traceableResponses }} 条回答</em></article>
      </section>

      <div class="success-grid">
        <section class="panel timeline-panel">
          <div class="section-head"><div><span>OUTCOME TIMELINE</span><h2>成果时间轴</h2></div><b>{{ timeline.length }} 个关键进展</b></div>
          <div v-if="timeline.length" class="timeline">
            <article v-for="item in timeline" :key="item.key"><i :class="item.type"></i><time>{{ item.time }}</time><div><h3>{{ item.title }}</h3><p>{{ item.description }}</p></div><button type="button" @click="go(item.url)">查看 →</button></article>
          </div>
          <div v-else class="empty">完成首次诊断和内容发布后，这里会自动记录从发布到引用、访问与转化的全过程。</div>
        </section>

        <aside class="panel health-panel">
          <div class="health-score"><strong>{{ customerHealth }}</strong><span>客户成功健康度</span><small>{{ healthLabel }}</small></div>
          <div class="health-list"><div v-for="item in data.growthStack.capabilities" :key="item.key"><i :class="{ ready: item.ready }">{{ item.ready ? '✓' : '·' }}</i><span><b>{{ item.label }}</b><small>{{ item.ready ? `${item.records} 条有效数据` : item.actionLabel }}</small></span></div></div>
          <button class="health-action" type="button" @click="go('/workspace/quick-start')">重新运行智能入驻</button>
        </aside>
      </div>

      <section class="panel action-panel">
        <div class="section-head"><div><span>NEXT BEST ACTION</span><h2>本周最值得完成的三件事</h2></div><b>按影响力自动排序</b></div>
        <div class="action-grid"><article v-for="item in data.actions.slice(0,3)" :key="item.id"><span :class="item.priority">{{ priority(item.priority) }}</span><strong>{{ item.title }}</strong><p>{{ item.reason }}</p><small>预计价值 · {{ item.impact }}</small><button type="button" @click="go(item.actionUrl)">{{ item.actionLabel }} →</button></article></div>
      </section>

      <section class="panel citation-map-panel">
        <div class="section-head"><div><span>URL CITATION MAP</span><h2>引用地图：哪些 URL 正在被 AI 引用</h2></div><b>引用最多优先 · 近 {{ days }} 天</b></div>
        <div v-if="citationItems.length" class="citation-map">
          <article v-for="item in citationItems" :key="item.url" class="citation-row">
            <div class="cite-url"><span :class="{ owned: item.owned }">{{ item.owned ? '自有' : '外部' }}</span><div><b>{{ item.url }}</b><small>{{ item.domain }}</small></div></div>
            <div class="cite-num"><strong>{{ item.currentCitations }}</strong><span>引用次数</span></div>
            <div class="cite-num"><strong>{{ item.providerCount }}</strong><span>引用平台</span></div>
            <div class="cite-tags"><span v-for="p in item.providers" :key="p" class="platform-tag">{{ p }}</span><span v-if="!item.providers?.length" class="empty-tag">暂无平台数据</span></div>
            <div class="cite-tags questions"><span v-for="q in item.questions.slice(0,2)" :key="q">{{ q }}</span></div>
            <em class="cite-status" :class="item.status">{{ citationStatusLabel(item.status) }}</em>
          </article>
        </div>
        <div v-else class="empty">暂无引用数据。完成 AI 平台监测后，这里会展示每个被引用 URL 的来源平台与关联问题。</div>
      </section>

      <section id="support" class="service-grid">
        <article class="panel service-card"><span>SERVICE STATUS</span><h2>服务与数据链路</h2><div><b :class="{ ready: data.attribution.referralTrackingReady }">{{ data.attribution.referralTrackingReady ? '运行正常' : '待接入' }}</b><p>AI 流量归因</p></div><div><b :class="{ ready: data.attribution.botTrackingReady }">{{ data.attribution.botTrackingReady ? '运行正常' : '待接入' }}</b><p>AI Agent / Bot 识别</p></div><div><b :class="{ ready: data.trust.answerCount > 0 }">{{ data.trust.answerCount > 0 ? '有可信数据' : '等待检测' }}</b><p>多模型监测证据</p></div></article>
        <article class="panel feedback-card"><span>CUSTOMER VOICE</span><h2>这段时间的体验怎么样？</h2><p>你的反馈将进入客户成功团队，帮助我们优化产品和服务。</p><div class="nps-row"><button v-for="score in 11" :key="score-1" :class="{ active: nps === score-1 }" type="button" @click="nps=score-1">{{ score-1 }}</button></div><div class="nps-label"><span>非常不满意</span><span>非常满意</span></div><textarea v-model="feedback" rows="3" placeholder="最希望我们改进什么？"></textarea><button class="submit-feedback" type="button" :disabled="submitting || nps === null" @click="submitFeedback">{{ submitted ? '感谢反馈 ✓' : '提交反馈' }}</button></article>
        <article class="panel support-card">
          <div class="section-head"><div><span>HUMAN SUPPORT</span><h2>客户服务工单</h2></div><button type="button" @click="showTicketForm=!showTicketForm">{{ showTicketForm ? '收起' : '提交新工单' }}</button></div>
          <form v-if="showTicketForm" class="ticket-form" @submit.prevent="submitTicket">
            <input v-model.trim="ticketForm.subject" required maxlength="160" placeholder="一句话说明需要协助的问题" />
            <div><select v-model="ticketForm.category"><option value="product">产品使用</option><option value="data">数据问题</option><option value="training">培训辅导</option><option value="billing">套餐账单</option><option value="other">其他</option></select><select v-model="ticketForm.priority"><option value="normal">普通</option><option value="high">较紧急</option><option value="urgent">业务阻断</option></select></div>
            <textarea v-model.trim="ticketForm.description" required maxlength="4000" rows="4" placeholder="请描述现象、期望结果或希望客户成功团队提供的服务"></textarea>
            <button type="submit" :disabled="ticketSubmitting">{{ ticketSubmitting ? '正在提交...' : '提交给客户成功团队' }}</button>
          </form>
          <div v-if="tickets.length" class="ticket-list"><article v-for="ticket in tickets.slice(0,5)" :key="ticket.id"><i :class="ticket.status"></i><div><b>{{ ticket.subject }}</b><small>#{{ ticket.id }} · {{ ticketStatus(ticket.status) }} · {{ formatTime(ticket.createdAt) }}</small><p v-if="ticket.serviceReply">客户成功回复：{{ ticket.serviceReply }}</p></div></article></div>
          <div v-else-if="!showTicketForm" class="empty compact">当前没有服务工单。如遇到使用、数据或运营问题，可以直接提交给客户成功团队。</div>
        </article>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getGrowthCommandCenter, getUrlCitations, downloadCustomerSuccessReport, type GrowthCommandCenter, type UrlCitationItem } from '@/api/growth'
import { submitAssistantFeedback } from '@/api/assistant'
import { createSupportTicket, getSupportTickets, type SupportTicket } from '@/api/customer-success'

const router = useRouter(); const loading=ref(false); const errorMessage=ref(''); const days=ref(30); const data=ref<GrowthCommandCenter|null>(null); const nps=ref<number|null>(null); const feedback=ref(''); const submitting=ref(false); const submitted=ref(false); const tickets=ref<SupportTicket[]>([]); const showTicketForm=ref(false); const ticketSubmitting=ref(false); const ticketForm=ref({subject:'',category:'product',priority:'normal',description:''}); const citationItems=ref<UrlCitationItem[]>([]); const downloading=ref(false)
const customerHealth=computed(()=>data.value?Math.round(data.value.growthStack.percent*.55+data.value.trust.confidenceScore*.25+Math.min(100,data.value.onboarding.percent)*.2):0)
const healthLabel=computed(()=>customerHealth.value>=80?'增长链路健康':customerHealth.value>=60?'具备增长基础':'建议优先完成基础配置')
const timeline=computed(()=>{if(!data.value)return[];const items:any[]=[];data.value.evidenceTrail.samples.slice(0,4).forEach((x,i)=>items.push({key:`e${x.responseId}`,type:'citation',time:formatTime(x.collectedAt),title:x.brandMentioned?'品牌获得 AI 提及':'发现新的可见度机会',description:`${x.provider} 回答「${x.question}」· ${x.sourceCount} 个引用来源`,url:x.reportUrl,sort:x.collectedAt||'',i}));if(data.value.attribution.aiSessions>0)items.push({key:'traffic',type:'traffic',time:`近 ${days.value} 天`,title:`AI 引用带来 ${data.value.attribution.aiSessions} 个会话`,description:`产生 ${data.value.attribution.conversions} 次转化，归因收入 ¥${number(data.value.attribution.revenue)}`,url:'/workspace/referral-analytics',sort:'9999'});return items.sort((a,b)=>String(b.sort).localeCompare(String(a.sort))).slice(0,6)})
function number(v:number){return Number(v||0).toLocaleString('zh-CN',{maximumFractionDigits:1})} function percent(v:number){return `${number(v)}%`} function delta(key:string){return data.value?.impactProof.deltas.find(x=>x.key.includes(key))?.delta||0} function deltaText(key:string){const v=delta(key);return `${v>=0?'+':''}${number(v)} 较上周期`} function tone(v:number){return v>0?'up':v<0?'down':''} function priority(v:string){return v==='high'?'高优先级':v==='medium'?'中优先级':'建议'} function formatTime(v:string){return v?new Date(v).toLocaleDateString('zh-CN',{month:'short',day:'numeric'}):'最近'} function go(url:string){router.push(url)} function citationStatusLabel(s:string){return({growing:'增长中',declining:'下滑中',lost:'已丢失',stable:'稳定'} as Record<string,string>)[s]||s}
async function downloadReport(period:'weekly'|'monthly'){downloading.value=true;errorMessage.value='';try{const blob=await downloadCustomerSuccessReport(period);const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=`客户成功${period==='weekly'?'周报':'月报'}-${new Date().toISOString().slice(0,10)}.pdf`;document.body.appendChild(a);a.click();a.remove();URL.revokeObjectURL(url)}catch(e){errorMessage.value=e instanceof Error?e.message:'报告导出失败'}finally{downloading.value=false}}
async function load(){loading.value=true;errorMessage.value='';try{const [growth,ticketRows,cites]=await Promise.all([getGrowthCommandCenter(days.value),getSupportTickets().catch(()=>[]),getUrlCitations(days.value,20).catch(()=>[])]);data.value=growth;tickets.value=ticketRows;citationItems.value=cites}catch(e){errorMessage.value=e instanceof Error?e.message:'成果数据加载失败'}finally{loading.value=false}}
async function submitFeedback(){if(nps.value===null)return;submitting.value=true;try{await submitAssistantFeedback({rating:nps.value>=7?'helpful':'unhelpful',message:`NPS ${nps.value}/10：${feedback.value||'未填写补充意见'}`,question:'客户成功中心满意度',pageUrl:location.pathname});submitted.value=true}catch(e){errorMessage.value=e instanceof Error?e.message:'反馈提交失败'}finally{submitting.value=false}}
function ticketStatus(status:string){return({open:'待受理',processing:'处理中',waiting_customer:'待你回复',resolved:'已解决',closed:'已关闭'} as Record<string,string>)[status]||status}
async function submitTicket(){ticketSubmitting.value=true;try{const created=await createSupportTicket({...ticketForm.value,pageUrl:location.pathname});tickets.value.unshift(created);ticketForm.value={subject:'',category:'product',priority:'normal',description:''};showTicketForm.value=false}catch(e){errorMessage.value=e instanceof Error?e.message:'工单提交失败'}finally{ticketSubmitting.value=false}}
onMounted(load)
</script>

<style scoped>
.success-page{width:min(100%,1450px);margin:0 auto;display:flex;flex-direction:column;gap:16px}.success-hero{display:flex;align-items:center;justify-content:space-between;padding:28px 32px;border-radius:24px;color:#fff;background:radial-gradient(circle at 84% 20%,rgba(80,227,201,.28),transparent 27%),linear-gradient(125deg,#102b40,#166c68);box-shadow:0 20px 44px rgba(19,74,78,.17)}.success-hero>div>span,.section-head span,.service-card>span,.feedback-card>span{color:#5ce1c8;font-size:10px;font-weight:900;letter-spacing:.14em}.success-hero h1{margin:7px 0;font-size:34px}.success-hero p{margin:0;color:rgba(255,255,255,.68)}.hero-actions{display:flex;gap:9px}.hero-actions select,.hero-actions button{min-height:40px;padding:0 13px;border:1px solid rgba(255,255,255,.18);border-radius:10px;color:#fff;background:rgba(255,255,255,.09)}.hero-actions button{background:#20a88f;font-weight:800;cursor:pointer}.outcome-strip{display:grid;grid-template-columns:repeat(5,1fr);gap:10px}.outcome-strip article,.panel{border:1px solid #e3eaec;border-radius:18px;background:#fff;box-shadow:0 10px 28px rgba(39,68,78,.055)}.outcome-strip article{display:flex;flex-direction:column;padding:17px}.outcome-strip span{color:#7f8d96;font-size:11px}.outcome-strip strong{margin:7px 0;font-size:28px}.outcome-strip em{color:#75858d;font-size:10px;font-style:normal}.outcome-strip .up{color:#0b967c}.outcome-strip .down{color:#c35b52}.success-grid{display:grid;grid-template-columns:1.65fr .75fr;gap:16px}.panel{padding:21px}.section-head{display:flex;align-items:center;justify-content:space-between}.section-head h2,.service-card h2,.feedback-card h2{margin:6px 0 0;font-size:19px}.section-head>b{color:#829098;font-size:10px}.timeline{position:relative;margin-top:18px}.timeline:before{content:"";position:absolute;top:6px;bottom:8px;left:85px;width:1px;background:#dfe8e8}.timeline article{position:relative;display:grid;grid-template-columns:64px 15px 1fr auto;gap:13px;align-items:start;padding:12px 0}.timeline time{color:#87949c;font-size:10px}.timeline i{z-index:1;width:10px;height:10px;border:3px solid #fff;border-radius:50%;background:#22a88e;box-shadow:0 0 0 2px #bce9df}.timeline h3{margin:0 0 4px;font-size:13px}.timeline p{margin:0;color:#73828c;font-size:11px;line-height:1.5}.timeline button{border:0;color:#168778;background:none;font-size:10px;cursor:pointer}.empty{padding:50px 20px;text-align:center;color:#85939b;font-size:12px}.health-score{display:flex;flex-direction:column;align-items:center;padding:14px;border-radius:15px;background:linear-gradient(145deg,#eef8f6,#f8fbfb)}.health-score strong{font-size:48px;color:#157a70}.health-score span{font-weight:800}.health-score small{color:#7f8f96}.health-list{display:flex;flex-direction:column;margin:14px 0}.health-list>div{display:flex;gap:10px;padding:8px 0;border-bottom:1px solid #edf1f2}.health-list i{display:grid;place-items:center;width:22px;height:22px;border-radius:8px;background:#eef2f3;font-style:normal}.health-list i.ready{color:#fff;background:#20a78f}.health-list span{display:flex;flex-direction:column}.health-list b{font-size:11px}.health-list small{color:#89959c;font-size:9px}.health-action,.submit-feedback{width:100%;min-height:40px;border:0;border-radius:10px;color:#fff;background:#177e73;font-weight:800;cursor:pointer}.action-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-top:17px}.action-grid article{display:flex;flex-direction:column;padding:16px;border:1px solid #e7edef;border-radius:14px}.action-grid article>span{align-self:flex-start;padding:4px 7px;border-radius:99px;color:#5f7380;background:#edf2f3;font-size:9px}.action-grid article>span.high{color:#a84d46;background:#faebe8}.action-grid strong{margin:11px 0 6px}.action-grid p{flex:1;margin:0;color:#74838c;font-size:11px;line-height:1.55}.action-grid small{margin:10px 0;color:#198272}.action-grid button{align-self:flex-start;border:0;color:#148778;background:none;font-weight:800;cursor:pointer}.service-grid{display:grid;grid-template-columns:.8fr 1.2fr;gap:16px}.service-card>div{display:flex;align-items:center;justify-content:space-between;padding:12px 0;border-bottom:1px solid #edf1f2}.service-card b{color:#a5664e}.service-card b.ready{color:#138b75}.service-card p{margin:0;color:#687a84;font-size:12px}.feedback-card>p{color:#71818a;font-size:12px}.nps-row{display:grid;grid-template-columns:repeat(11,1fr);gap:5px}.nps-row button{aspect-ratio:1;border:1px solid #dfe7e8;border-radius:8px;background:#fff;cursor:pointer}.nps-row button.active{border-color:#168d7a;color:#fff;background:#168d7a}.nps-label{display:flex;justify-content:space-between;margin:5px 0 12px;color:#909ba1;font-size:9px}.feedback-card textarea{width:100%;box-sizing:border-box;padding:11px;border:1px solid #dfe7e8;border-radius:10px;resize:vertical}.submit-feedback{margin-top:9px}.submit-feedback:disabled{opacity:.5}.error-card{padding:13px;border:1px solid #f3d0ca;border-radius:12px;color:#a84c43;background:#fff5f3}.error-card button{float:right;border:0;color:inherit;background:none}@media(max-width:1000px){.outcome-strip{grid-template-columns:repeat(2,1fr)}.success-grid,.service-grid{grid-template-columns:1fr}.action-grid{grid-template-columns:1fr}}@media(max-width:650px){.success-hero{align-items:flex-start;flex-direction:column;gap:18px}.outcome-strip{grid-template-columns:1fr}.nps-row{gap:2px}.panel{padding:16px}}@media print{.workspace-sidebar,.workspace-topbar,.hero-actions,.feedback-card,.health-action{display:none!important}.success-page{width:100%}.success-hero{color:#111;background:#fff;border:1px solid #ddd}.success-hero p{color:#555}.panel,.outcome-strip article{box-shadow:none;break-inside:avoid}}
.support-card{grid-column:1/-1}.support-card .section-head>button{padding:8px 12px;border:1px solid #dbe7e5;border-radius:9px;color:#168274;background:#fff;cursor:pointer}.ticket-form{display:grid;gap:10px;margin-top:16px;padding:16px;border-radius:14px;background:#f5f9f8}.ticket-form input,.ticket-form textarea,.ticket-form select{box-sizing:border-box;width:100%;padding:10px 12px;border:1px solid #dce6e5;border-radius:9px;background:#fff;font:inherit}.ticket-form>div{display:grid;grid-template-columns:1fr 1fr;gap:8px}.ticket-form>button{justify-self:end;padding:10px 16px;border:0;border-radius:9px;color:#fff;background:#168876;font-weight:800;cursor:pointer}.ticket-list{display:flex;flex-direction:column;margin-top:14px}.ticket-list article{display:flex;gap:11px;padding:12px 2px;border-bottom:1px solid #edf1f2}.ticket-list i{width:9px;height:9px;margin-top:4px;border-radius:50%;background:#e5a049}.ticket-list i.resolved,.ticket-list i.closed{background:#28a990}.ticket-list i.processing{background:#4f7ee8}.ticket-list div{display:flex;flex-direction:column}.ticket-list b{font-size:12px}.ticket-list small{margin-top:3px;color:#85939a;font-size:9px}.ticket-list p{margin:7px 0 0;padding:8px 10px;border-radius:8px;color:#55716e;background:#edf8f5;font-size:10px}.empty.compact{padding:28px}@media(max-width:650px){.ticket-form>div{grid-template-columns:1fr}}@media print{.support-card{display:none!important}}
.outcome-strip{grid-template-columns:repeat(6,1fr)}
@media(max-width:1200px){.outcome-strip{grid-template-columns:repeat(3,1fr)}}
@media(max-width:650px){.outcome-strip{grid-template-columns:1fr}}
.citation-map{display:flex;flex-direction:column;margin-top:14px}
.citation-row{display:grid;grid-template-columns:1.6fr .5fr .5fr 1.2fr 1.2fr auto;gap:14px;align-items:center;padding:13px 2px;border-bottom:1px solid #edf1f2}
.cite-url{display:flex;gap:10px;align-items:flex-start;min-width:0}
.cite-url>span{padding:3px 7px;border-radius:99px;color:#a5664e;background:#fbf1ec;font-size:9px;font-weight:800;flex-shrink:0}
.cite-url>span.owned{color:#138b75;background:#e7f6f2}
.cite-url div{display:flex;flex-direction:column;min-width:0}
.cite-url b{font-size:11px;word-break:break-all;line-height:1.4}
.cite-url small{color:#89959c;font-size:9px}
.cite-num{display:flex;flex-direction:column}
.cite-num strong{font-size:18px;color:#16685f}
.cite-num span{color:#8a979d;font-size:9px}
.cite-tags{display:flex;flex-wrap:wrap;gap:5px}
.cite-tags span{padding:4px 8px;border-radius:99px;background:#eef2f3;color:#556a76;font-size:9px}
.cite-tags .platform-tag{background:#e8f0fb;color:#3b6cb4}
.cite-tags.questions span{background:#f4f1e8;color:#8a6d3b}
.cite-tags .empty-tag{color:#a4adb3;background:#f5f7f8}
.cite-status{font-style:normal;padding:4px 8px;border-radius:99px;font-size:9px;font-weight:800}
.cite-status.growing{color:#0b967c;background:#e3f5f0}
.cite-status.declining{color:#c05a4e;background:#fbeae7}
.cite-status.lost{color:#b0833a;background:#f8f0dd}
.cite-status.stable{color:#5f7380;background:#edf2f3}
@media(max-width:1000px){.citation-row{grid-template-columns:1fr 1fr}}
@media(max-width:650px){.citation-row{grid-template-columns:1fr}}
</style>

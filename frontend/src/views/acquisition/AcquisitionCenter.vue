<template>
  <div class="acquisition-page" v-loading="loading">
    <header class="acquisition-hero">
      <div><span>LINGQUE LEAD ENGINE</span><h1>智能获客中心</h1><p>发现真实需求信号，筛选高意向客户，并通过合规互动把流量变成可跟进的商机。</p></div>
      <div class="hero-funnel"><i>发现</i><b>→</b><i>识别</i><b>→</b><i>触达</i><b>→</b><i>留资</i></div>
      <el-button class="create-button" size="large" @click="openCreate(activeType)">创建获客任务</el-button>
    </header>

    <section class="metric-grid">
      <article><span>运行中任务</span><strong>{{ data?.activeCampaignCount || 0 }}</strong><small>共 {{ data?.campaignCount || 0 }} 个任务</small></article>
      <article><span>发现线索</span><strong>{{ data?.leadCount || 0 }}</strong><small>来自授权数据源</small></article>
      <article><span>高意向客户</span><strong>{{ data?.highIntentCount || 0 }}</strong><small>AI 意向评分 ≥ 68</small></article>
      <article><span>已批准触达</span><strong>{{ data?.approvedCount || 0 }}</strong><small>人工确认后执行</small></article>
      <article><span>客户回复</span><strong>{{ data?.repliedCount || 0 }}</strong><small>进入互动接待</small></article>
    </section>

    <section class="mode-panel">
      <div class="mode-tabs">
        <button v-for="mode in modes" :key="mode.key" :class="{ active: activeType === mode.key }" @click="selectMode(mode.key)">
          <span>{{ mode.icon }}</span><strong>{{ mode.name }}</strong><small>{{ mode.tagline }}</small>
        </button>
      </div>
      <div class="mode-detail">
        <div><span class="mode-kicker">{{ activeMode.kicker }}</span><h2>{{ activeMode.title }}</h2><p>{{ activeMode.description }}</p>
          <ul><li v-for="item in activeMode.steps" :key="item"><i>✓</i>{{ item }}</li></ul>
          <el-button type="primary" size="large" @click="openCreate(activeType)">配置{{ activeMode.name }}任务</el-button>
        </div>
        <div class="mode-preview"><span>AI SIGNAL BOARD</span><article v-for="(signal,index) in activeMode.signals" :key="signal"><i>{{ index + 1 }}</i><div><strong>{{ signal }}</strong><small>{{ index === 0 ? '实时发现' : index === 1 ? 'AI 自动研判' : '等待人工确认' }}</small></div><b>{{ 92 - index * 14 }}</b></article></div>
      </div>
    </section>

    <section class="content-grid">
      <article class="panel">
        <header><div><span>CAMPAIGNS</span><h2>获客任务</h2></div><el-button text type="primary" @click="openCreate(activeType)">新建任务</el-button></header>
        <div v-if="data?.campaigns.length" class="campaign-list">
          <div v-for="item in data.campaigns" :key="item.id"><span :class="['status', item.status]">{{ statusLabel(item.status) }}</span><div><strong>{{ item.name }}</strong><small>{{ typeLabel(item.type) }} · {{ platformLabel(item.platform) }}</small></div><el-button text type="primary" @click="toggleCampaign(item)">{{ item.status === 'active' ? '暂停' : '启动' }}</el-button></div>
        </div>
        <el-empty v-else description="创建第一个获客任务，系统将从授权数据源发现客户信号" :image-size="72" />
      </article>
      <article class="panel">
        <header><div><span>PLATFORM ACCESS</span><h2>企业平台授权</h2></div><small>凭据按企业加密隔离</small></header>
        <div class="platform-list"><div v-for="item in tenantPlatforms" :key="item.platform"><i>{{ item.label.slice(0, 1) }}</i><span><strong>{{ item.label }}</strong><small>{{ platformStatusText(item) }}</small></span><div class="platform-action"><b :class="item.status">{{ platformStatusLabel(item.status) }}</b><el-button text type="primary" @click="openCredential(item)">{{ item.status==='connected'?'管理':'去授权' }}</el-button></div></div></div>
      </article>
    </section>

    <section class="panel lead-panel">
      <header><div><span>INTENT PIPELINE</span><h2>高意向线索池</h2></div><small>所有外呼必须人工确认；客户回复后才进入自动接待</small></header>
      <div v-if="data?.leads.length" class="lead-table"><div class="lead-row head"><span>客户信号</span><span>来源</span><span>意向</span><span>状态</span><span>操作</span></div><div v-for="lead in data.leads" :key="lead.id" class="lead-row"><span><strong>{{ lead.displayName || lead.publicHandle || '公开用户' }}</strong><small>{{ lead.publicContent }}</small></span><span>{{ platformLabel(lead.platform) }}<small>{{ lead.campaignName }}</small></span><span><b :class="lead.intentLevel">{{ lead.intentScore }}</b><small>{{ intentLabel(lead.intentLevel) }}</small></span><span>{{ outreachLabel(lead.outreachStatus) }}</span><span><el-button v-if="lead.outreachStatus === 'pending_review'" text type="primary" @click="openApprove(lead)">审核触达</el-button><small v-else>已处理</small><el-button text size="small" type="info" @click="reanalyzeLead(lead)">AI 重分析</el-button></span></div></div>
      <el-empty v-else description="暂无线索。平台授权后，公开互动信号会在这里进行意向评分" :image-size="76" />
    </section>

    <el-dialog v-model="createVisible" width="min(620px, 94vw)" :title="`创建${activeMode.name}任务`">
      <el-form label-position="top">
        <el-form-item label="任务名称"><el-input v-model="form.name" placeholder="例如：杭州美业高意向客户发现" maxlength="160" /></el-form-item>
        <el-form-item label="目标平台"><el-select v-model="form.platform" style="width:100%"><el-option v-for="item in platforms" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item v-if="form.type === 'keyword'" label="行业关键词"><el-input v-model="form.keywords" type="textarea" :rows="3" placeholder="每行一个与自身业务相关的关键词" /></el-form-item>
        <template v-if="form.type === 'local'"><el-form-item label="服务城市"><el-input v-model="form.city" placeholder="例如：杭州" /></el-form-item><el-form-item label="覆盖半径"><el-radio-group v-model="form.radiusKm"><el-radio-button :value="3">3 公里</el-radio-button><el-radio-button :value="5">5 公里</el-radio-button><el-radio-button :value="10">10 公里</el-radio-button></el-radio-group></el-form-item></template>
        <el-form-item v-if="form.type === 'industry'" label="目标行业"><el-input v-model="form.targetIndustry" placeholder="例如：食品加工厂、工业设备经销商" /></el-form-item>
        <el-form-item v-if="form.type === 'watchlist'" label="授权监控账号"><el-input v-model="form.watchAccounts" type="textarea" :rows="3" placeholder="每行一个已获授权或允许监测的公开账号主页" /></el-form-item>
        <el-form-item label="首轮互动话术"><el-input v-model="form.messageTemplate" type="textarea" :rows="3" placeholder="AI 可继续优化，发送前必须人工确认" /></el-form-item>
        <el-alert type="info" :closable="false" show-icon title="任务创建后默认处于草稿状态，完成平台授权和合规检查后再启动。" />
      </el-form>
      <template #footer><el-button @click="createVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="saveCampaign">创建任务</el-button></template>
    </el-dialog>

    <el-dialog v-model="approveVisible" width="min(560px, 94vw)" title="审核客户触达">
      <p class="approval-signal">客户信号：{{ selectedLead?.publicContent }}</p>
      <div class="ai-outreach-bar"><el-button type="primary" plain size="small" :loading="generatingScripts" @click="generateOutreachScripts">AI 生成话术</el-button><span v-if="generatingScripts" class="ai-outreach-hint">AI 正在基于客户公开信号生成候选话术…</span></div>
      <el-input v-model="outreachContent" type="textarea" :rows="5" placeholder="请输入个性化、非骚扰的联系话术" />
      <div v-if="aiScripts.length" class="ai-script-candidates"><div class="ai-script-candidates-title">AI 候选话术（点击直接采用）：</div><button v-for="(s, i) in aiScripts" :key="i" type="button" class="ai-script-item" @click="outreachContent = s">{{ i + 1 }}. {{ s }}</button></div>
      <p class="compliance-note">请勿诱导添加微信、批量群发或绕过平台规则；客户拒绝后系统将停止营销触达。</p>
      <template #footer><el-button @click="approveVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="approveLead">确认并进入发送队列</el-button></template>
    </el-dialog>

    <el-dialog v-model="credentialVisible" width="min(600px, 94vw)" :title="`${selectedPlatform?.label || ''}企业授权`">
      <el-alert type="success" :closable="false" show-icon title="App Secret 和平台 Token 仅属于当前企业，保存后加密存储，其他客户及平台管理员均不可查看。" />
      <el-form label-position="top" class="credential-form">
        <el-form-item label="回调地址"><el-input :model-value="selectedPlatform?.callbackUrl" readonly><template #append><el-button @click="copyCallback">复制</el-button></template></el-input></el-form-item>
        <el-form-item label="App ID / Client ID"><el-input v-model="credentialForm.appId" :placeholder="selectedPlatform?.appIdMasked || '填写本企业在平台申请的 App ID'" maxlength="400" /></el-form-item>
        <el-form-item label="App Secret / Client Secret"><el-input v-model="credentialForm.appSecret" type="password" show-password placeholder="填写本企业的 App Secret；系统不会回显" maxlength="2000" /></el-form-item>
        <el-alert v-if="selectedPlatform && !selectedPlatform.templateReady" type="warning" :closable="false" show-icon :title="selectedPlatform.integrationNote || '该平台尚未具备可用的官方授权模板，暂不能发起授权。'" />
        <p v-if="selectedPlatform?.errorMessage" class="auth-error">上次授权失败：{{ selectedPlatform.errorMessage }}</p>
      </el-form>
      <template #footer><el-button v-if="selectedPlatform?.status==='connected'" type="danger" plain @click="disconnectPlatform">解除授权</el-button><el-button @click="credentialVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="saveCredential">保存凭据</el-button><el-button type="success" :disabled="!selectedPlatform?.templateReady" :loading="authorizing" @click="authorizePlatform">发起官方授权</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { approveAcquisitionLead, createAcquisitionCampaign, disconnectTenantPlatform, generateLeadOutreachScript, getAcquisitionOverview, listTenantAcquisitionPlatforms, reanalyzeAcquisitionLead, saveTenantPlatformCredential, startTenantPlatformAuthorization, updateAcquisitionCampaignStatus, type AcquisitionCampaign, type AcquisitionLead, type AcquisitionOverview, type CampaignPayload, type CampaignType, type TenantAcquisitionPlatform } from '@/api/acquisition'
const route=useRoute(),router=useRouter(); const loading=ref(false),saving=ref(false),authorizing=ref(false),data=ref<AcquisitionOverview|null>(null),tenantPlatforms=ref<TenantAcquisitionPlatform[]>([]),createVisible=ref(false),approveVisible=ref(false),credentialVisible=ref(false),selectedLead=ref<AcquisitionLead|null>(null),selectedPlatform=ref<TenantAcquisitionPlatform|null>(null),outreachContent=ref(''),aiScripts=ref<string[]>([]),generatingScripts=ref(false)
const modes=[
  {key:'keyword' as CampaignType,name:'关键词获客',icon:'⌕',tagline:'从行业热度中发现需求',kicker:'KEYWORD INTENT',title:'找到热门内容，更早识别真实购买意向',description:'通过官方授权的关键词搜索能力发现相关公开视频，并对公开互动进行意向评分。',steps:['发现与自身业务相关的热门内容','识别询价、求购、合作等高意向信号','生成个性化互动建议并由人工确认'],signals:['正在询问价格与方案','主动寻找联系方式','表达购买或合作需求']},
  {key:'local' as CampaignType,name:'同城获客',icon:'◎',tagline:'覆盖真实服务半径',kicker:'LOCAL REACH',title:'把周边流量变成到店与咨询机会',description:'按城市和服务半径组织本地内容机会，优先参与有业务相关性的公开互动。',steps:['设置 3/5/10 公里服务范围','发现本地热门内容与商圈话题','生成自然、有价值的本地互动建议'],signals:['附近用户咨询门店地址','本地消费需求表达','同城活动与商圈话题']},
  {key:'industry' as CampaignType,name:'行业获客',icon:'▦',tagline:'精准连接 B 端商家',kicker:'B2B PROSPECTING',title:'从目标行业中建立精准商机清单',description:'输入目标行业和理想客户画像，沉淀可核验的企业线索与建联任务。',steps:['定义行业、地区和企业特征','整理公开企业信息和需求信号','AI 生成差异化 B2B 建联话术'],signals:['企业采购与招标需求','渠道代理与加盟需求','设备原料询价信号']},
  {key:'watchlist' as CampaignType,name:'白名单监控',icon:'◉',tagline:'持续关注重点账号',kicker:'ACCOUNT WATCH',title:'重点账号出现机会时，第一时间提醒',description:'监控已获授权或允许监测的公开账号，发现业务相关的新增互动并进入审核队列。',steps:['添加多个平台的重点公开账号','24 小时发现新增公开互动','高意向信号实时通知负责人'],signals:['重点账号新增咨询','高意向评论刚刚出现','跨平台重复需求信号']},
  {key:'interaction' as any,name:'互动执行',icon:'↗',tagline:'回复、留资与跟进闭环',kicker:'CONVERSATION DESK',title:'客户一旦回复，智能接待立即接管',description:'统一接收授权平台消息，AI 秒级生成回复，并在客户同意后完成留资与销售交接。',steps:['客户主动回复后触发智能接待','敏感承诺和报价自动转人工','记录同意、拒绝、留资与成交结果'],signals:['新私信等待回复','客户主动留下联系方式','高价值会话需要销售接管']}
]
const queryType=computed(()=>String(route.query.type||'keyword')); const activeType=computed<CampaignType>(()=>['keyword','local','industry','watchlist'].includes(queryType.value)?queryType.value as CampaignType:'keyword'); const activeMode=computed(()=>modes.find(x=>x.key===queryType.value)||modes[0])
const platforms=[{label:'抖音',value:'douyin'},{label:'快手',value:'kuaishou'},{label:'小红书',value:'xiaohongshu'},{label:'微信视频号',value:'wechat_channels'}]
const form=reactive<CampaignPayload>({name:'',type:'keyword',platform:'douyin',keywords:'',city:'',radiusKm:5,targetIndustry:'',watchAccounts:'',messageTemplate:'',autoReplyEnabled:false})
const credentialForm=reactive({appId:'',appSecret:''})
function selectMode(type:string){router.replace({query:{...route.query,type}})}
function openCreate(type:CampaignType){if(queryType.value==='interaction'){ElMessage.info('互动执行将在平台授权后自动启用');return} Object.assign(form,{name:'',type,platform:'douyin',keywords:'',city:'',radiusKm:5,targetIndustry:'',watchAccounts:'',messageTemplate:'',autoReplyEnabled:false});createVisible.value=true}
async function load(){loading.value=true;try{const [overview,connections]=await Promise.all([getAcquisitionOverview(),listTenantAcquisitionPlatforms()]);data.value=overview;tenantPlatforms.value=connections}catch(e){ElMessage.error(e instanceof Error?e.message:'获客数据加载失败')}finally{loading.value=false}}
async function saveCampaign(){if(!form.name.trim()){ElMessage.warning('请填写任务名称');return} saving.value=true;try{await createAcquisitionCampaign({...form});createVisible.value=false;ElMessage.success('获客任务已创建，请完成平台授权后启动');await load()}catch(e){ElMessage.error(e instanceof Error?e.message:'创建失败')}finally{saving.value=false}}
async function toggleCampaign(item:AcquisitionCampaign){try{await updateAcquisitionCampaignStatus(item.id,item.status==='active'?'paused':'active');await load()}catch(e){ElMessage.error(e instanceof Error?e.message:'状态更新失败')}}
function openApprove(lead:AcquisitionLead){selectedLead.value=lead;aiScripts.value=[];outreachContent.value=`你好，看到你提到“${lead.publicContent.slice(0,50)}”，如果你愿意，我可以在这里补充一份相关信息供你参考。回复“不需要”即可停止接收。`;approveVisible.value=true}
async function generateOutreachScripts(){if(!selectedLead.value)return;generatingScripts.value=true;try{const res=await generateLeadOutreachScript(selectedLead.value.id);aiScripts.value=res.scripts||[];if(aiScripts.value.length)outreachContent.value=aiScripts.value[0];else ElMessage.info('AI 暂未返回候选话术，请手动输入')}catch(e){ElMessage.error(e instanceof Error?e.message:'AI 话术生成失败')}finally{generatingScripts.value=false}}
async function reanalyzeLead(lead:AcquisitionLead){try{const res=await reanalyzeAcquisitionLead(lead.id);lead.intentScore=res.intentScore;lead.intentLevel=res.intentLevel;lead.intentReason=res.intentReason;ElMessage.success('AI 意向重分析完成')}catch(e){ElMessage.error(e instanceof Error?e.message:'AI 重分析失败')}}
async function approveLead(){if(!selectedLead.value||!outreachContent.value.trim())return;saving.value=true;try{await approveAcquisitionLead(selectedLead.value.id,outreachContent.value);approveVisible.value=false;ElMessage.success('已批准，连接官方发送能力后将进入发送队列');await load()}catch(e){ElMessage.error(e instanceof Error?e.message:'审批失败')}finally{saving.value=false}}
function openCredential(item:TenantAcquisitionPlatform){selectedPlatform.value=item;Object.assign(credentialForm,{appId:'',appSecret:''});credentialVisible.value=true}
async function saveCredential(){if(!selectedPlatform.value)return;if(!credentialForm.appId.trim()||!credentialForm.appSecret.trim()){ElMessage.warning('请完整填写 App ID 和 App Secret');return}saving.value=true;try{const updated=await saveTenantPlatformCredential(selectedPlatform.value.platform,{...credentialForm});selectedPlatform.value=updated;ElMessage.success('本企业平台凭据已加密保存');await load()}catch(e){ElMessage.error(e instanceof Error?e.message:'凭据保存失败')}finally{saving.value=false}}
async function authorizePlatform(){if(!selectedPlatform.value)return;authorizing.value=true;try{if(credentialForm.appId.trim()&&credentialForm.appSecret.trim())await saveTenantPlatformCredential(selectedPlatform.value.platform,{...credentialForm});const result=await startTenantPlatformAuthorization(selectedPlatform.value.platform);window.location.assign(result.authorizationUrl)}catch(e){ElMessage.error(e instanceof Error?e.message:'无法发起授权');authorizing.value=false}}
async function disconnectPlatform(){if(!selectedPlatform.value)return;try{await disconnectTenantPlatform(selectedPlatform.value.platform);credentialVisible.value=false;ElMessage.success('已解除本企业的平台授权');await load()}catch(e){ElMessage.error(e instanceof Error?e.message:'解除授权失败')}}
async function copyCallback(){if(!selectedPlatform.value)return;try{await navigator.clipboard.writeText(selectedPlatform.value.callbackUrl);ElMessage.success('回调地址已复制')}catch{ElMessage.warning('复制失败，请手动复制')}}
const platformStatusLabel=(v:string)=>({connected:'已授权',configured:'待授权',failed:'授权失败',disconnected:'已解除',not_configured:'未配置'} as Record<string,string>)[v]||v
function platformStatusText(item:TenantAcquisitionPlatform){if(!item.enabled)return '平台暂未开放';if(!item.templateReady)return '等待超级管理员配置官方接口';if(item.status==='connected')return item.expiresAt?`授权有效期至 ${new Date(item.expiresAt).toLocaleDateString()}`:'官方授权已连接';if(item.appIdMasked)return `已保存 ${item.appIdMasked}，请完成官方授权`;return '填写本企业 App ID 与 App Secret 后授权'}
const typeLabel=(v:string)=>({keyword:'关键词获客',local:'同城获客',industry:'行业获客',watchlist:'白名单监控'} as Record<string,string>)[v]||v; const platformLabel=(v:string)=>({douyin:'抖音',kuaishou:'快手',xiaohongshu:'小红书',wechat_channels:'微信视频号'} as Record<string,string>)[v]||v; const statusLabel=(v:string)=>({draft:'草稿',active:'运行中',paused:'已暂停',archived:'已归档'} as Record<string,string>)[v]||v; const intentLabel=(v:string)=>({high:'高意向',medium:'中意向',low:'待培育'} as Record<string,string>)[v]||v; const outreachLabel=(v:string)=>({pending_review:'待审核',approved:'已批准',replied:'已回复',opted_out:'已退订'} as Record<string,string>)[v]||v
watch(()=>route.query.type,()=>{});onMounted(async()=>{const auth=String(route.query.authorization||'');if(auth){auth==='success'?ElMessage.success(String(route.query.message||'平台授权成功')):ElMessage.error(String(route.query.message||'平台授权失败'));const next={...route.query};delete next.authorization;delete next.platform;delete next.message;await router.replace({query:next})}await load()})
</script>

<style scoped>
.acquisition-page{max-width:1480px;margin:0 auto;padding:6px 4px 60px;color:#153632}.acquisition-hero{position:relative;display:grid;grid-template-columns:1fr auto;gap:20px;min-height:220px;padding:30px;border-radius:24px;overflow:hidden;color:#fff;background:radial-gradient(circle at 78% 0,rgba(56,226,194,.25),transparent 32%),linear-gradient(125deg,#082d2a,#075e56 55%,#087f73);box-shadow:0 22px 50px -26px rgba(5,78,70,.7)}.acquisition-hero>div>span,.panel header>div>span{color:#7de8d0;font-size:10px;font-weight:800;letter-spacing:.15em}.acquisition-hero h1{margin:10px 0 8px;font-size:38px;letter-spacing:-.04em}.acquisition-hero p{max-width:680px;margin:0;color:rgba(255,255,255,.7);line-height:1.7}.hero-funnel{grid-column:1;display:flex;align-items:center;gap:12px;align-self:end}.hero-funnel i{padding:7px 12px;border:1px solid rgba(255,255,255,.13);border-radius:99px;background:rgba(255,255,255,.07);font-size:11px;font-style:normal}.hero-funnel b{color:rgba(255,255,255,.25)}.create-button{align-self:start;border:0!important;background:#dffff7!important;color:#075e56!important;font-weight:750}.metric-grid{display:grid;grid-template-columns:repeat(5,1fr);gap:12px;margin-top:16px}.metric-grid article{padding:18px;border:1px solid #dfebe8;border-radius:16px;background:#fff;box-shadow:0 8px 24px rgba(12,65,60,.05)}.metric-grid span,.metric-grid strong,.metric-grid small{display:block}.metric-grid span{color:#6e8581;font-size:11px}.metric-grid strong{margin:8px 0 4px;font-size:28px}.metric-grid small{color:#9aaba8;font-size:9px}.mode-panel,.panel{margin-top:16px;border:1px solid #dfeae7;border-radius:20px;background:#fff;box-shadow:0 10px 30px rgba(18,67,61,.055)}.mode-tabs{display:grid;grid-template-columns:repeat(5,1fr);padding:8px;border-bottom:1px solid #e9f0ee}.mode-tabs button{display:grid;grid-template-columns:34px 1fr;gap:2px 9px;padding:13px;border:0;border-radius:12px;background:transparent;text-align:left;cursor:pointer}.mode-tabs button>span{grid-row:span 2;display:grid;place-items:center;width:34px;height:34px;border-radius:10px;background:#edf7f4;color:#087f73}.mode-tabs strong{font-size:12px}.mode-tabs small{color:#8a9c99;font-size:9px}.mode-tabs button.active{background:#eaf7f3;box-shadow:inset 0 0 0 1px #cae7df}.mode-detail{display:grid;grid-template-columns:1.15fr .85fr;gap:40px;padding:28px}.mode-kicker{color:#0b8f7f;font-size:10px;font-weight:800;letter-spacing:.14em}.mode-detail h2{margin:8px 0 9px;font-size:25px}.mode-detail>div>p{max-width:650px;color:#70827f;line-height:1.7}.mode-detail ul{display:grid;gap:9px;padding:0;margin:20px 0;list-style:none}.mode-detail li{font-size:12px}.mode-detail li i{margin-right:8px;color:#07947f}.mode-preview{padding:18px;border-radius:16px;background:linear-gradient(145deg,#0e332f,#115a52);color:#fff}.mode-preview>span{color:#64d9c2;font-size:9px;letter-spacing:.14em}.mode-preview article{display:grid;grid-template-columns:28px 1fr auto;align-items:center;gap:10px;margin-top:11px;padding:11px;border:1px solid rgba(255,255,255,.09);border-radius:11px;background:rgba(255,255,255,.05)}.mode-preview article>i{display:grid;place-items:center;width:27px;height:27px;border-radius:8px;background:rgba(89,224,197,.13);color:#72e0ca;font-size:9px}.mode-preview article strong,.mode-preview article small{display:block}.mode-preview article strong{font-size:11px}.mode-preview article small{margin-top:3px;color:rgba(255,255,255,.45);font-size:8px}.mode-preview article>b{color:#6ce0c8}.content-grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}.panel{padding:20px}.panel header{display:flex;align-items:flex-start;justify-content:space-between;gap:16px}.panel header h2{margin:5px 0 0;font-size:18px}.panel header>a{color:#087f73;font-size:11px}.campaign-list,.platform-list{display:grid;gap:8px;margin-top:17px}.campaign-list>div,.platform-list>div{display:grid;grid-template-columns:auto 1fr auto;align-items:center;gap:11px;padding:11px;border-radius:11px;background:#f7faf9}.campaign-list strong,.campaign-list small,.platform-list strong,.platform-list small{display:block}.campaign-list small,.platform-list small{margin-top:3px;color:#8a9b98;font-size:9px}.status{padding:4px 7px;border-radius:7px;background:#eef2f1;color:#758784;font-size:9px}.status.active{background:#e4f6f0;color:#07816e}.platform-list i{display:grid;place-items:center;width:34px;height:34px;border-radius:10px;background:#e8f5f2;color:#087f73;font-style:normal;font-weight:800}.platform-list b{padding:5px 7px;border-radius:7px;background:#fff3df;color:#a7680d;font-size:9px}.platform-list b.available{background:#e3f6ef;color:#087c69}.lead-panel header>small{color:#8a9b98}.lead-table{margin-top:17px}.lead-row{display:grid;grid-template-columns:2fr .8fr .6fr .7fr .6fr;align-items:center;gap:12px;padding:12px;border-bottom:1px solid #edf2f0;font-size:11px}.lead-row.head{color:#83938f;background:#f7faf9}.lead-row span strong,.lead-row span small{display:block}.lead-row span small{margin-top:4px;color:#91a09d;font-size:9px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.lead-row b{font-size:17px}.lead-row b.high{color:#dc5c45}.lead-row b.medium{color:#c17b0b}.lead-row b.low{color:#3a897c}.approval-signal,.compliance-note{padding:11px;border-radius:9px;background:#f4f8f7;color:#627672;font-size:11px}.compliance-note{background:#fff8e8;color:#8c6b26}@media(max-width:1100px){.metric-grid{grid-template-columns:repeat(3,1fr)}.mode-tabs{grid-template-columns:repeat(3,1fr)}.mode-detail,.content-grid{grid-template-columns:1fr}}@media(max-width:720px){.acquisition-hero{grid-template-columns:1fr;padding:22px}.hero-funnel{grid-column:1;flex-wrap:wrap}.metric-grid{grid-template-columns:repeat(2,1fr)}.mode-tabs{grid-template-columns:1fr 1fr}.mode-detail{padding:20px}.lead-row{grid-template-columns:1.5fr .7fr .6fr}.lead-row>span:nth-child(4),.lead-row>span:nth-child(5){display:none}}
.platform-action{display:flex;align-items:center;gap:5px}.platform-list b.connected{background:#e3f6ef;color:#087c69}.platform-list b.failed{background:#fff0ed;color:#c24e3a}.credential-form{margin-top:17px}.auth-error{padding:10px;border-radius:9px;background:#fff0ed;color:#b33d2a;font-size:11px}
.ai-outreach-bar{display:flex;align-items:center;gap:10px;margin-bottom:9px}.ai-outreach-hint{color:#8a9c99;font-size:10px}.ai-script-candidates{display:grid;gap:6px;margin:9px 0}.ai-script-candidates-title{color:#627672;font-size:10px;font-weight:700}.ai-script-item{padding:9px 11px;border:1px solid #d9e9e4;border-radius:9px;background:#f4faf8;color:#24524a;font-size:11px;line-height:1.6;text-align:left;cursor:pointer}.ai-script-item:hover{border-color:#0b8f7f;background:#eaf7f3}
</style>

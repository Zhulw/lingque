<template>
  <div class="support-admin" v-loading="loading">
    <header><div><span>CUSTOMER SUCCESS OPS</span><h1>客户服务工作台</h1><p>集中处理客户问题、培训请求与业务阻断，形成可追踪的服务闭环。</p></div><select v-model="status" @change="load"><option value="">全部状态</option><option value="open">待受理</option><option value="processing">处理中</option><option value="waiting_customer">待客户回复</option><option value="resolved">已解决</option></select></header>
    <section class="stats"><article><span>待受理</span><strong>{{ count('open') }}</strong></article><article><span>处理中</span><strong>{{ count('processing') }}</strong></article><article><span>紧急工单</span><strong>{{ tickets.filter(x=>x.priority==='urgent'&&!['resolved','closed'].includes(x.status)).length }}</strong></article><article><span>已解决</span><strong>{{ count('resolved') }}</strong></article></section>
    <section class="ticket-board">
      <article v-for="ticket in tickets" :key="ticket.id" class="ticket" :class="ticket.priority">
        <div class="ticket-meta"><span>#{{ ticket.id }}</span><b>{{ ticket.tenantName }}</b><i>{{ priorityLabel(ticket.priority) }}</i><em>{{ statusLabel(ticket.status) }}</em><time>{{ time(ticket.createdAt) }}</time></div>
        <h2>{{ ticket.subject }}</h2><p>{{ ticket.description }}</p><small v-if="ticket.pageUrl">发生页面：{{ ticket.pageUrl }}</small>
        <div v-if="editingId===ticket.id" class="reply-box"><textarea v-model="reply" rows="4" placeholder="填写给客户的处理结果、建议或下一步"></textarea><select v-model="replyStatus"><option value="processing">处理中</option><option value="waiting_customer">待客户回复</option><option value="resolved">已解决</option><option value="closed">已关闭</option></select><button type="button" @click="save(ticket.id)">保存并回复</button><button type="button" class="cancel" @click="editingId=null">取消</button></div>
        <div v-else class="ticket-footer"><span v-if="ticket.serviceReply">最近回复：{{ ticket.serviceReply }}</span><span v-else>尚未回复客户</span><button type="button" @click="edit(ticket)">处理工单 →</button></div>
      </article>
      <div v-if="!tickets.length && !loading" class="empty">当前筛选条件下没有客户工单。</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getPlatformSupportTickets, replyPlatformSupportTicket, type SupportTicket } from '@/api/customer-success'
const loading=ref(false),status=ref(''),tickets=ref<SupportTicket[]>([]),editingId=ref<number|null>(null),reply=ref(''),replyStatus=ref('processing')
function count(v:string){return tickets.value.filter(x=>x.status===v).length} function priorityLabel(v:string){return({urgent:'业务阻断',high:'较紧急',normal:'普通',low:'低'} as any)[v]||v} function statusLabel(v:string){return({open:'待受理',processing:'处理中',waiting_customer:'待客户回复',resolved:'已解决',closed:'已关闭'} as any)[v]||v} function time(v:string){return new Date(v).toLocaleString('zh-CN',{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'})}
function edit(ticket:SupportTicket){editingId.value=ticket.id;reply.value=ticket.serviceReply||'';replyStatus.value=ticket.status==='open'?'processing':ticket.status}
async function load(){loading.value=true;try{tickets.value=await getPlatformSupportTickets(status.value||undefined)}finally{loading.value=false}}
async function save(id:number){const updated=await replyPlatformSupportTicket(id,{status:replyStatus.value,reply:reply.value});tickets.value=tickets.value.map(x=>x.id===id?updated:x);editingId.value=null}
onMounted(load)
</script>

<style scoped>
.support-admin{display:flex;flex-direction:column;gap:16px}header{display:flex;align-items:center;justify-content:space-between;padding:25px 28px;border-radius:20px;color:#fff;background:linear-gradient(125deg,#142a40,#176d68)}header span{color:#62dfc9;font-size:10px;font-weight:900;letter-spacing:.14em}header h1{margin:6px 0;font-size:28px}header p{margin:0;color:rgba(255,255,255,.65)}header select{padding:10px 12px;border:1px solid rgba(255,255,255,.2);border-radius:9px;color:#fff;background:#245d63}.stats{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}.stats article{display:flex;flex-direction:column;padding:16px;border:1px solid #e4eaed;border-radius:14px;background:#fff}.stats span{color:#7d8a94;font-size:11px}.stats strong{margin-top:7px;font-size:27px}.ticket-board{display:flex;flex-direction:column;gap:10px}.ticket{padding:19px 21px;border:1px solid #e3e9ec;border-left:4px solid #95a4ad;border-radius:15px;background:#fff}.ticket.high{border-left-color:#e3a03b}.ticket.urgent{border-left-color:#d9574f}.ticket-meta{display:flex;align-items:center;gap:8px;color:#84919a;font-size:10px}.ticket-meta b{color:#405966}.ticket-meta i,.ticket-meta em{padding:3px 7px;border-radius:99px;font-style:normal;background:#f0f3f4}.ticket-meta time{margin-left:auto}.ticket h2{margin:12px 0 6px;font-size:16px}.ticket>p{margin:0;color:#657781;font-size:12px;line-height:1.65}.ticket>small{display:block;margin-top:7px;color:#919ca2}.ticket-footer{display:flex;align-items:center;justify-content:space-between;margin-top:14px;padding-top:12px;border-top:1px solid #edf1f2;color:#75858e;font-size:10px}.ticket-footer button,.reply-box button{border:0;color:#168577;background:none;font-weight:800;cursor:pointer}.reply-box{display:grid;grid-template-columns:1fr 140px auto auto;gap:8px;margin-top:14px}.reply-box textarea{grid-row:span 2;padding:10px;border:1px solid #dfe7e9;border-radius:9px}.reply-box select{padding:8px;border:1px solid #dfe7e9;border-radius:9px}.reply-box button{padding:8px 12px;border-radius:9px;color:#fff;background:#178777}.reply-box button.cancel{color:#647680;background:#eef2f3}.empty{padding:60px;text-align:center;color:#829098}@media(max-width:800px){header{align-items:flex-start;flex-direction:column;gap:15px}.stats{grid-template-columns:1fr 1fr}.reply-box{grid-template-columns:1fr}.reply-box textarea{grid-row:auto}}
</style>

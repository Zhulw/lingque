import request, { type ApiResponse } from './request'
export interface PrivateDomainDashboard {
  employees:number;customers:number;openConversations:number;unread:number;dueFollowups:number;highIntent:number;campaigns:number;prospects:number;
  employeeList:any[];customersList:any[];conversations:any[];followups:any[];campaignsList:any[];moments:any[];prospectsList:any[]
}
export async function getPrivateDomainDashboard(){const r=await request.get<ApiResponse<PrivateDomainDashboard>>('/private-domain');return r.data.data}
export async function saveAiEmployee(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/employees',data);return r.data.data}
export async function createPrivateCustomer(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/customers',data);return r.data.data}
export async function receivePrivateMessage(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/messages/inbound',data);return r.data.data}
export async function getPrivateConversation(id:number){const r=await request.get<ApiResponse<any>>(`/private-domain/conversations/${id}`);return r.data.data}
export async function generateEmployeeReply(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/replies/generate',data);return r.data.data}
export async function queuePrivateMessage(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/messages/send',data);return r.data.data}
export async function createPrivateFollowup(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/followups',data);return r.data.data}
export async function completePrivateFollowup(id:number){await request.post(`/private-domain/followups/${id}/complete`)}
export async function createPrivateCampaign(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/campaigns',data);return r.data.data}
export async function createMomentPlan(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/moments',data);return r.data.data}
export async function createEnterpriseProspect(data:any){const r=await request.post<ApiResponse<any>>('/private-domain/prospects',data);return r.data.data}

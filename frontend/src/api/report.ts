import request, { type ApiResponse } from './request'

/** 导出可见度报告 PDF */
export async function exportReportPdf(runId: number | string) {
  const res = await request.get(`/report/${runId}/export/pdf`, { responseType: 'blob' })
  return res.data as Blob
}

/** 导出可见度报告 Excel */
export async function exportReportExcel(runId: number | string) {
  const res = await request.get(`/report/${runId}/export/excel`, { responseType: 'blob' })
  return res.data as Blob
}

export interface ReportShareLink {
  link: string
  token: string
}

/** 生成可见度报告分享链接 */
export async function generateReportShareLink(runId: number | string) {
  const res = await request.post<ApiResponse<ReportShareLink>>(`/report/${runId}/share`)
  return res.data.data
}

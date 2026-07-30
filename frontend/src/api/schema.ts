import request, { type ApiResponse } from './request'

export interface SchemaTemplate {
  id: number
  name: string
  schemaType: string
  jsonLd: string
  isValid: boolean
  validationMessage: string
  createdAt: string
}

export interface SchemaGenerateRequest {
  schemaType: string
  name?: string
  content: string
  sourceUrl?: string
}

export interface SchemaGenerateResponse {
  jsonLd: string
  schemaType: string
  valid: boolean
  validationMessage: string
}

export interface SchemaStats {
  templateCount: number
  validTemplateCount: number
  articleWithSchemaCount: number
}

export interface SchemaTypeMeta {
  type: string
  label: string
  category: string
  description: string
  googleSupport: string
  requiredFields: string[]
  recommendedFields: string[]
}

export interface SchemaValidateResponse {
  valid: boolean
  message: string
  detectedType: string
  missingRequiredFields: string[]
  missingRecommendedFields: string[]
  syntaxErrors: string[]
}

export const schemaTypeOptions = [
  { value: 'Article', label: '文章 (Article)' },
  { value: 'Organization', label: '组织 (Organization)' },
  { value: 'Product', label: '产品 (Product)' },
  { value: 'FAQPage', label: '常见问题 (FAQPage)' },
  { value: 'HowTo', label: '教程 (HowTo)' },
  { value: 'BreadcrumbList', label: '面包屑 (BreadcrumbList)' },
  { value: 'WebSite', label: '网站 (WebSite)' },
  { value: 'LocalBusiness', label: '本地商家 (LocalBusiness)' }
]

export async function generateSchema(data: SchemaGenerateRequest): Promise<SchemaGenerateResponse> {
  const res = await request.post<ApiResponse<SchemaGenerateResponse>>('/schema/generate', data)
  return res.data.data
}

export async function validateSchema(jsonLd: string): Promise<SchemaValidateResponse> {
  const res = await request.post<ApiResponse<SchemaValidateResponse>>('/schema/validate', { jsonLd })
  return res.data.data
}

export async function getSchemaTemplates(): Promise<SchemaTemplate[]> {
  const res = await request.get<ApiResponse<SchemaTemplate[]>>('/schema/templates')
  return res.data.data
}

export async function getSchemaTemplate(id: number): Promise<SchemaTemplate> {
  const res = await request.get<ApiResponse<SchemaTemplate>>(`/schema/templates/${id}`)
  return res.data.data
}

export async function deleteSchemaTemplate(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/schema/templates/${id}`)
}

export async function getSchemaStats(): Promise<SchemaStats> {
  const res = await request.get<ApiResponse<SchemaStats>>('/schema/stats')
  return res.data.data
}

export async function getSchemaTypes(): Promise<SchemaTypeMeta[]> {
  const res = await request.get<ApiResponse<SchemaTypeMeta[]>>('/schema/types')
  return res.data.data
}

/**
 * 为指定文章生成 Schema 并保存到文章。
 */
export async function applySchemaToArticle(
  articleId: number,
  schemaType: string
): Promise<SchemaGenerateResponse> {
  const res = await request.post<ApiResponse<SchemaGenerateResponse>>(
    `/schema/articles/${articleId}/generate`,
    { schemaType }
  )
  return res.data.data
}

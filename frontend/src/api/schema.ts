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

export const schemaTypeOptions = [
  { value: 'Article', label: '文章 (Article)' },
  { value: 'Organization', label: '组织 (Organization)' },
  { value: 'Product', label: '产品 (Product)' },
  { value: 'FAQPage', label: '常见问题 (FAQPage)' },
  { value: 'HowTo', label: '教程 (HowTo)' },
  { value: 'BreadcrumbList', label: '面包屑 (BreadcrumbList)' }
]

export async function generateSchema(data: SchemaGenerateRequest): Promise<SchemaGenerateResponse> {
  const res = await request.post<ApiResponse<SchemaGenerateResponse>>('/schema/generate', data)
  return res.data.data
}

export async function validateSchema(jsonLd: string): Promise<SchemaGenerateResponse> {
  const res = await request.post<ApiResponse<SchemaGenerateResponse>>('/schema/validate', { jsonLd })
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

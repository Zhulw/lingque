import request, { type ApiResponse, type PageResponse } from './request'

// 文章信息
export interface Article {
  id: number
  tenantId: number
  title: string
  content: string
  summary: string
  coverImage: string
  authorId: number
  status: string
  tags: string[]
  keywords: string[]
  schemaJsonLd?: string
  createdAt: string
  updatedAt: string
}

// 创建文章请求
export interface ArticleCreateRequest {
  title: string
  content: string
  summary?: string
  coverImage?: string
  authorId?: number
  status?: string
  tags?: string[]
  keywords?: string[]
}

// 更新文章请求
export interface ArticleUpdateRequest {
  title?: string
  content?: string
  summary?: string
  coverImage?: string
  status?: string
  tags?: string[]
  keywords?: string[]
  schemaJsonLd?: string
}

// 获取文章列表
export async function getArticles(params?: {
  pageNo?: number
  pageSize?: number
  status?: string
  keyword?: string
}): Promise<PageResponse<Article>> {
  const response = await request.get<ApiResponse<PageResponse<Article>>>('/articles', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      status: params?.status,
      keyword: params?.keyword
    }
  })
  return response.data.data
}

// 获取文章详情
export async function getArticleById(id: number): Promise<Article> {
  const response = await request.get<ApiResponse<Article>>(`/articles/${id}`)
  return response.data.data
}

// 创建文章
export async function createArticle(data: ArticleCreateRequest): Promise<Article> {
  const response = await request.post<ApiResponse<Article>>('/articles', data)
  return response.data.data
}

// 更新文章
export async function updateArticle(id: number, data: ArticleUpdateRequest): Promise<Article> {
  const response = await request.put<ApiResponse<Article>>(`/articles/${id}`, data)
  return response.data.data
}

// 删除文章
export async function deleteArticle(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/articles/${id}`)
}

export default {
  getArticles,
  getArticleById,
  createArticle,
  updateArticle,
  deleteArticle
}
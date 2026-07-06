import request, { type ApiResponse } from './request'

export interface FileRecord {
  id: number
  tenantId: number
  fileName: string
  originalName: string
  filePath: string
  fileUrl: string
  fileSize: number
  fileType: string
  mimeType: string
  storageType: string
  createdBy: number
  createdAt: string
  updatedAt: string
}

function normalizeApiPath(fileUrl: string) {
  if (!fileUrl) return ''
  return fileUrl.replace(/^\/api\/v1/, '')
}

export async function uploadFile(file: File): Promise<FileRecord> {
  const formData = new FormData()
  formData.append('file', file)

  const response = await request.post<ApiResponse<FileRecord>>('/files/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })

  return response.data.data
}

export async function getFileObjectUrl(fileUrl: string): Promise<string> {
  const path = normalizeApiPath(fileUrl)
  if (!path) return ''

  const response = await request.get<Blob>(path, {
    responseType: 'blob'
  })

  return URL.createObjectURL(response.data)
}

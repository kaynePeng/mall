import { BASE_URL } from '@/config'
import { getToken } from '@/utils/auth'
import { ApiError, type ApiResult } from '@/utils/request'

export interface UploadResult {
  url: string
  objectKey: string
}

/**
 * 评价凭证图上传：走 /api/upload，仅图片、单张 ≤ 5MB。
 * uni.request 发不了 multipart，这里单独用 uploadFile，返回结构仍是 Result<T>。
 */
export function uploadImage(filePath: string): Promise<UploadResult> {
  return new Promise((resolve, reject) => {
    const token = getToken()
    uni.uploadFile({
      url: `${BASE_URL}/upload`,
      filePath,
      name: 'file',
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success: (res) => {
        if (res.statusCode === 401) {
          reject(new ApiError(401, '登录已失效'))
          return
        }
        let body: ApiResult<UploadResult> | null = null
        try {
          body = JSON.parse(res.data) as ApiResult<UploadResult>
        } catch {
          body = null
        }
        if (!body || body.code !== 0) {
          reject(new ApiError(body?.code ?? res.statusCode, body?.message || '上传失败'))
          return
        }
        resolve(body.data)
      },
      fail: () => reject(new ApiError(0, '上传失败，请检查网络'))
    })
  })
}
import { http } from '@/utils/request'

export interface SubmitReviewPayload {
  orderId: string
  orderItemId: string
  rating: number
  content: string
  /** 凭证图地址，逗号分隔，最多 6 张 */
  images?: string
  /** 是否匿名评价 */
  anonymous?: boolean
}

export function submitReview(payload: SubmitReviewPayload) {
  return http.post<null>('/reviews', payload as unknown as Record<string, unknown>)
}

import { http } from '@/utils/request'

export interface SubmitReviewPayload {
  orderId: string
  orderItemId: string
  rating: number
  content: string
}

export function submitReview(payload: SubmitReviewPayload) {
  return http.post<null>('/reviews', payload as unknown as Record<string, unknown>)
}

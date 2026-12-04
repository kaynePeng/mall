import { http } from '@/utils/request'
import type { PageResult } from './types'

export interface AfterSale {
  id: string
  afterSaleNo: string
  orderId: string
  orderNo: string
  orderStatus: string
  type: 'refund_only' | 'return_refund'
  reason: string
  description?: string
  images?: string
  amount: number
  status: 'pending' | 'approved' | 'rejected' | 'returned' | 'refunded'
  auditRemark?: string
  auditTime?: string
  returnTime?: string
  refundTime?: string
  createTime: string
}

export interface AfterSaleApplyPayload {
  orderId: string
  type: 'refund_only' | 'return_refund'
  reason: string
  description?: string
}

export function applyAfterSale(payload: AfterSaleApplyPayload) {
  return http.post<AfterSale>('/after-sale/apply', payload as unknown as Record<string, unknown>)
}

export function getAfterSaleList(params: { page?: number; pageSize?: number }) {
  return http.get<PageResult<AfterSale>>('/after-sale/list', params)
}

export function getAfterSaleDetail(id: string) {
  return http.get<AfterSale>(`/after-sale/${id}`)
}

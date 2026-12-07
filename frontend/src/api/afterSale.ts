import { http } from '@/utils/request'
import type { PageResult } from './types'

export interface AfterSale {
  id: string
  afterSaleNo: string
  orderId: string
  orderNo: string
  orderStatus: string
  /** 售后指向的订单行，整单售后为空 */
  orderItemId?: string
  itemName?: string
  itemSpec?: string
  itemQuantity?: number
  type: 'refund_only' | 'return_refund' | 'exchange'
  reason: string
  description?: string
  /** 凭证图 URL，逗号分隔 */
  images?: string
  amount: number
  status: 'pending' | 'approved' | 'rejected' | 'returned' | 'refunding' | 'refunded' | 'exchanged'
  auditRemark?: string
  auditTime?: string
  returnTime?: string
  refundTime?: string
  /** 换货物流 */
  exchangeCompany?: string
  exchangeTrackingNo?: string
  exchangeShipTime?: string
  createTime: string
}

export interface AfterSaleApplyPayload {
  orderId: string
  /** 选中商品行时只退该行，不传表示整单售后 */
  orderItemId?: string
  type: 'refund_only' | 'return_refund' | 'exchange'
  reason: string
  description?: string
  /** 凭证图 URL，逗号分隔，最多 6 张 */
  images?: string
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

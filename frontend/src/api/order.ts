import { http } from '@/utils/request'
import type { CartItem, Order, OrderTraceList, PageResult } from './types'

export interface CreateOrderPayload {
  items: Pick<CartItem, 'goodsId' | 'skuId' | 'quantity'>[]
  addressId: string
  couponId?: string
  seckillId?: string
  usePoints?: boolean
  remark?: string
}

export interface FreightRule {
  /** 固定运费（分） */
  fee: number
  /** 免邮门槛（分） */
  freeThreshold: number
}

/** 结算预览：与下单同一套服务端算法，金额单位分 */
export interface OrderPreview {
  totalAmount: number
  memberDiscount: number
  couponDiscount: number
  pointsUsed: number
  pointsDiscount: number
  freight: number
  discountAmount: number
  payAmount: number
}

export interface PreviewOrderPayload {
  items: Pick<CartItem, 'goodsId' | 'skuId' | 'quantity'>[]
  couponId?: string
  seckillId?: string
  usePoints?: boolean
}

export function getFreightRule() {
  return http.get<FreightRule>('/order/freight-rule')
}

export function previewOrder(payload: PreviewOrderPayload) {
  return http.post<OrderPreview>('/order/preview', payload as unknown as Record<string, unknown>)
}

export function createOrder(payload: CreateOrderPayload) {
  return http.post<Order>('/order/create', payload as unknown as Record<string, unknown>)
}

export function getOrderList(params: { status?: string; page?: number; pageSize?: number }) {
  return http.get<PageResult<Order>>('/order/list', params)
}

export function getOrderDetail(id: string) {
  return http.get<Order>(`/order/${id}`)
}

export function cancelOrder(id: string, reason?: string) {
  return http.post<null>(`/order/${id}/cancel`, { reason })
}

export function confirmReceipt(id: string) {
  return http.post<null>(`/order/${id}/confirm`, {})
}

/** 物流轨迹：后端按需回源并缓存，签收后只读库 */
export function getOrderTraces(id: string) {
  return http.get<OrderTraceList>(`/order/${id}/traces`)
}

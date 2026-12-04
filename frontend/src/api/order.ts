import { http } from '@/utils/request'
import type { CartItem, Order, PageResult } from './types'

export interface CreateOrderPayload {
  items: Pick<CartItem, 'goodsId' | 'skuId' | 'quantity'>[]
  addressId: string
  couponId?: string
  seckillId?: string
  usePoints?: boolean
  remark?: string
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

import { http } from '@/utils/request'
import type { CartItem } from './types'

export function getCartList() {
  return http.get<CartItem[]>('/cart/list')
}

export function addToCart(goodsId: string, quantity = 1, skuId?: string) {
  return http.post<{ id: string }>('/cart/add', { goodsId, quantity, skuId })
}

export function updateCartItem(id: string, data: Partial<Pick<CartItem, 'quantity' | 'checked'>>) {
  return http.put<null>(`/cart/${id}`, data as Record<string, unknown>)
}

export function removeCartItem(id: string) {
  return http.del<null>(`/cart/${id}`)
}

import { http } from '@/utils/request'
import type { Address, Coupon, Goods, PageResult, UserProfile } from './types'

export function getProfile() {
  return http.get<UserProfile>('/user/profile')
}

export function getAddressList() {
  return http.get<Address[]>('/user/address/list')
}

export function saveAddress(address: Omit<Address, 'id'> & { id?: string }) {
  return http.post<Address>('/user/address/save', address as unknown as Record<string, unknown>)
}

export function deleteAddress(id: string) {
  return http.del<null>(`/user/address/${id}`)
}

export function getCouponList(status?: string) {
  return http.get<Coupon[]>('/user/coupon/list', { status })
}

export function getAddressDetail(id: string) {
  return http.get<Address>(`/user/address/${id}`)
}

export function checkFavorite(goodsId: string) {
  return http.get<boolean>('/user/favorite/check', { goodsId })
}

export function addFavorite(goodsId: string) {
  return http.post<null>(`/user/favorite/${goodsId}`, {})
}

export function removeFavorite(goodsId: string) {
  return http.del<null>(`/user/favorite/${goodsId}`)
}

export function getFavoriteList(params: { page?: number; pageSize?: number }) {
  return http.get<PageResult<Goods>>('/user/favorite/list', params)
}

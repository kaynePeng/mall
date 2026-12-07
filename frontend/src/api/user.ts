import { http } from '@/utils/request'
import type { Address, Coupon, CouponCenterItem, Goods, MemberLevelRule, PageResult, PointsLog, UserAssets, UserProfile } from './types'

export function getProfile() {
  return http.get<UserProfile>('/user/profile')
}

export function getUserAssets() {
  return http.get<UserAssets>('/user/assets')
}

/** 会员等级规则（门槛、积分倍率、折扣、免邮） */
export function getMemberLevels() {
  return http.get<MemberLevelRule[]>('/user/member/levels')
}

export function getPointsLogs() {
  return http.get<PointsLog[]>('/user/points/logs')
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

/** 领券中心可领券 */
export function getCouponCenter() {
  return http.get<CouponCenterItem[]>('/coupons')
}

export function claimCoupon(id: string) {
  return http.post<null>(`/coupons/${id}/claim`, {})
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

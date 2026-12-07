import { http } from '@/utils/request'
import { platform, type PayParams } from '@/platform'
import type { MemberCard, MemberOrderResult, MemberPlan } from './types'

/** 可购买的会员套餐（按 sort 升序） */
export function getMemberPlans() {
  return http.get<MemberPlan[]>('/member/plans')
}

/** 我的会员卡：active=0 表示没开或已过期 */
export function getMemberCard() {
  return http.get<MemberCard>('/member/card')
}

export function purchaseMemberCard(planId: string) {
  const channel = platform.name === 'mp-weixin' ? 'mp-weixin' : 'h5'
  return http.post<MemberOrderResult>('/member/orders', { planId, channel })
}

export function getMemberOrder(orderNo: string) {
  return http.get<MemberOrderResult>(`/member/orders/${orderNo}`)
}

/** 拉起会员卡支付：参数由下单接口直接返回 */
export function payMemberCard(pay: PayParams) {
  return platform.payWithParams(pay)
}

export function setBirthday(birthday: string) {
  return http.post<null>('/user/birthday', { birthday })
}
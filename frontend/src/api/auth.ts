import { http } from '@/utils/request'

export interface SmsSendResult {
  expireSeconds: number
  /** 仅后端开启本地联调固定验证码时返回 */
  devCode?: string
}

export interface PhoneLoginResult {
  token: string
  phone?: string
  isNewUser?: boolean
}

export function sendSmsCode(phone: string) {
  return http.post<SmsSendResult>('/auth/sms/send', { phone }, { auth: false, redirectOnUnauthorized: false })
}

export function loginByPhone(phone: string, code: string) {
  return http.post<PhoneLoginResult>('/auth/login/phone', { phone, code }, { auth: false, redirectOnUnauthorized: false })
}

import { http } from '@/utils/request'

/**
 * 后端已配置的订阅消息模板 ID。
 * 未配置（或功能关闭）时返回空数组，前端跳过授权弹窗。
 */
export function getSubscribeTemplates() {
  return http.get<string[]>('/subscribe/templates')
}
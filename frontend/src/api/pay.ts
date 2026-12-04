import { platform } from '@/platform'
import type { PayRequest } from '@/platform'
import { getOrderDetail } from './order'
import type { OrderStatus } from './types'

/** 统一支付入口：内部按平台走 JSAPI 或 H5 */
export function payOrder(params: PayRequest) {
  return platform.requestPayment(params)
}

/**
 * 查询支付结果：支付回调有延迟，轮询服务端订单状态，不采信客户端回调。
 * 返回 paid/closed 等终态；超时返回 null，由页面提示“确认中”。
 */
export async function queryPayResult(
  orderId: string,
  attempts = 6,
  interval = 1000
): Promise<OrderStatus | null> {
  for (let i = 0; i < attempts; i++) {
    try {
      const order = await getOrderDetail(orderId)
      if (order.status !== 'unpaid') return order.status
    } catch {
      // 单次查询失败继续重试，最终由页面兜底提示
    }
    if (i < attempts - 1) {
      await new Promise((resolve) => setTimeout(resolve, interval))
    }
  }
  return null
}

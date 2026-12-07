import type { LoginResult, PayParams, PayRequest, PlatformAdapter, ShareOptions } from './types'
import { request } from '@/utils/request'
import { uniPromisify } from '@/utils/promisify'

/**
 * 微信小程序实现
 * 登录：wx.login 拿 code -> 后端 code2Session 换 openid/unionid -> 签发自己的 token
 * 支付：后端下单拿 JSAPI 参数 -> wx.requestPayment
 */
export const mpWeixinAdapter: PlatformAdapter = {
  name: 'mp-weixin',

  async login(): Promise<LoginResult> {
    // 本地联调（dev 构建或显式开关）走 dev 固定账号，与 H5 同身份；生产走真实微信 code2Session
    if (import.meta.env.DEV || import.meta.env.VITE_DEV_LOGIN === 'true') {
      return request<LoginResult>({
        url: '/auth/login/dev',
        method: 'POST',
        data: {},
        auth: false
      })
    }
    const res = await uniPromisify<UniApp.LoginRes>(uni.login as unknown as (o: Record<string, unknown>) => void, {
      provider: 'weixin'
    })
    if (!res.code) throw new Error('获取微信登录 code 失败')
    return request<LoginResult>({
      url: '/auth/login/weixin',
      method: 'POST',
      data: { code: res.code },
      auth: false
    })
  },

  async requestPayment({ orderId }: PayRequest): Promise<void> {
    const params = await request<PayParams>({
      url: '/pay/prepay',
      method: 'POST',
      data: { orderId, channel: 'mp-weixin' }
    })
    if (!params.timeStamp || !params.paySign) throw new Error('预支付参数缺失')
    await uniPromisify(uni.requestPayment as unknown as (o: Record<string, unknown>) => void, {
      provider: 'wxpay',
      timeStamp: params.timeStamp,
      nonceStr: params.nonceStr,
      package: params.package,
      signType: params.signType || 'RSA',
      paySign: params.paySign
    })
  },

  async payWithParams(params: PayParams): Promise<void> {
    if (!params.timeStamp || !params.paySign) throw new Error('预支付参数缺失')
    await uniPromisify(uni.requestPayment as unknown as (o: Record<string, unknown>) => void, {
      provider: 'wxpay',
      timeStamp: params.timeStamp,
      nonceStr: params.nonceStr,
      package: params.package,
      signType: params.signType || 'RSA',
      paySign: params.paySign
    })
  },

  async share(options: ShareOptions): Promise<void> {
    // 小程序端的分享必须由页面暴露 onShareAppMessage / onShareTimeline，
    // 这里只做兜底记录，真正的分享参数请在页面里直接返回。
    console.warn('[share] 小程序端请在页面内实现 onShareAppMessage', options)
  },

  async openExpress(_company: string, trackingNo: string): Promise<void> {
    // 微信物流助手未开通（或单号不是微信渠道下单）时 openBusinessView 会失败，一律退化为复制单号
    const wxApi = (globalThis as unknown as {
      wx?: { openBusinessView?: (options: Record<string, unknown>) => void }
    }).wx
    if (wxApi?.openBusinessView) {
      try {
        await new Promise<void>((resolve, reject) => {
          wxApi.openBusinessView?.({
            businessType: 'weappLogistics',
            extraData: { trackingNo },
            success: () => resolve(),
            fail: (err: unknown) => reject(err)
          })
        })
        return
      } catch {
        // 落到下面的复制单号
      }
    }
    uni.setClipboardData({ data: trackingNo })
    uni.showToast({ title: '单号已复制，可在微信中查询', icon: 'none' })
  },

  async requestSubscribe(templateIds: string[]): Promise<string[]> {
    if (!templateIds.length) return []
    // 小程序要求必须在用户点击的同一事件里调用，await 之前先发起
    return new Promise<string[]>((resolve) => {
      uni.requestSubscribeMessage({
        tmplIds: templateIds,
        success: (res) => {
          const result = res as unknown as Record<string, string>
          resolve(templateIds.filter((id) => result[id] === 'accept'))
        },
        // 用户拒绝或微信侧不支持时静默失败，不打断下单流程
        fail: () => resolve([])
      })
    })
  },

  getEnv() {
    return uni.getSystemInfoSync() as unknown as Record<string, unknown>
  }
}

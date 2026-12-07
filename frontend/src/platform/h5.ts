import type { LoginResult, PayParams, PayRequest, PlatformAdapter, ShareOptions } from './types'
import { request } from '@/utils/request'
import { getQuery } from '@/utils/ui'

const WX_APPID = import.meta.env.VITE_WX_APPID || ''

/** 公众号网页授权地址（scope 用 snsapi_userinfo，需要公众号已认证） */
function buildWechatAuthUrl(): string {
  const redirect = encodeURIComponent(window.location.href.split('#')[0])
  return (
    'https://open.weixin.qq.com/connect/oauth2/authorize' +
    `?appid=${WX_APPID}&redirect_uri=${redirect}&response_type=code&scope=snsapi_userinfo&state=mall#wechat_redirect`
  )
}

/**
 * H5 实现
 * 登录：微信内打开走公众号网页授权拿 code；非微信环境退化为手机号验证码登录
 * 支付：后端返回 mweb_url 后直接跳转微信支付中间页
 */
export const h5Adapter: PlatformAdapter = {
  name: 'h5',

  async login(): Promise<LoginResult> {
    const code = getQuery('code')
    if (!code) {
      // 没有 code：先判断是否在微信内
      const isWechat = /MicroMessenger/i.test(navigator.userAgent)
      if (isWechat) {
        window.location.replace(buildWechatAuthUrl())
        throw new Error('WECHAT_AUTH_REDIRECT')
      }
      // 本地开发没有公众号 code，直接走后端联调登录（仅 dev 构建可用）
      if (import.meta.env.DEV) {
        return request<LoginResult>({
          url: '/auth/login/dev',
          method: 'POST',
          data: {},
          auth: false
        })
      }
      throw new Error('H5_NOT_IN_WECHAT')
    }
    return request<LoginResult>({
      url: '/auth/login/h5',
      method: 'POST',
      data: { code },
      auth: false
    })
  },

  async requestPayment({ orderId }: PayRequest): Promise<void> {
    const params = await request<PayParams>({
      url: '/pay/prepay',
      method: 'POST',
      data: { orderId, channel: 'h5' }
    })
    if (!params.mwebUrl) throw new Error('未获取到 H5 支付链接（微信内 H5 支付需单独开通）')
    window.location.href = params.mwebUrl
  },

  async payWithParams(params: PayParams): Promise<void> {
    if (!params.mwebUrl) throw new Error('未获取到 H5 支付链接（微信内 H5 支付需单独开通）')
    window.location.href = params.mwebUrl
  },

  async share(options: ShareOptions): Promise<void> {
    // H5 用 history 路由，地址里不带 #，页面路径直接拼在 origin 后面
    const path = options.path.startsWith('/') ? options.path : `/${options.path}`
    const url = window.location.origin + path
    if (navigator.share) {
      await navigator.share({ title: options.title, url }).catch(() => void 0)
      return
    }
    uni.setClipboardData({ data: `${options.title} ${url}` })
  },

  async openExpress(_company: string, trackingNo: string): Promise<void> {
    // 快递100 的免登录查询页，按单号直接出结果
    window.open(`https://m.kuaidi100.com/result.jsp?nu=${encodeURIComponent(trackingNo)}`, '_blank')
  },

  async requestSubscribe(_templateIds: string[]): Promise<string[]> {
    // H5 无订阅消息能力，支付通知靠公众号模板消息或不推送
    return []
  },

  getEnv() {
    return { ua: navigator.userAgent, origin: window.location.origin }
  }
}

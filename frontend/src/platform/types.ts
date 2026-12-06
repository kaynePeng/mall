export interface LoginResult {
  token: string
  openid?: string
  unionid?: string
  isNewUser?: boolean
}

export interface PayRequest {
  orderId: string
  /** 金额，单位分，仅用于前端校验，实际金额以后端为准 */
  amount?: number
}

/** 微信支付参数：小程序用 JSAPI 字段，H5 用 mwebUrl */
export interface PayParams {
  timeStamp?: string
  nonceStr?: string
  package?: string
  signType?: string
  paySign?: string
  mwebUrl?: string
}

export interface ShareOptions {
  title: string
  path: string
  imageUrl?: string
  query?: Record<string, string>
}

export interface PlatformAdapter {
  name: 'h5' | 'mp-weixin' | 'mp-jd'
  login(): Promise<LoginResult>
  requestPayment(params: PayRequest): Promise<void>
  share(options: ShareOptions): Promise<void>
  /** 用单号去第三方页面查物流；端上没有可用入口时降级为复制单号 */
  openExpress(company: string, trackingNo: string): Promise<void>
  getEnv(): Record<string, unknown>
}

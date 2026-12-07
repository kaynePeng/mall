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
  /** 后端已经给出预支付参数时直接拉起支付（会员卡等非商城订单走这条） */
  payWithParams(params: PayParams): Promise<void>
  share(options: ShareOptions): Promise<void>
  /** 用单号去第三方页面查物流；端上没有可用入口时降级为复制单号 */
  openExpress(company: string, trackingNo: string): Promise<void>
  /**
   * 请求微信订阅消息授权。必须由用户点击触发（小程序限制），
   * 返回用户实际接受的模板 ID；模板列表为空或非小程序端时直接返回空数组。
   */
  requestSubscribe(templateIds: string[]): Promise<string[]>
  getEnv(): Record<string, unknown>
}

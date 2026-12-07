export interface Banner {
  id: string
  image: string
  link?: string
}

export interface Goods {
  id: string
  name: string
  cover: string
  /** 单位：分 */
  price: number
  originPrice?: number
  sales: number
  tags?: string[]
}

export interface GoodsSku {
  id: string
  spec: string
  price: number
  stock: number
}

export interface GoodsDetail extends Goods {
  images: string[]
  desc: string
  skus: GoodsSku[]
}

export interface Category {
  id: string
  name: string
  icon?: string
  children?: Category[]
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}

export interface CartItem {
  id: string
  goodsId: string
  skuId?: string
  name: string
  cover: string
  spec?: string
  price: number
  quantity: number
  /** 可售库存，用于限制步进器 */
  stock?: number
  checked: boolean
}

export interface Address {
  id: string
  name: string
  phone: string
  province: string
  city: string
  district: string
  detail: string
  isDefault: boolean
}

export interface Coupon {
  id: string
  title: string
  /** 优惠金额，单位分 */
  discount: number
  /** 使用门槛，单位分 */
  threshold: number
  startAt: string
  endAt: string
  status: 'valid' | 'used' | 'expired'
}

/** 领券中心的可领券 */
export interface CouponCenterItem {
  id: string
  title: string
  /** 优惠金额，单位分 */
  discount: number
  /** 使用门槛，单位分 */
  threshold: number
  perUserLimit: number
  /** 剩余张数，-1 表示不限量 */
  remaining: number
  claimed: boolean
  soldOut: boolean
  startAt: string
  endAt: string
}

export type OrderStatus = 'unpaid' | 'paid' | 'shipped' | 'completed' | 'closed'

export interface OrderItem {
  id: string
  goodsId: string
  skuId?: string
  spec?: string
  name: string
  cover: string
  price: number
  quantity: number
  /** 本行分摊实付（分） */
  payAmount?: number
  /** 本行已退款金额（分） */
  refundedAmount?: number
  /** 1 已评价 0 未评价 */
  reviewed?: number
}

export interface Order {
  id: string
  orderNo: string
  status: OrderStatus
  items: OrderItem[]
  totalAmount: number
  discountAmount?: number
  /** 运费（分），满额免邮时为 0 */
  freightAmount?: number
  pointsUsed?: number
  pointsDiscount?: number
  seckillId?: string
  payAmount: number
  /** 已退款金额（分），部分退款累计 */
  refundedAmount?: number
  createdAt: string
  payTime?: string
  /** 支付方式编码：mp-weixin 小程序 / h5 H5，仅已支付时有值 */
  payChannel?: string
  /** 支付方式文案，如「微信支付（小程序）」 */
  payChannelText?: string
  address?: Address
  remark?: string
  company?: string
  trackingNo?: string
  shipTime?: string
  shipRemark?: string
}

/** 物流轨迹节点 */
export interface OrderTrace {
  state: 'collected' | 'transit' | 'delivering' | 'signed' | 'problem'
  stateText: string
  context: string
  traceTime: string
}

export interface OrderTraceList {
  /** 按时间倒序，第 0 条是最新节点 */
  list: OrderTrace[]
  /** 是否已接入该快递公司的查询服务，false 时只展示单号 */
  supported: boolean
  message?: string
}

export interface UserProfile {
  id: string
  nickname: string
  avatar: string
  phone?: string
}

export interface UserAssets {
  points: number
  couponCount: number
  /** 1 普通 2 银卡 3 金卡 4 钻石 */
  memberLevel: number
  memberLevelName: string
  growthValue: number
  nextLevelName?: string
  nextLevelGrowth?: number
  /** 当前等级内的成长进度，0-100 */
  growthProgress: number
  pointsRate: number
  /** 会员折扣×100，95 即 95 折，100 为原价 */
  discountRate?: number
  /** 是否免运费：0 否 1 是 */
  freeShipping?: number
  /** 当前等级权益文案 */
  benefitDesc?: string
}

/** 会员等级规则，后台可配 */
export interface MemberLevelRule {
  id: string
  level: number
  name: string
  growthThreshold: number
  /** 积分倍率×100 */
  pointsRate: number
  /** 会员折扣×100，100 为原价 */
  discountRate: number
  /** 是否免运费：0 否 1 是 */
  freeShipping: number
  benefitDesc?: string
}

/** 付费会员套餐：价格与权益后端配置，前端只展示 */
export interface MemberPlan {
  id: string
  name: string
  durationDays: number
  /** 售价（分） */
  price: number
  /** 是否免运费：0 否 1 是 */
  freeShipping: number
  monthlyCouponCount: number
  /** 每月券包单张面额（分） */
  monthlyCouponAmount: number
  /** 生日礼券面额（分） */
  birthdayCouponAmount: number
  description?: string
  sort: number
  status: number
}

/** 我的会员卡：active=0 时其余字段为空 */
export interface MemberCard {
  active: number
  planId?: string
  planName?: string
  startTime?: string
  endTime?: string
  remainDays: number
  birthday?: string
}

export interface MemberOrderResult {
  orderNo: string
  amount: number
  status: 'unpaid' | 'paid' | 'closed'
  pay?: {
    timeStamp?: string
    nonceStr?: string
    package?: string
    signType?: string
    paySign?: string
    mwebUrl?: string
  }
}

export interface SeckillItem {
  id: string
  goodsId: string
  skuId?: string
  name: string
  cover: string
  spec?: string
  originalPrice: number
  seckillPrice: number
  stock: number
  sold: number
  perUserLimit: number
  startTime: string
  endTime: string
  status: 'live' | 'upcoming' | 'ended'
}

export interface SeckillList {
  serverTime: string
  list: SeckillItem[]
}

export interface PointsLog {
  id: string
  changePoints: number
  type: 'earn' | 'spend' | 'refund'
  remark?: string
  createTime: string
}

export interface ReviewItem {
  id: string
  nickname?: string
  avatar?: string
  rating: number
  content: string
  images?: string[]
  anonymous?: boolean
  reply?: string
  createdAt: string
}

export interface GoodsReviews {
  total: number
  average: number
  list: ReviewItem[]
}

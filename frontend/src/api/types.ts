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
  payAmount: number
  createdAt: string
  payTime?: string
  address?: Address
  remark?: string
  company?: string
  trackingNo?: string
  shipTime?: string
  shipRemark?: string
}

export interface UserProfile {
  id: string
  nickname: string
  avatar: string
  phone?: string
}

export interface ReviewItem {
  id: string
  nickname?: string
  avatar?: string
  rating: number
  content: string
  reply?: string
  createdAt: string
}

export interface GoodsReviews {
  total: number
  average: number
  list: ReviewItem[]
}

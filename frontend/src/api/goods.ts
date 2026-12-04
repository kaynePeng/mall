import { http } from '@/utils/request'
import type { Banner, Category, Goods, GoodsDetail, GoodsReviews, PageResult } from './types'

export function getBannerList() {
  return http.get<Banner[]>('/home/banners')
}

export function getCategoryList() {
  return http.get<Category[]>('/category/list')
}

export function getGoodsList(params: {
  page?: number
  pageSize?: number
  categoryId?: string
  keyword?: string
  sort?: 'default' | 'sales_desc' | 'price_asc' | 'price_desc'
  minPrice?: number
  maxPrice?: number
  onlyStock?: boolean
}) {
  return http.get<PageResult<Goods>>('/goods/list', params)
}

export function getGoodsDetail(id: string) {
  return http.get<GoodsDetail>(`/goods/${id}`)
}

export function getGoodsReviews(id: string) {
  return http.get<GoodsReviews>(`/goods/${id}/reviews`)
}

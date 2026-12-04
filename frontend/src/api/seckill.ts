import { http } from '@/utils/request'
import type { SeckillItem, SeckillList } from './types'

export function getSeckillList() {
  return http.get<SeckillList>('/seckill/list')
}

export function getGoodsSeckill(goodsId: string) {
  return http.get<SeckillItem | null>(`/seckill/goods/${goodsId}`)
}

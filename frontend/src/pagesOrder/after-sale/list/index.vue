<script setup lang="ts">
import { ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import { getAfterSaleList, type AfterSale } from '@/api/afterSale'
import EmptyState from '@/components/EmptyState.vue'

const list = ref<AfterSale[]>([])
const page = ref(1)
const finished = ref(false)
const loading = ref(false)

const statusText: Record<string, string> = {
  pending: '待审核',
  approved: '待寄回',
  rejected: '已拒绝',
  returned: '商家已收货',
  refunding: '退款处理中',
  refunded: '已退款',
  exchanged: '已换货发出'
}

const typeText: Record<string, string> = {
  refund_only: '仅退款',
  return_refund: '退货退款',
  exchange: '换货'
}

async function load(reset = false) {
  if (loading.value || (finished.value && !reset)) return
  loading.value = true
  try {
    if (reset) {
      page.value = 1
      finished.value = false
    }
    const data = await getAfterSaleList({ page: page.value, pageSize: 10 })
    list.value = reset ? data.list : [...list.value, ...data.list]
    finished.value = list.value.length >= data.total
    page.value += 1
  } finally {
    loading.value = false
  }
}

onLoad(() => load(true))
onReachBottom(() => load())

function goDetail(id: string) {
  uni.navigateTo({ url: `/pagesOrder/after-sale/detail?id=${id}` })
}
</script>

<template>
  <view class="page">
    <view v-for="item in list" :key="item.id" class="card item" @tap="goDetail(item.id)">
      <view class="item__head">
        <text class="item__no">{{ item.orderNo }}</text>
        <text class="item__status">{{ statusText[item.status] || item.status }}</text>
      </view>
      <view class="item__body">
        <text>{{ item.itemName || '整单' }} · {{ typeText[item.type] || item.type }}</text>
        <text class="item__amount">{{ item.type === 'exchange' ? '换货' : `¥${(item.amount / 100).toFixed(2)}` }}</text>
      </view>
      <text class="item__time">{{ item.createTime }}</text>
    </view>
    <EmptyState v-if="!loading && !list.length" text="还没有售后记录" icon="🛠️" />
    <view v-if="finished && list.length" class="end">没有更多了</view>
  </view>
</template>

<style scoped lang="scss">
.item {
  margin: 16rpx $page-padding;
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.item__head,
.item__body {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.item__no {
  font-size: 24rpx;
  color: $text-placeholder;
}

.item__status {
  font-size: 26rpx;
  color: $brand-color-deep;
  font-weight: 600;
}

.item__body {
  font-size: 28rpx;
  color: $text-primary;
}

.item__amount {
  font-weight: 700;
}

.item__time {
  font-size: 22rpx;
  color: $text-placeholder;
}

.end {
  padding: 24rpx;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>

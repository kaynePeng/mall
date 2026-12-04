<script setup lang="ts">
import { ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import PriceTag from '@/components/PriceTag.vue'
import { cancelOrder, confirmReceipt, getOrderList } from '@/api/order'
import type { Order } from '@/api/types'

const status = ref('all')
const orders = ref<Order[]>([])
const page = ref(1)
const hasMore = ref(true)
const loading = ref(false)

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'unpaid', label: '待付款' },
  { key: 'paid', label: '待发货' },
  { key: 'shipped', label: '待收货' },
  { key: 'completed', label: '已完成' }
]

const statusText: Record<string, string> = {
  unpaid: '待付款',
  paid: '待发货',
  shipped: '待收货',
  completed: '已收货',
  closed: '已取消'
}

async function loadMore(reset = false) {
  if (loading.value || (!reset && !hasMore.value)) return
  loading.value = true
  try {
    const current = reset ? 1 : page.value
    const res = await getOrderList({
      status: status.value === 'all' ? undefined : status.value,
      page: current,
      pageSize: 10
    })
    orders.value = reset ? res.list : orders.value.concat(res.list)
    hasMore.value = orders.value.length < res.total
    page.value = current + 1
  } catch {
    hasMore.value = false
  } finally {
    loading.value = false
  }
}

onLoad((query) => {
  status.value = (query?.status as string) || 'all'
  loadMore(true)
})

onReachBottom(() => loadMore())

function switchTab(key: string) {
  if (key === status.value) return
  status.value = key
  page.value = 1
  hasMore.value = true
  loadMore(true)
}

function goDetail(id: string) {
  uni.navigateTo({ url: `/pagesOrder/detail/index?id=${id}` })
}

function onCancel(order: Order) {
  uni.showModal({
    title: '提示',
    content: '确定取消该订单吗？',
    success: async (res) => {
      if (!res.confirm) return
      await cancelOrder(order.id).catch(() => null)
      uni.showToast({ title: '订单已取消', icon: 'none' })
      loadMore(true)
    }
  })
}

function onConfirm(order: Order) {
  uni.showModal({
    title: '确认收货',
    content: '请确认已收到商品',
    success: async (res) => {
      if (!res.confirm) return
      await confirmReceipt(order.id).catch(() => null)
      uni.showToast({ title: '已确认收货', icon: 'success' })
      loadMore(true)
    }
  })
}

function onBuyAgain(order: Order) {
  const first = order.items[0]
  if (!first) return
  uni.navigateTo({ url: `/pagesGoods/detail/index?id=${first.goodsId}` })
}
</script>

<template>
  <view class="page">
    <view class="tabs">
      <text v-for="item in tabs" :key="item.key" class="tabs__item"
        :class="{ 'tabs__item--active': status === item.key }" @tap="switchTab(item.key)">{{ item.label }}</text>
    </view>

    <view class="list" v-if="orders.length">
      <view v-for="order in orders" :key="order.id" class="order" @tap="goDetail(order.id)">
        <view class="order__head">
          <text class="order__no">订单号 {{ order.orderNo }}</text>
          <text class="order__status" :class="`order__status--${order.status}`">{{ statusText[order.status] || order.status }}</text>
        </view>
        <view v-for="item in order.items" :key="item.goodsId" class="order__item">
          <image class="order__cover" :src="item.cover" mode="aspectFill" />
          <view class="order__info">
            <text class="order__name ellipsis-2">{{ item.name }}</text>
            <text class="order__qty">x{{ item.quantity }}</text>
          </view>
          <PriceTag :value="item.price" :size="26" />
        </view>
        <view class="order__total">
          <text class="order__total-label">实付款</text>
          <PriceTag :value="order.payAmount" :size="32" />
        </view>
        <view class="order__actions" @tap.stop>
          <text v-if="order.status === 'unpaid'" class="btn btn--ghost" @tap="onCancel(order)">取消订单</text>
          <text v-if="order.status === 'unpaid'" class="btn btn--primary" @tap="goDetail(order.id)">去支付</text>
          <text v-if="order.status === 'shipped'" class="btn btn--primary" @tap="onConfirm(order)">确认收货</text>
          <text v-if="order.status === 'completed' || order.status === 'closed'" class="btn btn--ghost"
            @tap="onBuyAgain(order)">再次购买</text>
        </view>
      </view>
      <view class="list__end">{{ hasMore ? '加载中…' : '没有更多订单了' }}</view>
    </view>
    <EmptyState v-else text="暂无相关订单" icon="📋" />
  </view>
</template>

<style scoped lang="scss">
.tabs {
  position: sticky;
  top: 0;
  z-index: 2;
  display: flex;
  background: $bg-card;
  border-bottom: 1rpx solid $border-color;
}

.tabs__item {
  flex: 1;
  text-align: center;
  padding: 24rpx 0;
  font-size: 26rpx;
  color: $text-secondary;
  position: relative;
}

.tabs__item--active {
  color: $brand-color-solid;
  font-weight: 700;
}

.tabs__item--active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 8rpx;
  transform: translateX(-50%);
  width: 40rpx;
  height: 6rpx;
  border-radius: 3rpx;
  background: $brand-color;
}

.list {
  padding: 16rpx $page-padding 40rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.order {
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx;
}

.order__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.order__no {
  font-size: 22rpx;
  color: $text-placeholder;
}

.order__status {
  font-size: 26rpx;
  color: $brand-color-solid;
  font-weight: 600;
}

.order__status--closed {
  color: $text-placeholder;
}

.order__item {
  margin-top: 20rpx;
  display: flex;
  gap: 16rpx;
  align-items: center;
}

.order__cover {
  width: 144rpx;
  height: 144rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.order__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.order__name {
  font-size: 26rpx;
  line-height: 38rpx;
}

.order__qty {
  font-size: 22rpx;
  color: $text-placeholder;
}

.order__total {
  margin-top: 20rpx;
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 10rpx;
}

.order__total-label {
  font-size: 24rpx;
  color: $text-secondary;
}

.order__actions {
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid $border-color;
  display: flex;
  justify-content: flex-end;
  gap: 16rpx;
}

.btn {
  padding: 0 28rpx;
  height: 60rpx;
  line-height: 60rpx;
  border-radius: $radius-pill;
  font-size: 24rpx;
}

.btn--ghost {
  border: 1rpx solid $border-strong;
  color: $text-secondary;
}

.btn--primary {
  background: $brand-color-solid;
  color: $text-inverse;
}

.list__end {
  padding: 16rpx 0;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>

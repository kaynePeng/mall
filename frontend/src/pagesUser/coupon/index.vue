<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import { getCouponList } from '@/api/user'
import type { Coupon } from '@/api/types'

const tabs = [
  { key: 'valid', label: '可使用' },
  { key: 'used', label: '已使用' },
  { key: 'expired', label: '已过期' }
]
const active = ref('valid')
const list = ref<Coupon[]>([])

async function load(status: string) {
  active.value = status
  list.value = await getCouponList(status).catch(() => [] as Coupon[])
}

onLoad(() => {
  load('valid')
})

function isDisabled(item: Coupon) {
  return item.status !== 'valid'
}

// 券只能在下单时核销，这里把用户送回首页去挑商品（首页是 tabBar 页，必须 switchTab）
function useCoupon(item: Coupon) {
  if (isDisabled(item) || !item.id) return
  uni.switchTab({ url: '/pages/home/index' })
}

function goHome() {
  uni.switchTab({ url: '/pages/home/index' })
}
</script>

<template>
  <view class="page">
    <view class="tabs">
      <view v-for="tab in tabs" :key="tab.key" class="tabs__item"
        :class="{ 'tabs__item--active': active === tab.key }" @tap="load(tab.key)">
        {{ tab.label }}
      </view>
    </view>

    <view class="list" v-if="list.length">
      <view v-for="item in list" :key="item.id" class="coupon" :class="{ 'coupon--off': isDisabled(item) }"
        @tap="useCoupon(item)">
        <view class="coupon__left">
          <view class="coupon__amount">
            <text class="coupon__symbol">¥</text>
            <text class="coupon__num">{{ (item.discount / 100).toFixed(0) }}</text>
          </view>
          <text class="coupon__threshold">满 {{ (item.threshold / 100).toFixed(0) }} 可用</text>
        </view>
        <view class="coupon__split">
          <view class="coupon__notch coupon__notch--top" />
          <view class="coupon__dash" />
          <view class="coupon__notch coupon__notch--bottom" />
        </view>
        <view class="coupon__right">
          <text class="coupon__title">{{ item.title }}</text>
          <text class="coupon__time">{{ item.startAt }} ~ {{ item.endAt }}</text>
          <text class="coupon__status">{{ item.status === 'valid' ? '去使用 ›' : item.status === 'used' ? '已使用' : '已过期' }}</text>
        </view>
      </view>
    </view>

    <view v-else class="empty">
      <EmptyState text="还没有优惠券哦" icon="🎫" />
      <view class="empty__btn" @tap="goHome">去逛逛，看看好物 ›</view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.tabs {
  display: flex;
  background: $bg-card;
  padding: 0 $page-padding;
  position: sticky;
  top: 0;
  z-index: 2;
}

.tabs__item {
  flex: 1;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  font-size: 26rpx;
  color: $text-secondary;
  position: relative;
}

.tabs__item--active {
  color: $brand-color-deep;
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

.coupon {
  display: flex;
  background: $bg-card;
  border-radius: $radius-md;
  overflow: hidden;
  box-shadow: $shadow-card;
}

.coupon--off {
  opacity: 0.55;
}

.coupon__left {
  width: 210rpx;
  padding: 28rpx 16rpx;
  background: $brand-color-weak;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
}

.coupon--off .coupon__left {
  background: $bg-subtle;
}

.coupon__amount {
  display: flex;
  align-items: baseline;
  color: $brand-color-deep;
}

.coupon--off .coupon__amount {
  color: $text-placeholder;
}

.coupon__symbol {
  font-size: 26rpx;
  font-weight: 600;
}

.coupon__num {
  font-size: 60rpx;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.coupon__threshold {
  font-size: 22rpx;
  color: $text-secondary;
}

.coupon__split {
  position: relative;
  width: 2rpx;
  background: $bg-card;
}

.coupon__dash {
  position: absolute;
  top: 16rpx;
  bottom: 16rpx;
  left: 0;
  width: 2rpx;
  background-image: linear-gradient(180deg, $border-strong 0, $border-strong 8rpx, transparent 8rpx, transparent 16rpx);
  background-size: 2rpx 16rpx;
}

.coupon__notch {
  position: absolute;
  left: -14rpx;
  width: 28rpx;
  height: 28rpx;
  border-radius: 50%;
  background: $bg-page;
}

.coupon__notch--top {
  top: -14rpx;
}

.coupon__notch--bottom {
  bottom: -14rpx;
}

.coupon__right {
  flex: 1;
  padding: 24rpx;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10rpx;
}

.coupon__title {
  font-size: 28rpx;
  font-weight: 600;
}

.coupon__time {
  font-size: 21rpx;
  color: $text-placeholder;
}

.coupon__status {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.coupon--off .coupon__status {
  color: $text-placeholder;
}

.empty {
  padding-bottom: 60rpx;
}

.empty__btn {
  margin: 8rpx auto 0;
  width: 380rpx;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  font-size: 26rpx;
  color: $text-inverse;
  background: $brand-color-deep;
  border-radius: $radius-pill;
}
</style>

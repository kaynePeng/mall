<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import { claimCoupon, getCouponCenter } from '@/api/user'
import type { CouponCenterItem } from '@/api/types'

const list = ref<CouponCenterItem[]>([])
const loading = ref(false)
const claiming = ref('')

async function load() {
  loading.value = true
  try {
    list.value = await getCouponCenter().catch(() => [] as CouponCenterItem[])
  } finally {
    loading.value = false
  }
}

onShow(load)

const remainText = (item: CouponCenterItem) =>
  item.remaining < 0 ? '不限量' : item.remaining > 0 ? `剩 ${item.remaining} 张` : '已抢光'

async function claim(item: CouponCenterItem) {
  if (claiming.value || item.claimed || item.soldOut) return
  claiming.value = item.id
  try {
    await claimCoupon(item.id)
    uni.showToast({ title: '领取成功', icon: 'success' })
    await load()
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '领取失败', icon: 'none' })
  } finally {
    claiming.value = ''
  }
}

function goMine() {
  uni.navigateTo({ url: '/pagesUser/coupon/index' })
}
</script>

<template>
  <view class="page">
    <view class="tip">领到的券在下单结算时选择使用，每人限领张数见券面说明</view>

    <view v-if="list.length" class="list">
      <view v-for="item in list" :key="item.id" class="coupon">
        <view class="coupon__left">
          <view class="coupon__amount">
            <text class="coupon__symbol">¥</text>
            <text class="coupon__num">{{ (item.discount / 100).toFixed(0) }}</text>
          </view>
          <text class="coupon__threshold">{{ item.threshold > 0 ? `满 ${(item.threshold / 100).toFixed(0)} 可用` : '无门槛' }}</text>
        </view>
        <view class="coupon__dash" />
        <view class="coupon__right">
          <text class="coupon__title">{{ item.title }}</text>
          <text class="coupon__time">{{ item.startAt }} ~ {{ item.endAt }}</text>
          <text class="coupon__remain">{{ remainText(item) }}</text>
        </view>
        <view class="coupon__action">
          <view class="btn" :class="{ 'btn--off': item.claimed || item.soldOut, 'btn--loading': claiming === item.id }"
                @tap="claim(item)">
            {{ item.claimed ? '已领取' : item.soldOut ? '已抢光' : claiming === item.id ? '领取中' : '立即领取' }}
          </view>
        </view>
      </view>
    </view>

    <view v-else-if="!loading" class="empty">
      <EmptyState text="暂无可领取的优惠券" icon="🎫" />
    </view>

    <view class="mine" @tap="goMine">查看我的优惠券 ›</view>
  </view>
</template>

<style scoped lang="scss">
.page {
  padding: 16rpx $page-padding 40rpx;
}

.tip {
  font-size: 22rpx;
  color: $text-secondary;
  padding: 8rpx 4rpx 20rpx;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.coupon {
  display: flex;
  align-items: stretch;
  background: $bg-card;
  border-radius: $radius-md;
  box-shadow: $shadow-card;
  overflow: hidden;
}

.coupon__left {
  width: 190rpx;
  padding: 28rpx 12rpx;
  background: $brand-color-weak;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
}

.coupon__amount {
  display: flex;
  align-items: baseline;
  color: $brand-color-deep;
}

.coupon__symbol {
  font-size: 26rpx;
  font-weight: 600;
}

.coupon__num {
  font-size: 58rpx;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.coupon__threshold {
  font-size: 22rpx;
  color: $text-secondary;
}

.coupon__dash {
  width: 2rpx;
  margin: 16rpx 0;
  background-image: linear-gradient(180deg, $border-strong 0, $border-strong 8rpx, transparent 8rpx, transparent 16rpx);
  background-size: 2rpx 16rpx;
}

.coupon__right {
  flex: 1;
  padding: 22rpx 16rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  min-width: 0;
}

.coupon__title {
  font-size: 28rpx;
  font-weight: 600;
}

.coupon__time {
  font-size: 20rpx;
  color: $text-placeholder;
}

.coupon__remain {
  font-size: 22rpx;
  color: $text-secondary;
}

.coupon__action {
  display: flex;
  align-items: center;
  padding-right: 20rpx;
}

.btn {
  min-width: 132rpx;
  height: 56rpx;
  line-height: 56rpx;
  padding: 0 16rpx;
  text-align: center;
  font-size: 24rpx;
  color: $text-inverse;
  background: $brand-color-deep;
  border-radius: $radius-pill;
  box-sizing: border-box;
}

.btn--off {
  background: $bg-subtle;
  color: $text-placeholder;
}

.btn--loading {
  opacity: 0.7;
}

.empty {
  padding: 80rpx 0;
}

.mine {
  margin-top: 28rpx;
  text-align: center;
  font-size: 24rpx;
  color: $brand-color-deep;
}
</style>
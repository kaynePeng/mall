<script setup lang="ts">
import { onLoad } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { getPointsLogs, getUserAssets } from '@/api/user'
import type { PointsLog } from '@/api/types'

const points = ref(0)
const logs = ref<PointsLog[]>([])
const loading = ref(true)

const typeText: Record<string, string> = {
  earn: '支付赠送',
  spend: '下单抵扣',
  refund: '关单退回'
}

function signed(value: number) {
  return value > 0 ? `+${value}` : String(value)
}

onLoad(async () => {
  loading.value = true
  try {
    const [assets, list] = await Promise.all([
      getUserAssets().catch(() => ({
        points: 0, couponCount: 0, memberLevel: 1, memberLevelName: '普通会员', growthValue: 0,
        nextLevelName: '银卡会员', nextLevelGrowth: 500, growthProgress: 0, pointsRate: 1
      })),
      getPointsLogs().catch(() => [] as PointsLog[])
    ])
    points.value = assets.points
    logs.value = list
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <view class="page">
    <view class="balance">
      <text class="balance__label">当前可用积分</text>
      <text class="balance__value">{{ points }}</text>
      <text class="balance__hint">100 积分抵 1 元，单笔最多抵券后金额的 50%</text>
    </view>

    <view class="list">
      <view class="list__title">积分流水</view>
      <view v-if="loading" class="state">加载中...</view>
      <view v-else-if="!logs.length" class="state">暂无积分流水</view>
      <view v-for="log in logs" :key="log.id" class="row">
        <view class="row__left">
          <text class="row__type">{{ typeText[log.type] || log.type }}</text>
          <text class="row__remark">{{ log.remark || '积分变动' }}</text>
          <text class="row__time">{{ log.createTime }}</text>
        </view>
        <text class="row__change" :class="{ 'row__change--plus': log.changePoints > 0 }">
          {{ signed(log.changePoints) }}
        </text>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  min-height: 100vh;
  background: $bg-page;
  padding-bottom: 40rpx;
}

.balance {
  margin: 24rpx $page-padding;
  padding: 36rpx 28rpx;
  border-radius: $radius-md;
  background: linear-gradient(135deg, #ff5a8f, #ff327e);
  color: #fff;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.balance__label {
  font-size: 24rpx;
  opacity: 0.9;
}

.balance__value {
  font-size: 64rpx;
  font-weight: 700;
  line-height: 1.2;
}

.balance__hint {
  font-size: 22rpx;
  opacity: 0.85;
}

.list {
  margin: 0 $page-padding;
  padding: 24rpx;
  background: $bg-card;
  border-radius: $radius-md;
}

.list__title {
  font-size: 30rpx;
  font-weight: 700;
  margin-bottom: 8rpx;
}

.state {
  padding: 60rpx 0;
  text-align: center;
  color: $text-placeholder;
  font-size: 24rpx;
}

.row {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 22rpx 0;
  border-bottom: 1rpx solid $border-color;
}

.row:last-child {
  border-bottom: none;
}

.row__left {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.row__type {
  font-size: 26rpx;
}

.row__remark,
.row__time {
  font-size: 22rpx;
  color: $text-placeholder;
}

.row__change {
  font-size: 32rpx;
  font-weight: 700;
  color: $text-primary;
}

.row__change--plus {
  color: $brand-color-deep;
}
</style>

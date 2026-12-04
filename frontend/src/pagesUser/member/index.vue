<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getUserAssets } from '@/api/user'
import type { UserAssets } from '@/api/types'

const levels = [
  { level: 1, name: '普通会员', growth: 0, rate: '1 倍', desc: '注册即享，购物得积分' },
  { level: 2, name: '银卡会员', growth: 500, rate: '1.2 倍', desc: '累计实付满 500 元' },
  { level: 3, name: '金卡会员', growth: 1500, rate: '1.5 倍', desc: '累计实付满 1500 元' },
  { level: 4, name: '钻石会员', growth: 3000, rate: '2 倍', desc: '累计实付满 3000 元' }
]

const assets = ref<UserAssets>({
  points: 0, couponCount: 0, memberLevel: 1, memberLevelName: '普通会员', growthValue: 0,
  nextLevelName: '银卡会员', nextLevelGrowth: 500, growthProgress: 0, pointsRate: 1
})

const remain = computed(() => {
  if (!assets.value.nextLevelGrowth) return 0
  return Math.max(0, assets.value.nextLevelGrowth - assets.value.growthValue)
})

onShow(async () => {
  assets.value = await getUserAssets().catch(() => assets.value)
})
</script>

<template>
  <view class="page">
    <view class="hero">
      <view class="hero__top">
        <text class="hero__badge">MEMBERSHIP</text>
        <text class="hero__level">{{ assets.memberLevelName }}</text>
      </view>
      <text class="hero__growth">成长值 {{ assets.growthValue }}</text>
      <text class="hero__hint">
        {{ assets.nextLevelName ? `距${assets.nextLevelName}还差 ${remain} 成长值` : '已是最高等级，持续享 2 倍积分' }}
      </text>
      <view class="hero__track">
        <view class="hero__bar" :style="{ width: `${assets.growthProgress}%` }" />
      </view>
      <text class="hero__rate">当前购物积分赠送 {{ assets.pointsRate }} 倍</text>
    </view>

    <view class="section">
      <text class="section__title">等级权益</text>
      <view v-for="item in levels" :key="item.level" class="level" :class="{ 'level--active': item.level === assets.memberLevel }">
        <view class="level__main">
          <view class="level__name-row">
            <text class="level__name">{{ item.name }}</text>
            <text v-if="item.level === assets.memberLevel" class="level__tag">当前</text>
          </view>
          <text class="level__desc">{{ item.desc }}</text>
        </view>
        <view class="level__benefit">
          <text class="level__rate">{{ item.rate }}</text>
          <text class="level__rate-label">积分</text>
        </view>
      </view>
    </view>

    <view class="section">
      <text class="section__title">等级规则</text>
      <view class="rule"><text class="rule__index">1</text><text class="rule__text">支付成功后按实付金额累计成长值，1 元 = 1 成长值，退款/关单不扣减已获得的成长值。</text></view>
      <view class="rule"><text class="rule__index">2</text><text class="rule__text">成长值达到门槛自动升级，等级只升不降，无需保级。</text></view>
      <view class="rule"><text class="rule__index">3</text><text class="rule__text">会员等级影响支付成功后的积分赠送倍率，下单时积分抵扣规则不变。</text></view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  min-height: 100vh;
  background: $bg-page;
  padding-bottom: 40rpx;
}

.hero {
  margin: 24rpx $page-padding;
  padding: 32rpx 28rpx;
  border-radius: $radius-md;
  background: linear-gradient(135deg, #2b2b2b, #5a4429);
  color: #f6e0ad;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.hero__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero__badge {
  font-size: 18rpx;
  letter-spacing: 2rpx;
  opacity: 0.65;
}

.hero__level {
  font-size: 40rpx;
  font-weight: 700;
}

.hero__growth {
  font-size: 26rpx;
  margin-top: 8rpx;
}

.hero__hint {
  font-size: 22rpx;
  color: rgba(246, 224, 173, 0.8);
}

.hero__track {
  margin-top: 12rpx;
  height: 10rpx;
  border-radius: $radius-pill;
  background: rgba(246, 224, 173, 0.22);
  overflow: hidden;
}

.hero__bar {
  height: 100%;
  border-radius: $radius-pill;
  background: #f6e0ad;
}

.hero__rate {
  font-size: 20rpx;
  opacity: 0.75;
}

.section {
  margin: 24rpx $page-padding 0;
  padding: 24rpx;
  background: $bg-card;
  border-radius: $radius-md;
}

.section__title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
  margin-bottom: 8rpx;
}

.level {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 22rpx 0;
  border-bottom: 1rpx solid $border-color;
}

.level:last-child {
  border-bottom: none;
}

.level--active .level__name,
.level--active .level__rate {
  color: $brand-color-deep;
}

.level__main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.level__name-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.level__name {
  font-size: 27rpx;
  font-weight: 600;
}

.level__tag {
  font-size: 18rpx;
  color: $brand-color-deep;
  border: 1rpx solid $brand-color-deep;
  border-radius: $radius-pill;
  padding: 0 10rpx;
}

.level__desc {
  font-size: 22rpx;
  color: $text-placeholder;
}

.level__benefit {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2rpx;
}

.level__rate {
  font-size: 30rpx;
  font-weight: 700;
}

.level__rate-label {
  font-size: 20rpx;
  color: $text-placeholder;
}

.rule {
  display: flex;
  gap: 12rpx;
  padding: 16rpx 0;
}

.rule__index {
  flex: none;
  width: 32rpx;
  height: 32rpx;
  border-radius: 50%;
  background: rgba(255, 50, 126, 0.1);
  color: $brand-color-deep;
  font-size: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rule__text {
  font-size: 23rpx;
  line-height: 1.6;
  color: $text-secondary;
}
</style>
